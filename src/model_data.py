"""Load the audited, model-ready CSV splits with their fitted schema."""

from pathlib import Path

import pandas as pd

from src.io_utils import read_csv, read_json, sha256_file
from src.paths import PROJECT_ROOT


_FIT_SCOPE = {
    "train": "train",
    "validation": "train",
    "test": "train",
    "train_validation": "train_validation",
    "test_for_train_validation": "train_validation",
}
_MANIFESTS = {
    "development": Path("outputs/data_mining/readmission_development_manifest.json"),
    "final": Path("outputs/data_mining/final_dataset_manifest.json"),
}
_DATA_DIRECTORY = Path("data/processed/readmission_final")
_FLAGS = [f"rule_{index:02d}" for index in range(1, 6)]
_CLUSTERS = [f"c{index}" for index in range(5)]
_CLASSES = ["not_readmitted", "readmitted"]


def _artifact(root: Path, entry: dict, expected: Path) -> Path:
    if entry["path"] != expected.as_posix():
        raise ValueError(f"Unexpected artifact path: {entry['path']!r}.")
    path = root / expected
    if sha256_file(path) != entry["sha256"]:
        raise ValueError(f"Dataset artifact differs from its manifest: {path}.")
    return path


def load_final_dataset(
    split: str, *, project_root: Path = PROJECT_ROOT
) -> tuple[pd.DataFrame, pd.Series]:
    """Return ordered predictors and class for one reportable Any Readmission split."""
    if split not in _FIT_SCOPE:
        raise ValueError(f"Unknown final dataset split: {split!r}.")

    stage = "development" if split in ("train", "validation") else "final"
    manifest = read_json(project_root / _MANIFESTS[stage])
    expected_scope = _FIT_SCOPE[split]
    if (
        manifest["manifest_version"] != 1
        or manifest["dataset"] != "readmission_final"
        or manifest["task_definition"] != "any_readmission"
        or manifest["stage"] != stage
        or manifest["class_column"] != "class"
        or manifest["positive_class"] != "readmitted"
        or manifest["splits"][split]["fit_scope"] != expected_scope
    ):
        raise ValueError(f"Unexpected dataset manifest or fitting scope for {split!r}.")

    schema_path = _artifact(
        project_root, manifest["schemas"][expected_scope],
        _DATA_DIRECTORY / f"{expected_scope}_schema.json",
    )
    schema = read_json(schema_path)
    predictors = read_json(project_root / "config/preparation.json")["feature_selection"]["predictors"]
    columns = [*predictors, *_FLAGS, "cluster_k5", "class"]
    fields = schema["columns"]
    if (
        len(predictors) != 32
        or schema["schema_version"] != 1
        or schema["fit_scope"] != expected_scope
        or schema["class_column"] != "class"
        or schema["csv_missing"] != ""
        or schema["arff_missing"] != "?"
        or [field["name"] for field in fields] != columns
        or [field["type"] for field in fields[-7:]] != ["numeric"] * 5 + ["nominal"] * 2
        or fields[-2]["values"] != _CLUSTERS
        or fields[-1]["values"] != _CLASSES
    ):
        raise ValueError(f"Unexpected final schema for {split!r}.")

    info = manifest["splits"][split]
    path = _artifact(project_root, info["csv"], _DATA_DIRECTORY / f"{split}.csv")
    frame = read_csv(path, expected_columns=columns)
    if len(frame) != info["rows"]:
        raise ValueError(f"{split!r} row count differs from its manifest.")

    converted = {}
    for field in fields:
        name = field["name"]
        values = frame[name]
        missing = values.eq("")
        if field["type"] == "numeric":
            if not (missing | values.str.fullmatch(r"[0-9]+")).all():
                raise ValueError(f"Invalid numeric value in {split}.{name}.")
            if name in _FLAGS and not values.isin(("0", "1")).all():
                raise ValueError(f"Invalid binary flag in {split}.{name}.")
            numeric = pd.to_numeric(values.mask(missing), errors="raise")
            if numeric.gt(2**53).fillna(False).any():
                raise ValueError(f"Numeric value exceeds the exact range in {split}.{name}.")
            converted[name] = numeric.astype("Int64" if missing.any() else "int64")
        elif field["type"] == "nominal":
            domain = field["values"]
            if not (missing | values.isin(domain)).all() or (name in ("cluster_k5", "class") and missing.any()):
                raise ValueError(f"Invalid nominal value in {split}.{name}.")
            converted[name] = values.mask(missing).astype(pd.CategoricalDtype(categories=domain))
        else:
            raise ValueError(f"Unsupported schema type for {name!r}.")

    typed = pd.DataFrame(converted, columns=columns)
    return typed.iloc[:, :-1], typed["class"]

