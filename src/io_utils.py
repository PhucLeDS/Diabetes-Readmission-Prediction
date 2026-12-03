"""Read, write, and fingerprint project data files."""

import csv
import hashlib
import json
import os
from collections.abc import Collection, Iterable, Iterator, Mapping, Sequence
from contextlib import ExitStack, contextmanager
from filecmp import cmp
from io import StringIO
from pathlib import Path
from tempfile import NamedTemporaryFile
from typing import Any, TextIO

import pandas as pd

from src.validation import validate_schema


def ensure_directory(path: Path) -> Path:
    """Create a directory and any missing parents."""
    path.mkdir(parents=True, exist_ok=True)
    return path


def sha256_file(path: Path) -> str:
    """Return the SHA-256 digest of the exact file bytes."""
    with path.open("rb") as stream:
        return hashlib.file_digest(stream, "sha256").hexdigest()


def configuration_checksums(content: bytes) -> tuple[str, tuple[str, ...]]:
    """Return the LF digest and digests accepted from older configuration snapshots."""
    lf = content.replace(b"\r\n", b"\n")
    canonical = hashlib.sha256(lf).hexdigest()
    return canonical, (
        canonical,
        hashlib.sha256(lf.replace(b"\n", b"\r\n")).hexdigest(),
        hashlib.sha256(content).hexdigest(),
    )


def input_checksums(
    paths: Mapping[str, Path], *, root: Path, normalize_lf: Collection[str] = (),
) -> dict[str, dict[str, str]]:
    """Record input hashes, normalizing CRLF only for the specified keys."""
    checksums = {}
    for name, path in paths.items():
        if name in normalize_lf:
            digest, _ = configuration_checksums(path.read_bytes())
            mode = "LF line endings"
        else:
            digest = sha256_file(path)
            mode = "exact file bytes"
        checksums[name] = {
            "path": path.relative_to(root).as_posix(),
            "sha256": digest,
            "checksum_mode": mode,
        }
    return checksums


def read_csv(path: Path, *, expected_columns: Sequence[str] | None = None) -> pd.DataFrame:
    """Read a CSV with strict row widths and preserve all field values as text."""
    with path.open(encoding="utf-8-sig", newline="") as stream:
        reader = csv.reader(stream, strict=True)
        columns = next(reader, [])
        validate_schema(columns, expected=expected_columns)
        rows = []
        for row_number, values in enumerate(reader, start=1):
            if len(values) != len(columns):
                raise ValueError(f"{path}: unexpected field count in data row {row_number}.")
            rows.append(values)
    return pd.DataFrame(rows, columns=columns, dtype="string")


@contextmanager
def _staged_output(path: Path) -> Iterator[Path]:
    ensure_directory(path.parent)
    temporary_path = None
    try:
        with NamedTemporaryFile(
            dir=path.parent, prefix=f".{path.name}.", suffix=".tmp", delete=False,
        ) as stream:
            temporary_path = Path(stream.name)
        yield temporary_path
    finally:
        if temporary_path is not None:
            temporary_path.unlink(missing_ok=True)


def _publish_output(staged: Path, path: Path, *, overwrite: bool) -> None:
    if overwrite:
        staged.replace(path)
        return
    try:
        if os.name == "nt":
            # Windows rename fails when the destination already exists.
            staged.rename(path)
        else:
            path.hardlink_to(staged)
    except FileExistsError:
        if not cmp(staged, path, shallow=False):
            raise FileExistsError(f"Existing output differs: {path}") from None


@contextmanager
def _temporary_output(path: Path, *, overwrite: bool) -> Iterator[Path]:
    with _staged_output(path) as staged:
        yield staged
        _publish_output(staged, path, overwrite=overwrite)


@contextmanager
def _output_stream(path: Path, *, overwrite: bool) -> Iterator[TextIO]:
    with _temporary_output(path, overwrite=overwrite) as temporary_path:
        with temporary_path.open("w", encoding="utf-8", newline="") as stream:
            yield stream


def _write_csv_frame(stream: TextIO, frame: pd.DataFrame) -> None:
    validate_schema(list(frame.columns))
    frame.to_csv(stream, index=False, lineterminator="\n")


def encode_csv(frame: pd.DataFrame) -> bytes:
    """Encode a table using the same CSV conventions as write_csv."""
    with StringIO(newline="") as stream:
        _write_csv_frame(stream, frame)
        return stream.getvalue().encode("utf-8")


def write_csv(path: Path, frame: pd.DataFrame, *, overwrite: bool = False) -> Path:
    """Write ordered columns in UTF-8 with LF separators and no index."""
    with _output_stream(path, overwrite=overwrite) as stream:
        _write_csv_frame(stream, frame)
    return path


def write_csv_artifacts(frames: Iterable[tuple[Path, pd.DataFrame]]) -> None:
    """Check and stage a group of CSV tables before publishing any of them."""
    _publish_artifacts(((Path(os.path.abspath(path)), encode_csv(frame)) for path, frame in frames),
                       overwrite=False)


def read_json(path: Path) -> Any:
    """Read a UTF-8 JSON configuration or manifest."""
    with path.open(encoding="utf-8-sig") as stream:
        return json.load(stream)


def encode_json(data: object) -> bytes:
    """Encode deterministic UTF-8 JSON followed by a newline."""
    return (json.dumps(data, ensure_ascii=False, sort_keys=True, indent=2, allow_nan=False) + "\n").encode("utf-8")


def write_json(path: Path, data: object, *, overwrite: bool = False) -> Path:
    """Write a deterministic UTF-8 JSON configuration or manifest."""
    return write_bytes(path, encode_json(data), overwrite=overwrite)


def write_text(path: Path, data: str, *, overwrite: bool = False) -> Path:
    """Write UTF-8 text with the supplied line endings and protected overwrite behavior."""
    with _output_stream(path, overwrite=overwrite) as stream:
        stream.write(data)
    return path


def write_bytes(path: Path, data: bytes, *, overwrite: bool = False) -> Path:
    """Publish bytes using the same overwrite protection as the text writers."""
    with _temporary_output(path, overwrite=overwrite) as temporary_path:
        temporary_path.write_bytes(data)
    return path


def write_artifacts(
    output_dir: Path, artifacts: Mapping[Path, bytes], *, overwrite: bool = False,
) -> None:
    """Stage every changed file, then publish in order. Pass the manifest last.

    A failed publish may leave mixed file versions. Readers should verify the
    manifest's artifact checksums, and the same export can be retried.
    """
    root = Path(os.path.abspath(output_dir))
    def absolute_artifacts() -> Iterator[tuple[Path, bytes]]:
        for relative, content in artifacts.items():
            path = Path(os.path.abspath(root / relative))
            if relative.anchor or path == root or not path.is_relative_to(root):
                raise ValueError(f"Artifact must be inside the output directory: {relative}")
            yield path, content

    _publish_artifacts(absolute_artifacts(), overwrite=overwrite)


def _publish_artifacts(artifacts: Iterable[tuple[Path, bytes]], *, overwrite: bool) -> None:
    destinations = {}
    for path, content in artifacts:
        if path in destinations:
            raise ValueError(f"Duplicate artifact destination: {path}")
        destinations[path] = content

    pending = []
    for path, content in destinations.items():
        for parent in path.parents:
            if parent in destinations:
                raise ValueError(f"Artifact destination is also a parent directory: {parent}")
            if parent.exists() and not parent.is_dir():
                raise NotADirectoryError(f"Artifact parent is not a directory: {parent}")
        if path.exists() and not path.is_file():
            raise FileExistsError(f"Artifact destination is not a regular file: {path}")
        try:
            existing = path.read_bytes()
        except FileNotFoundError:
            existing = None
        if existing == content:
            continue
        if existing is not None and not overwrite:
            raise FileExistsError(f"Existing output differs: {path}")
        pending.append((path, content, existing is not None))

    with ExitStack() as temporary_files:
        staged_outputs = []
        for path, content, replace in pending:
            staged = temporary_files.enter_context(_staged_output(path))
            staged.write_bytes(content)
            staged_outputs.append((staged, path, replace))
        for staged, path, replace in staged_outputs:
            try:
                _publish_output(staged, path, overwrite=replace)
            except OSError as error:
                raise OSError(f"Could not publish {path}. Retry the export: {error}") from error
