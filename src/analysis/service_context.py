"""Compare recorded service use and readmission within admission contexts."""

import pandas as pd

from src.analysis.current_encounters import stay_groups
from src.analysis.data import ADMISSION_COLUMNS, AnalysisInputs
from src.analysis.outcomes import compare_to_reference, summarize_group_outcomes
from src.analysis.prior_visits import UNKNOWN_HISTORY, prior_visit_groups
from src.preparation.dataset_preparation import UNCLEAR_DISCHARGE_DESCRIPTIONS


def _with_lookup(table: pd.DataFrame, column: str, descriptions: dict[str, str]) -> pd.DataFrame:
    labels = table[column].map(descriptions)
    status = pd.Series("mapped", index=table.index)
    status = status.mask(labels.isin(UNCLEAR_DISCHARGE_DESCRIPTIONS), "unclear_description")
    status = status.mask(labels.isna(), "unmapped_code").mask(table[column].eq("missing"), "missing")
    return table.assign(description=labels.fillna(""), lookup_status=status)


def _current_service_summary(
    groups: pd.DataFrame, predictors: pd.DataFrame, measures: list[str], minimum_patients: int,
) -> pd.DataFrame:
    keys = list(groups.columns)
    records = groups.join(predictors[measures]).melt(
        id_vars=keys, var_name="measure", value_name="service_count",
    )
    records["zero"] = records["service_count"].eq(0).fillna(False)
    by_group = records.groupby([*keys, "measure"], sort=True)
    table = by_group.agg(
        patients=("service_count", "size"), valid=("service_count", "count"), zero_count=("zero", "sum"),
    )
    quartiles = {0.25: "q1", 0.50: "median", 0.75: "q3"}
    quantiles = by_group["service_count"].quantile(list(quartiles)).unstack()
    quantiles = quantiles.reindex(columns=list(quartiles)).rename(columns=quartiles)
    table = table.join(quantiles).reset_index()
    return table.assign(
        missing=table["patients"] - table["valid"],
        zero_percent_of_valid=100 * table["zero_count"] / table["valid"].where(table["valid"].gt(0)),
        small_group=table["valid"].lt(minimum_patients),
    )


def profile_service_context(
    analysis: AnalysisInputs, prior_visit_summary: pd.DataFrame,
) -> dict[str, pd.DataFrame]:
    """Summarize service counts and compare history groups within admission strata."""
    if analysis.context is None:
        raise ValueError("Admission analysis requires verified source context.")
    source = analysis.context.source
    config = analysis.config
    target = analysis.target
    predictors = analysis.predictors
    thresholds = config["small_groups"]
    history_question = config["questions"]["Q1"]
    no_visits, any_visit = history_question["comparison_groups"]
    history = prior_visit_groups(analysis)
    histories = [no_visits, any_visit]
    if history.eq(UNKNOWN_HISTORY).any():
        histories.append(UNKNOWN_HISTORY)

    service_tables = []
    for measure in history_question["visit_columns"]:
        values = predictors[measure]
        levels = ["0", *values.dropna().loc[values.gt(0)].sort_values().astype("string").unique()]
        if values.isna().any():
            levels.append("missing")
        counts = values.astype("string").fillna("missing").rename("visit_count")
        summary = summarize_group_outcomes(
            counts.to_frame(), pd.DataFrame({"visit_count": levels}), target, **thresholds,
        )
        service_tables.append(compare_to_reference(summary, "visit_count", "0").assign(service=measure))
    service_counts = pd.concat(service_tables, ignore_index=True)

    def by_history(*strata: pd.Series, scope: pd.Index = target.index) -> pd.DataFrame:
        groups = pd.concat([*strata, history], axis=1).loc[scope]
        # Use observed strata and include both history groups even when one is absent.
        keys = [values.name for values in strata]
        combinations = groups[keys].drop_duplicates().sort_values(keys)
        order = combinations.merge(pd.DataFrame({history.name: histories}), how="cross")
        summary = summarize_group_outcomes(groups, order, target.loc[scope], population=target, **thresholds)
        return compare_to_reference(summary, history.name, no_visits, within=tuple(keys))

    type_column, source_column = ADMISSION_COLUMNS
    age = source["age"].fillna("").replace("", "missing")
    types = source[type_column].fillna("").replace("", "missing")
    origins = source[source_column].fillna("").replace("", "missing")
    descriptions = analysis.context.descriptions
    age_summary = by_history(age)
    admission_source = _with_lookup(by_history(origins), source_column, descriptions[source_column])
    for composition in (age_summary, admission_source):
        history_patients = composition.groupby(history.name)["patients"].transform("sum")
        composition["percent_of_history_group"] = 100 * composition["patients"] / history_patients.where(
            history_patients.gt(0),
        )

    context_config = config["admission_context"]
    type_counts = types.loc[types.ne("missing")].value_counts().rename_axis(type_column).reset_index(name="patients")
    selected = type_counts.sort_values(["patients", type_column], ascending=[False, True]).head(
        context_config["detail_admission_type_count"],
    )[type_column]
    admission_type = _with_lookup(by_history(types), type_column, descriptions[type_column])
    history_gaps = compare_to_reference(prior_visit_summary, history.name, no_visits).set_index(history.name)
    admission_type["selected_for_detail"] = admission_type[type_column].isin(selected)
    admission_type["overall_difference_pp"] = admission_type[history.name].map(
        history_gaps["readmission_rate_difference_pp"],
    )
    admission_type["change_from_overall_pp"] = (
        admission_type["readmission_rate_difference_pp"] - admission_type["overall_difference_pp"]
    )

    encounter_question = config["questions"]["Q2"]
    stays = stay_groups(predictors[encounter_question["stay_column"]], encounter_question["stay_groups"])
    detail_index = target.index[types.isin(selected)]
    stay_by_type = _with_lookup(
        by_history(types, stays, scope=detail_index), type_column, descriptions[type_column],
    )
    detail_groups = pd.concat([types, history, stays], axis=1).loc[detail_index]
    current_services = _with_lookup(
        _current_service_summary(
            detail_groups, predictors, context_config["current_service_columns"], thresholds["minimum_patients"],
        ),
        type_column, descriptions[type_column],
    )
    return {
        "prior_service_count_outcomes": service_counts,
        "prior_history_by_age": age_summary,
        "prior_history_by_admission_source": admission_source,
        "prior_history_by_admission_type": admission_type,
        "stay_by_admission_type_and_history": stay_by_type,
        "current_services_by_admission_type_and_history": current_services,
    }
