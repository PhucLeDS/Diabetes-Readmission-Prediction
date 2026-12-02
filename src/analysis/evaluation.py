"""Connect descriptive cohort findings to planned Weka comparisons."""

import pandas as pd


def _outcome_rate(row: pd.Series) -> str:
    rate = row["readmission_rate_percent"]
    return f"{rate:.2f}% ({row['readmissions']:,}/{row['patients']:,})" if pd.notna(rate) else "undefined"


def build_evaluation_map(config: dict, tables: dict[str, pd.DataFrame]) -> pd.DataFrame:
    """Build one evidence and evaluation record per analysis direction."""
    directions = config["directions"]
    discharge = tables["discharge_status_sensitivity"].set_index("discharge_status")
    overall, clear = discharge.loc["all_patients"], discharge.loc["clear_description"]
    alert = tables["history_rule_confusion_matrix"].iloc[0]
    captured = int(alert["true_positives"])
    missed = int(alert["false_negatives"])
    lab = tables["lab_recording_by_context"]
    both = lab.loc[
        lab["stratification"].eq("admission_type_id") & lab["recording_pattern"].eq("both") & lab["patients"].gt(0)
    ]
    lab_finding = "No patient had both results recorded."
    if not both.empty:
        top = both.sort_values(["patients", "stratum"], ascending=[False, True]).iloc[0]
        lab_finding = (
            f"Admission code {top['stratum']} accounted for {top['patients']:,}/{top['pattern_patients']:,} patients "
            f"with both results. Within that code, the coverage was {top['patients']:,}/{top['stratum_patients']:,}."
        )
    positions = tables["diabetes_diagnosis_position_outcomes"].set_index(["scope", "diabetes_position"])
    primary = positions.loc[("full_cohort", "primary")]
    secondary = positions.loc[("full_cohort", "secondary_only")]

    evidence = {
        "cohort_composition": (
            f"Readmission was {_outcome_rate(overall)} in the full cohort and {_outcome_rate(clear)} "
            "among patients with a clear discharge description.",
            "The representative cohort and source observation coverage define the scope of the rates.",
            "Patients, recorded readmissions, and class prevalence in the comparison split.",
            "cohort_stage_composition.csv, discharge_status_sensitivity.csv",
        ),
        "prior_service_use": (
            f"The fixed prior-visit alert captured {captured:,} of {captured + missed:,} "
            f"recorded readmissions with complete histories and missed {missed:,}.",
            "An alert uses recorded history. The two fixed condition pairs are descriptive references for mined rules.",
            "Precision, recall, alerts, false positives, and missed cases. For mined rules, matched patients, "
            "matched readmissions, coverage, support, confidence, and lift.",
            "prior_visit_summary.csv, history_rule_confusion_matrix.csv, prior_history_by_admission_type.csv, "
            "stay_by_admission_type_and_history.csv, rule_comparisons.csv",
        ),
        "clinical_documentation": (
            lab_finding,
            "Some admission codes have unclear descriptions. Recording patterns and medication flags describe documentation.",
            "Patients and positives per group, precision and recall by recording pattern, and rule coverage.",
            "lab_recording_by_context.csv, lab_results_by_outcome.csv, insulin_metformin_outcomes.csv, "
            "medication_flag_reconciliation.csv",
        ),
        "diagnosis_coding": (
            f"The Diabetes code group appeared in the primary position for {primary['patients']:,} patients "
            f"and only in secondary positions for another {secondary['patients']:,}.",
            "These groups describe three supplied positions in a cohort of patients with diabetes.",
            "Patients, positive cases, and error counts by diagnosis coding group alongside precision and recall.",
            "diagnosis_count_outcomes.csv, diabetes_diagnosis_position_outcomes.csv, diagnosis_pair_outcomes.csv",
        ),
    }
    return pd.DataFrame.from_records([
        {
            "direction_id": direction_id,
            "direction": directions[direction_id]["title"],
            "finding": finding,
            "limitation": limitation,
            "weka_comparison": directions[direction_id]["evaluation"],
            "metrics": metrics,
            "evaluation_dataset": "Validation, following development on Train",
            "source_tables": source_tables,
        }
        for direction_id, (finding, limitation, metrics, source_tables) in evidence.items()
    ])
