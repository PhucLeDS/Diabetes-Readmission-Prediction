"""Describe cohort selection and sensitivity to unclear discharge descriptions."""

import pandas as pd

from src.analysis.data import AnalysisInputs
from src.analysis.outcomes import compare_to_reference, summarize_group_outcomes
from src.preparation.dataset_preparation import DISCHARGE_COLUMN, UNCLEAR_DISCHARGE_DESCRIPTIONS


DISCHARGE_STATUS = "discharge_status"
CLEAR_DISCHARGE = "clear_description"
UNCLEAR_DISCHARGE = "unclear_description"


def _discharge_status(codes: pd.Series, lookup: dict[str, str]) -> pd.Series:
    descriptions = codes.map(lookup)
    clear = descriptions.notna() & ~descriptions.isin(UNCLEAR_DISCHARGE_DESCRIPTIONS)
    return pd.Series(UNCLEAR_DISCHARGE, index=codes.index, name=DISCHARGE_STATUS).mask(clear, CLEAR_DISCHARGE)


def profile_cohort_context(analysis: AnalysisInputs) -> dict[str, pd.DataFrame]:
    """Count stage composition and compare cohort outcomes by discharge status."""
    context = analysis.context
    if context is None:
        raise ValueError("Cohort selection analysis requires verified source context.")

    lookup = context.descriptions[DISCHARGE_COLUMN]
    stages = {"cleaned": context.cleaned, "eligible": context.eligible, "cohort": context.source}
    tables = []
    for stage, frame in stages.items():
        codes = frame[DISCHARGE_COLUMN]
        for values in (frame["age"], codes, _discharge_status(codes, lookup)):
            counts = values.replace("", "missing").fillna("missing").value_counts().sort_index()
            table = counts.rename_axis("level").reset_index(name="count")
            if values.name == DISCHARGE_COLUMN:
                table["description"] = table["level"].map(lookup).fillna("")
            tables.append(table.assign(
                stage=stage, unit="patients" if stage == "cohort" else "encounters",
                attribute=values.name, stage_total=len(frame),
                percent_of_stage=100 * table["count"] / len(frame),
            ))
    composition = pd.concat(tables, ignore_index=True)[
        ["stage", "unit", "attribute", "level", "description", "count", "stage_total", "percent_of_stage"]
    ]

    target = analysis.target
    thresholds = analysis.config["small_groups"]
    statuses = _discharge_status(context.source[DISCHARGE_COLUMN], lookup).to_frame()
    order = pd.DataFrame({DISCHARGE_STATUS: [CLEAR_DISCHARGE, UNCLEAR_DISCHARGE]})
    by_status = summarize_group_outcomes(statuses, order, target, **thresholds)
    all_patients = pd.DataFrame({DISCHARGE_STATUS: "all_patients"}, index=target.index)
    overall = summarize_group_outcomes(
        all_patients, pd.DataFrame({DISCHARGE_STATUS: ["all_patients"]}), target, **thresholds,
    )
    sensitivity = compare_to_reference(
        pd.concat([overall, by_status], ignore_index=True), DISCHARGE_STATUS, CLEAR_DISCHARGE,
    )
    return {"cohort_stage_composition": composition, "discharge_status_sensitivity": sensitivity}
