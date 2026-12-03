# Data Preparation

[Glossary of fields and measures](glossary.md)

The scope runs from source encounters to the representative cohort and the Any Readmission splits.


## Purpose and source

Preparation converts the source into a cohort with one representative encounter per patient and exports the splits used downstream. Diabetes 130-US Hospitals contains 101,766 inpatient encounters from 71,518 patients, with 50 columns. `diabetic_data.csv` holds encounters and `IDS_mapping.csv` describes admission type, admission source and discharge disposition codes. The source covers 1999–2008 at US hospitals and health networks.

An encounter is identified by `encounter_id`. A patient can have several encounters with the same `patient_nbr`. The source outcome `readmitted` has three labels, `NO`, `<30` and `>30`. Recorded readmission in this report follows that source field.

## Normalize missing markers

Cleaning preserves all 101,766 rows. Configured markers such as `?` in race, weight, payer code, medical specialty and the three diagnosis fields become empty fields. `Unknown/Invalid` in gender also becomes empty. In total, 192,852 cells are normalized.

The literal `None` remains a nominal value in `A1Cresult` and `max_glu_serum` and means that no result was recorded. The cleaning audit counts source markers, empty fields, changed cells and preserved literals for every source field.

## Select the eligible cohort

Encounters with discharge disposition codes 11, 13, 14, 19, 20 or 21 are excluded under the cohort policy. In this data, the respective counts are 1,642, 399, 372, 8, 2 and 0, totaling 2,423. The remaining 99,343 encounters belong to 69,990 patients.

For each patient, the eligible encounter with the smallest numeric `encounter_id` is selected. The representative cohort therefore has 69,990 encounters for 69,990 patients, while 29,353 other eligible encounters are not selected. The ID provides a deterministic rule. It does not establish clinical chronology. The cohort retains 3,252 encounters with unclear discharge descriptions for codes 18 and 25. The Analysis report examines the sensitivity of the outcome rate to this group.

![Encounter and patient counts at each cohort stage](assets/figures/preparation/cohort_flow.png)

The chart distinguishes encounters from patients. The representative cohort has one encounter per patient.

## Group diagnoses and choose predictors

The source fields `diag_1`, `diag_2` and `diag_3` are mapped to `diag_1_group`, `diag_2_group` and `diag_3_group` using the project’s ICD-9 grouping rules. Supplementary V and E codes, other numeric codes, missing codes and unmapped codes have separate groups. Each group can contain multiple source codes and does not establish disease severity or sequence.

The configuration retains 32 predictors in a fixed order. They cover demographics, admission context, current-encounter stay and services, three prior-visit counts, two laboratory fields, 12 medication fields, two summary flags and three grouped diagnoses. The management table retains both IDs and the original outcome, for 35 columns in total.

Some source fields are excluded because they are sparse, almost constant or outside the chosen predictor set. The reasons recorded for weight, payer code, medical specialty and several medications refer to a Train profile used for the original selection. `discharge_disposition_id` is used for cohort eligibility and is excluded from the predictors. The feature audit lists each decision, output position and reason.

## Map the binary outcome

Any Readmission combines `<30` and `>30` as `readmitted` and maps `NO` to `not_readmitted`. The representative cohort contains 6,285 patients in `<30`, 22,226 in `>30` and 41,479 in `NO`. The positive class therefore contains 28,511/69,990 patients (40.74%).

The binary outcome indicates whether a readmission was recorded within the source’s observation coverage. Exact follow-up time per patient is unavailable.

## Partition by patient

The fixed split uses seed 42 and a deterministic SHA-256 rank. Test receives 20% of the cohort first. Validation then receives 20% of the remaining development group. Allocation is stratified by the three original labels. Each patient has one representative encounter and appears in only one primary split.

| Split | Patients | Recorded readmissions | Role |
| --- | ---: | ---: | --- |
| Train | 44,794 | 18,247 | Fit transformations and develop methods |
| Validation | 11,198 | 4,562 | Confirm rules and select model and threshold |
| Test | 13,998 | 5,702 | Held-out evaluation |
| Train + Validation | 55,992 | 22,809 | Refit after selection is locked |

The membership table links encounter ID, patient ID and split. IDs are removed from the model predictors. Train + Validation preserves Train rows before Validation rows.

## Export CSV and ARFF

Preparation CSVs retain the processed source values. An ARFF file declares attribute names, types and nominal domains for Weka, followed by data rows. In ARFF, `?` represents a missing value.

Nominal domains are determined from the fitting data. Train, Validation and Test use the Train domain. Train + Validation and its matching Test file use the Train + Validation domain. A nominal value unseen in the fitting split becomes missing in the ARFF and is recorded in the audit. Literal laboratory `None` and diagnosis group `Missing` remain meaningful nominal values.

The ARFF audit separates source missing values from unseen nominal levels. The final 38-predictor CSV and ARFF representations are described in the Final Dataset report.

## Preparation tables

The cleaning audit has one row per source field. The cohort audit compares rows and empty fields across Cleaned, Eligible and Cohort. The feature audit describes 53 decisions for retained, replaced or excluded fields. The tables below preserve the original column names for traceability.


### Table cleaning_audit

Source markers, empty fields, changed cells and retained literals across all 50 source columns.

[Download the complete CSV](assets/tables/preparation/cleaning_audit.csv)

<details>
<summary>Show all 50 rows and 14 columns</summary>

| column | rows_before | rows_after | source_marker | marker_before | marker_after | empty_before | empty_after | missing_rate_before | missing_rate_after | changed_cells | preserved_literal | literal_before | literal_after |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| encounter_id | 101766 | 101766 | — | 0 | 0 | 0 | 0 | 0.0 | 0.0 | 0 | — | 0 | 0 |
| patient_nbr | 101766 | 101766 | — | 0 | 0 | 0 | 0 | 0.0 | 0.0 | 0 | — | 0 | 0 |
| race | 101766 | 101766 | ? | 2273 | 0 | 0 | 2273 | 0.022335554114340742 | 0.022335554114340742 | 2273 | — | 0 | 0 |
| gender | 101766 | 101766 | Unknown/Invalid | 3 | 0 | 0 | 3 | 2.947939390366134e-05 | 2.947939390366134e-05 | 3 | — | 0 | 0 |
| age | 101766 | 101766 | — | 0 | 0 | 0 | 0 | 0.0 | 0.0 | 0 | — | 0 | 0 |
| weight | 101766 | 101766 | ? | 98569 | 0 | 0 | 98569 | 0.9685847925633315 | 0.9685847925633315 | 98569 | — | 0 | 0 |
| admission_type_id | 101766 | 101766 | — | 0 | 0 | 0 | 0 | 0.0 | 0.0 | 0 | — | 0 | 0 |
| discharge_disposition_id | 101766 | 101766 | — | 0 | 0 | 0 | 0 | 0.0 | 0.0 | 0 | — | 0 | 0 |
| admission_source_id | 101766 | 101766 | — | 0 | 0 | 0 | 0 | 0.0 | 0.0 | 0 | — | 0 | 0 |
| time_in_hospital | 101766 | 101766 | — | 0 | 0 | 0 | 0 | 0.0 | 0.0 | 0 | — | 0 | 0 |
| payer_code | 101766 | 101766 | ? | 40256 | 0 | 0 | 40256 | 0.395574160328597 | 0.395574160328597 | 40256 | — | 0 | 0 |
| medical_specialty | 101766 | 101766 | ? | 49949 | 0 | 0 | 49949 | 0.49082208203132677 | 0.49082208203132677 | 49949 | — | 0 | 0 |
| num_lab_procedures | 101766 | 101766 | — | 0 | 0 | 0 | 0 | 0.0 | 0.0 | 0 | — | 0 | 0 |
| num_procedures | 101766 | 101766 | — | 0 | 0 | 0 | 0 | 0.0 | 0.0 | 0 | — | 0 | 0 |
| num_medications | 101766 | 101766 | — | 0 | 0 | 0 | 0 | 0.0 | 0.0 | 0 | — | 0 | 0 |
| number_outpatient | 101766 | 101766 | — | 0 | 0 | 0 | 0 | 0.0 | 0.0 | 0 | — | 0 | 0 |
| number_emergency | 101766 | 101766 | — | 0 | 0 | 0 | 0 | 0.0 | 0.0 | 0 | — | 0 | 0 |
| number_inpatient | 101766 | 101766 | — | 0 | 0 | 0 | 0 | 0.0 | 0.0 | 0 | — | 0 | 0 |
| diag_1 | 101766 | 101766 | ? | 21 | 0 | 0 | 21 | 0.0002063557573256294 | 0.0002063557573256294 | 21 | — | 0 | 0 |
| diag_2 | 101766 | 101766 | ? | 358 | 0 | 0 | 358 | 0.0035178743391702533 | 0.0035178743391702533 | 358 | — | 0 | 0 |
| diag_3 | 101766 | 101766 | ? | 1423 | 0 | 0 | 1423 | 0.013983059174970029 | 0.013983059174970029 | 1423 | — | 0 | 0 |
| number_diagnoses | 101766 | 101766 | — | 0 | 0 | 0 | 0 | 0.0 | 0.0 | 0 | — | 0 | 0 |
| max_glu_serum | 101766 | 101766 | — | 0 | 0 | 0 | 0 | 0.0 | 0.0 | 0 | None | 96420 | 96420 |
| A1Cresult | 101766 | 101766 | — | 0 | 0 | 0 | 0 | 0.0 | 0.0 | 0 | None | 84748 | 84748 |
| metformin | 101766 | 101766 | — | 0 | 0 | 0 | 0 | 0.0 | 0.0 | 0 | — | 0 | 0 |
| repaglinide | 101766 | 101766 | — | 0 | 0 | 0 | 0 | 0.0 | 0.0 | 0 | — | 0 | 0 |
| nateglinide | 101766 | 101766 | — | 0 | 0 | 0 | 0 | 0.0 | 0.0 | 0 | — | 0 | 0 |
| chlorpropamide | 101766 | 101766 | — | 0 | 0 | 0 | 0 | 0.0 | 0.0 | 0 | — | 0 | 0 |
| glimepiride | 101766 | 101766 | — | 0 | 0 | 0 | 0 | 0.0 | 0.0 | 0 | — | 0 | 0 |
| acetohexamide | 101766 | 101766 | — | 0 | 0 | 0 | 0 | 0.0 | 0.0 | 0 | — | 0 | 0 |
| glipizide | 101766 | 101766 | — | 0 | 0 | 0 | 0 | 0.0 | 0.0 | 0 | — | 0 | 0 |
| glyburide | 101766 | 101766 | — | 0 | 0 | 0 | 0 | 0.0 | 0.0 | 0 | — | 0 | 0 |
| tolbutamide | 101766 | 101766 | — | 0 | 0 | 0 | 0 | 0.0 | 0.0 | 0 | — | 0 | 0 |
| pioglitazone | 101766 | 101766 | — | 0 | 0 | 0 | 0 | 0.0 | 0.0 | 0 | — | 0 | 0 |
| rosiglitazone | 101766 | 101766 | — | 0 | 0 | 0 | 0 | 0.0 | 0.0 | 0 | — | 0 | 0 |
| acarbose | 101766 | 101766 | — | 0 | 0 | 0 | 0 | 0.0 | 0.0 | 0 | — | 0 | 0 |
| miglitol | 101766 | 101766 | — | 0 | 0 | 0 | 0 | 0.0 | 0.0 | 0 | — | 0 | 0 |
| troglitazone | 101766 | 101766 | — | 0 | 0 | 0 | 0 | 0.0 | 0.0 | 0 | — | 0 | 0 |
| tolazamide | 101766 | 101766 | — | 0 | 0 | 0 | 0 | 0.0 | 0.0 | 0 | — | 0 | 0 |
| examide | 101766 | 101766 | — | 0 | 0 | 0 | 0 | 0.0 | 0.0 | 0 | — | 0 | 0 |
| citoglipton | 101766 | 101766 | — | 0 | 0 | 0 | 0 | 0.0 | 0.0 | 0 | — | 0 | 0 |
| insulin | 101766 | 101766 | — | 0 | 0 | 0 | 0 | 0.0 | 0.0 | 0 | — | 0 | 0 |
| glyburide-metformin | 101766 | 101766 | — | 0 | 0 | 0 | 0 | 0.0 | 0.0 | 0 | — | 0 | 0 |
| glipizide-metformin | 101766 | 101766 | — | 0 | 0 | 0 | 0 | 0.0 | 0.0 | 0 | — | 0 | 0 |
| glimepiride-pioglitazone | 101766 | 101766 | — | 0 | 0 | 0 | 0 | 0.0 | 0.0 | 0 | — | 0 | 0 |
| metformin-rosiglitazone | 101766 | 101766 | — | 0 | 0 | 0 | 0 | 0.0 | 0.0 | 0 | — | 0 | 0 |
| metformin-pioglitazone | 101766 | 101766 | — | 0 | 0 | 0 | 0 | 0.0 | 0.0 | 0 | — | 0 | 0 |
| change | 101766 | 101766 | — | 0 | 0 | 0 | 0 | 0.0 | 0.0 | 0 | — | 0 | 0 |
| diabetesMed | 101766 | 101766 | — | 0 | 0 | 0 | 0 | 0.0 | 0.0 | 0 | — | 0 | 0 |
| readmitted | 101766 | 101766 | — | 0 | 0 | 0 | 0 | 0.0 | 0.0 | 0 | — | 0 | 0 |

</details>

### Table cohort_audit

Fifty source fields compared across Cleaned, Eligible and Cohort stages.

[Download the complete CSV](assets/tables/preparation/cohort_audit.csv)

<details>
<summary>Show all 50 rows and 10 columns</summary>

| column | cleaned_rows | eligible_rows | cohort_rows | cleaned_empty | eligible_empty | cohort_empty | cleaned_missing_rate | eligible_missing_rate | cohort_missing_rate |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| encounter_id | 101766 | 99343 | 69990 | 0 | 0 | 0 | 0.0 | 0.0 | 0.0 |
| patient_nbr | 101766 | 99343 | 69990 | 0 | 0 | 0 | 0.0 | 0.0 | 0.0 |
| race | 101766 | 99343 | 69990 | 2273 | 2234 | 1919 | 0.022335554114340742 | 0.02248774448124176 | 0.02741820260037148 |
| gender | 101766 | 99343 | 69990 | 3 | 3 | 3 | 2.947939390366134e-05 | 3.0198403511067714e-05 | 4.2863266180882985e-05 |
| age | 101766 | 99343 | 69990 | 0 | 0 | 0 | 0.0 | 0.0 | 0.0 |
| weight | 101766 | 99343 | 69990 | 98569 | 96218 | 67202 | 0.9685847925633315 | 0.9685433296759711 | 0.9601657379625661 |
| admission_type_id | 101766 | 99343 | 69990 | 0 | 0 | 0 | 0.0 | 0.0 | 0.0 |
| discharge_disposition_id | 101766 | 99343 | 69990 | 0 | 0 | 0 | 0.0 | 0.0 | 0.0 |
| admission_source_id | 101766 | 99343 | 69990 | 0 | 0 | 0 | 0.0 | 0.0 | 0.0 |
| time_in_hospital | 101766 | 99343 | 69990 | 0 | 0 | 0 | 0.0 | 0.0 | 0.0 |
| payer_code | 101766 | 99343 | 69990 | 40256 | 39398 | 30416 | 0.395574160328597 | 0.39658556717634863 | 0.43457636805257893 |
| medical_specialty | 101766 | 99343 | 69990 | 49949 | 48616 | 33654 | 0.49082208203132677 | 0.489375195031356 | 0.4808401200171453 |
| num_lab_procedures | 101766 | 99343 | 69990 | 0 | 0 | 0 | 0.0 | 0.0 | 0.0 |
| num_procedures | 101766 | 99343 | 69990 | 0 | 0 | 0 | 0.0 | 0.0 | 0.0 |
| num_medications | 101766 | 99343 | 69990 | 0 | 0 | 0 | 0.0 | 0.0 | 0.0 |
| number_outpatient | 101766 | 99343 | 69990 | 0 | 0 | 0 | 0.0 | 0.0 | 0.0 |
| number_emergency | 101766 | 99343 | 69990 | 0 | 0 | 0 | 0.0 | 0.0 | 0.0 |
| number_inpatient | 101766 | 99343 | 69990 | 0 | 0 | 0 | 0.0 | 0.0 | 0.0 |
| diag_1 | 101766 | 99343 | 69990 | 21 | 20 | 10 | 0.0002063557573256294 | 0.00020132269007378477 | 0.00014287755393627662 |
| diag_2 | 101766 | 99343 | 69990 | 358 | 356 | 293 | 0.0035178743391702533 | 0.003583543883313369 | 0.0041863123303329045 |
| diag_3 | 101766 | 99343 | 69990 | 1423 | 1419 | 1224 | 0.013983059174970029 | 0.014283844860735029 | 0.01748821260180026 |
| number_diagnoses | 101766 | 99343 | 69990 | 0 | 0 | 0 | 0.0 | 0.0 | 0.0 |
| max_glu_serum | 101766 | 99343 | 69990 | 0 | 0 | 0 | 0.0 | 0.0 | 0.0 |
| A1Cresult | 101766 | 99343 | 69990 | 0 | 0 | 0 | 0.0 | 0.0 | 0.0 |
| metformin | 101766 | 99343 | 69990 | 0 | 0 | 0 | 0.0 | 0.0 | 0.0 |
| repaglinide | 101766 | 99343 | 69990 | 0 | 0 | 0 | 0.0 | 0.0 | 0.0 |
| nateglinide | 101766 | 99343 | 69990 | 0 | 0 | 0 | 0.0 | 0.0 | 0.0 |
| chlorpropamide | 101766 | 99343 | 69990 | 0 | 0 | 0 | 0.0 | 0.0 | 0.0 |
| glimepiride | 101766 | 99343 | 69990 | 0 | 0 | 0 | 0.0 | 0.0 | 0.0 |
| acetohexamide | 101766 | 99343 | 69990 | 0 | 0 | 0 | 0.0 | 0.0 | 0.0 |
| glipizide | 101766 | 99343 | 69990 | 0 | 0 | 0 | 0.0 | 0.0 | 0.0 |
| glyburide | 101766 | 99343 | 69990 | 0 | 0 | 0 | 0.0 | 0.0 | 0.0 |
| tolbutamide | 101766 | 99343 | 69990 | 0 | 0 | 0 | 0.0 | 0.0 | 0.0 |
| pioglitazone | 101766 | 99343 | 69990 | 0 | 0 | 0 | 0.0 | 0.0 | 0.0 |
| rosiglitazone | 101766 | 99343 | 69990 | 0 | 0 | 0 | 0.0 | 0.0 | 0.0 |
| acarbose | 101766 | 99343 | 69990 | 0 | 0 | 0 | 0.0 | 0.0 | 0.0 |
| miglitol | 101766 | 99343 | 69990 | 0 | 0 | 0 | 0.0 | 0.0 | 0.0 |
| troglitazone | 101766 | 99343 | 69990 | 0 | 0 | 0 | 0.0 | 0.0 | 0.0 |
| tolazamide | 101766 | 99343 | 69990 | 0 | 0 | 0 | 0.0 | 0.0 | 0.0 |
| examide | 101766 | 99343 | 69990 | 0 | 0 | 0 | 0.0 | 0.0 | 0.0 |
| citoglipton | 101766 | 99343 | 69990 | 0 | 0 | 0 | 0.0 | 0.0 | 0.0 |
| insulin | 101766 | 99343 | 69990 | 0 | 0 | 0 | 0.0 | 0.0 | 0.0 |
| glyburide-metformin | 101766 | 99343 | 69990 | 0 | 0 | 0 | 0.0 | 0.0 | 0.0 |
| glipizide-metformin | 101766 | 99343 | 69990 | 0 | 0 | 0 | 0.0 | 0.0 | 0.0 |
| glimepiride-pioglitazone | 101766 | 99343 | 69990 | 0 | 0 | 0 | 0.0 | 0.0 | 0.0 |
| metformin-rosiglitazone | 101766 | 99343 | 69990 | 0 | 0 | 0 | 0.0 | 0.0 | 0.0 |
| metformin-pioglitazone | 101766 | 99343 | 69990 | 0 | 0 | 0 | 0.0 | 0.0 | 0.0 |
| change | 101766 | 99343 | 69990 | 0 | 0 | 0 | 0.0 | 0.0 | 0.0 |
| diabetesMed | 101766 | 99343 | 69990 | 0 | 0 | 0 | 0.0 | 0.0 | 0.0 |
| readmitted | 101766 | 99343 | 69990 | 0 | 0 | 0 | 0.0 | 0.0 | 0.0 |

</details>

### Table feature_audit

The 53 decisions with source and output fields, roles, reasons and missing counts.

[Download the complete CSV](assets/tables/preparation/feature_audit.csv)

<details>
<summary>Show all 53 rows and 13 columns</summary>

| column | action | logical_type | input_stage | reason | output_column | output_position | rows_before | rows_after | empty_before | empty_after | missing_rate_before | missing_rate_after |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| encounter_id | retain_identifier | identifier | grouped_cohort | Integrity checks and split tracking. | encounter_id | 1 | 69990 | 69990 | 0 | 0 | 0.0 | 0.0 |
| patient_nbr | retain_identifier | identifier | grouped_cohort | Integrity checks and split tracking. | patient_nbr | 2 | 69990 | 69990 | 0 | 0 | 0.0 | 0.0 |
| race | retain_predictor | nominal | grouped_cohort | Included in the approved baseline. | race | 3 | 69990 | 69990 | 1919 | 1919 | 0.02741820260037148 | 0.02741820260037148 |
| gender | retain_predictor | nominal | grouped_cohort | Included in the approved baseline. | gender | 4 | 69990 | 69990 | 3 | 3 | 4.2863266180882985e-05 | 4.2863266180882985e-05 |
| age | retain_predictor | nominal | grouped_cohort | Included in the approved baseline. | age | 5 | 69990 | 69990 | 0 | 0 | 0.0 | 0.0 |
| weight | drop_source | nominal | grouped_cohort | 96.05% empty in the reference Train profile. | — | — | 69990 | — | 67202 | — | 0.9601657379625661 | — |
| admission_type_id | retain_predictor | nominal | grouped_cohort | Included in the approved baseline. | admission_type_id | 6 | 69990 | 69990 | 0 | 0 | 0.0 | 0.0 |
| discharge_disposition_id | drop_source | nominal | grouped_cohort | Used for cohort eligibility. Availability at prediction time is unverified. | — | — | 69990 | — | 0 | — | 0.0 | — |
| admission_source_id | retain_predictor | nominal | grouped_cohort | Included in the approved baseline. | admission_source_id | 7 | 69990 | 69990 | 0 | 0 | 0.0 | 0.0 |
| time_in_hospital | retain_predictor | numeric | grouped_cohort | Included in the approved baseline. | time_in_hospital | 8 | 69990 | 69990 | 0 | 0 | 0.0 | 0.0 |
| payer_code | drop_source | nominal | grouped_cohort | 43.59% empty in the reference Train profile. | — | — | 69990 | — | 30416 | — | 0.43457636805257893 | — |
| medical_specialty | drop_source | nominal | grouped_cohort | 47.96% empty and many categories in the reference Train profile. | — | — | 69990 | — | 33654 | — | 0.4808401200171453 | — |
| num_lab_procedures | retain_predictor | numeric | grouped_cohort | Included in the approved baseline. | num_lab_procedures | 9 | 69990 | 69990 | 0 | 0 | 0.0 | 0.0 |
| num_procedures | retain_predictor | numeric | grouped_cohort | Included in the approved baseline. | num_procedures | 10 | 69990 | 69990 | 0 | 0 | 0.0 | 0.0 |
| num_medications | retain_predictor | numeric | grouped_cohort | Included in the approved baseline. | num_medications | 11 | 69990 | 69990 | 0 | 0 | 0.0 | 0.0 |
| number_outpatient | retain_predictor | numeric | grouped_cohort | Included in the approved baseline. | number_outpatient | 12 | 69990 | 69990 | 0 | 0 | 0.0 | 0.0 |
| number_emergency | retain_predictor | numeric | grouped_cohort | Included in the approved baseline. | number_emergency | 13 | 69990 | 69990 | 0 | 0 | 0.0 | 0.0 |
| number_inpatient | retain_predictor | numeric | grouped_cohort | Included in the approved baseline. | number_inpatient | 14 | 69990 | 69990 | 0 | 0 | 0.0 | 0.0 |
| diag_1_group | retain_predictor | nominal | grouped_cohort | Included in the approved baseline. | diag_1_group | 32 | 69990 | 69990 | 0 | 0 | 0.0 | 0.0 |
| diag_2_group | retain_predictor | nominal | grouped_cohort | Included in the approved baseline. | diag_2_group | 33 | 69990 | 69990 | 0 | 0 | 0.0 | 0.0 |
| diag_3_group | retain_predictor | nominal | grouped_cohort | Included in the approved baseline. | diag_3_group | 34 | 69990 | 69990 | 0 | 0 | 0.0 | 0.0 |
| number_diagnoses | retain_predictor | numeric | grouped_cohort | Included in the approved baseline. | number_diagnoses | 15 | 69990 | 69990 | 0 | 0 | 0.0 | 0.0 |
| max_glu_serum | retain_predictor | nominal | grouped_cohort | Included in the approved baseline. | max_glu_serum | 16 | 69990 | 69990 | 0 | 0 | 0.0 | 0.0 |
| A1Cresult | retain_predictor | nominal | grouped_cohort | Included in the approved baseline. | A1Cresult | 17 | 69990 | 69990 | 0 | 0 | 0.0 | 0.0 |
| metformin | retain_predictor | nominal | grouped_cohort | Included in the approved baseline. | metformin | 18 | 69990 | 69990 | 0 | 0 | 0.0 | 0.0 |
| repaglinide | retain_predictor | nominal | grouped_cohort | Included in the approved baseline. | repaglinide | 19 | 69990 | 69990 | 0 | 0 | 0.0 | 0.0 |
| nateglinide | retain_predictor | nominal | grouped_cohort | Included in the approved baseline. | nateglinide | 20 | 69990 | 69990 | 0 | 0 | 0.0 | 0.0 |
| chlorpropamide | retain_predictor | nominal | grouped_cohort | Included in the approved baseline. | chlorpropamide | 21 | 69990 | 69990 | 0 | 0 | 0.0 | 0.0 |
| glimepiride | retain_predictor | nominal | grouped_cohort | Included in the approved baseline. | glimepiride | 22 | 69990 | 69990 | 0 | 0 | 0.0 | 0.0 |
| acetohexamide | drop_source | nominal | grouped_cohort | 1 observations other than No in the reference Train profile. | — | — | 69990 | — | 0 | — | 0.0 | — |
| glipizide | retain_predictor | nominal | grouped_cohort | Included in the approved baseline. | glipizide | 23 | 69990 | 69990 | 0 | 0 | 0.0 | 0.0 |
| glyburide | retain_predictor | nominal | grouped_cohort | Included in the approved baseline. | glyburide | 24 | 69990 | 69990 | 0 | 0 | 0.0 | 0.0 |
| tolbutamide | drop_source | nominal | grouped_cohort | 12 observations other than No in the reference Train profile. | — | — | 69990 | — | 0 | — | 0.0 | — |
| pioglitazone | retain_predictor | nominal | grouped_cohort | Included in the approved baseline. | pioglitazone | 25 | 69990 | 69990 | 0 | 0 | 0.0 | 0.0 |
| rosiglitazone | retain_predictor | nominal | grouped_cohort | Included in the approved baseline. | rosiglitazone | 26 | 69990 | 69990 | 0 | 0 | 0.0 | 0.0 |
| acarbose | retain_predictor | nominal | grouped_cohort | Included in the approved baseline. | acarbose | 27 | 69990 | 69990 | 0 | 0 | 0.0 | 0.0 |
| miglitol | drop_source | nominal | grouped_cohort | 13 observations other than No in the reference Train profile. | — | — | 69990 | — | 0 | — | 0.0 | — |
| troglitazone | drop_source | nominal | grouped_cohort | Constant No in the reference Train profile. | — | — | 69990 | — | 0 | — | 0.0 | — |
| tolazamide | drop_source | nominal | grouped_cohort | 18 observations other than No in the reference Train profile. | — | — | 69990 | — | 0 | — | 0.0 | — |
| examide | drop_source | nominal | grouped_cohort | Constant No in the reference Train profile. | — | — | 69990 | — | 0 | — | 0.0 | — |
| citoglipton | drop_source | nominal | grouped_cohort | Constant No in the reference Train profile. | — | — | 69990 | — | 0 | — | 0.0 | — |
| insulin | retain_predictor | nominal | grouped_cohort | Included in the approved baseline. | insulin | 28 | 69990 | 69990 | 0 | 0 | 0.0 | 0.0 |
| glyburide-metformin | retain_predictor | nominal | grouped_cohort | Included in the approved baseline. | glyburide-metformin | 29 | 69990 | 69990 | 0 | 0 | 0.0 | 0.0 |
| glipizide-metformin | drop_source | nominal | grouped_cohort | 4 observations other than No in the reference Train profile. | — | — | 69990 | — | 0 | — | 0.0 | — |
| glimepiride-pioglitazone | drop_source | nominal | grouped_cohort | Constant No in the reference Train profile. | — | — | 69990 | — | 0 | — | 0.0 | — |
| metformin-rosiglitazone | drop_source | nominal | grouped_cohort | 2 observations other than No in the reference Train profile. | — | — | 69990 | — | 0 | — | 0.0 | — |
| metformin-pioglitazone | drop_source | nominal | grouped_cohort | 1 observations other than No in the reference Train profile. | — | — | 69990 | — | 0 | — | 0.0 | — |
| change | retain_predictor | nominal | grouped_cohort | Included in the approved baseline. | change | 30 | 69990 | 69990 | 0 | 0 | 0.0 | 0.0 |
| diabetesMed | retain_predictor | nominal | grouped_cohort | Included in the approved baseline. | diabetesMed | 31 | 69990 | 69990 | 0 | 0 | 0.0 | 0.0 |
| readmitted | retain_target | target | grouped_cohort | Preserve the original three labels. | readmitted | 35 | 69990 | 69990 | 0 | 0 | 0.0 | 0.0 |
| diag_1 | replaced_diagnosis | nominal | cohort | Replaced by the fixed ICD-9 grouping. | diag_1_group | — | 69990 | — | 10 | — | 0.00014287755393627662 | — |
| diag_2 | replaced_diagnosis | nominal | cohort | Replaced by the fixed ICD-9 grouping. | diag_2_group | — | 69990 | — | 293 | — | 0.0041863123303329045 | — |
| diag_3 | replaced_diagnosis | nominal | cohort | Replaced by the fixed ICD-9 grouping. | diag_3_group | — | 69990 | — | 1224 | — | 0.01748821260180026 | — |

</details>

[Cohort manifest and schema](assets/tables/preparation/preparation_manifest.json) · [ARFF domain audit](assets/tables/preparation/arff_export_audit.json)
