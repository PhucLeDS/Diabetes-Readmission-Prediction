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
DATASET_SCOPES = {
    "train": "train",
    "validation": "train",
    "test": "train",
    "train_validation": "train_validation",
    "test_for_train_validation": "train_validation",
}
DISCRETIZATION_MANIFEST = "data/weka/discretized/discretization_manifest.json"

# The expected title and evidence table identify each figure independently of its position.
EDA_FIGURES = {
    "outcome_distributions": ("Recorded readmission labels", "outcome_distribution"),
    "demographic_distributions": ("Patient demographics", "nominal_frequency"),
    "admission_distributions": ("Admission types and sources", "admission_descriptions"),
    "admission_type_source": ("Admission source within each admission type", "admission_type_source"),
    "prior_visit_distributions": ("Recorded service use in the prior year", "numeric_frequency"),
    "age_prior_visit_distributions": ("Prior service use by age band", "age_prior_visits"),
    "encounter_numeric_distributions": ("Counts and stay length in the representative encounter", "numeric_frequency"),
    "stay_service_distributions": ("Services by length of stay", "stay_service_summary"),
    "lab_recording_by_prior_history": ("Laboratory recording by prior service use", "lab_recording_by_prior_history"),
    "lab_recording_by_admission_type": ("Laboratory recording by admission type", "lab_recording_by_characteristic"),
    "laboratory_result_distributions": ("Recorded results by test", "laboratory_results"),
    "medication_distributions": ("Recorded medication statuses and summary flags", "medication_status"),
    "diagnosis_group_distributions": ("Diagnosis groups by position", "diagnosis_summary"),
    "diagnosis_group_gain": ("Coverage gained by including both secondary positions", "diagnosis_group_gain"),
}
ANALYSIS_FIGURES = {
    "prior_visit_summary": ("Prior Service Use and Any Readmission", "analysis-prior-service"),
    "stay_by_history": ("Length of Stay and Any Readmission by Prior Service Use", "analysis-prior-service"),
    "prior_history_by_admission_type": ("Readmission Gap by Admission Type", "analysis-prior-service"),
    "lab_recording_by_outcome": ("Laboratory Result Recording and Any Readmission", "analysis-clinical"),
    "diabetes_diagnosis_position_outcomes": ("Diabetes Codes in the Three Supplied Positions", "analysis-diagnoses"),
}


def compact(text):
    return " ".join(text.split())


class ReportLinks(HTMLParser):
    def __init__(self):
        super().__init__()
        self.links = []
        self.images = []
        self.ids = set()
        self.sections = set()
        self.panel = None
        self.anchor = None
        self.tables = {}
        self.figures = []
        self.figure_titles = {}
        self.overview = {}
        self.table = self.row = self.figure = None
        self.capture = None
        self.label = None

    def handle_starttag(self, tag, attrs):
        attrs = dict(attrs)
        if "id" in attrs:
            self.anchor = attrs["id"]
            check(self.anchor not in self.ids, f"Duplicate report anchor: {self.anchor}")
            self.ids.add(self.anchor)
            if "report-panel" in attrs.get("class", "").split():
                self.sections.add(self.anchor)
                self.panel = self.anchor
        if tag in {"a", "link"}:
            href = attrs["href"]
            self.links.append(href)
            if self.row is not None:
                self.row["links"].append(href)
            if self.figure is not None:
                self.figure["links"].append(href)
        elif tag == "img":
            check(attrs.get("alt", "").strip() and self.figure is not None,
                  "Report image must have alternative text and a figure caption")
            self.images.append(attrs["src"])
            self.figure["image"].append((attrs["src"], attrs["alt"]))
        elif tag == "figure":
            self.figure = {"panel": self.panel, "anchor": self.anchor, "links": [], "image": []}
        elif tag == "table":
            self.table = {"panel": self.panel, "rows": []}
        elif tag == "tr":
            self.row = {"cells": [], "links": []}
        if (self.panel == "eda" and self.anchor in EDA_FIGURES
                and self.anchor not in self.figure_titles and tag in {"h2", "summary"}):
            self.capture = tag
            self.content = []
        elif (tag in {"caption", "td", "th", "figcaption"}
                or (self.panel == "overview" and tag in {"dt", "dd"})):
            self.capture = tag
            self.content = []

    def handle_data(self, data):
        if self.capture is not None:
            self.content.append(data)

    def handle_endtag(self, tag):
        if tag == self.capture:
            text = compact("".join(self.content))
            self.capture = None
            if tag == "caption":
                self.table["caption"] = text
            elif tag in {"td", "th"}:
                self.row["cells"].append(text)
            elif tag == "figcaption":
                self.figure["caption"] = text
            elif tag in {"h2", "summary"}:
                self.figure_titles[self.anchor] = text
            elif tag == "dt":
                self.label = text
            elif tag == "dd":
                check(self.label is not None and self.label not in self.overview, "Duplicate Overview metric")
                self.overview[self.label] = text
                self.label = None
        if tag == "tr":
            self.table["rows"].append(self.row)
            self.row = None
        elif tag == "table":
            key = (self.table["panel"], self.table["caption"])
            check(key not in self.tables, f"Duplicate report table: {key}")
            self.tables[key] = self.table["rows"]
            self.table = None
        elif tag == "figure":
            self.figures.append(self.figure)
            self.figure = None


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
    expected = verify_dataset_rows(parser, root, repo)
    expected.add(repo / DISCRETIZATION_MANIFEST)
    check(data_links == expected, f"{page}: final dataset and Discretization links differ")
    check(root / "report.css" in linked, f"{page}: missing local stylesheet")
    verify_figure_links(parser, root)
    verify_model_tables(parser, repo)


def local_path(root, url):
    return (root / unquote(urlsplit(url).path)).resolve()


def verify_dataset_rows(parser, root, repo):
    manifest = load_json(repo, "outputs/data_mining/final_dataset_manifest.json")
    splits = manifest["splits"]
    check(set(splits) == set(DATASET_SCOPES), "Final Dataset manifest split inventory differs")
    rows = parser.tables["final-dataset", "Matching training and evaluation files"]
    check(len(rows) == 1 + len(splits), "Final Dataset report row count differs")
    paths = set()
    for row, (name, scope) in zip(rows[1:], DATASET_SCOPES.items()):
        split = splits[name]
        source_split = "test" if name == "test_for_train_validation" else name
        check(split["fit_scope"] == scope and split["source_split"] == source_split,
              f"Final Dataset manifest scope differs for {name}")
        check(row["cells"] == [name, f"{split['rows']:,}", scope, "CSV · ARFF"],
              f"Final Dataset report row or fit scope differs for {name}")
        expected = []
        for folder, kind in (("processed", "csv"), ("weka", "arff")):
            file = f"data/{folder}/readmission_final/{name}.{kind}"
            check(split[kind]["path"] == file, f"Final Dataset manifest {kind.upper()} path differs for {name}")
            verify_digest(repo / file, split[kind]["sha256"])
            expected.append(repo / file)
        check([local_path(root, url) for url in row["links"]] == expected,
              f"Final Dataset report links differ for {name}")
        paths.update(expected)
    return paths


def verify_figure_links(parser, root):
    for figure in parser.figures:
        check(len(figure["image"]) == 1, "Expected one image in each report figure")
        url, alt = figure["image"][0]
        path = local_path(root, url)
        phase, name = figure["panel"], path.stem
        caption = figure.get("caption", "").split("View full-size PNG", 1)[0].rstrip(" ·")
        if phase == "eda" and name in EDA_FIGURES:
            title, source = EDA_FIGURES[name]
            valid = (figure["anchor"] == name and parser.figure_titles.get(name) == title
                     and bool(caption) and alt == f"{title}. {caption}")
        elif phase == "analysis" and name in ANALYSIS_FIGURES:
            title, topic = ANALYSIS_FIGURES[name]
            source = name
            valid = figure["anchor"] == topic and alt.startswith(title) and caption == alt
        else:
            raise ValueError(f"Unexpected figure {name} in report section {phase}")
        check(valid, f"Figure title or caption differs for {name}")
        folder = root / phase / "java"
        check(path == folder / f"{name}.png"
              and [local_path(root, link) for link in figure["links"]] == [path, path, folder / f"{source}.csv"],
              f"Figure image or source-table links differ for {name}")


def load_json(repo, path):
    return json.loads((repo / path).read_bytes())


def verify_digest(path, expected):
    check(hashlib.sha256(path.read_bytes()).hexdigest() == expected, f"Report source checksum differs: {path}")


def verify_model_tables(parser, repo):
    folder = "outputs/model_training"
    evaluation = load_json(repo, f"{folder}/model_evaluation_manifest.json")
    verify_digest(repo / f"{folder}/model_selection.json", evaluation["model_selection_sha256"])
    verify_digest(repo / "outputs/data_mining/final_dataset_manifest.json", evaluation["final_manifest_sha256"])
    model = load_json(repo, f"{folder}/model_selection.json")
    for caption, filename, digest, columns in (
        ("Validation comparison", "validation_results.csv", model["validation_results_sha256"],
         ["model", "parameters", "rows", "threshold", "pr_auc", "roc_auc", "precision", "recall", "f1", "selected"]),
        ("Final Test results", "test_results.csv", evaluation["test_results_sha256"], None),
        ("Final Test confusion matrix", "test_confusion_matrix.csv", evaluation["test_confusion_matrix_sha256"], None),
    ):
        path = repo / folder / filename
        verify_digest(path, digest)
        with path.open(encoding="utf-8", newline="") as stream:
            source = csv.DictReader(stream, strict=True)
            header = columns or source.fieldnames
            expected = [[column.replace("_", " ") for column in header]]
            expected.extend([compact(row[column]) for column in header] for row in source)
        rows = parser.tables["model-training", caption]
        check([row["cells"] for row in rows] == expected, f"Model report table differs from {filename}")

    preparation = load_json(repo, "outputs/preparation/preparation_manifest.json")
    cohort = preparation["cohort"]["flow"][2]
    patients, readmitted = cohort["patients"], cohort["<30"] + cohort[">30"]
    release = load_json(repo, "outputs/data_mining/final_dataset_manifest.json")
    schema = release["schemas"]["train"]
    verify_digest(repo / schema["path"], schema["sha256"])
    predictors = len(load_json(repo, schema["path"])["columns"]) - 1
    with (repo / folder / "test_results.csv").open(encoding="utf-8", newline="") as stream:
        pr_auc = float(next(csv.DictReader(stream, strict=True))["pr_auc"])
    expected_overview = {
        "Prepared cohort": f"{patients:,} Patients in the full cohort",
        "Recorded readmission": f"{readmitted / patients:.2%} {readmitted:,} patients in the full cohort",
        "Final predictors": f"{predictors} 32 prepared predictors, five rules, one cluster",
        "Final Test PR-AUC": f"{pr_auc:.4f} {model['model']}",
    }
    check(parser.overview == expected_overview, "Overview metrics differ from the verified project sources")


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
              f"{len(figures)} figures, {2 * len(DATASET_SCOPES)} dataset links")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--output-dir", type=Path, default=Path("outputs"))
    parser.add_argument("--report", action="store_true", help="Also verify the offline project report")
    args = parser.parse_args()
    verify(args.output_dir.resolve(), Path(__file__).resolve().parents[2], args.report)
