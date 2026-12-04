"""Load the audited, model-ready CSV splits with their fitted schema."""

from hashlib import sha256
from math import isfinite
from pathlib import Path

import pandas as pd

from src.io_utils import configuration_checksums, encode_csv, read_csv, read_json, sha256_file
from src.paths import PROJECT_ROOT
from src.preparation.data_loading import COUNT_COLUMNS, ID_COLUMNS
from src.preparation.dataset_export import load_full_prepared, load_target_mapping
from src.validation import validate_partitions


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
_SOURCE_SPLIT = {name: name for name in _FIT_SCOPE} | {"test_for_train_validation": "test"}
_PREPARATION_CONFIG = Path("config/preparation.json")
_SPLIT_CONFIG = Path("config/split.json")
_TARGET_CONFIG = Path("config/target_mapping.json")
_MEMBERSHIP = Path("outputs/preparation/split_manifest.csv")
_PREPARATION_MANIFEST = Path("outputs/preparation/preparation_manifest.json")
_ARFF_AUDIT = Path("outputs/preparation/arff_export_audit.json")
_FULL_PREPARED = Path("data/processed/full_prepared.csv")
_MODEL_SELECTION = Path("outputs/model_training/model_selection.json")
_VALIDATION_RESULTS = Path("outputs/model_training/validation_results.csv")
_PARTITIONS = ("train", "validation", "test")
_TRAIN_ORDER = ["train", "validation"]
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


def _verified_membership(root: Path, manifest: dict, split: str) -> int:
    """Match the Preparation split evidence and the exact ordered membership."""
    recorded = manifest["input_sha256"]
    configs = (_PREPARATION_CONFIG, _SPLIT_CONFIG, _TARGET_CONFIG)
    for path in (*configs, _MEMBERSHIP, _PREPARATION_MANIFEST, _ARFF_AUDIT, _FULL_PREPARED):
        actual = (configuration_checksums((root / path).read_bytes())[0]
                  if path in configs else sha256_file(root / path))
        if recorded.get(path.as_posix()) != actual:
            raise ValueError(f"Preparation input differs from the release manifest: {path}.")
    evidence = read_json(root / _ARFF_AUDIT).get("split", {})
    _, split_checksums = configuration_checksums((root / _SPLIT_CONFIG).read_bytes())
    if (
        evidence.get("configuration_sha256") not in split_checksums
        or evidence.get("membership_sha256") != recorded[_MEMBERSHIP.as_posix()]
        or evidence.get("prepared_sha256") != recorded[_FULL_PREPARED.as_posix()]
    ):
        raise ValueError("Preparation split configuration, membership or cohort differs from the ARFF audit.")

    load_target_mapping(root / _TARGET_CONFIG)
    prepared = load_full_prepared(project_root=root)
    membership = read_csv(root / _MEMBERSHIP, expected_columns=[*ID_COLUMNS, "split"])
    if set(membership["split"]) != set(_PARTITIONS):
        raise ValueError("Unexpected Preparation membership partitions.")
    partitions = {name: membership.loc[membership["split"].eq(name)] for name in _PARTITIONS}
    validate_partitions(
        prepared[list(ID_COLUMNS)].itertuples(index=False, name=None),
        {name: rows[list(ID_COLUMNS)].itertuples(index=False, name=None) for name, rows in partitions.items()},
    )
    encounters = membership["encounter_id"].tolist()
    if encounters != sorted(encounters, key=lambda value: (int(value), value)):
        raise ValueError("Split manifest encounters are out of Preparation order.")
    source = _SOURCE_SPLIT[split]
    selected = (pd.concat([partitions[name] for name in _TRAIN_ORDER])
                if source == "train_validation" else partitions[source])
    info = manifest["splits"][split]
    if (
        info["rows"] != len(selected)
        or info["membership_sha256"] != sha256(encode_csv(selected)).hexdigest()
        or info["source_split"] != source
    ):
        raise ValueError(f"Split membership or fitting scope differs: {split}.")
    return len(selected)


def _verify_validation_lock(root: Path, final: dict) -> None:
    """Verify the Validation comparison and its link to the two Development splits."""
    dev_path = root / _MANIFESTS["development"]
    dev = read_json(dev_path)
    lock = read_json(_artifact(root, final["model_selection"], _MODEL_SELECTION))
    dev_hash = sha256_file(dev_path)
    if (
        dev_hash != final["model_selection"]["development_manifest_sha256"]
        or dev_hash != lock["development_manifest_sha256"]
        or any(final["splits"][name] != dev["splits"][name] for name in _TRAIN_ORDER)
        or final["schemas"]["train"] != dev["schemas"]["train"]
        or lock["positive_class"] != "readmitted"
        or lock["model_selection_metric"] != "validation_pr_auc"
        or lock["threshold_selection_metric"] != "validation_accuracy"
        or not 0 < lock["threshold"] < 1
    ):
        raise ValueError("Final release does not match the locked Development release.")
    validation = root / _VALIDATION_RESULTS
    if sha256_file(validation) != lock["validation_results_sha256"]:
        raise ValueError("Validation comparison differs from its lock.")
    table = read_csv(validation)
    scope = {
        "dataset": "readmission_final", "split": "validation", "fit_scope": "train",
        "rows": str(dev["splits"]["validation"]["rows"]), "positive_class": "readmitted",
    }
    winners = table.loc[table["selected"].eq("True")]
    pr_scores = table["pr_auc"].map(float)
    if len(winners) != 1 or not all(table[column].eq(value).all() for column, value in scope.items()):
        raise ValueError("Validation comparison scope or selected model is invalid.")
    winner = winners.iloc[0]
    if (
        not all(isfinite(value) for value in pr_scores)
        or winner["model"] != lock["model"]
        or winner["parameters"] != lock["parameters"]
        or float(winner["threshold"]) != lock["threshold"]
        or float(winner["pr_auc"]) != pr_scores.max()
        or float(winner["pr_auc"]) != lock["validation_pr_auc"]
        or float(winner["f1"]) != lock["validation_f1"]
    ):
        raise ValueError("Locked model or threshold differs from the Validation winner.")


def load_final_dataset(
    split: str, *, project_root: Path = PROJECT_ROOT
) -> tuple[pd.DataFrame, pd.Series]:
    """Return ordered predictors and class for one reportable Any Readmission split."""
    if split not in _FIT_SCOPE:
        raise ValueError(f"Unknown final dataset split: {split!r}.")

    stage = "development" if split in ("train", "validation") else "final"
    manifest = read_json(project_root / _MANIFESTS[stage])
    expected_scope = _FIT_SCOPE[split]
    expected_splits = set(_TRAIN_ORDER) if stage == "development" else set(_FIT_SCOPE)
    if (
        manifest["manifest_version"] != 1
        or manifest["dataset"] != "readmission_final"
        or manifest["task_definition"] != "any_readmission"
        or manifest["stage"] != stage
        or manifest["class_column"] != "class"
        or manifest["positive_class"] != "readmitted"
        or manifest["preparation_membership"] != _MEMBERSHIP.as_posix()
        or manifest["train_validation_order"] != _TRAIN_ORDER
        or set(manifest["splits"]) != expected_splits
        or manifest["splits"][split]["fit_scope"] != expected_scope
    ):
        raise ValueError(f"Unexpected dataset manifest or fitting scope for {split!r}.")

    if stage == "final":
        _verify_validation_lock(project_root, manifest)
    expected_rows = _verified_membership(project_root, manifest, split)
    schema_path = _artifact(
        project_root, manifest["schemas"][expected_scope],
        _DATA_DIRECTORY / f"{expected_scope}_schema.json",
    )
    schema = read_json(schema_path)
    predictors = read_json(project_root / _PREPARATION_CONFIG)["feature_selection"]["predictors"]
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
        or [field["type"] for field in fields]
        != ["numeric" if name in (*COUNT_COLUMNS, *_FLAGS) else "nominal" for name in columns]
        or fields[-2]["values"] != _CLUSTERS
        or fields[-1]["values"] != _CLASSES
    ):
        raise ValueError(f"Unexpected final schema for {split!r}.")

    info = manifest["splits"][split]
    path = _artifact(project_root, info["csv"], _DATA_DIRECTORY / f"{split}.csv")
    frame = read_csv(path, expected_columns=columns)
    if len(frame) != expected_rows:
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

