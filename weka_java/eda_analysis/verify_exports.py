"""Verify the paired Python and Java EDA and Analysis exports."""
import argparse
import csv
import hashlib
import json
from decimal import Decimal, InvalidOperation
from html.parser import HTMLParser
from itertools import zip_longest
from pathlib import Path
from urllib.parse import unquote, urlsplit


REPORT_SECTIONS = {
    "overview", "preparation", "eda", "analysis", "discretization", "pattern-mining",
    "clustering", "feature-selection", "final-dataset", "model-training",
}
DATASET_SPLITS = {"train", "validation", "test", "train_validation", "test_for_train_validation"}


class ReportLinks(HTMLParser):
    def __init__(self):
        super().__init__()
        self.links = []
        self.images = []
        self.ids = set()
        self.sections = set()

    def handle_starttag(self, tag, attrs):
        attrs = dict(attrs)
        if "id" in attrs:
            identifier = attrs["id"]
            check(identifier not in self.ids, f"Duplicate report anchor: {identifier}")
            self.ids.add(identifier)
            if "report-panel" in attrs.get("class", "").split():
                self.sections.add(identifier)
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
    folder = root / phase / backend
    manifest_path = folder / f"{phase}_manifest.json"
    manifest = json.loads(manifest_path.read_bytes())
    csvs = set(folder.glob("*.csv"))
    pngs = set(folder.glob("*.png"))
    expected = csvs | pngs
    if backend == "java":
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
    if phase == "analysis":
        common_inputs.add("config/analysis.json")
    if phase == "analysis" or backend == "java":
        common_inputs.add("outputs/preparation/cohort_audit.csv")
    check({name for name, _, _ in inputs} == common_inputs, f"{manifest_path}: input inventory")
    scope = manifest["scope"]
    check(scope["patients"] == 69990 and scope["unit"] == "one representative encounter per patient",
          f"{manifest_path}: cohort scope differs")
    check(scope.get("includes_test_patients") is True, f"{manifest_path}: full cohort must include test patients")
    if phase == "analysis":
        check(scope["prediction_point"] == "near discharge", f"{manifest_path}: analysis scope differs")
    for name, digest, mode in inputs:
        content = (repo / name).read_bytes()
        is_config = Path(name).parent == Path("config") and name.endswith(".json")
        check(mode in ("exact file bytes", "LF line endings"), f"{name}: unsupported checksum mode {mode}")
        if mode == "LF line endings":
            check(is_config, f"{name}: only project configuration supports LF checksums")
            candidates = (content.replace(b"\r\n", b"\n"),)
        elif backend == "java" and is_config:
            lf = content.replace(b"\r\n", b"\n")
            candidates = (content, lf, lf.replace(b"\n", b"\r\n"))
        else:
            candidates = (content,)
        check(any(hashlib.sha256(candidate).hexdigest() == digest for candidate in candidates),
              f"Input checksum differs: {name}")
    return {p.name for p in csvs}, {p.name for p in pngs}


def verify_report(root, repo, tables, figures):
    page = root / "index.html"
    parser = ReportLinks()
    parser.feed(page.read_text(encoding="utf-8"))
    check(parser.sections == REPORT_SECTIONS, f"{page}: report sections differ")
    linked = set()
    images = []
    anchors = set()
    allowed_roots = (root, repo / "outputs", repo / "data")
    for is_image, urls in [(False, parser.links), (True, parser.images)]:
        for url in urls:
            parts = urlsplit(url)
            check(not (parts.scheme or parts.netloc or parts.query), f"{page.name}: nonlocal link {url}")
            if not parts.path:
                anchor = unquote(parts.fragment)
                check(not is_image and anchor in parser.ids, f"{page.name}: unknown anchor {url}")
                anchors.add(anchor)
                continue
            path = (root / unquote(parts.path)).resolve()
            check(any(path.is_relative_to(folder) for folder in allowed_roots) and path.is_file(),
                  f"{page.name}: unresolved local link {url}")
            if is_image:
                images.append(path)
            else:
                linked.add(path)
    check(REPORT_SECTIONS <= anchors, f"{page}: unreachable report sections")
    cohort_links = {p for p in linked if p.suffix == ".csv" and p.parent in
                    {root / phase / "java" for phase in ("eda", "analysis")}}
    check(cohort_links == tables, f"{page}: EDA and Analysis source table links differ")
    check(set(images) == figures and len(images) == len(figures), f"{page}: figure coverage differs")
    data_links = {path for path in linked if path.is_relative_to(repo / "data")}
    expected = {repo / folder / f"{name}.{suffix}"
                for folder, suffix in [("data/processed/readmission_final", "csv"), ("data/weka/readmission_final", "arff")]
                for name in DATASET_SPLITS}
    check(data_links == expected, f"{page}: final dataset links differ")
    check(root / "report.css" in linked, f"{page}: missing local stylesheet")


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


def verify(root, repo, report=False):
    tables, figures = set(), set()
    for phase, table_count, figure_count in [("eda", 42, 14), ("analysis", 29, 5)]:
        csvs, pngs = verify_manifest(root, phase, "python", repo)
        check((csvs, pngs) == verify_manifest(root, phase, "java", repo), f"{phase}: backend inventories differ")
        check((len(csvs), len(pngs)) == (table_count, figure_count), f"{phase}: unexpected artifact count")
        base = root / phase
        tables.update(base / "java" / name for name in csvs)
        figures.update(base / "java" / name for name in pngs)
        counts = [compare_csv(base / "python" / name, base / "java" / name) for name in sorted(csvs)]
        print(f"{phase}: {len(csvs)} matching tables, {sum(r for r, _ in counts):,} rows, "
              f"{sum(c for _, c in counts):,} cells, {len(pngs)} figures")
    if report:
        verify_report(root, repo, tables, figures)
        print(f"Report: {len(REPORT_SECTIONS)} sections, {len(tables)} EDA and Analysis CSV links, "
              f"{len(figures)} figures, {2 * len(DATASET_SPLITS)} dataset links")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--output-dir", type=Path, default=Path("outputs"))
    parser.add_argument("--report", action="store_true", help="Also verify the offline project report")
    args = parser.parse_args()
    verify(args.output_dir.resolve(), Path(__file__).resolve().parents[2], args.report)
