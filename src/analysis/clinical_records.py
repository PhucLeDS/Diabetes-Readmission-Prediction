"""Relate recorded laboratory results and treatment statuses to readmission."""

from dataclasses import dataclass

import pandas as pd

from src.analysis.config import UNKNOWN_RECORDING, validate_recording_groups
from src.analysis.data import ADMISSION_COLUMNS, AnalysisInputs, with_admission_lookup
from src.analysis.outcomes import compare_to_reference, summarize_group_outcomes
from src.analysis.prior_visits import prior_visit_groups
from src.eda.data import MEDICATION_COLUMNS
from src.eda.laboratory import laboratory_result_recorded
from src.eda.medication_detail import (
    ADJUSTED_STATUSES, EXCLUDED_MEDICATION_COLUMNS, RECORDED_STATUSES, reconcile_medication_flags,
)
from src.eda.nominal import MEDICATION_LEVELS


@dataclass
class ClinicalRecordProfile:
    """The aggregate tables for laboratory coverage, results, and treatment."""

    lab_recording_by_outcome: pd.DataFrame
    lab_results_by_outcome: pd.DataFrame
    treatment_by_outcome: pd.DataFrame


def laboratory_patterns(analysis: AnalysisInputs, clinical: dict) -> tuple[pd.Series, list[str]]:
    """Classify which of the two results are recorded for each patient."""
    validate_recording_groups(clinical)
    groups = clinical["recording_groups"]
    a1c = analysis.predictors["A1Cresult"]
    glucose = analysis.predictors["max_glu_serum"]
    no_result = clinical["no_recorded_result"]
    a1c_recorded = laboratory_result_recorded(
        a1c, a1c.name, levels=tuple(clinical["result_levels"][a1c.name]), no_result=no_result,
    )
    glucose_recorded = laboratory_result_recorded(
        glucose, glucose.name, levels=tuple(clinical["result_levels"][glucose.name]), no_result=no_result,
    )
    known = a1c_recorded.notna() & glucose_recorded.notna()

    patterns = pd.Series(UNKNOWN_RECORDING, index=a1c.index, name="recording_pattern", dtype="string")
    order = []
    for group in groups:
        matches = a1c_recorded.eq(group["a1c_recorded"]) & glucose_recorded.eq(group["glucose_recorded"])
        patterns.loc[known & matches] = group["label"]
        order.append(group["label"])
    return patterns, [*order, UNKNOWN_RECORDING]


def _lab_recording(analysis: AnalysisInputs, clinical: dict) -> pd.DataFrame:
    patterns, order = laboratory_patterns(analysis, clinical)
    if not patterns.eq(UNKNOWN_RECORDING).any():
        order.remove(UNKNOWN_RECORDING)
    return summarize_group_outcomes(
        patterns.to_frame(), pd.DataFrame({patterns.name: order}), analysis.target, **analysis.config["small_groups"],
    )


def _source_level_outcomes(analysis: AnalysisInputs, column: str, levels: list[str]) -> pd.DataFrame:
    """Retain expected levels and report blank fields and unexpected values."""
    values = analysis.predictors[column].fillna("").rename("value")
    unexpected = sorted(set(values.unique()).difference(levels))
    order = pd.DataFrame({"value": [*levels, *unexpected]})
    summary = summarize_group_outcomes(values.to_frame(), order, analysis.target, **analysis.config["small_groups"])
    status = dict.fromkeys(levels, "recorded") | {"": "blank_field"}
    summary.insert(0, "column", column)
    summary.insert(2, "value_status", summary["value"].map(status).fillna("invalid_value"))
    return summary


def _lab_result_levels(analysis: AnalysisInputs, column: str, levels: list[str], no_result: str) -> pd.DataFrame:
    table = _source_level_outcomes(analysis, column, [*levels, no_result])
    table.loc[table["value"].eq(no_result), "value_status"] = "no_recorded_result"
    recorded = table["value_status"].eq("recorded")
    recorded_patients = int(table.loc[recorded, "patients"].sum())
    table["recorded_result_patients"] = recorded_patients
    table["percent_of_recorded_results"] = 100 * table["patients"].where(recorded) / (recorded_patients or float("nan"))
    return table


def profile_clinical_records(analysis: AnalysisInputs) -> ClinicalRecordProfile:
    """Summarize laboratory recording, result levels, and treatment statuses."""
    clinical = analysis.config["directions"]["clinical_documentation"]
    laboratory = [
        _lab_result_levels(analysis, column, levels, clinical["no_recorded_result"])
        for column, levels in clinical["result_levels"].items()
    ]
    treatment = [
        _source_level_outcomes(analysis, column, levels)
        for column, levels in clinical["treatment_levels"].items()
    ]
    return ClinicalRecordProfile(
        lab_recording_by_outcome=_lab_recording(analysis, clinical),
        lab_results_by_outcome=pd.concat(laboratory, ignore_index=True),
        treatment_by_outcome=pd.concat(treatment, ignore_index=True),
    )


def _lab_recording_by_context(analysis: AnalysisInputs, descriptions: dict[str, str]) -> pd.DataFrame:
    clinical = analysis.config["directions"]["clinical_documentation"]
    patterns, pattern_order = laboratory_patterns(analysis, clinical)
    type_column = ADMISSION_COLUMNS[0]
    admission_type = analysis.predictors[type_column].fillna("").replace("", "missing")
    history = prior_visit_groups(analysis)
    tables = []
    for stratum in (history, admission_type):
        groups = pd.concat([stratum, patterns], axis=1)
        levels = pd.DataFrame({stratum.name: sorted(stratum.unique())})
        order = levels.merge(pd.DataFrame({patterns.name: pattern_order}), how="cross")
        table = summarize_group_outcomes(groups, order, analysis.target, **analysis.config["small_groups"])
        table = compare_to_reference(
            table, patterns.name, clinical["recording_reference_group"], within=(stratum.name,),
        )
        stratum_count = table.groupby(stratum.name)["patients"].transform("sum")
        pattern_count = table.groupby(patterns.name)["patients"].transform("sum")
        table = table.assign(
            stratum_patients=stratum_count,
            pattern_patients=pattern_count,
            percent_of_stratum=100 * table["patients"] / stratum_count.where(stratum_count.gt(0)),
            percent_of_pattern=100 * table["patients"] / pattern_count.where(pattern_count.gt(0)),
        )
        if stratum.name == type_column:
            table = with_admission_lookup(table, type_column, descriptions)
        tables.append(table.rename(columns={stratum.name: "stratum"}).assign(stratification=stratum.name))
    return pd.concat(tables, ignore_index=True)


def _medication_count_outcomes(analysis: AnalysisInputs, retained: pd.DataFrame) -> pd.DataFrame:
    unknown = ~retained.isin(MEDICATION_LEVELS).all(axis=1)
    levels = [*(str(count) for count in range(len(retained.columns) + 1)), "unknown"]
    order = pd.DataFrame({"medication_count": levels})
    tables = []
    for measure, statuses in (("recorded_status", RECORDED_STATUSES), ("up_or_down", ADJUSTED_STATUSES)):
        counts = retained.isin(statuses).sum(axis=1).astype("string").mask(unknown, "unknown")
        table = summarize_group_outcomes(
            counts.to_frame("medication_count"), order, analysis.target, **analysis.config["small_groups"],
        )
        tables.append(compare_to_reference(table, "medication_count", "0").assign(measure=measure))
    return pd.concat(tables, ignore_index=True)


def _insulin_metformin_outcomes(analysis: AnalysisInputs, retained: pd.DataFrame) -> pd.DataFrame:
    scope = retained["insulin"].isin(RECORDED_STATUSES)
    metformin = retained.loc[scope, "metformin"]
    status = pd.Series("unknown", index=metformin.index, name="metformin_status", dtype="string")
    status = status.mask(metformin.isin(RECORDED_STATUSES), "recorded")
    status = status.mask(metformin.eq("No").fillna(False), "no_recorded_status")
    order = pd.DataFrame({status.name: ["no_recorded_status", "recorded", "unknown"]})
    table = summarize_group_outcomes(
        status.to_frame(), order, analysis.target.loc[scope],
        population=analysis.target, **analysis.config["small_groups"],
    )
    insulin_patients = int(scope.sum())
    table = table.assign(
        insulin_patients=insulin_patients,
        percent_of_insulin_patients=100 * table["patients"] / (insulin_patients or float("nan")),
    )
    return compare_to_reference(table, status.name, "no_recorded_status")


def profile_clinical_context(analysis: AnalysisInputs) -> dict[str, pd.DataFrame]:
    """Compare laboratory coverage and treatment documentation across the cohort."""
    context = analysis.context
    if context is None:
        raise ValueError("Clinical documentation analysis requires verified source context.")
    retained = analysis.predictors.loc[:, list(MEDICATION_COLUMNS)]
    status_tables = [
        compare_to_reference(
            _source_level_outcomes(analysis, column, list(MEDICATION_LEVELS)), "value", "No",
        )
        for column in retained
    ]
    return {
        "lab_recording_by_context": _lab_recording_by_context(analysis, context.descriptions[ADMISSION_COLUMNS[0]]),
        "retained_medication_status_outcomes": pd.concat(status_tables, ignore_index=True),
        "medication_count_outcomes": _medication_count_outcomes(analysis, retained),
        "insulin_metformin_outcomes": _insulin_metformin_outcomes(analysis, retained),
        "medication_flag_reconciliation": reconcile_medication_flags(
            analysis.predictors, retained, context.source.loc[:, list(EXCLUDED_MEDICATION_COLUMNS)],
        ),
    }
