"""Verify the paired Python and Java EDA and Analysis exports."""
import argparse
import csv
import hashlib
import json
from decimal import Decimal, InvalidOperation
from html.parser import HTMLParser
from itertools import zip_longest
from pathlib import Path
from urllib.parse import urlsplit


class ReportLinks(HTMLParser):
    def __init__(self):
        super().__init__()
        self.links = []
        self.images = []

    def handle_starttag(self, tag, attrs):
        attrs = dict(attrs)
        if tag in {"a", "link"}:
            self.links.append(attrs["href"])
        elif tag == "img":
            if not attrs.get("alt", "").strip():
                raise ValueError("Report image has no alternative text")
            self.images.append(attrs["src"])


def check(condition, message):
    if not condition:
        raise ValueError(message)


def verify_manifest(root, phase, backend, repo):
    tables = root / "tables" / phase / backend
    figures = root / "figures" / phase / backend
    manifest_path = tables / f"{phase}_manifest.json"
    manifest = json.loads(manifest_path.read_bytes())
    csvs = set(tables.glob("*.csv"))
    pngs = set(figures.glob("*.png"))
    expected = csvs | pngs
    if backend == "java":
        report = root / "html" / phase / backend
        pages = set(report.glob("*.html"))
        check(len(pages) == (7 if phase == "eda" else 5), f"{phase}: HTML page count")
        expected |= pages | {report / "report.css"}
        verify_report(report, pages, csvs, pngs, root)
        inputs = [(name, digest, "exact file bytes") for name, digest in manifest["input_sha256"].items()]
    else:
        inputs = [(x["path"], x["sha256"], x["checksum_mode"]) for x in manifest["inputs"].values()]
    hashes = manifest["artifact_sha256"]
    check(set(hashes) == {p.relative_to(root).as_posix() for p in expected}, f"{manifest_path}: artifact inventory")
    for path in expected:
        check(hashlib.sha256(path.read_bytes()).hexdigest() == hashes[path.relative_to(root).as_posix()],
              f"Artifact checksum differs: {path}")
    common_inputs = {"config/preparation.json", "config/target_mapping.json",
                     "data/processed/full_prepared.csv", "data/interim/cleaned.csv",
                     "data/interim/cohort.csv", "outputs/preparation/preparation_manifest.json",
                     "data/raw/IDS_mapping.csv"}
    if phase == "eda" or backend == "java":
        common_inputs.add("outputs/preparation/feature_audit.csv")
    if phase == "analysis" or backend == "java":
        common_inputs.update({"config/analysis.json", "outputs/preparation/cohort_audit.csv"})
    check({name for name, _, _ in inputs} == common_inputs, f"{manifest_path}: input inventory")
    scope = manifest["scope"]
    check(scope["patients"] == 69990 and scope["unit"] == "one representative encounter per patient",
          f"{manifest_path}: cohort scope differs")
    if phase == "analysis":
        check(scope["includes_test_patients"] is True and scope["prediction_point"] == "near discharge",
              f"{manifest_path}: analysis scope differs")
    for name, digest, mode in inputs:
        content = (repo / name).read_bytes()
        if mode == "LF line endings":
            content = content.replace(b"\r\n", b"\n")
        else:
            check(mode == "exact file bytes", f"{name}: unsupported checksum mode {mode}")
        check(hashlib.sha256(content).hexdigest() == digest, f"Input checksum differs: {name}")
    return {p.name for p in csvs}, {p.name for p in pngs}


def verify_report(report, pages, tables, figures, root):
    linked = set()
    images = []
    navigation = {}
    for page in pages:
        parser = ReportLinks()
        parser.feed(page.read_text(encoding="utf-8"))
        navigation[page] = set()
        for is_image, urls in [(False, parser.links), (True, parser.images)]:
            for url in urls:
                parts = urlsplit(url)
                path = (report / parts.path).resolve()
                check(not (parts.scheme or parts.netloc) and path.is_relative_to(root) and path.is_file(),
                      f"{page.name}: unresolved local link {url}")
                if is_image:
                    images.append(path)
                elif path in pages:
                    navigation[page].add(path)
                elif path.suffix == ".csv":
                    linked.add(path)
    visited = set()
    pending = [report / "index.html"]
    while pending:
        page = pending.pop()
        if page not in visited:
            visited.add(page)
            pending.extend(navigation[page] - visited)
    check(visited == pages, f"{report}: unreachable HTML page")
    check(linked == tables, f"{report}: source table links differ")
    check(set(images) == figures and len(images) == len(figures), f"{report}: figure coverage differs")


def numeric_column(table, column):
    return (column in {"min", "q1", "median", "q3", "p95", "p99", "max", "percent", "time_in_hospital"}
            or column.startswith("percent_") or column.endswith("_percent")
            or (table == "numeric_frequency" and column == "value"))


def compare_csv(python, java):
    with python.open(encoding="utf-8", newline="") as left, java.open(encoding="utf-8", newline="") as right:
        reference, candidate = csv.reader(left, strict=True), csv.reader(right, strict=True)
        header = next(reference)
        check(header == next(candidate), f"{java}: header differs")
        rows = 0
        for rows, (expected, actual) in enumerate(zip_longest(reference, candidate), 1):
            check(expected is not None and actual is not None, f"{java.name}: data row {rows} missing in one export")
            check(len(header) == len(expected) == len(actual), f"{java.name}: row {rows} width")
            for column, a, b in zip(header, expected, actual):
                if a == b:
                    continue
                if numeric_column(java.stem, column) and a and b:
                    try:
                        if Decimal(a) == Decimal(b):
                            continue
                    except InvalidOperation:
                        pass
                raise ValueError(f"{java.name}: data row {rows}, {column}: {a!r} != {b!r}")
        return rows, rows * len(header)


def verify(root, repo):
    for phase, table_count, figure_count in [("eda", 42, 14), ("analysis", 29, 5)]:
        csvs, pngs = verify_manifest(root, phase, "python", repo)
        check((csvs, pngs) == verify_manifest(root, phase, "java", repo), f"{phase}: backend inventories differ")
        check((len(csvs), len(pngs)) == (table_count, figure_count), f"{phase}: unexpected artifact count")
        base = root / "tables" / phase
        counts = [compare_csv(base / "python" / name, base / "java" / name) for name in sorted(csvs)]
        print(f"{phase}: {len(csvs)} matching tables, {sum(r for r, _ in counts):,} rows, "
              f"{sum(c for _, c in counts):,} cells, {len(pngs)} linked figures")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--output-dir", type=Path, default=Path("outputs"))
    args = parser.parse_args()
    verify(args.output_dir.resolve(), Path(__file__).resolve().parents[2])
