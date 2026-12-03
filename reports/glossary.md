# Glossary of fields and measures

Column names in the reports match the exported CSV files. Wide tables retain the full fields used to distinguish the split, group and measure.

## Units and splits

An **encounter** is an inpatient record. A **patient** can have several encounters before cohort selection. The prepared cohort contains one representative encounter per patient.

The **cohort** is the 69,990 patients retained for description and analysis. **Train** is the fitting split. **Validation** is used for rule confirmation and model and threshold selection. **Test** is held out for evaluation. **Train + Validation** appends Validation after Train. **Fit** means learning parameters from the specified split. **Transform** applies learned parameters to another split.

A **predictor** is an input to a model. **Class**, **target** or **label** is the outcome. `readmitted` combines source labels `<30` and `>30`. `not_readmitted` maps from `NO`. Exact patient follow-up time is unavailable.

## Predictors and source fields

| Field | Meaning |
| --- | --- |
| encounter_id | Encounter identifier used for selection and reconciliation |
| patient_nbr | Patient identifier used to link encounters |
| race, gender, age | Source demographic fields; age is a band |
| admission_type_id | Admission type code |
| admission_source_id | Admission source code |
| time_in_hospital | Duration of the inpatient encounter in days |
| num_lab_procedures | Laboratory procedures recorded in the encounter |
| num_procedures | Non-laboratory procedures recorded in the encounter |
| num_medications | Medications recorded in the encounter |
| number_outpatient | Recorded outpatient visits in the prior year |
| number_emergency | Recorded emergency visits in the prior year |
| number_inpatient | Recorded inpatient visits in the prior year |
| number_diagnoses | Total diagnoses recorded for the encounter |
| max_glu_serum, A1Cresult | Source categories for maximum serum glucose and HbA1c |
| metformin, repaglinide, nateglinide, chlorpropamide | Retained medication status fields |
| glimepiride, glipizide, glyburide, pioglitazone | Retained medication status fields |
| rosiglitazone, acarbose, insulin, glyburide-metformin | Retained medication status fields |
| change | Source flag for medication change |
| diabetesMed | Source flag for recorded diabetes medication |
| diag_1_group, diag_2_group, diag_3_group | ICD-9 groups for the three supplied diagnosis positions |
| readmitted | Original three-class outcome |
| rule_01 to rule_05 | Numeric 0/1 flags for the selected rule conditions |
| cluster_k5 | Cluster label c0–c4 from the matching fit |
| class | Binary model outcome |

Medication statuses `No`, `Steady`, `Up` and `Down` are source values. In laboratory fields, `None` means no result was recorded. Empty or invalid values follow the relevant data-quality policy. `Missing` is the diagnosis group for an empty code. `Unmapped` identifies a code that could not be assigned to a valid group.

## Statistical columns

| Field | Meaning |
| --- | --- |
| patients, rows, count | Patients or rows in the group described by the table |
| readmissions, positive_count, positive_rows | Recorded readmissions in the stated scope |
| no_recorded_readmission, negative_count | Patients without a recorded readmission |
| cohort_size, cohort_readmissions | Reference cohort size and total recorded cases |
| group_patients, stratum_patients | Group or stratum size used as a denominator |
| percent_of_group, percent_of_stratum | Percentage within the stated group or stratum |
| coverage_percent | Group size divided by cohort size |
| readmission_rate_percent | Recorded cases divided by group size |
| share_of_readmissions_percent | Group cases divided by all cohort cases |
| reference_group, reference_rate_percent | Reference group and its rate |
| readmission_rate_difference_pp | Group rate minus reference rate, in percentage points |
| small_cell, small_group | Sparse cell or group flag under the table’s policy |
| valid, missing, zero_count | Valid, missing and zero-valued observations |
| min, q1, median, q3, max | Minimum, 25th percentile, median, 75th percentile and maximum |
| p95, p99 | 95th and 99th percentiles |
| mean_... | Mean of the field named after the underscore |
| empty_before, empty_after | Empty fields before and after the operation |
| marker_before, marker_after | Source-marker counts before and after cleaning |
| source_column, output_column | Source and resulting column names |
| action, reason | Configured decision and its reason |
| lookup_status | Code-to-description mapping status |
| fit_split, fit_scope | Data used to fit cuts, standardization, clusters or model |
| split | Data whose rows are summarized or scored |
| bin_id, interval, display_name | Bin identifier, numerical interval and descriptive label |
| cut_points, actual_bins, requested_bins | Cut points, actual number of bins and requested number |
| seed, squared_error, selected | Initialization seed, SSE and selected-run flag |
| rank, symmetrical_uncertainty | Univariate rank and score |
| flag_1_count, flag_0_count | Rows with flag 1 or 0 |
| actual_class, predicted_class | Recorded and predicted classes |
| threshold | Probability cutoff used to assign a class |
| precision, recall, f1 | Alert precision, positive-case recall and their harmonic mean |
| roc_auc, pr_auc, brier | ROC area, precision–recall area and Brier probability score |

Prefixes `train_` and `validation_` identify the split. `global_` means the full split, while `group_` means a subgroup. `a_`, `b_` and `ab_` denote condition A, condition B and their combination. For example, `validation_ab_joint_count` counts Validation patients satisfying A+B and the rule consequent.

For rules, `antecedent` means the conditions and `consequent` the outcome. `antecedent_count` counts matches to the conditions. `joint_count` counts patients matching both conditions and consequent. `target_count` counts all patients with the consequent in the stated scope. Coverage is antecedent matches divided by the scope size. Support is joint matches divided by the scope size. Confidence is joint matches divided by antecedent matches. Baseline is the consequent rate and lift is confidence divided by baseline. Leverage is support minus coverage multiplied by baseline. `risk_difference_pp` is confidence minus baseline in percentage points.

TP is a positive case correctly alerted, FP a negative case alerted, FN a positive case missed and TN a negative case not alerted. A rate with a zero denominator is blank in CSV. The tables render empty CSV cells as —.
