"""Read the verified prepared cohort for the Any Readmission analysis."""

from dataclasses import dataclass
from pathlib import Path

import pandas as pd

from src.analysis.config import (
    validate_history_reference, validate_inpatient_groups, validate_recording_groups, validate_stay_groups,
)
from src.io_utils import read_json
from src.paths import CONFIG_DIR, IDS_MAPPING_PATH, PROJECT_ROOT
from src.preparation.data_cleaning import CLEANED_DATA_PATH
from src.preparation.data_loading import (
    ENCOUNTER_COLUMNS, ID_COLUMNS, TARGET_COLUMN, load_ids_mapping, parse_ids_mapping,
)
from src.preparation.dataset_export import (
    TARGET_MAPPING_CONFIG_PATH,
    load_full_prepared,
    load_target_mapping,
    map_readmission_labels,
    parse_count_columns,
)
from src.preparation.dataset_preparation import (
    AUDIT_COLUMNS, COHORT_AUDIT_PATH, COHORT_DATA_PATH, DISCHARGE_COLUMN, PREPARATION_CONFIG_PATH,
    PREPARATION_MANIFEST_PATH, UNCLEAR_DISCHARGE_DESCRIPTIONS, align_source_cohort, read_preparation_artifact,
)
from src.validation import validate_required_columns


ANALYSIS_CONFIG_PATH = CONFIG_DIR / "analysis.json"
ADMISSION_COLUMNS = ("admission_type_id", "admission_source_id")


def with_admission_lookup(table: pd.DataFrame, column: str, descriptions: dict[str, str]) -> pd.DataFrame:
    """Attach the description and mapping status of an admission code."""
    labels = table[column].map(descriptions)
    status = pd.Series("mapped", index=table.index)
    status = status.mask(labels.isin(UNCLEAR_DISCHARGE_DESCRIPTIONS), "unclear_description")
    status = status.mask(labels.isna(), "unmapped_code").mask(table[column].eq("missing"), "missing")
    return table.assign(description=labels.fillna(""), lookup_status=status)


@dataclass
class CohortContext:
    """Selection stages and source descriptions verified against Preparation."""

    cleaned: pd.DataFrame
    eligible: pd.DataFrame
    source: pd.DataFrame
    descriptions: dict[str, dict[str, str]]


@dataclass
class AnalysisInputs:
    """The predictors, binary outcome, and protocol for the full cohort."""

    predictors: pd.DataFrame
    target: pd.Series
    config: dict
    context: CohortContext | None = None


def _load_cohort_context(project_root: Path, prepared: pd.DataFrame) -> CohortContext:
    manifest = read_json(project_root / PREPARATION_MANIFEST_PATH.relative_to(PROJECT_ROOT))
    config = read_json(project_root / PREPARATION_CONFIG_PATH.relative_to(PROJECT_ROOT))
    source = align_source_cohort(prepared, read_preparation_artifact(
        COHORT_DATA_PATH, project_root, manifest, expected_columns=ENCOUNTER_COLUMNS,
    ))
    cleaned = read_preparation_artifact(
        CLEANED_DATA_PATH, project_root, manifest, expected_columns=ENCOUNTER_COLUMNS,
    )
    audit = read_preparation_artifact(COHORT_AUDIT_PATH, project_root, manifest, expected_columns=AUDIT_COLUMNS)
    mapping = load_ids_mapping(project_root / IDS_MAPPING_PATH.relative_to(PROJECT_ROOT))
    if mapping.sha256 != manifest["raw_sha256"][IDS_MAPPING_PATH.relative_to(PROJECT_ROOT).as_posix()]:
        raise ValueError("The ID mapping differs from the Preparation manifest.")
    descriptions = parse_ids_mapping(mapping, sections=(*ADMISSION_COLUMNS, DISCHARGE_COLUMN))
    excluded = cleaned[DISCHARGE_COLUMN].isin(config["cohort"]["excluded_discharge_codes"])
    eligible = cleaned.loc[~excluded]
    selected = eligible.loc[eligible["encounter_id"].isin(source["encounter_id"])]
    if not align_source_cohort(source, selected).equals(source):
        raise ValueError("Source cohort values differ from the matching eligible encounters.")
    shared_columns = [*ADMISSION_COLUMNS, "age", TARGET_COLUMN]
    if not source[shared_columns].equals(prepared[shared_columns]):
        raise ValueError("Source context or readmission labels differ from the prepared cohort.")

    stages = {"cleaned": cleaned, "eligible": eligible, "cohort": source}
    observed = [(stage, len(frame), frame["patient_nbr"].nunique()) for stage, frame in stages.items()]
    expected = [(row["stage"].lower(), row["encounters"], row["patients"]) for row in manifest["cohort"]["flow"]]
    if observed != expected or audit.empty or any(
        not audit[f"{stage}_rows"].eq(str(len(frame))).all() for stage, frame in stages.items()
    ):
        raise ValueError("Selection counts differ from the Preparation cohort audit.")
    return CohortContext(cleaned, eligible, source, descriptions)


def load_analysis_inputs(*, project_root: Path = PROJECT_ROOT, include_context: bool = False) -> AnalysisInputs:
    """Read the prepared release and align its predictors with the mapped outcome."""
    config = read_json(project_root / ANALYSIS_CONFIG_PATH.relative_to(PROJECT_ROOT))
    if config["dataset"] != "full_prepared" or config["scope"] != "full_cohort_including_test":
        raise ValueError("Analysis requires the full prepared cohort, including the test patients.")

    directions = config["directions"]
    service = directions["prior_service_use"]
    validate_history_reference(service)
    validate_inpatient_groups(service["inpatient_groups"])
    validate_stay_groups(service["stay_groups"])
    validate_recording_groups(directions["clinical_documentation"])

    cohort = load_full_prepared(project_root=project_root)
    predictors = cohort.drop(columns=[*ID_COLUMNS, TARGET_COLUMN])
    validate_required_columns(predictors.columns, (
        *service["visit_columns"],
        service["inpatient_column"],
        service["stay_column"],
        directions["diagnosis_coding"]["diagnoses_count_column"],
        directions["diagnosis_coding"]["primary_diagnosis_column"],
        *directions["clinical_documentation"]["result_levels"],
        *directions["clinical_documentation"]["treatment_levels"],
    ))

    predictors = parse_count_columns(predictors)
    mapping = load_target_mapping(project_root / TARGET_MAPPING_CONFIG_PATH.relative_to(PROJECT_ROOT))
    target = map_readmission_labels(cohort[TARGET_COLUMN], mapping)
    context = _load_cohort_context(project_root, cohort) if include_context else None
    return AnalysisInputs(predictors=predictors, target=target, config=config, context=context)
