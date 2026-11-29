"""Compare readmission by diagnosis count, position, and co-occurrence."""

import pandas as pd

from src.analysis.data import AnalysisInputs
from src.analysis.outcomes import compare_to_reference, summarize_group_outcomes
from src.analysis.prior_visits import prior_visit_groups
from src.eda.diagnosis_detail import MAPPED_GROUPS
from src.preparation.dataset_preparation import DIAGNOSIS_GROUP_COLUMNS, DIAGNOSIS_GROUPS


def profile_diagnosis_outcomes(analysis: AnalysisInputs) -> dict[str, pd.DataFrame]:
    """Count each patient once in each diagnosis comparison."""
    predictors = analysis.predictors
    target = analysis.target
    thresholds = analysis.config["small_groups"]
    groups = predictors.loc[:, list(DIAGNOSIS_GROUP_COLUMNS)].fillna("").replace("", "Missing")
    if not groups.isin(DIAGNOSIS_GROUPS).all(axis=None):
        raise ValueError("A prepared diagnosis group is outside the allowed domain.")
    mapped = groups.isin(MAPPED_GROUPS)
    complete = mapped.all(axis=1)

    def summarize_positions(assignments: pd.DataFrame, order: pd.DataFrame) -> pd.DataFrame:
        index = assignments.index
        counts = summarize_group_outcomes(
            assignments, order, target.loc[index], population=target, **thresholds,
        )
        keys = list(assignments.columns)
        incomplete = assignments.assign(incomplete=~complete.loc[index]).groupby(keys, dropna=False)["incomplete"].sum()
        counts = counts.join(incomplete.rename("patients_with_incomplete_coding"), on=keys)
        counts["patients_with_incomplete_coding"] = counts["patients_with_incomplete_coding"].fillna(0).astype("int64")
        return counts

    count_column = analysis.config["directions"]["diagnosis_coding"]["diagnoses_count_column"]
    counts = predictors[count_column].astype("string").fillna("missing").rename(count_column)
    levels = sorted(set(predictors[count_column].dropna()) | {9})
    order = pd.DataFrame({count_column: [*(str(value) for value in levels), "missing"]})
    diagnosis_counts = summarize_group_outcomes(counts.to_frame(), order, target, **thresholds)
    diagnosis_counts = compare_to_reference(diagnosis_counts, count_column, "9")

    coverage = pd.DataFrame({
        "mapped_positions": mapped.sum(axis=1),
        "missing_positions": groups.eq("Missing").sum(axis=1),
        "unmapped_positions": groups.eq("Unmapped").sum(axis=1),
    })
    coverage_order = coverage.drop_duplicates().sort_values(list(coverage.columns))
    coverage_summary = summarize_group_outcomes(coverage, coverage_order, target, **thresholds)

    diabetes = groups.eq("Diabetes").any(axis=1)
    primary = groups["diag_1_group"].eq("Diabetes")
    position = pd.Series("not_observed", index=target.index, name="diabetes_position")
    position = position.mask(diabetes, "secondary_only").mask(primary, "primary")
    position_order = pd.DataFrame({position.name: ["primary", "secondary_only", "not_observed"]})
    position_tables = []
    for scope, selected in (("full_cohort", position), ("all_three_mapped", position.loc[complete])):
        table = summarize_positions(selected.to_frame(), position_order)
        position_tables.append(compare_to_reference(table, position.name, "not_observed").assign(
            scope=scope, scope_patients=len(selected),
        ))

    circulatory = groups.eq("Circulatory").any(axis=1)
    pair = pd.Series("neither_observed", index=target.index, name="diagnosis_pair")
    pair = pair.mask(circulatory, "circulatory_only").mask(diabetes, "diabetes_only")
    pair = pair.mask(circulatory & diabetes, "both")
    pair_order = pd.DataFrame({pair.name: ["circulatory_only", "diabetes_only", "both", "neither_observed"]})
    history = prior_visit_groups(analysis)
    by_history = pd.concat([history, pair], axis=1)
    history_order = history.drop_duplicates().sort_values().to_frame().merge(pair_order, how="cross")
    pair_tables = [
        compare_to_reference(summarize_positions(pair.to_frame(), pair_order), pair.name, "neither_observed")
        .assign(history_group="all_patients"),
        compare_to_reference(
            summarize_positions(by_history, history_order), pair.name, "neither_observed", within=(history.name,),
        ),
    ]
    return {
        "diagnosis_count_outcomes": diagnosis_counts,
        "diagnosis_position_coverage": coverage_summary,
        "diabetes_diagnosis_position_outcomes": pd.concat(position_tables, ignore_index=True),
        "diagnosis_pair_outcomes": pd.concat(pair_tables, ignore_index=True),
    }
