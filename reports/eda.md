# Exploratory Data Analysis

[Glossary of fields and measures](glossary.md)

The scope is the complete prepared cohort of 69,990 patients, including those later assigned to Test. Each contributes one representative encounter.

## Contents

- [Purpose](#purpose)
- [How to read the tables](#how-to-read-the-tables)
- [Cohort construction and the unit of analysis](#cohort-construction-and-the-unit-of-analysis)
- [Fields and admission codes](#fields-and-admission-codes)
- [Completeness and special values](#completeness-and-special-values)
- [Demographics and admission context](#demographics-and-admission-context)
- [Prior service use and the current encounter](#prior-service-use-and-the-current-encounter)
- [Laboratory and medication documentation](#laboratory-and-medication-documentation)
- [Diagnosis counts, positions and coverage](#diagnosis-counts-positions-and-coverage)
- [Outcome and directions for Analysis](#outcome-and-directions-for-analysis)

## Purpose

EDA describes the data before outcome comparisons. It follows cohort selection, field definitions, completeness, demographics, service use, clinical documentation, diagnosis codes and labels. Each figure follows its supporting group of tables.

## How to read the tables

Column names match the exported CSVs. Depending on the table, a row can describe a patient group, a value or a comparison. Each table is introduced in context. Wide or long tables are collapsed and can be expanded to see every row and column. The complete CSV is linked with each table.

Common fields include `patients` for group size, `readmissions` for recorded cases, `cohort_size` for the full denominator and `cohort_readmissions` for all cohort cases. `percent_of_group` and `readmission_rate_percent` use the stated group as denominator. `coverage_percent` is the group’s share of the cohort. `share_of_readmissions_percent` is the group’s share of all recorded cases. A `difference_pp` field is a difference in percentage points, not a relative percentage change.

Some rates are empty when a denominator is zero or the rate is undefined. Small-cell and small-group fields flag sparse results under the policy used by the table. CSV values retain their original precision; the narrative rounds where appropriate.


## Cohort construction and the unit of analysis

Each row of the prepared cohort represents one patient and one selected inpatient encounter. Before selection, one patient can contribute multiple encounters. Encounter counts and patient counts therefore answer different questions.

The source contains 101,766 encounters from 71,518 patients. Excluding 2,423 encounters by discharge code leaves 99,343 eligible encounters from 69,990 patients. Selecting one encounter per patient removes another 29,353 eligible encounters from the representative cohort. A total of 871 patients have both an eligible and an excluded encounter.

Among the 69,990 patients, 16,341 have more than one eligible encounter. These patients contribute 45,694 eligible encounters, of which 16,341 are selected and 29,353 are not. Encounters from patients aged 80 to under 90 account for 763/2,423 excluded encounters (31.49%) and 16,434/99,343 eligible encounters (16.54%). Both percentages use encounters as the denominator.

The smallest numeric encounter ID determines the representative record. The available data do not establish whether it is the first encounter in clinical time. The cohort retains 3,252 encounters with an unclear discharge description.

### Table cohort_flow

Encounter counts, patient counts and removed encounters at each stage. Read Cleaned, Eligible and Cohort in order.

[Download the complete CSV](assets/tables/eda/cohort_flow.csv)

| &lt;30 | &gt;30 | NO | encounters | patients | removed | stage |
| --- | --- | --- | --- | --- | --- | --- |
| 11357 | 35545 | 54864 | 101766 | 71518 | 0 | Cleaned (same rows as raw) |
| 11314 | 35502 | 52527 | 99343 | 69990 | 2423 | Eligible |
| 6285 | 22226 | 41479 | 69990 | 69990 | 29353 | Cohort |

### Table discharge_patient_overlap

Patients classified by whether they have eligible encounters, excluded encounters or both. The unit is a patient.

[Download the complete CSV](assets/tables/eda/discharge_patient_overlap.csv)

| group | patients | cleaned_patients | percent_of_cleaned_patients | small_cell |
| --- | --- | --- | --- | --- |
| eligible_only | 69119 | 71518 | 96.64559970916413 | False |
| eligible_and_excluded | 871 | 71518 | 1.2178752202242793 | False |
| excluded_only | 1528 | 71518 | 2.136525070611594 | False |

### Table discharge_eligibility_profile

Age, admission type and stay length among eligible and excluded encounters. Percentages use the corresponding encounter group.

[Download the complete CSV](assets/tables/eda/discharge_eligibility_profile.csv)

<details>
<summary>Show all 62 rows and 7 columns</summary>

| group | attribute | value | encounters | group_encounters | percent_of_group | small_cell |
| --- | --- | --- | --- | --- | --- | --- |
| eligible | age | [0-10) | 160 | 99343 | 0.16105815205902782 | False |
| eligible | age | [10-20) | 690 | 99343 | 0.6945632807545574 | False |
| eligible | age | [20-30) | 1649 | 99343 | 1.6599055796583555 | False |
| eligible | age | [30-40) | 3764 | 99343 | 3.7888930271886294 | False |
| eligible | age | [40-50) | 9607 | 99343 | 9.670535417694252 | False |
| eligible | age | [50-60) | 17060 | 99343 | 17.17282546329384 | False |
| eligible | age | [60-70) | 22059 | 99343 | 22.20488610168809 | False |
| eligible | age | [70-80) | 25331 | 99343 | 25.49852531129521 | False |
| eligible | age | [80-90) | 16434 | 99343 | 16.542685443362895 | False |
| eligible | age | [90-100) | 2589 | 99343 | 2.6061222230051437 | False |
| eligible | admission_type_id | 1 | 52371 | 99343 | 52.71735300927091 | False |
| eligible | admission_type_id | 2 | 18132 | 99343 | 18.251915082089326 | False |
| eligible | admission_type_id | 3 | 18668 | 99343 | 18.79145989148707 | False |
| eligible | admission_type_id | 4 | 10 | 99343 | 0.010066134503689239 | True |
| eligible | admission_type_id | 5 | 4617 | 99343 | 4.647534300353321 | False |
| eligible | admission_type_id | 6 | 5207 | 99343 | 5.241436236070986 | False |
| eligible | admission_type_id | 7 | 18 | 99343 | 0.01811904210664063 | True |
| eligible | admission_type_id | 8 | 320 | 99343 | 0.32211630411805564 | False |
| eligible | time_in_hospital | 1 | 13824 | 99343 | 13.915424337900003 | False |
| eligible | time_in_hospital | 2 | 16891 | 99343 | 17.002707790181493 | False |
| eligible | time_in_hospital | 3 | 17432 | 99343 | 17.54728566683108 | False |
| eligible | time_in_hospital | 4 | 13684 | 99343 | 13.774498454848354 | False |
| eligible | time_in_hospital | 5 | 9749 | 99343 | 9.813474527646639 | False |
| eligible | time_in_hospital | 6 | 7355 | 99343 | 7.403641927463434 | False |
| eligible | time_in_hospital | 7 | 5696 | 99343 | 5.73367021330139 | False |
| eligible | time_in_hospital | 8 | 4271 | 99343 | 4.299246046525674 | False |
| eligible | time_in_hospital | 9 | 2879 | 99343 | 2.8980401236121316 | False |
| eligible | time_in_hospital | 10 | 2262 | 99343 | 2.2769596247345056 | False |
| eligible | time_in_hospital | 11 | 1770 | 99343 | 1.7817058071529952 | False |
| eligible | time_in_hospital | 12 | 1383 | 99343 | 1.3921464018602216 | False |
| eligible | time_in_hospital | 13 | 1152 | 99343 | 1.1596186948250002 | False |
| eligible | time_in_hospital | 14 | 995 | 99343 | 1.0015803831170793 | False |
| excluded | age | [0-10) | 1 | 2423 | 0.041271151465125874 | True |
| excluded | age | [10-20) | 1 | 2423 | 0.041271151465125874 | True |
| excluded | age | [20-30) | 8 | 2423 | 0.330169211721007 | True |
| excluded | age | [30-40) | 11 | 2423 | 0.45398266611638466 | True |
| excluded | age | [40-50) | 78 | 2423 | 3.2191498142798185 | False |
| excluded | age | [50-60) | 196 | 2423 | 8.089145687164672 | False |
| excluded | age | [60-70) | 424 | 2423 | 17.49896822121337 | False |
| excluded | age | [70-80) | 737 | 2423 | 30.41683862979777 | False |
| excluded | age | [80-90) | 763 | 2423 | 31.489888567891043 | False |
| excluded | age | [90-100) | 204 | 2423 | 8.419314898885679 | False |
| excluded | admission_type_id | 1 | 1619 | 2423 | 66.81799422203879 | False |
| excluded | admission_type_id | 2 | 348 | 2423 | 14.362360709863806 | False |
| excluded | admission_type_id | 3 | 201 | 2423 | 8.295501444490302 | False |
| excluded | admission_type_id | 5 | 168 | 2423 | 6.933553446141147 | False |
| excluded | admission_type_id | 6 | 84 | 2423 | 3.4667767230705735 | False |
| excluded | admission_type_id | 7 | 3 | 2423 | 0.12381345439537764 | True |
| excluded | time_in_hospital | 1 | 384 | 2423 | 15.848122162608338 | False |
| excluded | time_in_hospital | 2 | 333 | 2423 | 13.743293437886917 | False |
| excluded | time_in_hospital | 3 | 324 | 2423 | 13.371853074700784 | False |
| excluded | time_in_hospital | 4 | 240 | 2423 | 9.90507635163021 | False |
| excluded | time_in_hospital | 5 | 217 | 2423 | 8.955839867932315 | False |
| excluded | time_in_hospital | 6 | 184 | 2423 | 7.593891869583161 | False |
| excluded | time_in_hospital | 7 | 163 | 2423 | 6.727197688815518 | False |
| excluded | time_in_hospital | 8 | 120 | 2423 | 4.952538175815105 | False |
| excluded | time_in_hospital | 9 | 123 | 2423 | 5.076351630210483 | False |
| excluded | time_in_hospital | 10 | 80 | 2423 | 3.30169211721007 | False |
| excluded | time_in_hospital | 11 | 85 | 2423 | 3.5080478745356993 | False |
| excluded | time_in_hospital | 12 | 65 | 2423 | 2.682624845233182 | False |
| excluded | time_in_hospital | 13 | 58 | 2423 | 2.393726784977301 | False |
| excluded | time_in_hospital | 14 | 47 | 2423 | 1.9397441188609161 | False |

</details>

### Table eligible_encounters_per_patient

Distribution of eligible encounter counts per patient before a representative encounter is selected.

[Download the complete CSV](assets/tables/eda/eligible_encounters_per_patient.csv)

<details>
<summary>Show all 25 rows and 6 columns</summary>

| eligible_encounters_per_patient | patients | eligible_encounters | eligible_patients | percent_of_eligible_patients | small_cell |
| --- | --- | --- | --- | --- | --- |
| 1 | 53649 | 53649 | 69990 | 76.65237891127303 | False |
| 2 | 10218 | 20436 | 69990 | 14.599228461208744 | False |
| 3 | 3233 | 9699 | 69990 | 4.619231318759823 | False |
| 4 | 1354 | 5416 | 69990 | 1.9345620802971852 | False |
| 5 | 691 | 3455 | 69990 | 0.9872838976996714 | False |
| 6 | 338 | 2028 | 69990 | 0.48292613230461495 | False |
| 7 | 192 | 1344 | 69990 | 0.2743249035576511 | False |
| 8 | 112 | 896 | 69990 | 0.1600228604086298 | False |
| 9 | 67 | 603 | 69990 | 0.09572796113730533 | False |
| 10 | 41 | 410 | 69990 | 0.058579797113873414 | False |
| 11 | 22 | 242 | 69990 | 0.031433061865980855 | True |
| 12 | 18 | 216 | 69990 | 0.02571795970852979 | True |
| 13 | 11 | 143 | 69990 | 0.015716530932990427 | True |
| 14 | 5 | 70 | 69990 | 0.0071438776968138305 | True |
| 15 | 9 | 135 | 69990 | 0.012858979854264894 | True |
| 16 | 4 | 64 | 69990 | 0.005715102157451064 | True |
| 17 | 3 | 51 | 69990 | 0.0042863266180882984 | True |
| 18 | 7 | 126 | 69990 | 0.010001428775539363 | True |
| 19 | 2 | 38 | 69990 | 0.002857551078725532 | True |
| 20 | 6 | 120 | 69990 | 0.008572653236176597 | True |
| 21 | 1 | 21 | 69990 | 0.001428775539362766 | True |
| 22 | 2 | 44 | 69990 | 0.002857551078725532 | True |
| 23 | 3 | 69 | 69990 | 0.0042863266180882984 | True |
| 28 | 1 | 28 | 69990 | 0.001428775539362766 | True |
| 40 | 1 | 40 | 69990 | 0.001428775539362766 | True |

</details>

### Table representative_encounter_profile

Characteristics of representative and other eligible encounters among patients with multiple eligible encounters.

[Download the complete CSV](assets/tables/eda/representative_encounter_profile.csv)

<details>
<summary>Show all 63 rows and 7 columns</summary>

| group | attribute | value | encounters | group_encounters | percent_of_group | small_cell |
| --- | --- | --- | --- | --- | --- | --- |
| representative | age | [0-10) | 8 | 16341 | 0.04895661220243559 | True |
| representative | age | [10-20) | 90 | 16341 | 0.5507618872774004 | False |
| representative | age | [20-30) | 227 | 16341 | 1.38914387124411 | False |
| representative | age | [30-40) | 554 | 16341 | 3.3902453950186646 | False |
| representative | age | [40-50) | 1495 | 16341 | 9.14876690533015 | False |
| representative | age | [50-60) | 2675 | 16341 | 16.3698672051894 | False |
| representative | age | [60-70) | 3571 | 16341 | 21.85300777186219 | False |
| representative | age | [70-80) | 4466 | 16341 | 27.33002876200967 | False |
| representative | age | [80-90) | 2881 | 16341 | 17.630499969402116 | False |
| representative | age | [90-100) | 374 | 16341 | 2.288721620463864 | False |
| representative | admission_type_id | 1 | 8640 | 16341 | 52.87314117863044 | False |
| representative | admission_type_id | 2 | 2954 | 16341 | 18.077229055749342 | False |
| representative | admission_type_id | 3 | 2889 | 16341 | 17.67945658160455 | False |
| representative | admission_type_id | 4 | 1 | 16341 | 0.006119576525304449 | True |
| representative | admission_type_id | 5 | 1079 | 16341 | 6.6030230708035 | False |
| representative | admission_type_id | 6 | 764 | 16341 | 4.675356465332599 | False |
| representative | admission_type_id | 7 | 2 | 16341 | 0.012239153050608898 | True |
| representative | admission_type_id | 8 | 12 | 16341 | 0.07343491830365338 | True |
| representative | time_in_hospital | 1 | 2048 | 16341 | 12.532892723823512 | False |
| representative | time_in_hospital | 2 | 2674 | 16341 | 16.363747628664097 | False |
| representative | time_in_hospital | 3 | 2846 | 16341 | 17.41631479101646 | False |
| representative | time_in_hospital | 4 | 2282 | 16341 | 13.964873630744753 | False |
| representative | time_in_hospital | 5 | 1648 | 16341 | 10.085062113701731 | False |
| representative | time_in_hospital | 6 | 1274 | 16341 | 7.796340493237868 | False |
| representative | time_in_hospital | 7 | 1026 | 16341 | 6.278685514962365 | False |
| representative | time_in_hospital | 8 | 740 | 16341 | 4.528486628725292 | False |
| representative | time_in_hospital | 9 | 518 | 16341 | 3.1699406401077046 | False |
| representative | time_in_hospital | 10 | 405 | 16341 | 2.478428492748302 | False |
| representative | time_in_hospital | 11 | 285 | 16341 | 1.744079309711768 | False |
| representative | time_in_hospital | 12 | 249 | 16341 | 1.5237745548008077 | False |
| representative | time_in_hospital | 13 | 178 | 16341 | 1.0892846215041918 | False |
| representative | time_in_hospital | 14 | 168 | 16341 | 1.0280888562511474 | False |
| other_eligible | age | [0-10) | 7 | 29353 | 0.023847647599904608 | True |
| other_eligible | age | [10-20) | 156 | 29353 | 0.5314618607978742 | False |
| other_eligible | age | [20-30) | 528 | 29353 | 1.7987939903928047 | False |
| other_eligible | age | [30-40) | 1072 | 29353 | 3.652096889585392 | False |
| other_eligible | age | [40-50) | 2779 | 29353 | 9.46751609716213 | False |
| other_eligible | age | [50-60) | 4709 | 29353 | 16.04265322113583 | False |
| other_eligible | age | [60-70) | 6370 | 29353 | 21.701359315913194 | False |
| other_eligible | age | [70-80) | 7580 | 29353 | 25.823595543896705 | False |
| other_eligible | age | [80-90) | 5324 | 29353 | 18.137839403127447 | False |
| other_eligible | age | [90-100) | 828 | 29353 | 2.8208360303887168 | False |
| other_eligible | admission_type_id | 1 | 16891 | 29353 | 57.544373658569825 | False |
| other_eligible | admission_type_id | 2 | 5329 | 29353 | 18.15487343712738 | False |
| other_eligible | admission_type_id | 3 | 4881 | 29353 | 16.628623990733484 | False |
| other_eligible | admission_type_id | 4 | 1 | 29353 | 0.003406806799986373 | True |
| other_eligible | admission_type_id | 5 | 1531 | 29353 | 5.215821210779136 | False |
| other_eligible | admission_type_id | 6 | 691 | 29353 | 2.354103498790584 | False |
| other_eligible | admission_type_id | 8 | 29 | 29353 | 0.09879739719960481 | True |
| other_eligible | time_in_hospital | 1 | 3354 | 29353 | 11.426430007154295 | False |
| other_eligible | time_in_hospital | 2 | 4708 | 29353 | 16.039246414335842 | False |
| other_eligible | time_in_hospital | 3 | 4939 | 29353 | 16.826218785132696 | False |
| other_eligible | time_in_hospital | 4 | 4261 | 29353 | 14.516403774741935 | False |
| other_eligible | time_in_hospital | 5 | 3050 | 29353 | 10.390760739958436 | False |
| other_eligible | time_in_hospital | 6 | 2305 | 29353 | 7.852689673968589 | False |
| other_eligible | time_in_hospital | 7 | 1793 | 29353 | 6.1084045923755665 | False |
| other_eligible | time_in_hospital | 8 | 1428 | 29353 | 4.86492011038054 | False |
| other_eligible | time_in_hospital | 9 | 968 | 29353 | 3.297788982386809 | False |
| other_eligible | time_in_hospital | 10 | 755 | 29353 | 2.5721391339897113 | False |
| other_eligible | time_in_hospital | 11 | 581 | 29353 | 1.9793547507920826 | False |
| other_eligible | time_in_hospital | 12 | 467 | 29353 | 1.590978775593636 | False |
| other_eligible | time_in_hospital | 13 | 391 | 29353 | 1.3320614587946717 | False |
| other_eligible | time_in_hospital | 14 | 353 | 29353 | 1.2026028003951896 | False |

</details>

## Fields and admission codes

The management table contains 35 columns. Encounter and patient identifiers support reconciliation, 32 columns are predictors, and `readmitted` preserves the source outcome. There are eight numeric and 24 nominal predictors. Admission codes are nominal even though their labels contain digits.

The data dictionary describes each field, its unit and the period it represents. The source-feature decisions describe removed fields and the three ICD-9 fields replaced by diagnosis groups.

Admission type and admission source use separate sections of the reference mapping. `NULL` is a supplied but unclear description. `Unmapped code` denotes a code absent from the lookup.

### Table column_dictionary

All 35 fields in order, including role, source, meaning and period.

[Download the complete CSV](assets/tables/eda/column_dictionary.csv)

<details>
<summary>Show all 35 rows and 8 columns</summary>

| column | role | logical_type | source_column | meaning | period | unit_or_domain | notes |
| --- | --- | --- | --- | --- | --- | --- | --- |
| encounter_id | identifier | identifier | encounter_id | Encounter identifier | Encounter record | Identifier | Used for integrity checks. |
| patient_nbr | identifier | identifier | patient_nbr | Patient identifier | Patient record | Identifier | One row per patient in this cohort. |
| race | predictor | nominal | race | Recorded race category | Patient record | Source category | An empty field means the category is unavailable. |
| gender | predictor | nominal | gender | Recorded gender category | Patient record | Source category | Source Unknown/Invalid was converted to an empty field. |
| age | predictor | nominal | age | Recorded age band | Patient record | Ten-year bands | The dataset provides age ranges. |
| admission_type_id | predictor | nominal | admission_type_id | Type of admission | At admission | Source code | See the Admission Type lookup. |
| admission_source_id | predictor | nominal | admission_source_id | Origin of admission | At admission | Source code | See the Admission Source lookup. |
| time_in_hospital | predictor | numeric | time_in_hospital | Length of stay from admission to discharge | During the representative encounter | Days | Availability at the intended prediction point is unverified. |
| num_lab_procedures | predictor | numeric | num_lab_procedures | Laboratory tests performed | During the representative encounter | Test count | Availability at the intended prediction point is unverified. |
| num_procedures | predictor | numeric | num_procedures | Procedures excluding laboratory tests | During the representative encounter | Procedure count | Availability at the intended prediction point is unverified. |
| num_medications | predictor | numeric | num_medications | Distinct medications administered, counted by generic name | During the representative encounter | Medication count | Availability at the intended prediction point is unverified. |
| number_outpatient | predictor | numeric | number_outpatient | Recorded outpatient visits | Year before the representative encounter | Visit count | Zero is a recorded count. |
| number_emergency | predictor | numeric | number_emergency | Recorded emergency visits | Year before the representative encounter | Visit count | Zero is a recorded count. |
| number_inpatient | predictor | numeric | number_inpatient | Recorded inpatient visits | Year before the representative encounter | Visit count | Zero is a recorded count. |
| number_diagnoses | predictor | numeric | number_diagnoses | Diagnoses entered in the source system | During the representative encounter | Diagnosis count | Availability at the intended prediction point is unverified. |
| max_glu_serum | predictor | nominal | max_glu_serum | Recorded serum glucose result category | During the representative encounter | Source result category | None means no result is recorded. |
| A1Cresult | predictor | nominal | A1Cresult | Recorded HbA1c result category | During the representative encounter | Source result category | None means no result is recorded. |
| metformin | predictor | nominal | metformin | Recorded prescription status for metformin | During the representative encounter | No, Steady, Up, or Down | The observed levels can differ by medication. Availability at the intended prediction point is unverified. |
| repaglinide | predictor | nominal | repaglinide | Recorded prescription status for repaglinide | During the representative encounter | No, Steady, Up, or Down | The observed levels can differ by medication. Availability at the intended prediction point is unverified. |
| nateglinide | predictor | nominal | nateglinide | Recorded prescription status for nateglinide | During the representative encounter | No, Steady, Up, or Down | The observed levels can differ by medication. Availability at the intended prediction point is unverified. |
| chlorpropamide | predictor | nominal | chlorpropamide | Recorded prescription status for chlorpropamide | During the representative encounter | No, Steady, Up, or Down | The observed levels can differ by medication. Availability at the intended prediction point is unverified. |
| glimepiride | predictor | nominal | glimepiride | Recorded prescription status for glimepiride | During the representative encounter | No, Steady, Up, or Down | The observed levels can differ by medication. Availability at the intended prediction point is unverified. |
| glipizide | predictor | nominal | glipizide | Recorded prescription status for glipizide | During the representative encounter | No, Steady, Up, or Down | The observed levels can differ by medication. Availability at the intended prediction point is unverified. |
| glyburide | predictor | nominal | glyburide | Recorded prescription status for glyburide | During the representative encounter | No, Steady, Up, or Down | The observed levels can differ by medication. Availability at the intended prediction point is unverified. |
| pioglitazone | predictor | nominal | pioglitazone | Recorded prescription status for pioglitazone | During the representative encounter | No, Steady, Up, or Down | The observed levels can differ by medication. Availability at the intended prediction point is unverified. |
| rosiglitazone | predictor | nominal | rosiglitazone | Recorded prescription status for rosiglitazone | During the representative encounter | No, Steady, Up, or Down | The observed levels can differ by medication. Availability at the intended prediction point is unverified. |
| acarbose | predictor | nominal | acarbose | Recorded prescription status for acarbose | During the representative encounter | No, Steady, Up, or Down | The observed levels can differ by medication. Availability at the intended prediction point is unverified. |
| insulin | predictor | nominal | insulin | Recorded prescription status for insulin | During the representative encounter | No, Steady, Up, or Down | The observed levels can differ by medication. Availability at the intended prediction point is unverified. |
| glyburide-metformin | predictor | nominal | glyburide-metformin | Recorded prescription status for glyburide-metformin | During the representative encounter | No, Steady, Up, or Down | The observed levels can differ by medication. Availability at the intended prediction point is unverified. |
| change | predictor | nominal | change | Recorded change in diabetes medication | During the representative encounter | Ch or No | Source summary field. Availability at the intended prediction point is unverified. |
| diabetesMed | predictor | nominal | diabetesMed | Whether a diabetes medication was prescribed | During the representative encounter | Yes or No | Source summary field. Availability at the intended prediction point is unverified. |
| diag_1_group | predictor | nominal | diag_1 | ICD-9 group for the primary diagnosis | During the representative encounter | Fixed ICD-9 group | Missing indicates an empty source code. Unmapped indicates an unsupported code. |
| diag_2_group | predictor | nominal | diag_2 | ICD-9 group for the secondary diagnosis | During the representative encounter | Fixed ICD-9 group | Missing indicates an empty source code. Unmapped indicates an unsupported code. |
| diag_3_group | predictor | nominal | diag_3 | ICD-9 group for the additional secondary diagnosis | During the representative encounter | Fixed ICD-9 group | Missing indicates an empty source code. Unmapped indicates an unsupported code. |
| readmitted | target | target | readmitted | Recorded readmission status | After discharge | NO, &lt;30, or &gt;30 | The source provides categories and records no exact interval. |

</details>

### Table source_feature_decisions

Eighteen decisions for removed source columns or replaced diagnosis fields.

[Download the complete CSV](assets/tables/eda/source_feature_decisions.csv)

<details>
<summary>Show all 18 rows and 5 columns</summary>

| column | action | input_stage | output_column | reason |
| --- | --- | --- | --- | --- |
| weight | drop_source | grouped_cohort | — | 96.05% empty in the reference Train profile. |
| discharge_disposition_id | drop_source | grouped_cohort | — | Used for cohort eligibility. Availability at prediction time is unverified. |
| payer_code | drop_source | grouped_cohort | — | 43.59% empty in the reference Train profile. |
| medical_specialty | drop_source | grouped_cohort | — | 47.96% empty and many categories in the reference Train profile. |
| acetohexamide | drop_source | grouped_cohort | — | 1 observations other than No in the reference Train profile. |
| tolbutamide | drop_source | grouped_cohort | — | 12 observations other than No in the reference Train profile. |
| miglitol | drop_source | grouped_cohort | — | 13 observations other than No in the reference Train profile. |
| troglitazone | drop_source | grouped_cohort | — | Constant No in the reference Train profile. |
| tolazamide | drop_source | grouped_cohort | — | 18 observations other than No in the reference Train profile. |
| examide | drop_source | grouped_cohort | — | Constant No in the reference Train profile. |
| citoglipton | drop_source | grouped_cohort | — | Constant No in the reference Train profile. |
| glipizide-metformin | drop_source | grouped_cohort | — | 4 observations other than No in the reference Train profile. |
| glimepiride-pioglitazone | drop_source | grouped_cohort | — | Constant No in the reference Train profile. |
| metformin-rosiglitazone | drop_source | grouped_cohort | — | 2 observations other than No in the reference Train profile. |
| metformin-pioglitazone | drop_source | grouped_cohort | — | 1 observations other than No in the reference Train profile. |
| diag_1 | replaced_diagnosis | cohort | diag_1_group | Replaced by the fixed ICD-9 grouping. |
| diag_2 | replaced_diagnosis | cohort | diag_2_group | Replaced by the fixed ICD-9 grouping. |
| diag_3 | replaced_diagnosis | cohort | diag_3_group | Replaced by the fixed ICD-9 grouping. |

</details>

### Table admission_lookup

Code descriptions and whether each code occurs in the cohort.

[Download the complete CSV](assets/tables/eda/admission_lookup.csv)

<details>
<summary>Show all 33 rows and 5 columns</summary>

| column | code | description | lookup_status | observed |
| --- | --- | --- | --- | --- |
| admission_type_id | 1 | Emergency | Mapped | True |
| admission_type_id | 2 | Urgent | Mapped | True |
| admission_type_id | 3 | Elective | Mapped | True |
| admission_type_id | 4 | Newborn | Mapped | True |
| admission_type_id | 5 | Not Available | Unclear description | True |
| admission_type_id | 6 | NULL | Unclear description | True |
| admission_type_id | 7 | Trauma Center | Mapped | True |
| admission_type_id | 8 | Not Mapped | Unclear description | True |
| admission_source_id | 1 | Physician Referral | Mapped | True |
| admission_source_id | 2 | Clinic Referral | Mapped | True |
| admission_source_id | 3 | HMO Referral | Mapped | True |
| admission_source_id | 4 | Transfer from a hospital | Mapped | True |
| admission_source_id | 5 | Transfer from a Skilled Nursing Facility (SNF) | Mapped | True |
| admission_source_id | 6 | Transfer from another health care facility | Mapped | True |
| admission_source_id | 7 | Emergency Room | Mapped | True |
| admission_source_id | 8 | Court/Law Enforcement | Mapped | True |
| admission_source_id | 9 | Not Available | Unclear description | True |
| admission_source_id | 10 | Transfer from critial access hospital | Mapped | True |
| admission_source_id | 11 | Normal Delivery | Mapped | True |
| admission_source_id | 12 | Premature Delivery | Mapped | False |
| admission_source_id | 13 | Sick Baby | Mapped | True |
| admission_source_id | 14 | Extramural Birth | Mapped | True |
| admission_source_id | 15 | Not Available | Unclear description | False |
| admission_source_id | 17 | NULL | Unclear description | True |
| admission_source_id | 18 | Transfer From Another Home Health Agency | Mapped | False |
| admission_source_id | 19 | Readmission to Same Home Health Agency | Mapped | False |
| admission_source_id | 20 | Not Mapped | Unclear description | True |
| admission_source_id | 21 | Unknown/Invalid | Unclear description | False |
| admission_source_id | 22 | Transfer from hospital inpt/same fac reslt in a sep claim | Mapped | True |
| admission_source_id | 23 | Born inside this hospital | Mapped | False |
| admission_source_id | 24 | Born outside this hospital | Mapped | False |
| admission_source_id | 25 | Transfer from Ambulatory Surgery Center | Mapped | True |
| admission_source_id | 26 | Transfer from Hospice | Mapped | False |

</details>

### Table admission_descriptions

Patient counts by admission type and source. Percentages use the full cohort.

[Download the complete CSV](assets/tables/eda/admission_descriptions.csv)

<details>
<summary>Show all 25 rows and 8 columns</summary>

| column | code | description | lookup_status | patients | cohort_size | percent | is_rare_level |
| --- | --- | --- | --- | --- | --- | --- | --- |
| admission_type_id | 1 | Emergency | Mapped | 35480 | 69990 | 50.692956136590944 | False |
| admission_type_id | 2 | Urgent | Mapped | 12803 | 69990 | 18.292613230461495 | False |
| admission_type_id | 3 | Elective | Mapped | 13787 | 69990 | 19.698528361194455 | False |
| admission_type_id | 4 | Newborn | Mapped | 9 | 69990 | 0.012858979854264894 | True |
| admission_type_id | 5 | Not Available | Unclear description | 3086 | 69990 | 4.4092013144734965 | False |
| admission_type_id | 6 | NULL | Unclear description | 4516 | 69990 | 6.452350335762252 | False |
| admission_type_id | 7 | Trauma Center | Mapped | 18 | 69990 | 0.02571795970852979 | True |
| admission_type_id | 8 | Not Mapped | Unclear description | 291 | 69990 | 0.41577368195456493 | True |
| admission_source_id | 1 | Physician Referral | Mapped | 21749 | 69990 | 31.0744392056008 | False |
| admission_source_id | 2 | Clinic Referral | Mapped | 908 | 69990 | 1.2973281897413915 | False |
| admission_source_id | 3 | HMO Referral | Mapped | 136 | 69990 | 0.19431347335333618 | True |
| admission_source_id | 4 | Transfer from a hospital | Mapped | 2530 | 69990 | 3.6148021145877984 | False |
| admission_source_id | 5 | Transfer from a Skilled Nursing Facility (SNF) | Mapped | 512 | 69990 | 0.7315330761537362 | True |
| admission_source_id | 6 | Transfer from another health care facility | Mapped | 1785 | 69990 | 2.5503643377625376 | False |
| admission_source_id | 7 | Emergency Room | Mapped | 37273 | 69990 | 53.25475067866838 | False |
| admission_source_id | 8 | Court/Law Enforcement | Mapped | 11 | 69990 | 0.015716530932990427 | True |
| admission_source_id | 9 | Not Available | Unclear description | 95 | 69990 | 0.13573367623946278 | True |
| admission_source_id | 10 | Transfer from critial access hospital | Mapped | 7 | 69990 | 0.010001428775539363 | True |
| admission_source_id | 11 | Normal Delivery | Mapped | 1 | 69990 | 0.001428775539362766 | True |
| admission_source_id | 13 | Sick Baby | Mapped | 1 | 69990 | 0.001428775539362766 | True |
| admission_source_id | 14 | Extramural Birth | Mapped | 2 | 69990 | 0.002857551078725532 | True |
| admission_source_id | 17 | NULL | Unclear description | 4821 | 69990 | 6.888126875267895 | False |
| admission_source_id | 20 | Not Mapped | Unclear description | 153 | 69990 | 0.2186026575225032 | True |
| admission_source_id | 22 | Transfer from hospital inpt/same fac reslt in a sep claim | Mapped | 4 | 69990 | 0.005715102157451064 | True |
| admission_source_id | 25 | Transfer from Ambulatory Surgery Center | Mapped | 2 | 69990 | 0.002857551078725532 | True |

</details>

### Figure admission_distributions

![The distribution of admission type and source codes. Refer to admission_descriptions for the corresponding labels.](assets/figures/eda/admission_distributions.png)

The distribution of admission type and source codes. Refer to admission_descriptions for the corresponding labels.

## Completeness and special values

There are 1,922 empty fields across 1,920 patients. The two columns with empty fields are `race`, with 1,919, and `gender`, with three. The number of empty fields differs from the number of affected patients because a patient can have more than one empty field.

The laboratory value `None` means that no result is recorded. The diagnosis groups `Missing` and `Unmapped` have different meanings and are reported separately.

Neither HbA1c nor glucose has a recorded result for 54,041/69,990 patients (77.21%). When the levels of HbA1c are described, the denominator is the 12,846 patients with a recorded HbA1c result. For glucose, it is the 3,349 patients with a recorded glucose result. The field does not establish whether a test was performed.

### Table missing_summary

Empty fields per column and their percentage of the 69,990-patient cohort.

[Download the complete CSV](assets/tables/eda/missing_summary.csv)

<details>
<summary>Show all 35 rows and 5 columns</summary>

| column | empty_fields | nonempty_fields | cohort_size | empty_percent |
| --- | --- | --- | --- | --- |
| encounter_id | 0 | 69990 | 69990 | 0.0 |
| patient_nbr | 0 | 69990 | 69990 | 0.0 |
| race | 1919 | 68071 | 69990 | 2.741820260037148 |
| gender | 3 | 69987 | 69990 | 0.0042863266180882984 |
| age | 0 | 69990 | 69990 | 0.0 |
| admission_type_id | 0 | 69990 | 69990 | 0.0 |
| admission_source_id | 0 | 69990 | 69990 | 0.0 |
| time_in_hospital | 0 | 69990 | 69990 | 0.0 |
| num_lab_procedures | 0 | 69990 | 69990 | 0.0 |
| num_procedures | 0 | 69990 | 69990 | 0.0 |
| num_medications | 0 | 69990 | 69990 | 0.0 |
| number_outpatient | 0 | 69990 | 69990 | 0.0 |
| number_emergency | 0 | 69990 | 69990 | 0.0 |
| number_inpatient | 0 | 69990 | 69990 | 0.0 |
| number_diagnoses | 0 | 69990 | 69990 | 0.0 |
| max_glu_serum | 0 | 69990 | 69990 | 0.0 |
| A1Cresult | 0 | 69990 | 69990 | 0.0 |
| metformin | 0 | 69990 | 69990 | 0.0 |
| repaglinide | 0 | 69990 | 69990 | 0.0 |
| nateglinide | 0 | 69990 | 69990 | 0.0 |
| chlorpropamide | 0 | 69990 | 69990 | 0.0 |
| glimepiride | 0 | 69990 | 69990 | 0.0 |
| glipizide | 0 | 69990 | 69990 | 0.0 |
| glyburide | 0 | 69990 | 69990 | 0.0 |
| pioglitazone | 0 | 69990 | 69990 | 0.0 |
| rosiglitazone | 0 | 69990 | 69990 | 0.0 |
| acarbose | 0 | 69990 | 69990 | 0.0 |
| insulin | 0 | 69990 | 69990 | 0.0 |
| glyburide-metformin | 0 | 69990 | 69990 | 0.0 |
| change | 0 | 69990 | 69990 | 0.0 |
| diabetesMed | 0 | 69990 | 69990 | 0.0 |
| diag_1_group | 0 | 69990 | 69990 | 0.0 |
| diag_2_group | 0 | 69990 | 69990 | 0.0 |
| diag_3_group | 0 | 69990 | 69990 | 0.0 |
| readmitted | 0 | 69990 | 69990 | 0.0 |

</details>

### Table missing_patterns

Patients by combination of empty fields, including overlap across columns.

[Download the complete CSV](assets/tables/eda/missing_patterns.csv)

| pattern | empty_fields_per_patient | patients | cohort_size | percent |
| --- | --- | --- | --- | --- |
| No empty fields | 0 | 68070 | 69990 | 97.25675096442349 |
| gender | 1 | 1 | 69990 | 0.001428775539362766 |
| race | 1 | 1917 | 69990 | 2.7389627089584225 |
| race + gender | 2 | 2 | 69990 | 0.002857551078725532 |

### Table special_values

Special source categories, including None, Missing and Unmapped, distinct from empty fields.

[Download the complete CSV](assets/tables/eda/special_values.csv)

<details>
<summary>Show all 16 rows and 5 columns</summary>

| column | category | patients | cohort_size | percent |
| --- | --- | --- | --- | --- |
| A1Cresult | None | 57144 | 69990 | 81.6459494213459 |
| A1Cresult | Recorded result | 12846 | 69990 | 18.354050578654093 |
| max_glu_serum | None | 66641 | 69990 | 95.2150307186741 |
| max_glu_serum | Recorded result | 3349 | 69990 | 4.784969281325903 |
| diag_1_group | Missing | 10 | 69990 | 0.014287755393627661 |
| diag_1_group | Unmapped | 0 | 69990 | 0.0 |
| diag_2_group | Missing | 293 | 69990 | 0.4186312330332905 |
| diag_2_group | Unmapped | 0 | 69990 | 0.0 |
| diag_3_group | Missing | 1224 | 69990 | 1.7488212601800257 |
| diag_3_group | Unmapped | 0 | 69990 | 0.0 |
| admission_type_id | Mapped | 62097 | 69990 | 88.72267466780968 |
| admission_type_id | Unclear description | 7893 | 69990 | 11.277325332190314 |
| admission_type_id | Unmapped code | 0 | 69990 | 0.0 |
| admission_source_id | Mapped | 64921 | 69990 | 92.75753679097014 |
| admission_source_id | Unclear description | 5069 | 69990 | 7.242463209029862 |
| admission_source_id | Unmapped code | 0 | 69990 | 0.0 |

</details>

### Table lab_recording_patterns

The four combinations of recorded HbA1c and glucose results.

[Download the complete CSV](assets/tables/eda/lab_recording_patterns.csv)

| a1c_result_recorded | glucose_result_recorded | patients | cohort_size | percent |
| --- | --- | --- | --- | --- |
| True | True | 246 | 69990 | 0.35147878268324045 |
| True | False | 12600 | 69990 | 18.00257179597085 |
| False | True | 3103 | 69990 | 4.433490498642663 |
| False | False | 54041 | 69990 | 77.21245892270325 |

### Table laboratory_results

Counts by result level and the denominator of recorded results for each test.

[Download the complete CSV](assets/tables/eda/laboratory_results.csv)

| column | value | patients | cohort_size | percent | result_recorded | patients_with_result | recorded_percent_of_cohort | percent_of_recorded |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| max_glu_serum | Norm | 1701 | 69990 | 2.430347192456065 | True | 3349 | 4.784969281325903 | 50.79128097939684 |
| max_glu_serum | &gt;200 | 936 | 69990 | 1.337333904843549 | True | 3349 | 4.784969281325903 | 27.948641385488205 |
| max_glu_serum | &gt;300 | 712 | 69990 | 1.0172881840262895 | True | 3349 | 4.784969281325903 | 21.26007763511496 |
| max_glu_serum | None | 66641 | 69990 | 95.2150307186741 | False | 3349 | 4.784969281325903 | — |
| A1Cresult | Norm | 3741 | 69990 | 5.345049292756108 | True | 12846 | 18.354050578654093 | 29.12190565156469 |
| A1Cresult | &gt;7 | 2866 | 69990 | 4.094870695813688 | True | 12846 | 18.354050578654093 | 22.310446831698584 |
| A1Cresult | &gt;8 | 6239 | 69990 | 8.914130590084298 | True | 12846 | 18.354050578654093 | 48.56764751673673 |
| A1Cresult | None | 57144 | 69990 | 81.6459494213459 | False | 12846 | 18.354050578654093 | — |

### Figure laboratory_result_distributions

![The first panel shows coverage in the cohort. The other panels show result levels within each test and use different denominators.](assets/figures/eda/laboratory_result_distributions.png)

The first panel shows coverage in the cohort. The other panels show result levels within each test and use different denominators.

## Demographics and admission context

The nominal tables describe the composition of the cohort, including rare levels and empty fields. Age is recorded in bands rather than as an exact age.

Among 35,480 Emergency admissions, 31,456 have Emergency Room as the source, or 88.66%. This percentage uses Emergency admissions as its denominator. The type–source matrix uses the corresponding admission type for each row.

Small age and admission-code groups remain visible in the complete tables. Their percentages should be read alongside the patient counts. An unclear code description does not establish a clinical meaning for that code.

### Table nominal_profile

For each nominal column, the number of observed levels, dominant level and rare levels.

[Download the complete CSV](assets/tables/eda/nominal_profile.csv)

<details>
<summary>Show all 24 rows and 6 columns</summary>

| column | observed_nonempty_levels | dominant_level | dominant_patients | dominant_percent_of_cohort | rare_nonempty_levels |
| --- | --- | --- | --- | --- | --- |
| race | 5 | Caucasian | 52305 | 74.73210458636949 | 1 |
| gender | 2 | Female | 37239 | 53.20617231033005 | 0 |
| age | 10 | [70-80) | 17751 | 25.362194599228463 | 2 |
| admission_type_id | 8 | 1 | 35480 | 50.692956136590944 | 3 |
| admission_source_id | 17 | 7 | 37273 | 53.25475067866838 | 11 |
| max_glu_serum | 4 | None | 66641 | 95.2150307186741 | 0 |
| A1Cresult | 4 | None | 57144 | 81.6459494213459 | 0 |
| metformin | 4 | No | 55085 | 78.70410058579797 | 1 |
| repaglinide | 4 | No | 69073 | 98.68981283040435 | 2 |
| nateglinide | 4 | No | 69499 | 99.29847121017288 | 3 |
| chlorpropamide | 4 | No | 69919 | 99.89855693670525 | 3 |
| glimepiride | 4 | No | 66292 | 94.7163880554365 | 2 |
| glipizide | 4 | No | 60980 | 87.12673239034147 | 2 |
| glyburide | 4 | No | 62214 | 88.88984140591513 | 2 |
| pioglitazone | 4 | No | 64724 | 92.47606800971568 | 2 |
| rosiglitazone | 4 | No | 65329 | 93.34047721103015 | 2 |
| acarbose | 3 | No | 69790 | 99.71424489212745 | 2 |
| insulin | 4 | No | 34268 | 48.96128018288327 | 0 |
| glyburide-metformin | 4 | No | 69494 | 99.29132733247607 | 3 |
| change | 2 | No | 38493 | 54.99785683669096 | 0 |
| diabetesMed | 2 | Yes | 53304 | 76.15945135019288 | 0 |
| diag_1_group | 12 | Circulatory | 21390 | 30.56150878696957 | 2 |
| diag_2_group | 12 | Circulatory | 22084 | 31.553079011287327 | 2 |
| diag_3_group | 12 | Circulatory | 20867 | 29.81425917988284 | 0 |

</details>

### Table nominal_frequency

Counts and percentages for every level of every nominal field. Each patient contributes to each field, so totals across fields overlap.

[Download the complete CSV](assets/tables/eda/nominal_frequency.csv)

<details>
<summary>Show all 139 rows and 7 columns</summary>

| column | value | patients | cohort_size | percent | is_empty_field | is_rare_level |
| --- | --- | --- | --- | --- | --- | --- |
| race | Caucasian | 52305 | 69990 | 74.73210458636949 | False | False |
| race | AfricanAmerican | 12627 | 69990 | 18.041148735533646 | False | False |
| race | Hispanic | 1501 | 69990 | 2.144592084583512 | False | False |
| race | Other | 1150 | 69990 | 1.643091870267181 | False | False |
| race | Asian | 488 | 69990 | 0.6972424632090298 | False | True |
| race | — | 1919 | 69990 | 2.741820260037148 | True | False |
| gender | Female | 37239 | 69990 | 53.20617231033005 | False | False |
| gender | Male | 32748 | 69990 | 46.78954136305187 | False | False |
| gender | — | 3 | 69990 | 0.0042863266180882984 | True | False |
| age | [0-10) | 153 | 69990 | 0.2186026575225032 | False | True |
| age | [10-20) | 534 | 69990 | 0.7629661380197171 | False | True |
| age | [20-30) | 1121 | 69990 | 1.6016573796256608 | False | False |
| age | [30-40) | 2692 | 69990 | 3.846263751964566 | False | False |
| age | [40-50) | 6828 | 69990 | 9.755679382768967 | False | False |
| age | [50-60) | 12351 | 69990 | 17.646806686669525 | False | False |
| age | [60-70) | 15689 | 69990 | 22.416059437062437 | False | False |
| age | [70-80) | 17751 | 69990 | 25.362194599228463 | False | False |
| age | [80-90) | 11110 | 69990 | 15.873696242320332 | False | False |
| age | [90-100) | 1761 | 69990 | 2.516073724817831 | False | False |
| admission_type_id | 1 | 35480 | 69990 | 50.692956136590944 | False | False |
| admission_type_id | 2 | 12803 | 69990 | 18.292613230461495 | False | False |
| admission_type_id | 3 | 13787 | 69990 | 19.698528361194455 | False | False |
| admission_type_id | 4 | 9 | 69990 | 0.012858979854264894 | False | True |
| admission_type_id | 5 | 3086 | 69990 | 4.4092013144734965 | False | False |
| admission_type_id | 6 | 4516 | 69990 | 6.452350335762252 | False | False |
| admission_type_id | 7 | 18 | 69990 | 0.02571795970852979 | False | True |
| admission_type_id | 8 | 291 | 69990 | 0.41577368195456493 | False | True |
| admission_source_id | 1 | 21749 | 69990 | 31.0744392056008 | False | False |
| admission_source_id | 2 | 908 | 69990 | 1.2973281897413915 | False | False |
| admission_source_id | 3 | 136 | 69990 | 0.19431347335333618 | False | True |
| admission_source_id | 4 | 2530 | 69990 | 3.6148021145877984 | False | False |
| admission_source_id | 5 | 512 | 69990 | 0.7315330761537362 | False | True |
| admission_source_id | 6 | 1785 | 69990 | 2.5503643377625376 | False | False |
| admission_source_id | 7 | 37273 | 69990 | 53.25475067866838 | False | False |
| admission_source_id | 8 | 11 | 69990 | 0.015716530932990427 | False | True |
| admission_source_id | 9 | 95 | 69990 | 0.13573367623946278 | False | True |
| admission_source_id | 10 | 7 | 69990 | 0.010001428775539363 | False | True |
| admission_source_id | 11 | 1 | 69990 | 0.001428775539362766 | False | True |
| admission_source_id | 13 | 1 | 69990 | 0.001428775539362766 | False | True |
| admission_source_id | 14 | 2 | 69990 | 0.002857551078725532 | False | True |
| admission_source_id | 17 | 4821 | 69990 | 6.888126875267895 | False | False |
| admission_source_id | 20 | 153 | 69990 | 0.2186026575225032 | False | True |
| admission_source_id | 22 | 4 | 69990 | 0.005715102157451064 | False | True |
| admission_source_id | 25 | 2 | 69990 | 0.002857551078725532 | False | True |
| max_glu_serum | Norm | 1701 | 69990 | 2.430347192456065 | False | False |
| max_glu_serum | &gt;200 | 936 | 69990 | 1.337333904843549 | False | False |
| max_glu_serum | &gt;300 | 712 | 69990 | 1.0172881840262895 | False | False |
| max_glu_serum | None | 66641 | 69990 | 95.2150307186741 | False | False |
| A1Cresult | Norm | 3741 | 69990 | 5.345049292756108 | False | False |
| A1Cresult | &gt;7 | 2866 | 69990 | 4.094870695813688 | False | False |
| A1Cresult | &gt;8 | 6239 | 69990 | 8.914130590084298 | False | False |
| A1Cresult | None | 57144 | 69990 | 81.6459494213459 | False | False |
| metformin | No | 55085 | 69990 | 78.70410058579797 | False | False |
| metformin | Steady | 13636 | 69990 | 19.48278325475068 | False | False |
| metformin | Up | 834 | 69990 | 1.1915987998285469 | False | False |
| metformin | Down | 435 | 69990 | 0.6215173596228033 | False | True |
| repaglinide | No | 69073 | 69990 | 98.68981283040435 | False | False |
| repaglinide | Steady | 818 | 69990 | 1.1687383911987428 | False | False |
| repaglinide | Up | 71 | 69990 | 0.1014430632947564 | False | True |
| repaglinide | Down | 28 | 69990 | 0.04000571510215745 | False | True |
| nateglinide | No | 69499 | 69990 | 99.29847121017288 | False | False |
| nateglinide | Steady | 467 | 69990 | 0.6672381768824118 | False | True |
| nateglinide | Up | 16 | 69990 | 0.022860408629804256 | False | True |
| nateglinide | Down | 8 | 69990 | 0.011430204314902128 | False | True |
| chlorpropamide | No | 69919 | 69990 | 99.89855693670525 | False | False |
| chlorpropamide | Steady | 66 | 69990 | 0.09429918559794256 | False | True |
| chlorpropamide | Up | 4 | 69990 | 0.005715102157451064 | False | True |
| chlorpropamide | Down | 1 | 69990 | 0.001428775539362766 | False | True |
| glimepiride | No | 66292 | 69990 | 94.7163880554365 | False | False |
| glimepiride | Steady | 3332 | 69990 | 4.760680097156737 | False | False |
| glimepiride | Up | 230 | 69990 | 0.3286183740534362 | False | True |
| glimepiride | Down | 136 | 69990 | 0.19431347335333618 | False | True |
| glipizide | No | 60980 | 69990 | 87.12673239034147 | False | False |
| glipizide | Steady | 8066 | 69990 | 11.52450350050007 | False | False |
| glipizide | Up | 573 | 69990 | 0.818688384054865 | False | True |
| glipizide | Down | 371 | 69990 | 0.5300757251035862 | False | True |
| glyburide | No | 62214 | 69990 | 88.88984140591513 | False | False |
| glyburide | Steady | 6745 | 69990 | 9.637091013001857 | False | False |
| glyburide | Up | 613 | 69990 | 0.8758394056293757 | False | True |
| glyburide | Down | 418 | 69990 | 0.5972281754536363 | False | True |
| pioglitazone | No | 64724 | 69990 | 92.47606800971568 | False | False |
| pioglitazone | Steady | 5007 | 69990 | 7.15387912558937 | False | False |
| pioglitazone | Up | 178 | 69990 | 0.2543220460065724 | False | True |
| pioglitazone | Down | 81 | 69990 | 0.11573081868838406 | False | True |
| rosiglitazone | No | 65329 | 69990 | 93.34047721103015 | False | False |
| rosiglitazone | Steady | 4455 | 69990 | 6.365195027861123 | False | False |
| rosiglitazone | Up | 132 | 69990 | 0.18859837119588513 | False | True |
| rosiglitazone | Down | 74 | 69990 | 0.1057293899128447 | False | True |
| acarbose | No | 69790 | 69990 | 99.71424489212745 | False | False |
| acarbose | Steady | 190 | 69990 | 0.27146735247892556 | False | True |
| acarbose | Up | 10 | 69990 | 0.014287755393627661 | False | True |
| insulin | No | 34268 | 69990 | 48.96128018288327 | False | False |
| insulin | Steady | 21621 | 69990 | 30.891555936562366 | False | False |
| insulin | Up | 6777 | 69990 | 9.682811830261466 | False | False |
| insulin | Down | 7324 | 69990 | 10.464352050292899 | False | False |
| glyburide-metformin | No | 69494 | 69990 | 99.29132733247607 | False | False |
| glyburide-metformin | Steady | 485 | 69990 | 0.6929561365909416 | False | True |
| glyburide-metformin | Up | 7 | 69990 | 0.010001428775539363 | False | True |
| glyburide-metformin | Down | 4 | 69990 | 0.005715102157451064 | False | True |
| change | No | 38493 | 69990 | 54.99785683669096 | False | False |
| change | Ch | 31497 | 69990 | 45.00214316330904 | False | False |
| diabetesMed | Yes | 53304 | 69990 | 76.15945135019288 | False | False |
| diabetesMed | No | 16686 | 69990 | 23.840548649807115 | False | False |
| diag_1_group | Diabetes | 5748 | 69990 | 8.212601800257179 | False | False |
| diag_1_group | Circulatory | 21390 | 69990 | 30.56150878696957 | False | False |
| diag_1_group | Respiratory | 9491 | 69990 | 13.560508644092014 | False | False |
| diag_1_group | Digestive | 6488 | 69990 | 9.269895699385627 | False | False |
| diag_1_group | Genitourinary | 3441 | 69990 | 4.916416630947278 | False | False |
| diag_1_group | Musculoskeletal | 4064 | 69990 | 5.806543791970282 | False | False |
| diag_1_group | Injury | 4696 | 69990 | 6.709529932847549 | False | False |
| diag_1_group | Neoplasms | 2538 | 69990 | 3.6262323189027006 | False | False |
| diag_1_group | Other_numeric | 11205 | 69990 | 16.009429918559793 | False | False |
| diag_1_group | Other_V | 918 | 69990 | 1.3116159451350193 | False | False |
| diag_1_group | Other_E | 1 | 69990 | 0.001428775539362766 | False | True |
| diag_1_group | Missing | 10 | 69990 | 0.014287755393627661 | False | True |
| diag_2_group | Diabetes | 9700 | 69990 | 13.85912273181883 | False | False |
| diag_2_group | Circulatory | 22084 | 69990 | 31.553079011287327 | False | False |
| diag_2_group | Respiratory | 6928 | 69990 | 9.898556936705244 | False | False |
| diag_2_group | Digestive | 2856 | 69990 | 4.08058294042006 | False | False |
| diag_2_group | Genitourinary | 5330 | 69990 | 7.615373624803543 | False | False |
| diag_2_group | Musculoskeletal | 1295 | 69990 | 1.8502643234747822 | False | False |
| diag_2_group | Injury | 1824 | 69990 | 2.606086583797685 | False | False |
| diag_2_group | Neoplasms | 1600 | 69990 | 2.2860408629804256 | False | False |
| diag_2_group | Other_numeric | 16293 | 69990 | 23.27903986283755 | False | False |
| diag_2_group | Other_V | 1217 | 69990 | 1.7388198314044863 | False | False |
| diag_2_group | Other_E | 570 | 69990 | 0.8144020574367766 | False | True |
| diag_2_group | Missing | 293 | 69990 | 0.4186312330332905 | False | True |
| diag_3_group | Diabetes | 12547 | 69990 | 17.926846692384625 | False | False |
| diag_3_group | Circulatory | 20867 | 69990 | 29.81425917988284 | False | False |
| diag_3_group | Respiratory | 4652 | 69990 | 6.646663809115588 | False | False |
| diag_3_group | Digestive | 2700 | 69990 | 3.8576939562794683 | False | False |
| diag_3_group | Genitourinary | 4049 | 69990 | 5.78511215887984 | False | False |
| diag_3_group | Musculoskeletal | 1368 | 69990 | 1.9545649378482641 | False | False |
| diag_3_group | Injury | 1410 | 69990 | 2.0145735105015 | False | False |
| diag_3_group | Neoplasms | 1146 | 69990 | 1.63737676810973 | False | False |
| diag_3_group | Other_numeric | 16510 | 69990 | 23.58908415487927 | False | False |
| diag_3_group | Other_V | 2586 | 69990 | 3.694813544792113 | False | False |
| diag_3_group | Other_E | 931 | 69990 | 1.3301900271467353 | False | False |
| diag_3_group | Missing | 1224 | 69990 | 1.7488212601800257 | False | False |

</details>

### Table admission_type_source

Admission sources within each admission type. type_patients is the denominator of percent_of_admission_type.

[Download the complete CSV](assets/tables/eda/admission_type_source.csv)

<details>
<summary>Show all 136 rows and 10 columns</summary>

| admission_type_code | admission_type_description | admission_type_lookup_status | admission_source_code | admission_source_description | admission_source_lookup_status | patients | type_patients | percent_of_admission_type | small_cell |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | Emergency | Mapped | 1 | Physician Referral | Mapped | 1206 | 35480 | 3.399098083427283 | False |
| 1 | Emergency | Mapped | 2 | Clinic Referral | Mapped | 195 | 35480 | 0.5496054114994363 | False |
| 1 | Emergency | Mapped | 3 | HMO Referral | Mapped | 43 | 35480 | 0.12119503945885006 | False |
| 1 | Emergency | Mapped | 4 | Transfer from a hospital | Mapped | 199 | 35480 | 0.560879368658399 | False |
| 1 | Emergency | Mapped | 5 | Transfer from a Skilled Nursing Facility (SNF) | Mapped | 358 | 35480 | 1.0090191657271703 | False |
| 1 | Emergency | Mapped | 6 | Transfer from another health care facility | Mapped | 1593 | 35480 | 4.489853438556933 | False |
| 1 | Emergency | Mapped | 7 | Emergency Room | Mapped | 31456 | 35480 | 88.65839909808342 | False |
| 1 | Emergency | Mapped | 8 | Court/Law Enforcement | Mapped | 4 | 35480 | 0.011273957158962795 | True |
| 1 | Emergency | Mapped | 9 | Not Available | Unclear description | 0 | 35480 | 0.0 | True |
| 1 | Emergency | Mapped | 10 | Transfer from critial access hospital | Mapped | 3 | 35480 | 0.008455467869222097 | True |
| 1 | Emergency | Mapped | 11 | Normal Delivery | Mapped | 1 | 35480 | 0.002818489289740699 | True |
| 1 | Emergency | Mapped | 13 | Sick Baby | Mapped | 0 | 35480 | 0.0 | True |
| 1 | Emergency | Mapped | 14 | Extramural Birth | Mapped | 1 | 35480 | 0.002818489289740699 | True |
| 1 | Emergency | Mapped | 17 | NULL | Unclear description | 407 | 35480 | 1.1471251409244645 | False |
| 1 | Emergency | Mapped | 20 | Not Mapped | Unclear description | 12 | 35480 | 0.033821871476888386 | True |
| 1 | Emergency | Mapped | 22 | Transfer from hospital inpt/same fac reslt in a sep claim | Mapped | 0 | 35480 | 0.0 | True |
| 1 | Emergency | Mapped | 25 | Transfer from Ambulatory Surgery Center | Mapped | 2 | 35480 | 0.005636978579481398 | True |
| 2 | Urgent | Mapped | 1 | Physician Referral | Mapped | 6668 | 12803 | 52.08154338826837 | False |
| 2 | Urgent | Mapped | 2 | Clinic Referral | Mapped | 392 | 12803 | 3.0617823947512304 | False |
| 2 | Urgent | Mapped | 3 | HMO Referral | Mapped | 16 | 12803 | 0.12497070998984613 | True |
| 2 | Urgent | Mapped | 4 | Transfer from a hospital | Mapped | 1521 | 12803 | 11.880028118409747 | False |
| 2 | Urgent | Mapped | 5 | Transfer from a Skilled Nursing Facility (SNF) | Mapped | 71 | 12803 | 0.5545575255799422 | False |
| 2 | Urgent | Mapped | 6 | Transfer from another health care facility | Mapped | 129 | 12803 | 1.0075763492931344 | False |
| 2 | Urgent | Mapped | 7 | Emergency Room | Mapped | 3671 | 12803 | 28.67296727329532 | False |
| 2 | Urgent | Mapped | 8 | Court/Law Enforcement | Mapped | 6 | 12803 | 0.0468640162461923 | True |
| 2 | Urgent | Mapped | 9 | Not Available | Unclear description | 93 | 12803 | 0.7263922518159807 | False |
| 2 | Urgent | Mapped | 10 | Transfer from critial access hospital | Mapped | 4 | 12803 | 0.031242677497461534 | True |
| 2 | Urgent | Mapped | 11 | Normal Delivery | Mapped | 0 | 12803 | 0.0 | True |
| 2 | Urgent | Mapped | 13 | Sick Baby | Mapped | 1 | 12803 | 0.007810669374365383 | True |
| 2 | Urgent | Mapped | 14 | Extramural Birth | Mapped | 0 | 12803 | 0.0 | True |
| 2 | Urgent | Mapped | 17 | NULL | Unclear description | 120 | 12803 | 0.9372803249238459 | False |
| 2 | Urgent | Mapped | 20 | Not Mapped | Unclear description | 111 | 12803 | 0.8669843005545576 | False |
| 2 | Urgent | Mapped | 22 | Transfer from hospital inpt/same fac reslt in a sep claim | Mapped | 0 | 12803 | 0.0 | True |
| 2 | Urgent | Mapped | 25 | Transfer from Ambulatory Surgery Center | Mapped | 0 | 12803 | 0.0 | True |
| 3 | Elective | Mapped | 1 | Physician Referral | Mapped | 11934 | 13787 | 86.55980271270037 | False |
| 3 | Elective | Mapped | 2 | Clinic Referral | Mapped | 285 | 13787 | 2.067164720388772 | False |
| 3 | Elective | Mapped | 3 | HMO Referral | Mapped | 74 | 13787 | 0.5367375063465584 | False |
| 3 | Elective | Mapped | 4 | Transfer from a hospital | Mapped | 761 | 13787 | 5.519692463915282 | False |
| 3 | Elective | Mapped | 5 | Transfer from a Skilled Nursing Facility (SNF) | Mapped | 68 | 13787 | 0.4932182490752158 | False |
| 3 | Elective | Mapped | 6 | Transfer from another health care facility | Mapped | 58 | 13787 | 0.4206861536229782 | False |
| 3 | Elective | Mapped | 7 | Emergency Room | Mapped | 557 | 13787 | 4.0400377166896355 | False |
| 3 | Elective | Mapped | 8 | Court/Law Enforcement | Mapped | 0 | 13787 | 0.0 | True |
| 3 | Elective | Mapped | 9 | Not Available | Unclear description | 2 | 13787 | 0.014506419090447522 | True |
| 3 | Elective | Mapped | 10 | Transfer from critial access hospital | Mapped | 0 | 13787 | 0.0 | True |
| 3 | Elective | Mapped | 11 | Normal Delivery | Mapped | 0 | 13787 | 0.0 | True |
| 3 | Elective | Mapped | 13 | Sick Baby | Mapped | 0 | 13787 | 0.0 | True |
| 3 | Elective | Mapped | 14 | Extramural Birth | Mapped | 0 | 13787 | 0.0 | True |
| 3 | Elective | Mapped | 17 | NULL | Unclear description | 14 | 13787 | 0.10154493363313266 | True |
| 3 | Elective | Mapped | 20 | Not Mapped | Unclear description | 30 | 13787 | 0.21759628635671285 | False |
| 3 | Elective | Mapped | 22 | Transfer from hospital inpt/same fac reslt in a sep claim | Mapped | 4 | 13787 | 0.029012838180895045 | True |
| 3 | Elective | Mapped | 25 | Transfer from Ambulatory Surgery Center | Mapped | 0 | 13787 | 0.0 | True |
| 4 | Newborn | Mapped | 1 | Physician Referral | Mapped | 2 | 9 | 22.22222222222222 | True |
| 4 | Newborn | Mapped | 2 | Clinic Referral | Mapped | 0 | 9 | 0.0 | True |
| 4 | Newborn | Mapped | 3 | HMO Referral | Mapped | 0 | 9 | 0.0 | True |
| 4 | Newborn | Mapped | 4 | Transfer from a hospital | Mapped | 4 | 9 | 44.44444444444444 | True |
| 4 | Newborn | Mapped | 5 | Transfer from a Skilled Nursing Facility (SNF) | Mapped | 0 | 9 | 0.0 | True |
| 4 | Newborn | Mapped | 6 | Transfer from another health care facility | Mapped | 0 | 9 | 0.0 | True |
| 4 | Newborn | Mapped | 7 | Emergency Room | Mapped | 2 | 9 | 22.22222222222222 | True |
| 4 | Newborn | Mapped | 8 | Court/Law Enforcement | Mapped | 0 | 9 | 0.0 | True |
| 4 | Newborn | Mapped | 9 | Not Available | Unclear description | 0 | 9 | 0.0 | True |
| 4 | Newborn | Mapped | 10 | Transfer from critial access hospital | Mapped | 0 | 9 | 0.0 | True |
| 4 | Newborn | Mapped | 11 | Normal Delivery | Mapped | 0 | 9 | 0.0 | True |
| 4 | Newborn | Mapped | 13 | Sick Baby | Mapped | 0 | 9 | 0.0 | True |
| 4 | Newborn | Mapped | 14 | Extramural Birth | Mapped | 1 | 9 | 11.11111111111111 | True |
| 4 | Newborn | Mapped | 17 | NULL | Unclear description | 0 | 9 | 0.0 | True |
| 4 | Newborn | Mapped | 20 | Not Mapped | Unclear description | 0 | 9 | 0.0 | True |
| 4 | Newborn | Mapped | 22 | Transfer from hospital inpt/same fac reslt in a sep claim | Mapped | 0 | 9 | 0.0 | True |
| 4 | Newborn | Mapped | 25 | Transfer from Ambulatory Surgery Center | Mapped | 0 | 9 | 0.0 | True |
| 5 | Not Available | Unclear description | 1 | Physician Referral | Mapped | 1225 | 3086 | 39.695398574206095 | False |
| 5 | Not Available | Unclear description | 2 | Clinic Referral | Mapped | 0 | 3086 | 0.0 | True |
| 5 | Not Available | Unclear description | 3 | HMO Referral | Mapped | 0 | 3086 | 0.0 | True |
| 5 | Not Available | Unclear description | 4 | Transfer from a hospital | Mapped | 3 | 3086 | 0.09721322099805574 | True |
| 5 | Not Available | Unclear description | 5 | Transfer from a Skilled Nursing Facility (SNF) | Mapped | 0 | 3086 | 0.0 | True |
| 5 | Not Available | Unclear description | 6 | Transfer from another health care facility | Mapped | 1 | 3086 | 0.03240440699935191 | True |
| 5 | Not Available | Unclear description | 7 | Emergency Room | Mapped | 78 | 3086 | 2.527543745949449 | False |
| 5 | Not Available | Unclear description | 8 | Court/Law Enforcement | Mapped | 0 | 3086 | 0.0 | True |
| 5 | Not Available | Unclear description | 9 | Not Available | Unclear description | 0 | 3086 | 0.0 | True |
| 5 | Not Available | Unclear description | 10 | Transfer from critial access hospital | Mapped | 0 | 3086 | 0.0 | True |
| 5 | Not Available | Unclear description | 11 | Normal Delivery | Mapped | 0 | 3086 | 0.0 | True |
| 5 | Not Available | Unclear description | 13 | Sick Baby | Mapped | 0 | 3086 | 0.0 | True |
| 5 | Not Available | Unclear description | 14 | Extramural Birth | Mapped | 0 | 3086 | 0.0 | True |
| 5 | Not Available | Unclear description | 17 | NULL | Unclear description | 1779 | 3086 | 57.64744005184705 | False |
| 5 | Not Available | Unclear description | 20 | Not Mapped | Unclear description | 0 | 3086 | 0.0 | True |
| 5 | Not Available | Unclear description | 22 | Transfer from hospital inpt/same fac reslt in a sep claim | Mapped | 0 | 3086 | 0.0 | True |
| 5 | Not Available | Unclear description | 25 | Transfer from Ambulatory Surgery Center | Mapped | 0 | 3086 | 0.0 | True |
| 6 | NULL | Unclear description | 1 | Physician Referral | Mapped | 548 | 4516 | 12.134632418069089 | False |
| 6 | NULL | Unclear description | 2 | Clinic Referral | Mapped | 22 | 4516 | 0.4871567759078831 | True |
| 6 | NULL | Unclear description | 3 | HMO Referral | Mapped | 3 | 4516 | 0.06643046944198405 | True |
| 6 | NULL | Unclear description | 4 | Transfer from a hospital | Mapped | 38 | 4516 | 0.8414526129317981 | False |
| 6 | NULL | Unclear description | 5 | Transfer from a Skilled Nursing Facility (SNF) | Mapped | 15 | 4516 | 0.33215234720992026 | True |
| 6 | NULL | Unclear description | 6 | Transfer from another health care facility | Mapped | 4 | 4516 | 0.08857395925597875 | True |
| 6 | NULL | Unclear description | 7 | Emergency Room | Mapped | 1384 | 4516 | 30.646589902568646 | False |
| 6 | NULL | Unclear description | 8 | Court/Law Enforcement | Mapped | 1 | 4516 | 0.022143489813994686 | True |
| 6 | NULL | Unclear description | 9 | Not Available | Unclear description | 0 | 4516 | 0.0 | True |
| 6 | NULL | Unclear description | 10 | Transfer from critial access hospital | Mapped | 0 | 4516 | 0.0 | True |
| 6 | NULL | Unclear description | 11 | Normal Delivery | Mapped | 0 | 4516 | 0.0 | True |
| 6 | NULL | Unclear description | 13 | Sick Baby | Mapped | 0 | 4516 | 0.0 | True |
| 6 | NULL | Unclear description | 14 | Extramural Birth | Mapped | 0 | 4516 | 0.0 | True |
| 6 | NULL | Unclear description | 17 | NULL | Unclear description | 2501 | 4516 | 55.38086802480071 | False |
| 6 | NULL | Unclear description | 20 | Not Mapped | Unclear description | 0 | 4516 | 0.0 | True |
| 6 | NULL | Unclear description | 22 | Transfer from hospital inpt/same fac reslt in a sep claim | Mapped | 0 | 4516 | 0.0 | True |
| 6 | NULL | Unclear description | 25 | Transfer from Ambulatory Surgery Center | Mapped | 0 | 4516 | 0.0 | True |
| 7 | Trauma Center | Mapped | 1 | Physician Referral | Mapped | 0 | 18 | 0.0 | True |
| 7 | Trauma Center | Mapped | 2 | Clinic Referral | Mapped | 0 | 18 | 0.0 | True |
| 7 | Trauma Center | Mapped | 3 | HMO Referral | Mapped | 0 | 18 | 0.0 | True |
| 7 | Trauma Center | Mapped | 4 | Transfer from a hospital | Mapped | 0 | 18 | 0.0 | True |
| 7 | Trauma Center | Mapped | 5 | Transfer from a Skilled Nursing Facility (SNF) | Mapped | 0 | 18 | 0.0 | True |
| 7 | Trauma Center | Mapped | 6 | Transfer from another health care facility | Mapped | 0 | 18 | 0.0 | True |
| 7 | Trauma Center | Mapped | 7 | Emergency Room | Mapped | 18 | 18 | 100.0 | True |
| 7 | Trauma Center | Mapped | 8 | Court/Law Enforcement | Mapped | 0 | 18 | 0.0 | True |
| 7 | Trauma Center | Mapped | 9 | Not Available | Unclear description | 0 | 18 | 0.0 | True |
| 7 | Trauma Center | Mapped | 10 | Transfer from critial access hospital | Mapped | 0 | 18 | 0.0 | True |
| 7 | Trauma Center | Mapped | 11 | Normal Delivery | Mapped | 0 | 18 | 0.0 | True |
| 7 | Trauma Center | Mapped | 13 | Sick Baby | Mapped | 0 | 18 | 0.0 | True |
| 7 | Trauma Center | Mapped | 14 | Extramural Birth | Mapped | 0 | 18 | 0.0 | True |
| 7 | Trauma Center | Mapped | 17 | NULL | Unclear description | 0 | 18 | 0.0 | True |
| 7 | Trauma Center | Mapped | 20 | Not Mapped | Unclear description | 0 | 18 | 0.0 | True |
| 7 | Trauma Center | Mapped | 22 | Transfer from hospital inpt/same fac reslt in a sep claim | Mapped | 0 | 18 | 0.0 | True |
| 7 | Trauma Center | Mapped | 25 | Transfer from Ambulatory Surgery Center | Mapped | 0 | 18 | 0.0 | True |
| 8 | Not Mapped | Unclear description | 1 | Physician Referral | Mapped | 166 | 291 | 57.044673539518904 | False |
| 8 | Not Mapped | Unclear description | 2 | Clinic Referral | Mapped | 14 | 291 | 4.810996563573883 | True |
| 8 | Not Mapped | Unclear description | 3 | HMO Referral | Mapped | 0 | 291 | 0.0 | True |
| 8 | Not Mapped | Unclear description | 4 | Transfer from a hospital | Mapped | 4 | 291 | 1.3745704467353952 | True |
| 8 | Not Mapped | Unclear description | 5 | Transfer from a Skilled Nursing Facility (SNF) | Mapped | 0 | 291 | 0.0 | True |
| 8 | Not Mapped | Unclear description | 6 | Transfer from another health care facility | Mapped | 0 | 291 | 0.0 | True |
| 8 | Not Mapped | Unclear description | 7 | Emergency Room | Mapped | 107 | 291 | 36.76975945017182 | False |
| 8 | Not Mapped | Unclear description | 8 | Court/Law Enforcement | Mapped | 0 | 291 | 0.0 | True |
| 8 | Not Mapped | Unclear description | 9 | Not Available | Unclear description | 0 | 291 | 0.0 | True |
| 8 | Not Mapped | Unclear description | 10 | Transfer from critial access hospital | Mapped | 0 | 291 | 0.0 | True |
| 8 | Not Mapped | Unclear description | 11 | Normal Delivery | Mapped | 0 | 291 | 0.0 | True |
| 8 | Not Mapped | Unclear description | 13 | Sick Baby | Mapped | 0 | 291 | 0.0 | True |
| 8 | Not Mapped | Unclear description | 14 | Extramural Birth | Mapped | 0 | 291 | 0.0 | True |
| 8 | Not Mapped | Unclear description | 17 | NULL | Unclear description | 0 | 291 | 0.0 | True |
| 8 | Not Mapped | Unclear description | 20 | Not Mapped | Unclear description | 0 | 291 | 0.0 | True |
| 8 | Not Mapped | Unclear description | 22 | Transfer from hospital inpt/same fac reslt in a sep claim | Mapped | 0 | 291 | 0.0 | True |
| 8 | Not Mapped | Unclear description | 25 | Transfer from Ambulatory Surgery Center | Mapped | 0 | 291 | 0.0 | True |

</details>

### Table age_by_admission

Age composition within each admission code, with small cells flagged.

[Download the complete CSV](assets/tables/eda/age_by_admission.csv)

<details>
<summary>Show all 250 rows and 9 columns</summary>

| column | code | description | lookup_status | age | patients | group_patients | percent_of_group | small_cell |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| admission_type_id | 1 | Emergency | Mapped | [0-10) | 100 | 35480 | 0.2818489289740699 | False |
| admission_type_id | 1 | Emergency | Mapped | [10-20) | 334 | 35480 | 0.9413754227733935 | False |
| admission_type_id | 1 | Emergency | Mapped | [20-30) | 585 | 35480 | 1.6488162344983088 | False |
| admission_type_id | 1 | Emergency | Mapped | [30-40) | 1398 | 35480 | 3.940248027057497 | False |
| admission_type_id | 1 | Emergency | Mapped | [40-50) | 3580 | 35480 | 10.090191657271703 | False |
| admission_type_id | 1 | Emergency | Mapped | [50-60) | 6096 | 35480 | 17.1815107102593 | False |
| admission_type_id | 1 | Emergency | Mapped | [60-70) | 7318 | 35480 | 20.625704622322434 | False |
| admission_type_id | 1 | Emergency | Mapped | [70-80) | 8709 | 35480 | 24.54622322435175 | False |
| admission_type_id | 1 | Emergency | Mapped | [80-90) | 6224 | 35480 | 17.54227733934611 | False |
| admission_type_id | 1 | Emergency | Mapped | [90-100) | 1136 | 35480 | 3.201803833145434 | False |
| admission_type_id | 2 | Urgent | Mapped | [0-10) | 24 | 12803 | 0.1874560649847692 | True |
| admission_type_id | 2 | Urgent | Mapped | [10-20) | 89 | 12803 | 0.6951495743185191 | False |
| admission_type_id | 2 | Urgent | Mapped | [20-30) | 205 | 12803 | 1.6011872217449035 | False |
| admission_type_id | 2 | Urgent | Mapped | [30-40) | 440 | 12803 | 3.4366945247207688 | False |
| admission_type_id | 2 | Urgent | Mapped | [40-50) | 1265 | 12803 | 9.88049675857221 | False |
| admission_type_id | 2 | Urgent | Mapped | [50-60) | 2288 | 12803 | 17.870811528547996 | False |
| admission_type_id | 2 | Urgent | Mapped | [60-70) | 3008 | 12803 | 23.494493478091073 | False |
| admission_type_id | 2 | Urgent | Mapped | [70-80) | 3188 | 12803 | 24.90041396547684 | False |
| admission_type_id | 2 | Urgent | Mapped | [80-90) | 2026 | 12803 | 15.824416152464266 | False |
| admission_type_id | 2 | Urgent | Mapped | [90-100) | 270 | 12803 | 2.1088807310786533 | False |
| admission_type_id | 3 | Elective | Mapped | [0-10) | 15 | 13787 | 0.10879814317835643 | True |
| admission_type_id | 3 | Elective | Mapped | [10-20) | 64 | 13787 | 0.4642054108943207 | False |
| admission_type_id | 3 | Elective | Mapped | [20-30) | 235 | 13787 | 1.7045042431275839 | False |
| admission_type_id | 3 | Elective | Mapped | [30-40) | 542 | 13787 | 3.9312395735112786 | False |
| admission_type_id | 3 | Elective | Mapped | [40-50) | 1182 | 13787 | 8.573293682454485 | False |
| admission_type_id | 3 | Elective | Mapped | [50-60) | 2597 | 13787 | 18.83658518894611 | False |
| admission_type_id | 3 | Elective | Mapped | [60-70) | 3716 | 13787 | 26.952926670051497 | False |
| admission_type_id | 3 | Elective | Mapped | [70-80) | 3713 | 13787 | 26.931167041415826 | False |
| admission_type_id | 3 | Elective | Mapped | [80-90) | 1577 | 13787 | 11.438311452817873 | False |
| admission_type_id | 3 | Elective | Mapped | [90-100) | 146 | 13787 | 1.0589685936026692 | False |
| admission_type_id | 4 | Newborn | Mapped | [0-10) | 1 | 9 | 11.11111111111111 | True |
| admission_type_id | 4 | Newborn | Mapped | [10-20) | 0 | 9 | 0.0 | True |
| admission_type_id | 4 | Newborn | Mapped | [20-30) | 0 | 9 | 0.0 | True |
| admission_type_id | 4 | Newborn | Mapped | [30-40) | 0 | 9 | 0.0 | True |
| admission_type_id | 4 | Newborn | Mapped | [40-50) | 1 | 9 | 11.11111111111111 | True |
| admission_type_id | 4 | Newborn | Mapped | [50-60) | 1 | 9 | 11.11111111111111 | True |
| admission_type_id | 4 | Newborn | Mapped | [60-70) | 2 | 9 | 22.22222222222222 | True |
| admission_type_id | 4 | Newborn | Mapped | [70-80) | 2 | 9 | 22.22222222222222 | True |
| admission_type_id | 4 | Newborn | Mapped | [80-90) | 2 | 9 | 22.22222222222222 | True |
| admission_type_id | 4 | Newborn | Mapped | [90-100) | 0 | 9 | 0.0 | True |
| admission_type_id | 5 | Not Available | Unclear description | [0-10) | 0 | 3086 | 0.0 | True |
| admission_type_id | 5 | Not Available | Unclear description | [10-20) | 9 | 3086 | 0.2916396629941672 | True |
| admission_type_id | 5 | Not Available | Unclear description | [20-30) | 36 | 3086 | 1.1665586519766689 | False |
| admission_type_id | 5 | Not Available | Unclear description | [30-40) | 122 | 3086 | 3.9533376539209333 | False |
| admission_type_id | 5 | Not Available | Unclear description | [40-50) | 332 | 3086 | 10.758263123784834 | False |
| admission_type_id | 5 | Not Available | Unclear description | [50-60) | 481 | 3086 | 15.58651976668827 | False |
| admission_type_id | 5 | Not Available | Unclear description | [60-70) | 550 | 3086 | 17.822423849643553 | False |
| admission_type_id | 5 | Not Available | Unclear description | [70-80) | 842 | 3086 | 27.28451069345431 | False |
| admission_type_id | 5 | Not Available | Unclear description | [80-90) | 603 | 3086 | 19.539857420609202 | False |
| admission_type_id | 5 | Not Available | Unclear description | [90-100) | 111 | 3086 | 3.5968891769280624 | False |
| admission_type_id | 6 | NULL | Unclear description | [0-10) | 13 | 4516 | 0.28786536758193093 | True |
| admission_type_id | 6 | NULL | Unclear description | [10-20) | 36 | 4516 | 0.7971656333038086 | False |
| admission_type_id | 6 | NULL | Unclear description | [20-30) | 56 | 4516 | 1.2400354295837024 | False |
| admission_type_id | 6 | NULL | Unclear description | [30-40) | 180 | 4516 | 3.9858281665190436 | False |
| admission_type_id | 6 | NULL | Unclear description | [40-50) | 441 | 4516 | 9.765279007971657 | False |
| admission_type_id | 6 | NULL | Unclear description | [50-60) | 810 | 4516 | 17.936226749335695 | False |
| admission_type_id | 6 | NULL | Unclear description | [60-70) | 1020 | 4516 | 22.58635961027458 | False |
| admission_type_id | 6 | NULL | Unclear description | [70-80) | 1224 | 4516 | 27.103631532329494 | False |
| admission_type_id | 6 | NULL | Unclear description | [80-90) | 644 | 4516 | 14.260407440212578 | False |
| admission_type_id | 6 | NULL | Unclear description | [90-100) | 92 | 4516 | 2.0372010628875112 | False |
| admission_type_id | 7 | Trauma Center | Mapped | [0-10) | 0 | 18 | 0.0 | True |
| admission_type_id | 7 | Trauma Center | Mapped | [10-20) | 1 | 18 | 5.555555555555555 | True |
| admission_type_id | 7 | Trauma Center | Mapped | [20-30) | 0 | 18 | 0.0 | True |
| admission_type_id | 7 | Trauma Center | Mapped | [30-40) | 0 | 18 | 0.0 | True |
| admission_type_id | 7 | Trauma Center | Mapped | [40-50) | 1 | 18 | 5.555555555555555 | True |
| admission_type_id | 7 | Trauma Center | Mapped | [50-60) | 7 | 18 | 38.888888888888886 | True |
| admission_type_id | 7 | Trauma Center | Mapped | [60-70) | 3 | 18 | 16.666666666666668 | True |
| admission_type_id | 7 | Trauma Center | Mapped | [70-80) | 2 | 18 | 11.11111111111111 | True |
| admission_type_id | 7 | Trauma Center | Mapped | [80-90) | 2 | 18 | 11.11111111111111 | True |
| admission_type_id | 7 | Trauma Center | Mapped | [90-100) | 2 | 18 | 11.11111111111111 | True |
| admission_type_id | 8 | Not Mapped | Unclear description | [0-10) | 0 | 291 | 0.0 | True |
| admission_type_id | 8 | Not Mapped | Unclear description | [10-20) | 1 | 291 | 0.3436426116838488 | True |
| admission_type_id | 8 | Not Mapped | Unclear description | [20-30) | 4 | 291 | 1.3745704467353952 | True |
| admission_type_id | 8 | Not Mapped | Unclear description | [30-40) | 10 | 291 | 3.4364261168384878 | True |
| admission_type_id | 8 | Not Mapped | Unclear description | [40-50) | 26 | 291 | 8.934707903780069 | True |
| admission_type_id | 8 | Not Mapped | Unclear description | [50-60) | 71 | 291 | 24.398625429553263 | False |
| admission_type_id | 8 | Not Mapped | Unclear description | [60-70) | 72 | 291 | 24.742268041237114 | False |
| admission_type_id | 8 | Not Mapped | Unclear description | [70-80) | 71 | 291 | 24.398625429553263 | False |
| admission_type_id | 8 | Not Mapped | Unclear description | [80-90) | 32 | 291 | 10.996563573883162 | False |
| admission_type_id | 8 | Not Mapped | Unclear description | [90-100) | 4 | 291 | 1.3745704467353952 | True |
| admission_source_id | 1 | Physician Referral | Mapped | [0-10) | 36 | 21749 | 0.16552485171732034 | False |
| admission_source_id | 1 | Physician Referral | Mapped | [10-20) | 139 | 21749 | 0.6391098441307647 | False |
| admission_source_id | 1 | Physician Referral | Mapped | [20-30) | 394 | 21749 | 1.811577543795117 | False |
| admission_source_id | 1 | Physician Referral | Mapped | [30-40) | 847 | 21749 | 3.8944319279047312 | False |
| admission_source_id | 1 | Physician Referral | Mapped | [40-50) | 2004 | 21749 | 9.214216745597499 | False |
| admission_source_id | 1 | Physician Referral | Mapped | [50-60) | 4029 | 21749 | 18.524989654696768 | False |
| admission_source_id | 1 | Physician Referral | Mapped | [60-70) | 5643 | 21749 | 25.946020506689962 | False |
| admission_source_id | 1 | Physician Referral | Mapped | [70-80) | 5625 | 21749 | 25.8632580808313 | False |
| admission_source_id | 1 | Physician Referral | Mapped | [80-90) | 2734 | 21749 | 12.57069290542094 | False |
| admission_source_id | 1 | Physician Referral | Mapped | [90-100) | 298 | 21749 | 1.3701779392155962 | False |
| admission_source_id | 2 | Clinic Referral | Mapped | [0-10) | 0 | 908 | 0.0 | True |
| admission_source_id | 2 | Clinic Referral | Mapped | [10-20) | 6 | 908 | 0.6607929515418502 | True |
| admission_source_id | 2 | Clinic Referral | Mapped | [20-30) | 21 | 908 | 2.3127753303964758 | True |
| admission_source_id | 2 | Clinic Referral | Mapped | [30-40) | 51 | 908 | 5.616740088105727 | False |
| admission_source_id | 2 | Clinic Referral | Mapped | [40-50) | 109 | 908 | 12.004405286343612 | False |
| admission_source_id | 2 | Clinic Referral | Mapped | [50-60) | 205 | 908 | 22.577092511013216 | False |
| admission_source_id | 2 | Clinic Referral | Mapped | [60-70) | 244 | 908 | 26.87224669603524 | False |
| admission_source_id | 2 | Clinic Referral | Mapped | [70-80) | 193 | 908 | 21.255506607929515 | False |
| admission_source_id | 2 | Clinic Referral | Mapped | [80-90) | 72 | 908 | 7.929515418502203 | False |
| admission_source_id | 2 | Clinic Referral | Mapped | [90-100) | 7 | 908 | 0.7709251101321586 | True |
| admission_source_id | 3 | HMO Referral | Mapped | [0-10) | 0 | 136 | 0.0 | True |
| admission_source_id | 3 | HMO Referral | Mapped | [10-20) | 0 | 136 | 0.0 | True |
| admission_source_id | 3 | HMO Referral | Mapped | [20-30) | 0 | 136 | 0.0 | True |
| admission_source_id | 3 | HMO Referral | Mapped | [30-40) | 0 | 136 | 0.0 | True |
| admission_source_id | 3 | HMO Referral | Mapped | [40-50) | 13 | 136 | 9.558823529411764 | True |
| admission_source_id | 3 | HMO Referral | Mapped | [50-60) | 17 | 136 | 12.5 | True |
| admission_source_id | 3 | HMO Referral | Mapped | [60-70) | 40 | 136 | 29.41176470588235 | False |
| admission_source_id | 3 | HMO Referral | Mapped | [70-80) | 49 | 136 | 36.029411764705884 | False |
| admission_source_id | 3 | HMO Referral | Mapped | [80-90) | 16 | 136 | 11.764705882352942 | True |
| admission_source_id | 3 | HMO Referral | Mapped | [90-100) | 1 | 136 | 0.7352941176470589 | True |
| admission_source_id | 4 | Transfer from a hospital | Mapped | [0-10) | 10 | 2530 | 0.3952569169960474 | True |
| admission_source_id | 4 | Transfer from a hospital | Mapped | [10-20) | 20 | 2530 | 0.7905138339920948 | True |
| admission_source_id | 4 | Transfer from a hospital | Mapped | [20-30) | 21 | 2530 | 0.8300395256916996 | True |
| admission_source_id | 4 | Transfer from a hospital | Mapped | [30-40) | 68 | 2530 | 2.6877470355731226 | False |
| admission_source_id | 4 | Transfer from a hospital | Mapped | [40-50) | 208 | 2530 | 8.221343873517787 | False |
| admission_source_id | 4 | Transfer from a hospital | Mapped | [50-60) | 467 | 2530 | 18.458498023715414 | False |
| admission_source_id | 4 | Transfer from a hospital | Mapped | [60-70) | 637 | 2530 | 25.177865612648223 | False |
| admission_source_id | 4 | Transfer from a hospital | Mapped | [70-80) | 714 | 2530 | 28.221343873517785 | False |
| admission_source_id | 4 | Transfer from a hospital | Mapped | [80-90) | 353 | 2530 | 13.952569169960475 | False |
| admission_source_id | 4 | Transfer from a hospital | Mapped | [90-100) | 32 | 2530 | 1.2648221343873518 | False |
| admission_source_id | 5 | Transfer from a Skilled Nursing Facility (SNF) | Mapped | [0-10) | 0 | 512 | 0.0 | True |
| admission_source_id | 5 | Transfer from a Skilled Nursing Facility (SNF) | Mapped | [10-20) | 0 | 512 | 0.0 | True |
| admission_source_id | 5 | Transfer from a Skilled Nursing Facility (SNF) | Mapped | [20-30) | 1 | 512 | 0.1953125 | True |
| admission_source_id | 5 | Transfer from a Skilled Nursing Facility (SNF) | Mapped | [30-40) | 3 | 512 | 0.5859375 | True |
| admission_source_id | 5 | Transfer from a Skilled Nursing Facility (SNF) | Mapped | [40-50) | 14 | 512 | 2.734375 | True |
| admission_source_id | 5 | Transfer from a Skilled Nursing Facility (SNF) | Mapped | [50-60) | 35 | 512 | 6.8359375 | False |
| admission_source_id | 5 | Transfer from a Skilled Nursing Facility (SNF) | Mapped | [60-70) | 74 | 512 | 14.453125 | False |
| admission_source_id | 5 | Transfer from a Skilled Nursing Facility (SNF) | Mapped | [70-80) | 165 | 512 | 32.2265625 | False |
| admission_source_id | 5 | Transfer from a Skilled Nursing Facility (SNF) | Mapped | [80-90) | 154 | 512 | 30.078125 | False |
| admission_source_id | 5 | Transfer from a Skilled Nursing Facility (SNF) | Mapped | [90-100) | 66 | 512 | 12.890625 | False |
| admission_source_id | 6 | Transfer from another health care facility | Mapped | [0-10) | 0 | 1785 | 0.0 | True |
| admission_source_id | 6 | Transfer from another health care facility | Mapped | [10-20) | 5 | 1785 | 0.2801120448179272 | True |
| admission_source_id | 6 | Transfer from another health care facility | Mapped | [20-30) | 37 | 1785 | 2.0728291316526612 | False |
| admission_source_id | 6 | Transfer from another health care facility | Mapped | [30-40) | 67 | 1785 | 3.753501400560224 | False |
| admission_source_id | 6 | Transfer from another health care facility | Mapped | [40-50) | 181 | 1785 | 10.140056022408963 | False |
| admission_source_id | 6 | Transfer from another health care facility | Mapped | [50-60) | 282 | 1785 | 15.798319327731093 | False |
| admission_source_id | 6 | Transfer from another health care facility | Mapped | [60-70) | 312 | 1785 | 17.478991596638654 | False |
| admission_source_id | 6 | Transfer from another health care facility | Mapped | [70-80) | 455 | 1785 | 25.49019607843137 | False |
| admission_source_id | 6 | Transfer from another health care facility | Mapped | [80-90) | 362 | 1785 | 20.280112044817926 | False |
| admission_source_id | 6 | Transfer from another health care facility | Mapped | [90-100) | 84 | 1785 | 4.705882352941177 | False |
| admission_source_id | 7 | Emergency Room | Mapped | [0-10) | 104 | 37273 | 0.27902234861696135 | False |
| admission_source_id | 7 | Emergency Room | Mapped | [10-20) | 342 | 37273 | 0.9175542617980844 | False |
| admission_source_id | 7 | Emergency Room | Mapped | [20-30) | 591 | 37273 | 1.5855981541598476 | False |
| admission_source_id | 7 | Emergency Room | Mapped | [30-40) | 1475 | 37273 | 3.957288117404019 | False |
| admission_source_id | 7 | Emergency Room | Mapped | [40-50) | 3808 | 37273 | 10.216510610897968 | False |
| admission_source_id | 7 | Emergency Room | Mapped | [50-60) | 6488 | 37273 | 17.406701902181204 | False |
| admission_source_id | 7 | Emergency Room | Mapped | [60-70) | 7680 | 37273 | 20.6047272824833 | False |
| admission_source_id | 7 | Emergency Room | Mapped | [70-80) | 9098 | 37273 | 24.40908968958764 | False |
| admission_source_id | 7 | Emergency Room | Mapped | [80-90) | 6548 | 37273 | 17.567676334075603 | False |
| admission_source_id | 7 | Emergency Room | Mapped | [90-100) | 1139 | 37273 | 3.0558312987953746 | False |
| admission_source_id | 8 | Court/Law Enforcement | Mapped | [0-10) | 0 | 11 | 0.0 | True |
| admission_source_id | 8 | Court/Law Enforcement | Mapped | [10-20) | 0 | 11 | 0.0 | True |
| admission_source_id | 8 | Court/Law Enforcement | Mapped | [20-30) | 0 | 11 | 0.0 | True |
| admission_source_id | 8 | Court/Law Enforcement | Mapped | [30-40) | 2 | 11 | 18.181818181818183 | True |
| admission_source_id | 8 | Court/Law Enforcement | Mapped | [40-50) | 3 | 11 | 27.272727272727273 | True |
| admission_source_id | 8 | Court/Law Enforcement | Mapped | [50-60) | 3 | 11 | 27.272727272727273 | True |
| admission_source_id | 8 | Court/Law Enforcement | Mapped | [60-70) | 1 | 11 | 9.090909090909092 | True |
| admission_source_id | 8 | Court/Law Enforcement | Mapped | [70-80) | 0 | 11 | 0.0 | True |
| admission_source_id | 8 | Court/Law Enforcement | Mapped | [80-90) | 2 | 11 | 18.181818181818183 | True |
| admission_source_id | 8 | Court/Law Enforcement | Mapped | [90-100) | 0 | 11 | 0.0 | True |
| admission_source_id | 9 | Not Available | Unclear description | [0-10) | 0 | 95 | 0.0 | True |
| admission_source_id | 9 | Not Available | Unclear description | [10-20) | 0 | 95 | 0.0 | True |
| admission_source_id | 9 | Not Available | Unclear description | [20-30) | 5 | 95 | 5.2631578947368425 | True |
| admission_source_id | 9 | Not Available | Unclear description | [30-40) | 4 | 95 | 4.2105263157894735 | True |
| admission_source_id | 9 | Not Available | Unclear description | [40-50) | 12 | 95 | 12.631578947368421 | True |
| admission_source_id | 9 | Not Available | Unclear description | [50-60) | 24 | 95 | 25.263157894736842 | True |
| admission_source_id | 9 | Not Available | Unclear description | [60-70) | 14 | 95 | 14.736842105263158 | True |
| admission_source_id | 9 | Not Available | Unclear description | [70-80) | 28 | 95 | 29.473684210526315 | True |
| admission_source_id | 9 | Not Available | Unclear description | [80-90) | 8 | 95 | 8.421052631578947 | True |
| admission_source_id | 9 | Not Available | Unclear description | [90-100) | 0 | 95 | 0.0 | True |
| admission_source_id | 10 | Transfer from critial access hospital | Mapped | [0-10) | 0 | 7 | 0.0 | True |
| admission_source_id | 10 | Transfer from critial access hospital | Mapped | [10-20) | 0 | 7 | 0.0 | True |
| admission_source_id | 10 | Transfer from critial access hospital | Mapped | [20-30) | 0 | 7 | 0.0 | True |
| admission_source_id | 10 | Transfer from critial access hospital | Mapped | [30-40) | 0 | 7 | 0.0 | True |
| admission_source_id | 10 | Transfer from critial access hospital | Mapped | [40-50) | 1 | 7 | 14.285714285714286 | True |
| admission_source_id | 10 | Transfer from critial access hospital | Mapped | [50-60) | 0 | 7 | 0.0 | True |
| admission_source_id | 10 | Transfer from critial access hospital | Mapped | [60-70) | 4 | 7 | 57.142857142857146 | True |
| admission_source_id | 10 | Transfer from critial access hospital | Mapped | [70-80) | 2 | 7 | 28.571428571428573 | True |
| admission_source_id | 10 | Transfer from critial access hospital | Mapped | [80-90) | 0 | 7 | 0.0 | True |
| admission_source_id | 10 | Transfer from critial access hospital | Mapped | [90-100) | 0 | 7 | 0.0 | True |
| admission_source_id | 11 | Normal Delivery | Mapped | [0-10) | 0 | 1 | 0.0 | True |
| admission_source_id | 11 | Normal Delivery | Mapped | [10-20) | 0 | 1 | 0.0 | True |
| admission_source_id | 11 | Normal Delivery | Mapped | [20-30) | 1 | 1 | 100.0 | True |
| admission_source_id | 11 | Normal Delivery | Mapped | [30-40) | 0 | 1 | 0.0 | True |
| admission_source_id | 11 | Normal Delivery | Mapped | [40-50) | 0 | 1 | 0.0 | True |
| admission_source_id | 11 | Normal Delivery | Mapped | [50-60) | 0 | 1 | 0.0 | True |
| admission_source_id | 11 | Normal Delivery | Mapped | [60-70) | 0 | 1 | 0.0 | True |
| admission_source_id | 11 | Normal Delivery | Mapped | [70-80) | 0 | 1 | 0.0 | True |
| admission_source_id | 11 | Normal Delivery | Mapped | [80-90) | 0 | 1 | 0.0 | True |
| admission_source_id | 11 | Normal Delivery | Mapped | [90-100) | 0 | 1 | 0.0 | True |
| admission_source_id | 13 | Sick Baby | Mapped | [0-10) | 0 | 1 | 0.0 | True |
| admission_source_id | 13 | Sick Baby | Mapped | [10-20) | 0 | 1 | 0.0 | True |
| admission_source_id | 13 | Sick Baby | Mapped | [20-30) | 0 | 1 | 0.0 | True |
| admission_source_id | 13 | Sick Baby | Mapped | [30-40) | 0 | 1 | 0.0 | True |
| admission_source_id | 13 | Sick Baby | Mapped | [40-50) | 0 | 1 | 0.0 | True |
| admission_source_id | 13 | Sick Baby | Mapped | [50-60) | 0 | 1 | 0.0 | True |
| admission_source_id | 13 | Sick Baby | Mapped | [60-70) | 0 | 1 | 0.0 | True |
| admission_source_id | 13 | Sick Baby | Mapped | [70-80) | 1 | 1 | 100.0 | True |
| admission_source_id | 13 | Sick Baby | Mapped | [80-90) | 0 | 1 | 0.0 | True |
| admission_source_id | 13 | Sick Baby | Mapped | [90-100) | 0 | 1 | 0.0 | True |
| admission_source_id | 14 | Extramural Birth | Mapped | [0-10) | 0 | 2 | 0.0 | True |
| admission_source_id | 14 | Extramural Birth | Mapped | [10-20) | 0 | 2 | 0.0 | True |
| admission_source_id | 14 | Extramural Birth | Mapped | [20-30) | 0 | 2 | 0.0 | True |
| admission_source_id | 14 | Extramural Birth | Mapped | [30-40) | 0 | 2 | 0.0 | True |
| admission_source_id | 14 | Extramural Birth | Mapped | [40-50) | 0 | 2 | 0.0 | True |
| admission_source_id | 14 | Extramural Birth | Mapped | [50-60) | 0 | 2 | 0.0 | True |
| admission_source_id | 14 | Extramural Birth | Mapped | [60-70) | 1 | 2 | 50.0 | True |
| admission_source_id | 14 | Extramural Birth | Mapped | [70-80) | 1 | 2 | 50.0 | True |
| admission_source_id | 14 | Extramural Birth | Mapped | [80-90) | 0 | 2 | 0.0 | True |
| admission_source_id | 14 | Extramural Birth | Mapped | [90-100) | 0 | 2 | 0.0 | True |
| admission_source_id | 17 | NULL | Unclear description | [0-10) | 3 | 4821 | 0.06222775357809583 | True |
| admission_source_id | 17 | NULL | Unclear description | [10-20) | 21 | 4821 | 0.4355942750466708 | True |
| admission_source_id | 17 | NULL | Unclear description | [20-30) | 50 | 4821 | 1.0371292263015972 | False |
| admission_source_id | 17 | NULL | Unclear description | [30-40) | 169 | 4821 | 3.5054967848993983 | False |
| admission_source_id | 17 | NULL | Unclear description | [40-50) | 465 | 4821 | 9.645301804604854 | False |
| admission_source_id | 17 | NULL | Unclear description | [50-60) | 776 | 4821 | 16.096245592200788 | False |
| admission_source_id | 17 | NULL | Unclear description | [60-70) | 1009 | 4821 | 20.929267786766232 | False |
| admission_source_id | 17 | NULL | Unclear description | [70-80) | 1359 | 4821 | 28.18917237087741 | False |
| admission_source_id | 17 | NULL | Unclear description | [80-90) | 837 | 4821 | 17.361543248288736 | False |
| admission_source_id | 17 | NULL | Unclear description | [90-100) | 132 | 4821 | 2.7380211574362168 | False |
| admission_source_id | 20 | Not Mapped | Unclear description | [0-10) | 0 | 153 | 0.0 | True |
| admission_source_id | 20 | Not Mapped | Unclear description | [10-20) | 1 | 153 | 0.6535947712418301 | True |
| admission_source_id | 20 | Not Mapped | Unclear description | [20-30) | 0 | 153 | 0.0 | True |
| admission_source_id | 20 | Not Mapped | Unclear description | [30-40) | 6 | 153 | 3.9215686274509802 | True |
| admission_source_id | 20 | Not Mapped | Unclear description | [40-50) | 10 | 153 | 6.5359477124183005 | True |
| admission_source_id | 20 | Not Mapped | Unclear description | [50-60) | 24 | 153 | 15.686274509803921 | True |
| admission_source_id | 20 | Not Mapped | Unclear description | [60-70) | 29 | 153 | 18.954248366013072 | True |
| admission_source_id | 20 | Not Mapped | Unclear description | [70-80) | 58 | 153 | 37.908496732026144 | False |
| admission_source_id | 20 | Not Mapped | Unclear description | [80-90) | 23 | 153 | 15.032679738562091 | True |
| admission_source_id | 20 | Not Mapped | Unclear description | [90-100) | 2 | 153 | 1.3071895424836601 | True |
| admission_source_id | 22 | Transfer from hospital inpt/same fac reslt in a sep claim | Mapped | [0-10) | 0 | 4 | 0.0 | True |
| admission_source_id | 22 | Transfer from hospital inpt/same fac reslt in a sep claim | Mapped | [10-20) | 0 | 4 | 0.0 | True |
| admission_source_id | 22 | Transfer from hospital inpt/same fac reslt in a sep claim | Mapped | [20-30) | 0 | 4 | 0.0 | True |
| admission_source_id | 22 | Transfer from hospital inpt/same fac reslt in a sep claim | Mapped | [30-40) | 0 | 4 | 0.0 | True |
| admission_source_id | 22 | Transfer from hospital inpt/same fac reslt in a sep claim | Mapped | [40-50) | 0 | 4 | 0.0 | True |
| admission_source_id | 22 | Transfer from hospital inpt/same fac reslt in a sep claim | Mapped | [50-60) | 1 | 4 | 25.0 | True |
| admission_source_id | 22 | Transfer from hospital inpt/same fac reslt in a sep claim | Mapped | [60-70) | 1 | 4 | 25.0 | True |
| admission_source_id | 22 | Transfer from hospital inpt/same fac reslt in a sep claim | Mapped | [70-80) | 2 | 4 | 50.0 | True |
| admission_source_id | 22 | Transfer from hospital inpt/same fac reslt in a sep claim | Mapped | [80-90) | 0 | 4 | 0.0 | True |
| admission_source_id | 22 | Transfer from hospital inpt/same fac reslt in a sep claim | Mapped | [90-100) | 0 | 4 | 0.0 | True |
| admission_source_id | 25 | Transfer from Ambulatory Surgery Center | Mapped | [0-10) | 0 | 2 | 0.0 | True |
| admission_source_id | 25 | Transfer from Ambulatory Surgery Center | Mapped | [10-20) | 0 | 2 | 0.0 | True |
| admission_source_id | 25 | Transfer from Ambulatory Surgery Center | Mapped | [20-30) | 0 | 2 | 0.0 | True |
| admission_source_id | 25 | Transfer from Ambulatory Surgery Center | Mapped | [30-40) | 0 | 2 | 0.0 | True |
| admission_source_id | 25 | Transfer from Ambulatory Surgery Center | Mapped | [40-50) | 0 | 2 | 0.0 | True |
| admission_source_id | 25 | Transfer from Ambulatory Surgery Center | Mapped | [50-60) | 0 | 2 | 0.0 | True |
| admission_source_id | 25 | Transfer from Ambulatory Surgery Center | Mapped | [60-70) | 0 | 2 | 0.0 | True |
| admission_source_id | 25 | Transfer from Ambulatory Surgery Center | Mapped | [70-80) | 1 | 2 | 50.0 | True |
| admission_source_id | 25 | Transfer from Ambulatory Surgery Center | Mapped | [80-90) | 1 | 2 | 50.0 | True |
| admission_source_id | 25 | Transfer from Ambulatory Surgery Center | Mapped | [90-100) | 0 | 2 | 0.0 | True |

</details>

### Table numeric_by_admission

Numeric summaries and valid denominators within each admission code.

[Download the complete CSV](assets/tables/eda/numeric_by_admission.csv)

<details>
<summary>Show all 200 rows and 14 columns</summary>

| column | code | description | lookup_status | measure | group_patients | valid | missing | q1 | median | q3 | zero_count | zero_percent_of_valid | small_group |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| admission_type_id | 1 | Emergency | Mapped | time_in_hospital | 35480 | 35480 | 0 | 2.0 | 4.0 | 6.0 | 0 | 0.0 | False |
| admission_type_id | 1 | Emergency | Mapped | num_lab_procedures | 35480 | 35480 | 0 | 38.0 | 48.0 | 60.0 | 0 | 0.0 | False |
| admission_type_id | 1 | Emergency | Mapped | num_procedures | 35480 | 35480 | 0 | 0.0 | 0.0 | 2.0 | 19949 | 56.226042841037206 | False |
| admission_type_id | 1 | Emergency | Mapped | num_medications | 35480 | 35480 | 0 | 10.0 | 14.0 | 19.0 | 0 | 0.0 | False |
| admission_type_id | 1 | Emergency | Mapped | number_outpatient | 35480 | 35480 | 0 | 0.0 | 0.0 | 0.0 | 31170 | 87.85231116121759 | False |
| admission_type_id | 1 | Emergency | Mapped | number_emergency | 35480 | 35480 | 0 | 0.0 | 0.0 | 0.0 | 32612 | 91.91657271702367 | False |
| admission_type_id | 1 | Emergency | Mapped | number_inpatient | 35480 | 35480 | 0 | 0.0 | 0.0 | 0.0 | 31484 | 88.73731679819616 | False |
| admission_type_id | 1 | Emergency | Mapped | number_diagnoses | 35480 | 35480 | 0 | 6.0 | 8.0 | 9.0 | 0 | 0.0 | False |
| admission_type_id | 2 | Urgent | Mapped | time_in_hospital | 12803 | 12803 | 0 | 2.0 | 4.0 | 6.0 | 0 | 0.0 | False |
| admission_type_id | 2 | Urgent | Mapped | num_lab_procedures | 12803 | 12803 | 0 | 28.0 | 41.0 | 55.0 | 0 | 0.0 | False |
| admission_type_id | 2 | Urgent | Mapped | num_procedures | 12803 | 12803 | 0 | 0.0 | 1.0 | 3.0 | 4995 | 39.014293524955086 | False |
| admission_type_id | 2 | Urgent | Mapped | num_medications | 12803 | 12803 | 0 | 9.0 | 13.0 | 18.0 | 0 | 0.0 | False |
| admission_type_id | 2 | Urgent | Mapped | number_outpatient | 12803 | 12803 | 0 | 0.0 | 0.0 | 0.0 | 11438 | 89.33843630399126 | False |
| admission_type_id | 2 | Urgent | Mapped | number_emergency | 12803 | 12803 | 0 | 0.0 | 0.0 | 0.0 | 11934 | 93.21252831367649 | False |
| admission_type_id | 2 | Urgent | Mapped | number_inpatient | 12803 | 12803 | 0 | 0.0 | 0.0 | 0.0 | 11279 | 88.09653987346715 | False |
| admission_type_id | 2 | Urgent | Mapped | number_diagnoses | 12803 | 12803 | 0 | 5.0 | 8.0 | 9.0 | 0 | 0.0 | False |
| admission_type_id | 3 | Elective | Mapped | time_in_hospital | 13787 | 13787 | 0 | 2.0 | 3.0 | 6.0 | 0 | 0.0 | False |
| admission_type_id | 3 | Elective | Mapped | num_lab_procedures | 13787 | 13787 | 0 | 21.0 | 35.0 | 47.0 | 0 | 0.0 | False |
| admission_type_id | 3 | Elective | Mapped | num_procedures | 13787 | 13787 | 0 | 1.0 | 2.0 | 3.0 | 2605 | 18.8946108653079 | False |
| admission_type_id | 3 | Elective | Mapped | num_medications | 13787 | 13787 | 0 | 12.0 | 17.0 | 23.0 | 0 | 0.0 | False |
| admission_type_id | 3 | Elective | Mapped | number_outpatient | 13787 | 13787 | 0 | 0.0 | 0.0 | 0.0 | 12095 | 87.7275694494814 | False |
| admission_type_id | 3 | Elective | Mapped | number_emergency | 13787 | 13787 | 0 | 0.0 | 0.0 | 0.0 | 13055 | 94.6906506128962 | False |
| admission_type_id | 3 | Elective | Mapped | number_inpatient | 13787 | 13787 | 0 | 0.0 | 0.0 | 0.0 | 12339 | 89.49735257851599 | False |
| admission_type_id | 3 | Elective | Mapped | number_diagnoses | 13787 | 13787 | 0 | 5.0 | 7.0 | 9.0 | 0 | 0.0 | False |
| admission_type_id | 4 | Newborn | Mapped | time_in_hospital | 9 | 9 | 0 | 2.0 | 3.0 | 4.0 | 0 | 0.0 | True |
| admission_type_id | 4 | Newborn | Mapped | num_lab_procedures | 9 | 9 | 0 | 39.0 | 46.0 | 56.0 | 0 | 0.0 | True |
| admission_type_id | 4 | Newborn | Mapped | num_procedures | 9 | 9 | 0 | 0.0 | 1.0 | 2.0 | 4 | 44.44444444444444 | True |
| admission_type_id | 4 | Newborn | Mapped | num_medications | 9 | 9 | 0 | 7.0 | 12.0 | 14.0 | 0 | 0.0 | True |
| admission_type_id | 4 | Newborn | Mapped | number_outpatient | 9 | 9 | 0 | 0.0 | 0.0 | 0.0 | 8 | 88.88888888888889 | True |
| admission_type_id | 4 | Newborn | Mapped | number_emergency | 9 | 9 | 0 | 0.0 | 0.0 | 0.0 | 9 | 100.0 | True |
| admission_type_id | 4 | Newborn | Mapped | number_inpatient | 9 | 9 | 0 | 0.0 | 0.0 | 0.0 | 9 | 100.0 | True |
| admission_type_id | 4 | Newborn | Mapped | number_diagnoses | 9 | 9 | 0 | 5.0 | 6.0 | 9.0 | 0 | 0.0 | True |
| admission_type_id | 5 | Not Available | Unclear description | time_in_hospital | 3086 | 3086 | 0 | 2.0 | 3.0 | 5.0 | 0 | 0.0 | False |
| admission_type_id | 5 | Not Available | Unclear description | num_lab_procedures | 3086 | 3086 | 0 | 16.0 | 23.0 | 38.0 | 0 | 0.0 | False |
| admission_type_id | 5 | Not Available | Unclear description | num_procedures | 3086 | 3086 | 0 | 0.0 | 0.0 | 2.0 | 1567 | 50.77770576798444 | False |
| admission_type_id | 5 | Not Available | Unclear description | num_medications | 3086 | 3086 | 0 | 11.0 | 15.0 | 19.0 | 0 | 0.0 | False |
| admission_type_id | 5 | Not Available | Unclear description | number_outpatient | 3086 | 3086 | 0 | 0.0 | 0.0 | 1.0 | 1870 | 60.59624108878808 | False |
| admission_type_id | 5 | Not Available | Unclear description | number_emergency | 3086 | 3086 | 0 | 0.0 | 0.0 | 0.0 | 2719 | 88.10758263123785 | False |
| admission_type_id | 5 | Not Available | Unclear description | number_inpatient | 3086 | 3086 | 0 | 0.0 | 0.0 | 0.0 | 3019 | 97.82890473104342 | False |
| admission_type_id | 5 | Not Available | Unclear description | number_diagnoses | 3086 | 3086 | 0 | 6.0 | 8.0 | 9.0 | 0 | 0.0 | False |
| admission_type_id | 6 | NULL | Unclear description | time_in_hospital | 4516 | 4516 | 0 | 2.0 | 4.0 | 6.0 | 0 | 0.0 | False |
| admission_type_id | 6 | NULL | Unclear description | num_lab_procedures | 4516 | 4516 | 0 | 41.0 | 53.0 | 66.0 | 0 | 0.0 | False |
| admission_type_id | 6 | NULL | Unclear description | num_procedures | 4516 | 4516 | 0 | 0.0 | 1.0 | 3.0 | 1692 | 37.46678476527901 | False |
| admission_type_id | 6 | NULL | Unclear description | num_medications | 4516 | 4516 | 0 | 11.0 | 15.0 | 20.0 | 0 | 0.0 | False |
| admission_type_id | 6 | NULL | Unclear description | number_outpatient | 4516 | 4516 | 0 | 0.0 | 0.0 | 0.0 | 4034 | 89.32683790965456 | False |
| admission_type_id | 6 | NULL | Unclear description | number_emergency | 4516 | 4516 | 0 | 0.0 | 0.0 | 0.0 | 4270 | 94.55270150575731 | False |
| admission_type_id | 6 | NULL | Unclear description | number_inpatient | 4516 | 4516 | 0 | 0.0 | 0.0 | 0.0 | 3413 | 75.57573073516386 | False |
| admission_type_id | 6 | NULL | Unclear description | number_diagnoses | 4516 | 4516 | 0 | 5.0 | 7.0 | 9.0 | 0 | 0.0 | False |
| admission_type_id | 7 | Trauma Center | Mapped | time_in_hospital | 18 | 18 | 0 | 3.0 | 5.0 | 8.0 | 0 | 0.0 | True |
| admission_type_id | 7 | Trauma Center | Mapped | num_lab_procedures | 18 | 18 | 0 | 42.75 | 50.5 | 60.75 | 0 | 0.0 | True |
| admission_type_id | 7 | Trauma Center | Mapped | num_procedures | 18 | 18 | 0 | 1.25 | 2.0 | 4.0 | 2 | 11.11111111111111 | True |
| admission_type_id | 7 | Trauma Center | Mapped | num_medications | 18 | 18 | 0 | 14.25 | 19.0 | 23.0 | 0 | 0.0 | True |
| admission_type_id | 7 | Trauma Center | Mapped | number_outpatient | 18 | 18 | 0 | 0.0 | 0.0 | 0.0 | 18 | 100.0 | True |
| admission_type_id | 7 | Trauma Center | Mapped | number_emergency | 18 | 18 | 0 | 0.0 | 0.0 | 0.0 | 18 | 100.0 | True |
| admission_type_id | 7 | Trauma Center | Mapped | number_inpatient | 18 | 18 | 0 | 0.0 | 0.0 | 0.0 | 18 | 100.0 | True |
| admission_type_id | 7 | Trauma Center | Mapped | number_diagnoses | 18 | 18 | 0 | 9.0 | 9.0 | 9.0 | 0 | 0.0 | True |
| admission_type_id | 8 | Not Mapped | Unclear description | time_in_hospital | 291 | 291 | 0 | 1.0 | 1.0 | 4.0 | 0 | 0.0 | False |
| admission_type_id | 8 | Not Mapped | Unclear description | num_lab_procedures | 291 | 291 | 0 | 32.0 | 45.0 | 59.5 | 0 | 0.0 | False |
| admission_type_id | 8 | Not Mapped | Unclear description | num_procedures | 291 | 291 | 0 | 1.0 | 2.0 | 3.0 | 27 | 9.278350515463918 | False |
| admission_type_id | 8 | Not Mapped | Unclear description | num_medications | 291 | 291 | 0 | 12.0 | 16.0 | 21.0 | 0 | 0.0 | False |
| admission_type_id | 8 | Not Mapped | Unclear description | number_outpatient | 291 | 291 | 0 | 0.0 | 0.0 | 0.0 | 235 | 80.75601374570446 | False |
| admission_type_id | 8 | Not Mapped | Unclear description | number_emergency | 291 | 291 | 0 | 0.0 | 0.0 | 0.0 | 272 | 93.47079037800687 | False |
| admission_type_id | 8 | Not Mapped | Unclear description | number_inpatient | 291 | 291 | 0 | 0.0 | 0.0 | 0.0 | 234 | 80.41237113402062 | False |
| admission_type_id | 8 | Not Mapped | Unclear description | number_diagnoses | 291 | 291 | 0 | 5.0 | 5.0 | 5.0 | 0 | 0.0 | False |
| admission_source_id | 1 | Physician Referral | Mapped | time_in_hospital | 21749 | 21749 | 0 | 2.0 | 3.0 | 5.0 | 0 | 0.0 | False |
| admission_source_id | 1 | Physician Referral | Mapped | num_lab_procedures | 21749 | 21749 | 0 | 25.0 | 37.0 | 49.0 | 0 | 0.0 | False |
| admission_source_id | 1 | Physician Referral | Mapped | num_procedures | 21749 | 21749 | 0 | 0.0 | 1.0 | 3.0 | 5971 | 27.45413582233666 | False |
| admission_source_id | 1 | Physician Referral | Mapped | num_medications | 21749 | 21749 | 0 | 11.0 | 15.0 | 21.0 | 0 | 0.0 | False |
| admission_source_id | 1 | Physician Referral | Mapped | number_outpatient | 21749 | 21749 | 0 | 0.0 | 0.0 | 0.0 | 18358 | 84.40847855073797 | False |
| admission_source_id | 1 | Physician Referral | Mapped | number_emergency | 21749 | 21749 | 0 | 0.0 | 0.0 | 0.0 | 20608 | 94.75378178307048 | False |
| admission_source_id | 1 | Physician Referral | Mapped | number_inpatient | 21749 | 21749 | 0 | 0.0 | 0.0 | 0.0 | 19571 | 89.98574647110212 | False |
| admission_source_id | 1 | Physician Referral | Mapped | number_diagnoses | 21749 | 21749 | 0 | 5.0 | 7.0 | 9.0 | 0 | 0.0 | False |
| admission_source_id | 2 | Clinic Referral | Mapped | time_in_hospital | 908 | 908 | 0 | 2.0 | 4.0 | 6.0 | 0 | 0.0 | False |
| admission_source_id | 2 | Clinic Referral | Mapped | num_lab_procedures | 908 | 908 | 0 | 30.0 | 42.0 | 55.0 | 0 | 0.0 | False |
| admission_source_id | 2 | Clinic Referral | Mapped | num_procedures | 908 | 908 | 0 | 0.0 | 2.0 | 3.0 | 233 | 25.66079295154185 | False |
| admission_source_id | 2 | Clinic Referral | Mapped | num_medications | 908 | 908 | 0 | 12.0 | 17.0 | 24.0 | 0 | 0.0 | False |
| admission_source_id | 2 | Clinic Referral | Mapped | number_outpatient | 908 | 908 | 0 | 0.0 | 0.0 | 0.0 | 855 | 94.16299559471365 | False |
| admission_source_id | 2 | Clinic Referral | Mapped | number_emergency | 908 | 908 | 0 | 0.0 | 0.0 | 0.0 | 876 | 96.47577092511013 | False |
| admission_source_id | 2 | Clinic Referral | Mapped | number_inpatient | 908 | 908 | 0 | 0.0 | 0.0 | 0.0 | 744 | 81.93832599118943 | False |
| admission_source_id | 2 | Clinic Referral | Mapped | number_diagnoses | 908 | 908 | 0 | 6.0 | 8.0 | 9.0 | 0 | 0.0 | False |
| admission_source_id | 3 | HMO Referral | Mapped | time_in_hospital | 136 | 136 | 0 | 3.0 | 4.0 | 6.25 | 0 | 0.0 | False |
| admission_source_id | 3 | HMO Referral | Mapped | num_lab_procedures | 136 | 136 | 0 | 27.75 | 41.0 | 49.0 | 0 | 0.0 | False |
| admission_source_id | 3 | HMO Referral | Mapped | num_procedures | 136 | 136 | 0 | 1.0 | 1.0 | 3.0 | 28 | 20.58823529411765 | False |
| admission_source_id | 3 | HMO Referral | Mapped | num_medications | 136 | 136 | 0 | 12.0 | 17.5 | 25.0 | 0 | 0.0 | False |
| admission_source_id | 3 | HMO Referral | Mapped | number_outpatient | 136 | 136 | 0 | 0.0 | 0.0 | 0.0 | 133 | 97.79411764705883 | False |
| admission_source_id | 3 | HMO Referral | Mapped | number_emergency | 136 | 136 | 0 | 0.0 | 0.0 | 0.0 | 132 | 97.05882352941177 | False |
| admission_source_id | 3 | HMO Referral | Mapped | number_inpatient | 136 | 136 | 0 | 0.0 | 0.0 | 0.0 | 121 | 88.97058823529412 | False |
| admission_source_id | 3 | HMO Referral | Mapped | number_diagnoses | 136 | 136 | 0 | 4.0 | 6.0 | 8.0 | 0 | 0.0 | False |
| admission_source_id | 4 | Transfer from a hospital | Mapped | time_in_hospital | 2530 | 2530 | 0 | 3.0 | 5.0 | 8.0 | 0 | 0.0 | False |
| admission_source_id | 4 | Transfer from a hospital | Mapped | num_lab_procedures | 2530 | 2530 | 0 | 26.0 | 40.0 | 53.0 | 0 | 0.0 | False |
| admission_source_id | 4 | Transfer from a hospital | Mapped | num_procedures | 2530 | 2530 | 0 | 1.0 | 3.0 | 5.0 | 616 | 24.347826086956523 | False |
| admission_source_id | 4 | Transfer from a hospital | Mapped | num_medications | 2530 | 2530 | 0 | 11.0 | 16.0 | 21.0 | 0 | 0.0 | False |
| admission_source_id | 4 | Transfer from a hospital | Mapped | number_outpatient | 2530 | 2530 | 0 | 0.0 | 0.0 | 0.0 | 2424 | 95.81027667984189 | False |
| admission_source_id | 4 | Transfer from a hospital | Mapped | number_emergency | 2530 | 2530 | 0 | 0.0 | 0.0 | 0.0 | 2484 | 98.18181818181819 | False |
| admission_source_id | 4 | Transfer from a hospital | Mapped | number_inpatient | 2530 | 2530 | 0 | 0.0 | 0.0 | 0.0 | 2136 | 84.42687747035573 | False |
| admission_source_id | 4 | Transfer from a hospital | Mapped | number_diagnoses | 2530 | 2530 | 0 | 6.0 | 8.0 | 9.0 | 0 | 0.0 | False |
| admission_source_id | 5 | Transfer from a Skilled Nursing Facility (SNF) | Mapped | time_in_hospital | 512 | 512 | 0 | 3.0 | 5.0 | 8.0 | 0 | 0.0 | False |
| admission_source_id | 5 | Transfer from a Skilled Nursing Facility (SNF) | Mapped | num_lab_procedures | 512 | 512 | 0 | 39.0 | 46.0 | 61.0 | 0 | 0.0 | False |
| admission_source_id | 5 | Transfer from a Skilled Nursing Facility (SNF) | Mapped | num_procedures | 512 | 512 | 0 | 0.0 | 1.0 | 2.0 | 219 | 42.7734375 | False |
| admission_source_id | 5 | Transfer from a Skilled Nursing Facility (SNF) | Mapped | num_medications | 512 | 512 | 0 | 12.0 | 16.0 | 21.0 | 0 | 0.0 | False |
| admission_source_id | 5 | Transfer from a Skilled Nursing Facility (SNF) | Mapped | number_outpatient | 512 | 512 | 0 | 0.0 | 0.0 | 0.0 | 472 | 92.1875 | False |
| admission_source_id | 5 | Transfer from a Skilled Nursing Facility (SNF) | Mapped | number_emergency | 512 | 512 | 0 | 0.0 | 0.0 | 0.0 | 458 | 89.453125 | False |
| admission_source_id | 5 | Transfer from a Skilled Nursing Facility (SNF) | Mapped | number_inpatient | 512 | 512 | 0 | 0.0 | 0.0 | 0.0 | 389 | 75.9765625 | False |
| admission_source_id | 5 | Transfer from a Skilled Nursing Facility (SNF) | Mapped | number_diagnoses | 512 | 512 | 0 | 8.0 | 9.0 | 9.0 | 0 | 0.0 | False |
| admission_source_id | 6 | Transfer from another health care facility | Mapped | time_in_hospital | 1785 | 1785 | 0 | 2.0 | 4.0 | 6.0 | 0 | 0.0 | False |
| admission_source_id | 6 | Transfer from another health care facility | Mapped | num_lab_procedures | 1785 | 1785 | 0 | 42.0 | 50.0 | 59.0 | 0 | 0.0 | False |
| admission_source_id | 6 | Transfer from another health care facility | Mapped | num_procedures | 1785 | 1785 | 0 | 0.0 | 0.0 | 1.0 | 1087 | 60.896358543417364 | False |
| admission_source_id | 6 | Transfer from another health care facility | Mapped | num_medications | 1785 | 1785 | 0 | 8.0 | 12.0 | 16.0 | 0 | 0.0 | False |
| admission_source_id | 6 | Transfer from another health care facility | Mapped | number_outpatient | 1785 | 1785 | 0 | 0.0 | 0.0 | 0.0 | 1753 | 98.20728291316527 | False |
| admission_source_id | 6 | Transfer from another health care facility | Mapped | number_emergency | 1785 | 1785 | 0 | 0.0 | 0.0 | 0.0 | 1755 | 98.31932773109244 | False |
| admission_source_id | 6 | Transfer from another health care facility | Mapped | number_inpatient | 1785 | 1785 | 0 | 0.0 | 0.0 | 0.0 | 1660 | 92.99719887955182 | False |
| admission_source_id | 6 | Transfer from another health care facility | Mapped | number_diagnoses | 1785 | 1785 | 0 | 5.0 | 5.0 | 5.0 | 0 | 0.0 | False |
| admission_source_id | 7 | Emergency Room | Mapped | time_in_hospital | 37273 | 37273 | 0 | 2.0 | 4.0 | 6.0 | 0 | 0.0 | False |
| admission_source_id | 7 | Emergency Room | Mapped | num_lab_procedures | 37273 | 37273 | 0 | 37.0 | 48.0 | 60.0 | 0 | 0.0 | False |
| admission_source_id | 7 | Emergency Room | Mapped | num_procedures | 37273 | 37273 | 0 | 0.0 | 0.0 | 2.0 | 20570 | 55.18740106779706 | False |
| admission_source_id | 7 | Emergency Room | Mapped | num_medications | 37273 | 37273 | 0 | 9.0 | 14.0 | 18.0 | 0 | 0.0 | False |
| admission_source_id | 7 | Emergency Room | Mapped | number_outpatient | 37273 | 37273 | 0 | 0.0 | 0.0 | 0.0 | 32964 | 88.43935288278378 | False |
| admission_source_id | 7 | Emergency Room | Mapped | number_emergency | 37273 | 37273 | 0 | 0.0 | 0.0 | 0.0 | 34060 | 91.37981917205484 | False |
| admission_source_id | 7 | Emergency Room | Mapped | number_inpatient | 37273 | 37273 | 0 | 0.0 | 0.0 | 0.0 | 32778 | 87.94033214391114 | False |
| admission_source_id | 7 | Emergency Room | Mapped | number_diagnoses | 37273 | 37273 | 0 | 6.0 | 8.0 | 9.0 | 0 | 0.0 | False |
| admission_source_id | 8 | Court/Law Enforcement | Mapped | time_in_hospital | 11 | 11 | 0 | 1.0 | 2.0 | 8.5 | 0 | 0.0 | True |
| admission_source_id | 8 | Court/Law Enforcement | Mapped | num_lab_procedures | 11 | 11 | 0 | 12.0 | 34.0 | 43.0 | 0 | 0.0 | True |
| admission_source_id | 8 | Court/Law Enforcement | Mapped | num_procedures | 11 | 11 | 0 | 0.0 | 0.0 | 0.0 | 9 | 81.81818181818181 | True |
| admission_source_id | 8 | Court/Law Enforcement | Mapped | num_medications | 11 | 11 | 0 | 10.0 | 13.0 | 15.5 | 0 | 0.0 | True |
| admission_source_id | 8 | Court/Law Enforcement | Mapped | number_outpatient | 11 | 11 | 0 | 0.0 | 0.0 | 0.0 | 11 | 100.0 | True |
| admission_source_id | 8 | Court/Law Enforcement | Mapped | number_emergency | 11 | 11 | 0 | 0.0 | 0.0 | 0.0 | 10 | 90.9090909090909 | True |
| admission_source_id | 8 | Court/Law Enforcement | Mapped | number_inpatient | 11 | 11 | 0 | 0.0 | 0.0 | 0.0 | 11 | 100.0 | True |
| admission_source_id | 8 | Court/Law Enforcement | Mapped | number_diagnoses | 11 | 11 | 0 | 4.0 | 6.0 | 7.0 | 0 | 0.0 | True |
| admission_source_id | 9 | Not Available | Unclear description | time_in_hospital | 95 | 95 | 0 | 2.0 | 3.0 | 4.0 | 0 | 0.0 | False |
| admission_source_id | 9 | Not Available | Unclear description | num_lab_procedures | 95 | 95 | 0 | 42.0 | 50.0 | 56.0 | 0 | 0.0 | False |
| admission_source_id | 9 | Not Available | Unclear description | num_procedures | 95 | 95 | 0 | 0.0 | 0.0 | 0.0 | 72 | 75.78947368421052 | False |
| admission_source_id | 9 | Not Available | Unclear description | num_medications | 95 | 95 | 0 | 7.0 | 11.0 | 13.0 | 0 | 0.0 | False |
| admission_source_id | 9 | Not Available | Unclear description | number_outpatient | 95 | 95 | 0 | 0.0 | 0.0 | 0.0 | 95 | 100.0 | False |
| admission_source_id | 9 | Not Available | Unclear description | number_emergency | 95 | 95 | 0 | 0.0 | 0.0 | 0.0 | 95 | 100.0 | False |
| admission_source_id | 9 | Not Available | Unclear description | number_inpatient | 95 | 95 | 0 | 0.0 | 0.0 | 0.0 | 95 | 100.0 | False |
| admission_source_id | 9 | Not Available | Unclear description | number_diagnoses | 95 | 95 | 0 | 4.0 | 5.0 | 5.0 | 0 | 0.0 | False |
| admission_source_id | 10 | Transfer from critial access hospital | Mapped | time_in_hospital | 7 | 7 | 0 | 2.0 | 3.0 | 7.5 | 0 | 0.0 | True |
| admission_source_id | 10 | Transfer from critial access hospital | Mapped | num_lab_procedures | 7 | 7 | 0 | 34.0 | 47.0 | 55.0 | 0 | 0.0 | True |
| admission_source_id | 10 | Transfer from critial access hospital | Mapped | num_procedures | 7 | 7 | 0 | 0.0 | 2.0 | 6.0 | 3 | 42.857142857142854 | True |
| admission_source_id | 10 | Transfer from critial access hospital | Mapped | num_medications | 7 | 7 | 0 | 13.5 | 17.0 | 25.5 | 0 | 0.0 | True |
| admission_source_id | 10 | Transfer from critial access hospital | Mapped | number_outpatient | 7 | 7 | 0 | 0.0 | 0.0 | 0.0 | 7 | 100.0 | True |
| admission_source_id | 10 | Transfer from critial access hospital | Mapped | number_emergency | 7 | 7 | 0 | 0.0 | 0.0 | 0.0 | 7 | 100.0 | True |
| admission_source_id | 10 | Transfer from critial access hospital | Mapped | number_inpatient | 7 | 7 | 0 | 0.0 | 0.0 | 0.0 | 6 | 85.71428571428571 | True |
| admission_source_id | 10 | Transfer from critial access hospital | Mapped | number_diagnoses | 7 | 7 | 0 | 9.0 | 9.0 | 9.0 | 0 | 0.0 | True |
| admission_source_id | 11 | Normal Delivery | Mapped | time_in_hospital | 1 | 1 | 0 | 3.0 | 3.0 | 3.0 | 0 | 0.0 | True |
| admission_source_id | 11 | Normal Delivery | Mapped | num_lab_procedures | 1 | 1 | 0 | 1.0 | 1.0 | 1.0 | 0 | 0.0 | True |
| admission_source_id | 11 | Normal Delivery | Mapped | num_procedures | 1 | 1 | 0 | 2.0 | 2.0 | 2.0 | 0 | 0.0 | True |
| admission_source_id | 11 | Normal Delivery | Mapped | num_medications | 1 | 1 | 0 | 4.0 | 4.0 | 4.0 | 0 | 0.0 | True |
| admission_source_id | 11 | Normal Delivery | Mapped | number_outpatient | 1 | 1 | 0 | 0.0 | 0.0 | 0.0 | 1 | 100.0 | True |
| admission_source_id | 11 | Normal Delivery | Mapped | number_emergency | 1 | 1 | 0 | 0.0 | 0.0 | 0.0 | 1 | 100.0 | True |
| admission_source_id | 11 | Normal Delivery | Mapped | number_inpatient | 1 | 1 | 0 | 0.0 | 0.0 | 0.0 | 1 | 100.0 | True |
| admission_source_id | 11 | Normal Delivery | Mapped | number_diagnoses | 1 | 1 | 0 | 7.0 | 7.0 | 7.0 | 0 | 0.0 | True |
| admission_source_id | 13 | Sick Baby | Mapped | time_in_hospital | 1 | 1 | 0 | 3.0 | 3.0 | 3.0 | 0 | 0.0 | True |
| admission_source_id | 13 | Sick Baby | Mapped | num_lab_procedures | 1 | 1 | 0 | 1.0 | 1.0 | 1.0 | 0 | 0.0 | True |
| admission_source_id | 13 | Sick Baby | Mapped | num_procedures | 1 | 1 | 0 | 3.0 | 3.0 | 3.0 | 0 | 0.0 | True |
| admission_source_id | 13 | Sick Baby | Mapped | num_medications | 1 | 1 | 0 | 13.0 | 13.0 | 13.0 | 0 | 0.0 | True |
| admission_source_id | 13 | Sick Baby | Mapped | number_outpatient | 1 | 1 | 0 | 0.0 | 0.0 | 0.0 | 1 | 100.0 | True |
| admission_source_id | 13 | Sick Baby | Mapped | number_emergency | 1 | 1 | 0 | 0.0 | 0.0 | 0.0 | 1 | 100.0 | True |
| admission_source_id | 13 | Sick Baby | Mapped | number_inpatient | 1 | 1 | 0 | 0.0 | 0.0 | 0.0 | 1 | 100.0 | True |
| admission_source_id | 13 | Sick Baby | Mapped | number_diagnoses | 1 | 1 | 0 | 9.0 | 9.0 | 9.0 | 0 | 0.0 | True |
| admission_source_id | 14 | Extramural Birth | Mapped | time_in_hospital | 2 | 2 | 0 | 3.0 | 3.0 | 3.0 | 0 | 0.0 | True |
| admission_source_id | 14 | Extramural Birth | Mapped | num_lab_procedures | 2 | 2 | 0 | 66.0 | 66.0 | 66.0 | 0 | 0.0 | True |
| admission_source_id | 14 | Extramural Birth | Mapped | num_procedures | 2 | 2 | 0 | 0.5 | 1.0 | 1.5 | 1 | 50.0 | True |
| admission_source_id | 14 | Extramural Birth | Mapped | num_medications | 2 | 2 | 0 | 10.5 | 13.0 | 15.5 | 0 | 0.0 | True |
| admission_source_id | 14 | Extramural Birth | Mapped | number_outpatient | 2 | 2 | 0 | 0.0 | 0.0 | 0.0 | 2 | 100.0 | True |
| admission_source_id | 14 | Extramural Birth | Mapped | number_emergency | 2 | 2 | 0 | 0.0 | 0.0 | 0.0 | 2 | 100.0 | True |
| admission_source_id | 14 | Extramural Birth | Mapped | number_inpatient | 2 | 2 | 0 | 0.0 | 0.0 | 0.0 | 2 | 100.0 | True |
| admission_source_id | 14 | Extramural Birth | Mapped | number_diagnoses | 2 | 2 | 0 | 6.0 | 7.0 | 8.0 | 0 | 0.0 | True |
| admission_source_id | 17 | NULL | Unclear description | time_in_hospital | 4821 | 4821 | 0 | 2.0 | 3.0 | 5.0 | 0 | 0.0 | False |
| admission_source_id | 17 | NULL | Unclear description | num_lab_procedures | 4821 | 4821 | 0 | 18.0 | 25.0 | 55.0 | 0 | 0.0 | False |
| admission_source_id | 17 | NULL | Unclear description | num_procedures | 4821 | 4821 | 0 | 0.0 | 1.0 | 2.0 | 2009 | 41.67185231279817 | False |
| admission_source_id | 17 | NULL | Unclear description | num_medications | 4821 | 4821 | 0 | 11.0 | 15.0 | 21.0 | 0 | 0.0 | False |
| admission_source_id | 17 | NULL | Unclear description | number_outpatient | 4821 | 4821 | 0 | 0.0 | 0.0 | 0.0 | 3640 | 75.50300767475628 | False |
| admission_source_id | 17 | NULL | Unclear description | number_emergency | 4821 | 4821 | 0 | 0.0 | 0.0 | 0.0 | 4251 | 88.17672682016179 | False |
| admission_source_id | 17 | NULL | Unclear description | number_inpatient | 4821 | 4821 | 0 | 0.0 | 0.0 | 0.0 | 4167 | 86.4343497199751 | False |
| admission_source_id | 17 | NULL | Unclear description | number_diagnoses | 4821 | 4821 | 0 | 6.0 | 8.0 | 9.0 | 0 | 0.0 | False |
| admission_source_id | 20 | Not Mapped | Unclear description | time_in_hospital | 153 | 153 | 0 | 2.0 | 4.0 | 6.0 | 0 | 0.0 | False |
| admission_source_id | 20 | Not Mapped | Unclear description | num_lab_procedures | 153 | 153 | 0 | 35.0 | 46.0 | 56.0 | 0 | 0.0 | False |
| admission_source_id | 20 | Not Mapped | Unclear description | num_procedures | 153 | 153 | 0 | 1.0 | 2.0 | 4.0 | 22 | 14.379084967320262 | False |
| admission_source_id | 20 | Not Mapped | Unclear description | num_medications | 153 | 153 | 0 | 12.0 | 17.0 | 23.0 | 0 | 0.0 | False |
| admission_source_id | 20 | Not Mapped | Unclear description | number_outpatient | 153 | 153 | 0 | 0.0 | 0.0 | 0.0 | 146 | 95.42483660130719 | False |
| admission_source_id | 20 | Not Mapped | Unclear description | number_emergency | 153 | 153 | 0 | 0.0 | 0.0 | 0.0 | 143 | 93.4640522875817 | False |
| admission_source_id | 20 | Not Mapped | Unclear description | number_inpatient | 153 | 153 | 0 | 0.0 | 0.0 | 1.0 | 110 | 71.89542483660131 | False |
| admission_source_id | 20 | Not Mapped | Unclear description | number_diagnoses | 153 | 153 | 0 | 8.0 | 9.0 | 9.0 | 0 | 0.0 | False |
| admission_source_id | 22 | Transfer from hospital inpt/same fac reslt in a sep claim | Mapped | time_in_hospital | 4 | 4 | 0 | 5.5 | 8.0 | 9.5 | 0 | 0.0 | True |
| admission_source_id | 22 | Transfer from hospital inpt/same fac reslt in a sep claim | Mapped | num_lab_procedures | 4 | 4 | 0 | 4.75 | 22.5 | 39.25 | 0 | 0.0 | True |
| admission_source_id | 22 | Transfer from hospital inpt/same fac reslt in a sep claim | Mapped | num_procedures | 4 | 4 | 0 | 0.75 | 1.5 | 3.0 | 1 | 25.0 | True |
| admission_source_id | 22 | Transfer from hospital inpt/same fac reslt in a sep claim | Mapped | num_medications | 4 | 4 | 0 | 14.75 | 21.0 | 28.5 | 0 | 0.0 | True |
| admission_source_id | 22 | Transfer from hospital inpt/same fac reslt in a sep claim | Mapped | number_outpatient | 4 | 4 | 0 | 0.0 | 0.0 | 0.0 | 4 | 100.0 | True |
| admission_source_id | 22 | Transfer from hospital inpt/same fac reslt in a sep claim | Mapped | number_emergency | 4 | 4 | 0 | 0.0 | 0.0 | 0.0 | 4 | 100.0 | True |
| admission_source_id | 22 | Transfer from hospital inpt/same fac reslt in a sep claim | Mapped | number_inpatient | 4 | 4 | 0 | 0.75 | 1.0 | 1.0 | 1 | 25.0 | True |
| admission_source_id | 22 | Transfer from hospital inpt/same fac reslt in a sep claim | Mapped | number_diagnoses | 4 | 4 | 0 | 9.0 | 9.0 | 9.0 | 0 | 0.0 | True |
| admission_source_id | 25 | Transfer from Ambulatory Surgery Center | Mapped | time_in_hospital | 2 | 2 | 0 | 5.0 | 6.0 | 7.0 | 0 | 0.0 | True |
| admission_source_id | 25 | Transfer from Ambulatory Surgery Center | Mapped | num_lab_procedures | 2 | 2 | 0 | 52.25 | 54.5 | 56.75 | 0 | 0.0 | True |
| admission_source_id | 25 | Transfer from Ambulatory Surgery Center | Mapped | num_procedures | 2 | 2 | 0 | 3.5 | 4.0 | 4.5 | 0 | 0.0 | True |
| admission_source_id | 25 | Transfer from Ambulatory Surgery Center | Mapped | num_medications | 2 | 2 | 0 | 18.5 | 20.0 | 21.5 | 0 | 0.0 | True |
| admission_source_id | 25 | Transfer from Ambulatory Surgery Center | Mapped | number_outpatient | 2 | 2 | 0 | 0.0 | 0.0 | 0.0 | 2 | 100.0 | True |
| admission_source_id | 25 | Transfer from Ambulatory Surgery Center | Mapped | number_emergency | 2 | 2 | 0 | 0.0 | 0.0 | 0.0 | 2 | 100.0 | True |
| admission_source_id | 25 | Transfer from Ambulatory Surgery Center | Mapped | number_inpatient | 2 | 2 | 0 | 0.0 | 0.0 | 0.0 | 2 | 100.0 | True |
| admission_source_id | 25 | Transfer from Ambulatory Surgery Center | Mapped | number_diagnoses | 2 | 2 | 0 | 9.0 | 9.0 | 9.0 | 0 | 0.0 | True |

</details>

### Figure demographic_distributions

![Age, race and gender distributions in the representative cohort.](assets/figures/eda/demographic_distributions.png)

Age, race and gender distributions in the representative cohort.

### Figure admission_type_source

![The matrix shows the share of each source within an admission type. Compare percentages within a row.](assets/figures/eda/admission_type_source.png)

The matrix shows the share of each source within an admission type. Compare percentages within a row.

## Prior service use and the current encounter

The fields `number_outpatient`, `number_emergency` and `number_inpatient` count recorded outpatient, emergency and inpatient visits in the year preceding the representative encounter. All three counts are zero for 51,784/69,990 patients (73.99%). Percentiles among patients with a positive count describe the distribution within the smaller group with recorded use.

Q1, median and Q3 are the 25th, 50th and 75th percentiles. For medications recorded in the current encounter, these values are 10, 14 and 20.

The median number of medications is 10 among 10,470 encounters lasting one day and 24 among 642 encounters lasting 14 days. Both measures describe the same encounter. Read the age plots with their group sizes because the age bands differ in population.

### Table numeric_profile

Summary statistics for the eight numeric fields, including valid values, zeros, quartiles and upper percentiles.

[Download the complete CSV](assets/tables/eda/numeric_profile.csv)

<details>
<summary>Show all 8 rows and 12 columns</summary>

| column | valid | missing | zero_count | zero_percent_of_valid | min | q1 | median | q3 | p95 | p99 | max |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| time_in_hospital | 69990 | 0 | 0 | 0.0 | 1 | 2.0 | 3.0 | 6.0 | 11.0 | 13.0 | 14 |
| num_lab_procedures | 69990 | 0 | 0 | 0.0 | 1 | 31.0 | 44.0 | 57.0 | 73.0 | 85.0 | 132 |
| num_procedures | 69990 | 0 | 30841 | 44.06486640948707 | 0 | 0.0 | 1.0 | 2.0 | 6.0 | 6.0 | 6 |
| num_medications | 69990 | 0 | 0 | 0.0 | 1 | 10.0 | 14.0 | 20.0 | 31.0 | 44.0 | 81 |
| number_outpatient | 69990 | 0 | 60868 | 86.96670952993284 | 0 | 0.0 | 0.0 | 0.0 | 2.0 | 4.0 | 42 |
| number_emergency | 69990 | 0 | 64889 | 92.71181597371053 | 0 | 0.0 | 0.0 | 0.0 | 1.0 | 2.0 | 42 |
| number_inpatient | 69990 | 0 | 61795 | 88.29118445492213 | 0 | 0.0 | 0.0 | 0.0 | 1.0 | 3.0 | 12 |
| number_diagnoses | 69990 | 0 | 0 | 0.0 | 1 | 6.0 | 8.0 | 9.0 | 9.0 | 9.0 | 16 |

</details>

### Table numeric_frequency

Patient counts at every observed numeric value, including the tails.

[Download the complete CSV](assets/tables/eda/numeric_frequency.csv)

<details>
<summary>Show all 292 rows and 4 columns</summary>

| column | value | patients | valid |
| --- | --- | --- | --- |
| time_in_hospital | 1 | 10470 | 69990 |
| time_in_hospital | 2 | 12183 | 69990 |
| time_in_hospital | 3 | 12493 | 69990 |
| time_in_hospital | 4 | 9423 | 69990 |
| time_in_hospital | 5 | 6699 | 69990 |
| time_in_hospital | 6 | 5050 | 69990 |
| time_in_hospital | 7 | 3903 | 69990 |
| time_in_hospital | 8 | 2843 | 69990 |
| time_in_hospital | 9 | 1911 | 69990 |
| time_in_hospital | 10 | 1507 | 69990 |
| time_in_hospital | 11 | 1189 | 69990 |
| time_in_hospital | 12 | 916 | 69990 |
| time_in_hospital | 13 | 761 | 69990 |
| time_in_hospital | 14 | 642 | 69990 |
| num_lab_procedures | 1 | 2254 | 69990 |
| num_lab_procedures | 2 | 773 | 69990 |
| num_lab_procedures | 3 | 506 | 69990 |
| num_lab_procedures | 4 | 295 | 69990 |
| num_lab_procedures | 5 | 213 | 69990 |
| num_lab_procedures | 6 | 199 | 69990 |
| num_lab_procedures | 7 | 259 | 69990 |
| num_lab_procedures | 8 | 266 | 69990 |
| num_lab_procedures | 9 | 681 | 69990 |
| num_lab_procedures | 10 | 582 | 69990 |
| num_lab_procedures | 11 | 480 | 69990 |
| num_lab_procedures | 12 | 369 | 69990 |
| num_lab_procedures | 13 | 295 | 69990 |
| num_lab_procedures | 14 | 259 | 69990 |
| num_lab_procedures | 15 | 283 | 69990 |
| num_lab_procedures | 16 | 358 | 69990 |
| num_lab_procedures | 17 | 472 | 69990 |
| num_lab_procedures | 18 | 482 | 69990 |
| num_lab_procedures | 19 | 710 | 69990 |
| num_lab_procedures | 20 | 575 | 69990 |
| num_lab_procedures | 21 | 534 | 69990 |
| num_lab_procedures | 22 | 496 | 69990 |
| num_lab_procedures | 23 | 598 | 69990 |
| num_lab_procedures | 24 | 529 | 69990 |
| num_lab_procedures | 25 | 729 | 69990 |
| num_lab_procedures | 26 | 775 | 69990 |
| num_lab_procedures | 27 | 599 | 69990 |
| num_lab_procedures | 28 | 757 | 69990 |
| num_lab_procedures | 29 | 936 | 69990 |
| num_lab_procedures | 30 | 929 | 69990 |
| num_lab_procedures | 31 | 936 | 69990 |
| num_lab_procedures | 32 | 951 | 69990 |
| num_lab_procedures | 33 | 916 | 69990 |
| num_lab_procedures | 34 | 1120 | 69990 |
| num_lab_procedures | 35 | 1314 | 69990 |
| num_lab_procedures | 36 | 1290 | 69990 |
| num_lab_procedures | 37 | 1421 | 69990 |
| num_lab_procedures | 38 | 1521 | 69990 |
| num_lab_procedures | 39 | 1429 | 69990 |
| num_lab_procedures | 40 | 1483 | 69990 |
| num_lab_procedures | 41 | 1418 | 69990 |
| num_lab_procedures | 42 | 1390 | 69990 |
| num_lab_procedures | 43 | 1862 | 69990 |
| num_lab_procedures | 44 | 1637 | 69990 |
| num_lab_procedures | 45 | 1593 | 69990 |
| num_lab_procedures | 46 | 1510 | 69990 |
| num_lab_procedures | 47 | 1484 | 69990 |
| num_lab_procedures | 48 | 1386 | 69990 |
| num_lab_procedures | 49 | 1363 | 69990 |
| num_lab_procedures | 50 | 1303 | 69990 |
| num_lab_procedures | 51 | 1305 | 69990 |
| num_lab_procedures | 52 | 1214 | 69990 |
| num_lab_procedures | 53 | 1198 | 69990 |
| num_lab_procedures | 54 | 1276 | 69990 |
| num_lab_procedures | 55 | 1253 | 69990 |
| num_lab_procedures | 56 | 1226 | 69990 |
| num_lab_procedures | 57 | 1200 | 69990 |
| num_lab_procedures | 58 | 1149 | 69990 |
| num_lab_procedures | 59 | 1115 | 69990 |
| num_lab_procedures | 60 | 1074 | 69990 |
| num_lab_procedures | 61 | 1096 | 69990 |
| num_lab_procedures | 62 | 1029 | 69990 |
| num_lab_procedures | 63 | 963 | 69990 |
| num_lab_procedures | 64 | 884 | 69990 |
| num_lab_procedures | 65 | 878 | 69990 |
| num_lab_procedures | 66 | 841 | 69990 |
| num_lab_procedures | 67 | 788 | 69990 |
| num_lab_procedures | 68 | 714 | 69990 |
| num_lab_procedures | 69 | 667 | 69990 |
| num_lab_procedures | 70 | 577 | 69990 |
| num_lab_procedures | 71 | 558 | 69990 |
| num_lab_procedures | 72 | 540 | 69990 |
| num_lab_procedures | 73 | 459 | 69990 |
| num_lab_procedures | 74 | 424 | 69990 |
| num_lab_procedures | 75 | 369 | 69990 |
| num_lab_procedures | 76 | 334 | 69990 |
| num_lab_procedures | 77 | 308 | 69990 |
| num_lab_procedures | 78 | 244 | 69990 |
| num_lab_procedures | 79 | 224 | 69990 |
| num_lab_procedures | 80 | 208 | 69990 |
| num_lab_procedures | 81 | 189 | 69990 |
| num_lab_procedures | 82 | 147 | 69990 |
| num_lab_procedures | 83 | 162 | 69990 |
| num_lab_procedures | 84 | 114 | 69990 |
| num_lab_procedures | 85 | 110 | 69990 |
| num_lab_procedures | 86 | 88 | 69990 |
| num_lab_procedures | 87 | 68 | 69990 |
| num_lab_procedures | 88 | 73 | 69990 |
| num_lab_procedures | 89 | 51 | 69990 |
| num_lab_procedures | 90 | 46 | 69990 |
| num_lab_procedures | 91 | 45 | 69990 |
| num_lab_procedures | 92 | 36 | 69990 |
| num_lab_procedures | 93 | 38 | 69990 |
| num_lab_procedures | 94 | 36 | 69990 |
| num_lab_procedures | 95 | 35 | 69990 |
| num_lab_procedures | 96 | 19 | 69990 |
| num_lab_procedures | 97 | 21 | 69990 |
| num_lab_procedures | 98 | 18 | 69990 |
| num_lab_procedures | 99 | 6 | 69990 |
| num_lab_procedures | 100 | 11 | 69990 |
| num_lab_procedures | 101 | 7 | 69990 |
| num_lab_procedures | 102 | 4 | 69990 |
| num_lab_procedures | 103 | 6 | 69990 |
| num_lab_procedures | 104 | 2 | 69990 |
| num_lab_procedures | 105 | 3 | 69990 |
| num_lab_procedures | 106 | 4 | 69990 |
| num_lab_procedures | 107 | 1 | 69990 |
| num_lab_procedures | 108 | 4 | 69990 |
| num_lab_procedures | 109 | 2 | 69990 |
| num_lab_procedures | 111 | 2 | 69990 |
| num_lab_procedures | 113 | 2 | 69990 |
| num_lab_procedures | 114 | 1 | 69990 |
| num_lab_procedures | 118 | 1 | 69990 |
| num_lab_procedures | 120 | 1 | 69990 |
| num_lab_procedures | 121 | 1 | 69990 |
| num_lab_procedures | 132 | 1 | 69990 |
| num_procedures | 0 | 30841 | 69990 |
| num_procedures | 1 | 13998 | 69990 |
| num_procedures | 2 | 8941 | 69990 |
| num_procedures | 3 | 7024 | 69990 |
| num_procedures | 4 | 2961 | 69990 |
| num_procedures | 5 | 2380 | 69990 |
| num_procedures | 6 | 3845 | 69990 |
| num_medications | 1 | 216 | 69990 |
| num_medications | 2 | 391 | 69990 |
| num_medications | 3 | 708 | 69990 |
| num_medications | 4 | 1146 | 69990 |
| num_medications | 5 | 1593 | 69990 |
| num_medications | 6 | 2093 | 69990 |
| num_medications | 7 | 2659 | 69990 |
| num_medications | 8 | 3226 | 69990 |
| num_medications | 9 | 3613 | 69990 |
| num_medications | 10 | 3854 | 69990 |
| num_medications | 11 | 4018 | 69990 |
| num_medications | 12 | 4243 | 69990 |
| num_medications | 13 | 4261 | 69990 |
| num_medications | 14 | 3842 | 69990 |
| num_medications | 15 | 3896 | 69990 |
| num_medications | 16 | 3645 | 69990 |
| num_medications | 17 | 3258 | 69990 |
| num_medications | 18 | 2938 | 69990 |
| num_medications | 19 | 2588 | 69990 |
| num_medications | 20 | 2357 | 69990 |
| num_medications | 21 | 2045 | 69990 |
| num_medications | 22 | 1826 | 69990 |
| num_medications | 23 | 1563 | 69990 |
| num_medications | 24 | 1314 | 69990 |
| num_medications | 25 | 1210 | 69990 |
| num_medications | 26 | 1037 | 69990 |
| num_medications | 27 | 908 | 69990 |
| num_medications | 28 | 793 | 69990 |
| num_medications | 29 | 623 | 69990 |
| num_medications | 30 | 520 | 69990 |
| num_medications | 31 | 450 | 69990 |
| num_medications | 32 | 414 | 69990 |
| num_medications | 33 | 339 | 69990 |
| num_medications | 34 | 281 | 69990 |
| num_medications | 35 | 254 | 69990 |
| num_medications | 36 | 198 | 69990 |
| num_medications | 37 | 197 | 69990 |
| num_medications | 38 | 154 | 69990 |
| num_medications | 39 | 150 | 69990 |
| num_medications | 40 | 128 | 69990 |
| num_medications | 41 | 104 | 69990 |
| num_medications | 42 | 98 | 69990 |
| num_medications | 43 | 91 | 69990 |
| num_medications | 44 | 65 | 69990 |
| num_medications | 45 | 67 | 69990 |
| num_medications | 46 | 73 | 69990 |
| num_medications | 47 | 57 | 69990 |
| num_medications | 48 | 47 | 69990 |
| num_medications | 49 | 50 | 69990 |
| num_medications | 50 | 45 | 69990 |
| num_medications | 51 | 31 | 69990 |
| num_medications | 52 | 44 | 69990 |
| num_medications | 53 | 36 | 69990 |
| num_medications | 54 | 28 | 69990 |
| num_medications | 55 | 20 | 69990 |
| num_medications | 56 | 33 | 69990 |
| num_medications | 57 | 23 | 69990 |
| num_medications | 58 | 18 | 69990 |
| num_medications | 59 | 13 | 69990 |
| num_medications | 60 | 21 | 69990 |
| num_medications | 61 | 12 | 69990 |
| num_medications | 62 | 10 | 69990 |
| num_medications | 63 | 13 | 69990 |
| num_medications | 64 | 7 | 69990 |
| num_medications | 65 | 8 | 69990 |
| num_medications | 66 | 4 | 69990 |
| num_medications | 67 | 5 | 69990 |
| num_medications | 68 | 5 | 69990 |
| num_medications | 69 | 4 | 69990 |
| num_medications | 70 | 2 | 69990 |
| num_medications | 72 | 2 | 69990 |
| num_medications | 74 | 1 | 69990 |
| num_medications | 75 | 2 | 69990 |
| num_medications | 79 | 1 | 69990 |
| num_medications | 81 | 1 | 69990 |
| number_outpatient | 0 | 60868 | 69990 |
| number_outpatient | 1 | 4780 | 69990 |
| number_outpatient | 2 | 1982 | 69990 |
| number_outpatient | 3 | 1096 | 69990 |
| number_outpatient | 4 | 574 | 69990 |
| number_outpatient | 5 | 279 | 69990 |
| number_outpatient | 6 | 122 | 69990 |
| number_outpatient | 7 | 72 | 69990 |
| number_outpatient | 8 | 56 | 69990 |
| number_outpatient | 9 | 36 | 69990 |
| number_outpatient | 10 | 28 | 69990 |
| number_outpatient | 11 | 18 | 69990 |
| number_outpatient | 12 | 13 | 69990 |
| number_outpatient | 13 | 13 | 69990 |
| number_outpatient | 14 | 10 | 69990 |
| number_outpatient | 15 | 10 | 69990 |
| number_outpatient | 16 | 7 | 69990 |
| number_outpatient | 17 | 4 | 69990 |
| number_outpatient | 18 | 2 | 69990 |
| number_outpatient | 19 | 1 | 69990 |
| number_outpatient | 20 | 3 | 69990 |
| number_outpatient | 21 | 1 | 69990 |
| number_outpatient | 22 | 2 | 69990 |
| number_outpatient | 23 | 1 | 69990 |
| number_outpatient | 24 | 2 | 69990 |
| number_outpatient | 25 | 1 | 69990 |
| number_outpatient | 26 | 1 | 69990 |
| number_outpatient | 27 | 2 | 69990 |
| number_outpatient | 29 | 1 | 69990 |
| number_outpatient | 33 | 2 | 69990 |
| number_outpatient | 35 | 1 | 69990 |
| number_outpatient | 36 | 1 | 69990 |
| number_outpatient | 42 | 1 | 69990 |
| number_emergency | 0 | 64889 | 69990 |
| number_emergency | 1 | 3883 | 69990 |
| number_emergency | 2 | 789 | 69990 |
| number_emergency | 3 | 242 | 69990 |
| number_emergency | 4 | 95 | 69990 |
| number_emergency | 5 | 32 | 69990 |
| number_emergency | 6 | 26 | 69990 |
| number_emergency | 7 | 8 | 69990 |
| number_emergency | 8 | 9 | 69990 |
| number_emergency | 9 | 4 | 69990 |
| number_emergency | 10 | 5 | 69990 |
| number_emergency | 11 | 2 | 69990 |
| number_emergency | 13 | 1 | 69990 |
| number_emergency | 16 | 1 | 69990 |
| number_emergency | 20 | 1 | 69990 |
| number_emergency | 25 | 1 | 69990 |
| number_emergency | 37 | 1 | 69990 |
| number_emergency | 42 | 1 | 69990 |
| number_inpatient | 0 | 61795 | 69990 |
| number_inpatient | 1 | 5798 | 69990 |
| number_inpatient | 2 | 1501 | 69990 |
| number_inpatient | 3 | 463 | 69990 |
| number_inpatient | 4 | 228 | 69990 |
| number_inpatient | 5 | 102 | 69990 |
| number_inpatient | 6 | 55 | 69990 |
| number_inpatient | 7 | 19 | 69990 |
| number_inpatient | 8 | 13 | 69990 |
| number_inpatient | 9 | 7 | 69990 |
| number_inpatient | 10 | 5 | 69990 |
| number_inpatient | 11 | 2 | 69990 |
| number_inpatient | 12 | 2 | 69990 |
| number_diagnoses | 1 | 193 | 69990 |
| number_diagnoses | 2 | 881 | 69990 |
| number_diagnoses | 3 | 2357 | 69990 |
| number_diagnoses | 4 | 4442 | 69990 |
| number_diagnoses | 5 | 8881 | 69990 |
| number_diagnoses | 6 | 7566 | 69990 |
| number_diagnoses | 7 | 7487 | 69990 |
| number_diagnoses | 8 | 7391 | 69990 |
| number_diagnoses | 9 | 30719 | 69990 |
| number_diagnoses | 10 | 9 | 69990 |
| number_diagnoses | 11 | 6 | 69990 |
| number_diagnoses | 12 | 6 | 69990 |
| number_diagnoses | 13 | 10 | 69990 |
| number_diagnoses | 14 | 5 | 69990 |
| number_diagnoses | 15 | 7 | 69990 |
| number_diagnoses | 16 | 30 | 69990 |

</details>

### Table prior_visit_coverage

The number of service types with at least one prior visit. Each patient belongs to one level from zero to three.

[Download the complete CSV](assets/tables/eda/prior_visit_coverage.csv)

| service_types_with_prior_visits | patients | cohort_size | percent |
| --- | --- | --- | --- |
| 0 | 51784 | 69990 | 73.98771253036148 |
| 1 | 14486 | 69990 | 20.69724246320903 |
| 2 | 3228 | 69990 | 4.612087441063009 |
| 3 | 492 | 69990 | 0.7029575653664809 |
| — | 0 | 69990 | 0.0 |

### Table prior_visit_positive_profile

Percentiles within patients with at least one visit of the specified service type.

[Download the complete CSV](assets/tables/eda/prior_visit_positive_profile.csv)

| column | positive_count | min | q1 | median | q3 | p95 | p99 | max |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| number_outpatient | 9122 | 1 | 1.0 | 1.0 | 3.0 | 5.0 | 11.0 | 42 |
| number_emergency | 5101 | 1 | 1.0 | 1.0 | 1.0 | 3.0 | 6.0 | 42 |
| number_inpatient | 8195 | 1 | 1.0 | 1.0 | 2.0 | 4.0 | 6.0 | 12 |

### Table age_prior_visits

Counts and percentages with prior visits by age band and service. Each age band is the denominator.

[Download the complete CSV](assets/tables/eda/age_prior_visits.csv)

<details>
<summary>Show all 30 rows and 6 columns</summary>

| age | service | patients | valid | positive | percent_of_age_group |
| --- | --- | --- | --- | --- | --- |
| [0-10) | number_outpatient | 153 | 153 | 2 | 1.3071895424836601 |
| [0-10) | number_emergency | 153 | 153 | 3 | 1.9607843137254901 |
| [0-10) | number_inpatient | 153 | 153 | 6 | 3.9215686274509802 |
| [10-20) | number_outpatient | 534 | 534 | 37 | 6.928838951310861 |
| [10-20) | number_emergency | 534 | 534 | 43 | 8.05243445692884 |
| [10-20) | number_inpatient | 534 | 534 | 43 | 8.05243445692884 |
| [20-30) | number_outpatient | 1121 | 1121 | 120 | 10.704727921498662 |
| [20-30) | number_emergency | 1121 | 1121 | 127 | 11.329170383586083 |
| [20-30) | number_inpatient | 1121 | 1121 | 109 | 9.723461195361285 |
| [30-40) | number_outpatient | 2692 | 2692 | 292 | 10.846953937592868 |
| [30-40) | number_emergency | 2692 | 2692 | 280 | 10.401188707280832 |
| [30-40) | number_inpatient | 2692 | 2692 | 256 | 9.50965824665676 |
| [40-50) | number_outpatient | 6828 | 6828 | 784 | 11.482132396016404 |
| [40-50) | number_emergency | 6828 | 6828 | 647 | 9.47568834212068 |
| [40-50) | number_inpatient | 6828 | 6828 | 695 | 10.17867603983597 |
| [50-60) | number_outpatient | 12351 | 12351 | 1530 | 12.38766091814428 |
| [50-60) | number_emergency | 12351 | 12351 | 948 | 7.675491863007044 |
| [50-60) | number_inpatient | 12351 | 12351 | 1328 | 10.752165816533074 |
| [60-70) | number_outpatient | 15689 | 15689 | 2136 | 13.614634457263051 |
| [60-70) | number_emergency | 15689 | 15689 | 998 | 6.361144751099497 |
| [60-70) | number_inpatient | 15689 | 15689 | 1823 | 11.619606093441265 |
| [70-80) | number_outpatient | 17751 | 17751 | 2460 | 13.858374176102755 |
| [70-80) | number_emergency | 17751 | 17751 | 1118 | 6.298236719058081 |
| [70-80) | number_inpatient | 17751 | 17751 | 2284 | 12.86688073911329 |
| [80-90) | number_outpatient | 11110 | 11110 | 1562 | 14.05940594059406 |
| [80-90) | number_emergency | 11110 | 11110 | 818 | 7.3627362736273625 |
| [80-90) | number_inpatient | 11110 | 11110 | 1454 | 13.087308730873087 |
| [90-100) | number_outpatient | 1761 | 1761 | 199 | 11.300397501419647 |
| [90-100) | number_emergency | 1761 | 1761 | 119 | 6.757524134014765 |
| [90-100) | number_inpatient | 1761 | 1761 | 197 | 11.186825667234526 |

</details>

### Table stay_service_summary

Valid counts and quartiles for current-encounter services by length of stay.

[Download the complete CSV](assets/tables/eda/stay_service_summary.csv)

<details>
<summary>Show all 42 rows and 7 columns</summary>

| time_in_hospital | measure | patients | valid | q1 | median | q3 |
| --- | --- | --- | --- | --- | --- | --- |
| 1 | num_lab_procedures | 10470 | 10470 | 19.0 | 35.0 | 45.0 |
| 1 | num_procedures | 10470 | 10470 | 0.0 | 0.0 | 2.0 |
| 1 | num_medications | 10470 | 10470 | 7.0 | 10.0 | 14.0 |
| 2 | num_lab_procedures | 12183 | 12183 | 26.0 | 40.0 | 50.0 |
| 2 | num_procedures | 12183 | 12183 | 0.0 | 0.0 | 2.0 |
| 2 | num_medications | 12183 | 12183 | 8.0 | 12.0 | 15.0 |
| 3 | num_lab_procedures | 12493 | 12493 | 28.0 | 42.0 | 54.0 |
| 3 | num_procedures | 12493 | 12493 | 0.0 | 1.0 | 2.0 |
| 3 | num_medications | 12493 | 12493 | 10.0 | 13.0 | 18.0 |
| 4 | num_lab_procedures | 9423 | 9423 | 33.0 | 45.0 | 57.0 |
| 4 | num_procedures | 9423 | 9423 | 0.0 | 1.0 | 2.0 |
| 4 | num_medications | 9423 | 9423 | 11.0 | 15.0 | 19.0 |
| 5 | num_lab_procedures | 6699 | 6699 | 36.0 | 48.0 | 60.0 |
| 5 | num_procedures | 6699 | 6699 | 0.0 | 1.0 | 2.0 |
| 5 | num_medications | 6699 | 6699 | 12.0 | 16.0 | 21.0 |
| 6 | num_lab_procedures | 5050 | 5050 | 38.0 | 50.0 | 62.0 |
| 6 | num_procedures | 5050 | 5050 | 0.0 | 1.0 | 3.0 |
| 6 | num_medications | 5050 | 5050 | 13.0 | 17.0 | 22.0 |
| 7 | num_lab_procedures | 3903 | 3903 | 40.0 | 52.0 | 63.0 |
| 7 | num_procedures | 3903 | 3903 | 0.0 | 1.0 | 3.0 |
| 7 | num_medications | 3903 | 3903 | 14.0 | 18.0 | 24.0 |
| 8 | num_lab_procedures | 2843 | 2843 | 40.0 | 54.0 | 65.0 |
| 8 | num_procedures | 2843 | 2843 | 0.0 | 2.0 | 3.0 |
| 8 | num_medications | 2843 | 2843 | 14.0 | 19.0 | 26.0 |
| 9 | num_lab_procedures | 1911 | 1911 | 42.0 | 55.0 | 68.0 |
| 9 | num_procedures | 1911 | 1911 | 0.0 | 2.0 | 3.0 |
| 9 | num_medications | 1911 | 1911 | 15.0 | 21.0 | 27.0 |
| 10 | num_lab_procedures | 1507 | 1507 | 44.0 | 57.0 | 68.0 |
| 10 | num_procedures | 1507 | 1507 | 0.0 | 2.0 | 3.5 |
| 10 | num_medications | 1507 | 1507 | 16.0 | 22.0 | 29.0 |
| 11 | num_lab_procedures | 1189 | 1189 | 44.0 | 57.0 | 69.0 |
| 11 | num_procedures | 1189 | 1189 | 1.0 | 2.0 | 4.0 |
| 11 | num_medications | 1189 | 1189 | 16.0 | 22.0 | 29.0 |
| 12 | num_lab_procedures | 916 | 916 | 43.75 | 58.0 | 70.0 |
| 12 | num_procedures | 916 | 916 | 1.0 | 2.0 | 4.0 |
| 12 | num_medications | 916 | 916 | 17.0 | 23.0 | 29.25 |
| 13 | num_lab_procedures | 761 | 761 | 46.0 | 59.0 | 70.0 |
| 13 | num_procedures | 761 | 761 | 1.0 | 2.0 | 4.0 |
| 13 | num_medications | 761 | 761 | 17.0 | 23.0 | 31.0 |
| 14 | num_lab_procedures | 642 | 642 | 44.0 | 57.0 | 70.0 |
| 14 | num_procedures | 642 | 642 | 1.0 | 2.0 | 4.0 |
| 14 | num_medications | 642 | 642 | 17.0 | 24.0 | 32.0 |

</details>

### Figure prior_visit_distributions

![Each row separates zero from positive counts and then shows the distribution among positive counts.](assets/figures/eda/prior_visit_distributions.png)

Each row separates zero from positive counts and then shows the distribution among positive counts.

### Figure age_prior_visit_distributions

![Prior-use percentages by age band, with group sizes.](assets/figures/eda/age_prior_visit_distributions.png)

Prior-use percentages by age band, with group sizes.

### Figure encounter_numeric_distributions

![Distributions of stay length and service counts in the current encounter.](assets/figures/eda/encounter_numeric_distributions.png)

Distributions of stay length and service counts in the current encounter.

### Figure stay_service_distributions

![Medians and spread of current-encounter services by length of stay, with group sizes.](assets/figures/eda/stay_service_distributions.png)

Medians and spread of current-encounter services by length of stay, with group sizes.

## Laboratory and medication documentation

Coverage is examined before laboratory result levels. Among patients with both results, 215/246 (87.40%) belong to admission type code 6. Within code 6 itself, 215/4,516 patients (4.76%) have both results. The code description is `NULL`. The two percentages use different denominators.

Neither result is recorded for 39,726/51,784 patients with no recorded prior visits (76.71%) and 14,315/18,206 patients with at least one recorded prior visit (78.63%).

Among the 12 retained medication fields, `No`, `Steady`, `Up` and `Down` represent different source statuses. A total of 22,129 patients have a valid `Steady`, `Up` or `Down` status for at least two retained medications. Of 35,722 patients with a recorded insulin status, 7,298 also have a recorded metformin status. A patient can contribute to more than one insulin–medication pair.

The source-flag reconciliation identifies 34 patients with `diabetesMed = Yes` and no valid non-No status in the retained medication fields. All 34 have a matching status in an excluded source medication field. Among 14,247 patients with `change = Ch` and no `Up` or `Down` in retained fields, one has a matching adjustment in an excluded field. These checks describe recorded fields and do not establish why a flag was set.

### Table lab_recording_by_prior_history

Laboratory recording patterns within prior-history groups. group_patients is the denominator.

[Download the complete CSV](assets/tables/eda/lab_recording_by_prior_history.csv)

<details>
<summary>Show all 15 rows and 6 columns</summary>

| prior_history | lab_recording_pattern | patients | group_patients | percent_of_group | small_cell |
| --- | --- | --- | --- | --- | --- |
| no_recorded_prior_visits | neither | 39726 | 51784 | 76.71481538699211 | False |
| no_recorded_prior_visits | a1c_only | 10073 | 51784 | 19.45195427158968 | False |
| no_recorded_prior_visits | glucose_only | 1802 | 51784 | 3.4798393326123898 | False |
| no_recorded_prior_visits | both | 183 | 51784 | 0.35339100880580876 | False |
| no_recorded_prior_visits | unknown | 0 | 51784 | 0.0 | True |
| any_recorded_prior_visit | neither | 14315 | 18206 | 78.62792485993629 | False |
| any_recorded_prior_visit | a1c_only | 2527 | 18206 | 13.880039547401955 | False |
| any_recorded_prior_visit | glucose_only | 1301 | 18206 | 7.145995825552016 | False |
| any_recorded_prior_visit | both | 63 | 18206 | 0.34603976710974405 | False |
| any_recorded_prior_visit | unknown | 0 | 18206 | 0.0 | True |
| unknown | neither | 0 | 0 | — | True |
| unknown | a1c_only | 0 | 0 | — | True |
| unknown | glucose_only | 0 | 0 | — | True |
| unknown | both | 0 | 0 | — | True |
| unknown | unknown | 0 | 0 | — | True |

</details>

### Table lab_recording_by_characteristic

Recording patterns within each level of the selected characteristics. Read characteristic and value before percent_of_group.

[Download the complete CSV](assets/tables/eda/lab_recording_by_characteristic.csv)

<details>
<summary>Show all 245 rows and 7 columns</summary>

| characteristic | value | lab_recording_pattern | patients | group_patients | percent_of_group | small_cell |
| --- | --- | --- | --- | --- | --- | --- |
| age | [0-10) | neither | 61 | 153 | 39.869281045751634 | False |
| age | [0-10) | a1c_only | 92 | 153 | 60.130718954248366 | False |
| age | [0-10) | glucose_only | 0 | 153 | 0.0 | True |
| age | [0-10) | both | 0 | 153 | 0.0 | True |
| age | [0-10) | unknown | 0 | 153 | 0.0 | True |
| age | [10-20) | neither | 259 | 534 | 48.50187265917603 | False |
| age | [10-20) | a1c_only | 261 | 534 | 48.87640449438202 | False |
| age | [10-20) | glucose_only | 10 | 534 | 1.8726591760299625 | True |
| age | [10-20) | both | 4 | 534 | 0.7490636704119851 | True |
| age | [10-20) | unknown | 0 | 534 | 0.0 | True |
| age | [20-30) | neither | 760 | 1121 | 67.79661016949153 | False |
| age | [20-30) | a1c_only | 329 | 1121 | 29.348795718108832 | False |
| age | [20-30) | glucose_only | 28 | 1121 | 2.4977698483496877 | True |
| age | [20-30) | both | 4 | 1121 | 0.3568242640499554 | True |
| age | [20-30) | unknown | 0 | 1121 | 0.0 | True |
| age | [30-40) | neither | 1915 | 2692 | 71.13670133729569 | False |
| age | [30-40) | a1c_only | 659 | 2692 | 24.479940564635957 | False |
| age | [30-40) | glucose_only | 104 | 2692 | 3.863298662704309 | False |
| age | [30-40) | both | 14 | 2692 | 0.5200594353640416 | True |
| age | [30-40) | unknown | 0 | 2692 | 0.0 | True |
| age | [40-50) | neither | 4848 | 6828 | 71.00175746924428 | False |
| age | [40-50) | a1c_only | 1669 | 6828 | 24.443468072642062 | False |
| age | [40-50) | glucose_only | 278 | 6828 | 4.071470415934388 | False |
| age | [40-50) | both | 33 | 6828 | 0.4833040421792619 | False |
| age | [40-50) | unknown | 0 | 6828 | 0.0 | True |
| age | [50-60) | neither | 9389 | 12351 | 76.01813618330499 | False |
| age | [50-60) | a1c_only | 2482 | 12351 | 20.095538822767388 | False |
| age | [50-60) | glucose_only | 421 | 12351 | 3.408630880090681 | False |
| age | [50-60) | both | 59 | 12351 | 0.4776941138369363 | False |
| age | [50-60) | unknown | 0 | 12351 | 0.0 | True |
| age | [60-70) | neither | 12409 | 15689 | 79.09363248135637 | False |
| age | [60-70) | a1c_only | 2675 | 15689 | 17.050162534259673 | False |
| age | [60-70) | glucose_only | 555 | 15689 | 3.5375103575753712 | False |
| age | [60-70) | both | 50 | 15689 | 0.318694626808592 | False |
| age | [60-70) | unknown | 0 | 15689 | 0.0 | True |
| age | [70-80) | neither | 14178 | 17751 | 79.87155653202636 | False |
| age | [70-80) | a1c_only | 2615 | 17751 | 14.731564418905977 | False |
| age | [70-80) | glucose_only | 909 | 17751 | 5.120838262633091 | False |
| age | [70-80) | both | 49 | 17751 | 0.2760407864345671 | False |
| age | [70-80) | unknown | 0 | 17751 | 0.0 | True |
| age | [80-90) | neither | 8810 | 11110 | 79.2979297929793 | False |
| age | [80-90) | a1c_only | 1592 | 11110 | 14.329432943294329 | False |
| age | [80-90) | glucose_only | 675 | 11110 | 6.075607560756076 | False |
| age | [80-90) | both | 33 | 11110 | 0.297029702970297 | False |
| age | [80-90) | unknown | 0 | 11110 | 0.0 | True |
| age | [90-100) | neither | 1412 | 1761 | 80.18171493469619 | False |
| age | [90-100) | a1c_only | 226 | 1761 | 12.833617262918796 | False |
| age | [90-100) | glucose_only | 123 | 1761 | 6.984667802385008 | False |
| age | [90-100) | both | 0 | 1761 | 0.0 | True |
| age | [90-100) | unknown | 0 | 1761 | 0.0 | True |
| admission_type_id | 1 | neither | 27289 | 35480 | 76.91375422773393 | False |
| admission_type_id | 1 | a1c_only | 7725 | 35480 | 21.7728297632469 | False |
| admission_type_id | 1 | glucose_only | 437 | 35480 | 1.2316798196166854 | False |
| admission_type_id | 1 | both | 29 | 35480 | 0.08173618940248027 | True |
| admission_type_id | 1 | unknown | 0 | 35480 | 0.0 | True |
| admission_type_id | 2 | neither | 10336 | 12803 | 80.7310786534406 | False |
| admission_type_id | 2 | a1c_only | 2348 | 12803 | 18.33945169100992 | False |
| admission_type_id | 2 | glucose_only | 118 | 12803 | 0.9216589861751152 | False |
| admission_type_id | 2 | both | 1 | 12803 | 0.007810669374365383 | True |
| admission_type_id | 2 | unknown | 0 | 12803 | 0.0 | True |
| admission_type_id | 3 | neither | 12345 | 13787 | 89.54087183578734 | False |
| admission_type_id | 3 | a1c_only | 1431 | 13787 | 10.379342859215203 | False |
| admission_type_id | 3 | glucose_only | 10 | 13787 | 0.07253209545223761 | True |
| admission_type_id | 3 | both | 1 | 13787 | 0.007253209545223761 | True |
| admission_type_id | 3 | unknown | 0 | 13787 | 0.0 | True |
| admission_type_id | 4 | neither | 7 | 9 | 77.77777777777777 | True |
| admission_type_id | 4 | a1c_only | 2 | 9 | 22.22222222222222 | True |
| admission_type_id | 4 | glucose_only | 0 | 9 | 0.0 | True |
| admission_type_id | 4 | both | 0 | 9 | 0.0 | True |
| admission_type_id | 4 | unknown | 0 | 9 | 0.0 | True |
| admission_type_id | 5 | neither | 1125 | 3086 | 36.4549578742709 | False |
| admission_type_id | 5 | a1c_only | 340 | 3086 | 11.01749837977965 | False |
| admission_type_id | 5 | glucose_only | 1621 | 3086 | 52.52754374594945 | False |
| admission_type_id | 5 | both | 0 | 3086 | 0.0 | True |
| admission_type_id | 5 | unknown | 0 | 3086 | 0.0 | True |
| admission_type_id | 6 | neither | 2686 | 4516 | 59.47741364038973 | False |
| admission_type_id | 6 | a1c_only | 698 | 4516 | 15.45615589016829 | False |
| admission_type_id | 6 | glucose_only | 917 | 4516 | 20.305580159433127 | False |
| admission_type_id | 6 | both | 215 | 4516 | 4.760850310008857 | False |
| admission_type_id | 6 | unknown | 0 | 4516 | 0.0 | True |
| admission_type_id | 7 | neither | 14 | 18 | 77.77777777777777 | True |
| admission_type_id | 7 | a1c_only | 4 | 18 | 22.22222222222222 | True |
| admission_type_id | 7 | glucose_only | 0 | 18 | 0.0 | True |
| admission_type_id | 7 | both | 0 | 18 | 0.0 | True |
| admission_type_id | 7 | unknown | 0 | 18 | 0.0 | True |
| admission_type_id | 8 | neither | 239 | 291 | 82.13058419243987 | False |
| admission_type_id | 8 | a1c_only | 52 | 291 | 17.869415807560138 | False |
| admission_type_id | 8 | glucose_only | 0 | 291 | 0.0 | True |
| admission_type_id | 8 | both | 0 | 291 | 0.0 | True |
| admission_type_id | 8 | unknown | 0 | 291 | 0.0 | True |
| admission_source_id | 1 | neither | 18528 | 21749 | 85.19012368384753 | False |
| admission_source_id | 1 | a1c_only | 3044 | 21749 | 13.996045795208975 | False |
| admission_source_id | 1 | glucose_only | 160 | 21749 | 0.7356660076325349 | False |
| admission_source_id | 1 | both | 17 | 21749 | 0.07816451331095682 | True |
| admission_source_id | 1 | unknown | 0 | 21749 | 0.0 | True |
| admission_source_id | 10 | neither | 1 | 7 | 14.285714285714286 | True |
| admission_source_id | 10 | a1c_only | 6 | 7 | 85.71428571428571 | True |
| admission_source_id | 10 | glucose_only | 0 | 7 | 0.0 | True |
| admission_source_id | 10 | both | 0 | 7 | 0.0 | True |
| admission_source_id | 10 | unknown | 0 | 7 | 0.0 | True |
| admission_source_id | 11 | neither | 1 | 1 | 100.0 | True |
| admission_source_id | 11 | a1c_only | 0 | 1 | 0.0 | True |
| admission_source_id | 11 | glucose_only | 0 | 1 | 0.0 | True |
| admission_source_id | 11 | both | 0 | 1 | 0.0 | True |
| admission_source_id | 11 | unknown | 0 | 1 | 0.0 | True |
| admission_source_id | 13 | neither | 1 | 1 | 100.0 | True |
| admission_source_id | 13 | a1c_only | 0 | 1 | 0.0 | True |
| admission_source_id | 13 | glucose_only | 0 | 1 | 0.0 | True |
| admission_source_id | 13 | both | 0 | 1 | 0.0 | True |
| admission_source_id | 13 | unknown | 0 | 1 | 0.0 | True |
| admission_source_id | 14 | neither | 1 | 2 | 50.0 | True |
| admission_source_id | 14 | a1c_only | 1 | 2 | 50.0 | True |
| admission_source_id | 14 | glucose_only | 0 | 2 | 0.0 | True |
| admission_source_id | 14 | both | 0 | 2 | 0.0 | True |
| admission_source_id | 14 | unknown | 0 | 2 | 0.0 | True |
| admission_source_id | 17 | neither | 2107 | 4821 | 43.7046255963493 | False |
| admission_source_id | 17 | a1c_only | 430 | 4821 | 8.919311346193735 | False |
| admission_source_id | 17 | glucose_only | 2284 | 4821 | 47.37606305745696 | False |
| admission_source_id | 17 | both | 0 | 4821 | 0.0 | True |
| admission_source_id | 17 | unknown | 0 | 4821 | 0.0 | True |
| admission_source_id | 2 | neither | 839 | 908 | 92.40088105726872 | False |
| admission_source_id | 2 | a1c_only | 51 | 908 | 5.616740088105727 | False |
| admission_source_id | 2 | glucose_only | 16 | 908 | 1.7621145374449338 | True |
| admission_source_id | 2 | both | 2 | 908 | 0.22026431718061673 | True |
| admission_source_id | 2 | unknown | 0 | 908 | 0.0 | True |
| admission_source_id | 20 | neither | 129 | 153 | 84.31372549019608 | False |
| admission_source_id | 20 | a1c_only | 24 | 153 | 15.686274509803921 | True |
| admission_source_id | 20 | glucose_only | 0 | 153 | 0.0 | True |
| admission_source_id | 20 | both | 0 | 153 | 0.0 | True |
| admission_source_id | 20 | unknown | 0 | 153 | 0.0 | True |
| admission_source_id | 22 | neither | 2 | 4 | 50.0 | True |
| admission_source_id | 22 | a1c_only | 2 | 4 | 50.0 | True |
| admission_source_id | 22 | glucose_only | 0 | 4 | 0.0 | True |
| admission_source_id | 22 | both | 0 | 4 | 0.0 | True |
| admission_source_id | 22 | unknown | 0 | 4 | 0.0 | True |
| admission_source_id | 25 | neither | 1 | 2 | 50.0 | True |
| admission_source_id | 25 | a1c_only | 1 | 2 | 50.0 | True |
| admission_source_id | 25 | glucose_only | 0 | 2 | 0.0 | True |
| admission_source_id | 25 | both | 0 | 2 | 0.0 | True |
| admission_source_id | 25 | unknown | 0 | 2 | 0.0 | True |
| admission_source_id | 3 | neither | 114 | 136 | 83.82352941176471 | False |
| admission_source_id | 3 | a1c_only | 22 | 136 | 16.176470588235293 | True |
| admission_source_id | 3 | glucose_only | 0 | 136 | 0.0 | True |
| admission_source_id | 3 | both | 0 | 136 | 0.0 | True |
| admission_source_id | 3 | unknown | 0 | 136 | 0.0 | True |
| admission_source_id | 4 | neither | 2151 | 2530 | 85.0197628458498 | False |
| admission_source_id | 4 | a1c_only | 378 | 2530 | 14.940711462450594 | False |
| admission_source_id | 4 | glucose_only | 1 | 2530 | 0.039525691699604744 | True |
| admission_source_id | 4 | both | 0 | 2530 | 0.0 | True |
| admission_source_id | 4 | unknown | 0 | 2530 | 0.0 | True |
| admission_source_id | 5 | neither | 470 | 512 | 91.796875 | False |
| admission_source_id | 5 | a1c_only | 42 | 512 | 8.203125 | False |
| admission_source_id | 5 | glucose_only | 0 | 512 | 0.0 | True |
| admission_source_id | 5 | both | 0 | 512 | 0.0 | True |
| admission_source_id | 5 | unknown | 0 | 512 | 0.0 | True |
| admission_source_id | 6 | neither | 1329 | 1785 | 74.45378151260505 | False |
| admission_source_id | 6 | a1c_only | 456 | 1785 | 25.54621848739496 | False |
| admission_source_id | 6 | glucose_only | 0 | 1785 | 0.0 | True |
| admission_source_id | 6 | both | 0 | 1785 | 0.0 | True |
| admission_source_id | 6 | unknown | 0 | 1785 | 0.0 | True |
| admission_source_id | 7 | neither | 28285 | 37273 | 75.88603010221877 | False |
| admission_source_id | 7 | a1c_only | 8119 | 37273 | 21.782523542510663 | False |
| admission_source_id | 7 | glucose_only | 642 | 37273 | 1.7224264212700882 | False |
| admission_source_id | 7 | both | 227 | 37273 | 0.6090199340004829 | False |
| admission_source_id | 7 | unknown | 0 | 37273 | 0.0 | True |
| admission_source_id | 8 | neither | 8 | 11 | 72.72727272727273 | True |
| admission_source_id | 8 | a1c_only | 3 | 11 | 27.272727272727273 | True |
| admission_source_id | 8 | glucose_only | 0 | 11 | 0.0 | True |
| admission_source_id | 8 | both | 0 | 11 | 0.0 | True |
| admission_source_id | 8 | unknown | 0 | 11 | 0.0 | True |
| admission_source_id | 9 | neither | 74 | 95 | 77.89473684210526 | False |
| admission_source_id | 9 | a1c_only | 21 | 95 | 22.105263157894736 | True |
| admission_source_id | 9 | glucose_only | 0 | 95 | 0.0 | True |
| admission_source_id | 9 | both | 0 | 95 | 0.0 | True |
| admission_source_id | 9 | unknown | 0 | 95 | 0.0 | True |
| time_in_hospital | 1 | neither | 8628 | 10470 | 82.40687679083095 | False |
| time_in_hospital | 1 | a1c_only | 1377 | 10470 | 13.151862464183381 | False |
| time_in_hospital | 1 | glucose_only | 448 | 10470 | 4.278892072588348 | False |
| time_in_hospital | 1 | both | 17 | 10470 | 0.1623686723973257 | True |
| time_in_hospital | 1 | unknown | 0 | 10470 | 0.0 | True |
| time_in_hospital | 2 | neither | 9724 | 12183 | 79.81613724041698 | False |
| time_in_hospital | 2 | a1c_only | 1972 | 12183 | 16.186489370434213 | False |
| time_in_hospital | 2 | glucose_only | 457 | 12183 | 3.751128621850119 | False |
| time_in_hospital | 2 | both | 30 | 12183 | 0.2462447672986949 | False |
| time_in_hospital | 2 | unknown | 0 | 12183 | 0.0 | True |
| time_in_hospital | 3 | neither | 9775 | 12493 | 78.24381653726087 | False |
| time_in_hospital | 3 | a1c_only | 2127 | 12493 | 17.025534299207557 | False |
| time_in_hospital | 3 | glucose_only | 561 | 12493 | 4.490514688225407 | False |
| time_in_hospital | 3 | both | 30 | 12493 | 0.24013447530617146 | False |
| time_in_hospital | 3 | unknown | 0 | 12493 | 0.0 | True |
| time_in_hospital | 4 | neither | 7164 | 9423 | 76.02674307545368 | False |
| time_in_hospital | 4 | a1c_only | 1759 | 9423 | 18.667091159927836 | False |
| time_in_hospital | 4 | glucose_only | 458 | 9423 | 4.860447840390534 | False |
| time_in_hospital | 4 | both | 42 | 9423 | 0.44571792422795287 | False |
| time_in_hospital | 4 | unknown | 0 | 9423 | 0.0 | True |
| time_in_hospital | 5 | neither | 5051 | 6699 | 75.39931333034781 | False |
| time_in_hospital | 5 | a1c_only | 1310 | 6699 | 19.55515748619197 | False |
| time_in_hospital | 5 | glucose_only | 314 | 6699 | 4.687266756232273 | False |
| time_in_hospital | 5 | both | 24 | 6699 | 0.3582624272279445 | True |
| time_in_hospital | 5 | unknown | 0 | 6699 | 0.0 | True |
| time_in_hospital | 6 | neither | 3773 | 5050 | 74.7128712871287 | False |
| time_in_hospital | 6 | a1c_only | 1015 | 5050 | 20.099009900990097 | False |
| time_in_hospital | 6 | glucose_only | 228 | 5050 | 4.514851485148514 | False |
| time_in_hospital | 6 | both | 34 | 5050 | 0.6732673267326733 | False |
| time_in_hospital | 6 | unknown | 0 | 5050 | 0.0 | True |
| time_in_hospital | 7 | neither | 2886 | 3903 | 73.94312067640277 | False |
| time_in_hospital | 7 | a1c_only | 819 | 3903 | 20.983858570330515 | False |
| time_in_hospital | 7 | glucose_only | 180 | 3903 | 4.611837048424289 | False |
| time_in_hospital | 7 | both | 18 | 3903 | 0.4611837048424289 | True |
| time_in_hospital | 7 | unknown | 0 | 3903 | 0.0 | True |
| time_in_hospital | 8 | neither | 2047 | 2843 | 72.00140696447414 | False |
| time_in_hospital | 8 | a1c_only | 629 | 2843 | 22.12451635596201 | False |
| time_in_hospital | 8 | glucose_only | 156 | 2843 | 5.487161449173408 | False |
| time_in_hospital | 8 | both | 11 | 2843 | 0.38691523039043263 | True |
| time_in_hospital | 8 | unknown | 0 | 2843 | 0.0 | True |
| time_in_hospital | 9 | neither | 1367 | 1911 | 71.53322867608581 | False |
| time_in_hospital | 9 | a1c_only | 445 | 1911 | 23.286237571951858 | False |
| time_in_hospital | 9 | glucose_only | 89 | 1911 | 4.657247514390371 | False |
| time_in_hospital | 9 | both | 10 | 1911 | 0.5232862375719518 | True |
| time_in_hospital | 9 | unknown | 0 | 1911 | 0.0 | True |
| time_in_hospital | 10 | neither | 1099 | 1507 | 72.92634372926344 | False |
| time_in_hospital | 10 | a1c_only | 342 | 1507 | 22.694094226940944 | False |
| time_in_hospital | 10 | glucose_only | 56 | 1507 | 3.7159920371599204 | False |
| time_in_hospital | 10 | both | 10 | 1507 | 0.6635700066357001 | True |
| time_in_hospital | 10 | unknown | 0 | 1507 | 0.0 | True |
| time_in_hospital | 11 | neither | 868 | 1189 | 73.00252312867956 | False |
| time_in_hospital | 11 | a1c_only | 260 | 1189 | 21.867115222876368 | False |
| time_in_hospital | 11 | glucose_only | 56 | 1189 | 4.7098402018502945 | False |
| time_in_hospital | 11 | both | 5 | 1189 | 0.42052144659377627 | True |
| time_in_hospital | 11 | unknown | 0 | 1189 | 0.0 | True |
| time_in_hospital | 12 | neither | 652 | 916 | 71.17903930131004 | False |
| time_in_hospital | 12 | a1c_only | 205 | 916 | 22.37991266375546 | False |
| time_in_hospital | 12 | glucose_only | 52 | 916 | 5.676855895196507 | False |
| time_in_hospital | 12 | both | 7 | 916 | 0.7641921397379913 | True |
| time_in_hospital | 12 | unknown | 0 | 916 | 0.0 | True |
| time_in_hospital | 13 | neither | 545 | 761 | 71.61629434954008 | False |
| time_in_hospital | 13 | a1c_only | 183 | 761 | 24.0473061760841 | False |
| time_in_hospital | 13 | glucose_only | 30 | 761 | 3.942181340341656 | False |
| time_in_hospital | 13 | both | 3 | 761 | 0.39421813403416556 | True |
| time_in_hospital | 13 | unknown | 0 | 761 | 0.0 | True |
| time_in_hospital | 14 | neither | 462 | 642 | 71.96261682242991 | False |
| time_in_hospital | 14 | a1c_only | 157 | 642 | 24.45482866043614 | False |
| time_in_hospital | 14 | glucose_only | 18 | 642 | 2.803738317757009 | True |
| time_in_hospital | 14 | both | 5 | 642 | 0.778816199376947 | True |
| time_in_hospital | 14 | unknown | 0 | 642 | 0.0 | True |

</details>

### Table medication_status

Counts of No, Steady, Up, Down and unknown status for the 12 retained medications.

[Download the complete CSV](assets/tables/eda/medication_status.csv)

<details>
<summary>Show all 12 rows and 16 columns</summary>

| column | no_patients | steady_patients | up_patients | down_patients | any_non_no_patients | empty_patients | other_status_patients | no_percent | steady_percent | up_percent | down_percent | any_non_no_percent | empty_percent | other_status_percent | cohort_size |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| metformin | 55085 | 13636 | 834 | 435 | 14905 | 0 | 0 | 78.70410058579797 | 19.48278325475068 | 1.1915987998285469 | 0.6215173596228033 | 21.29589941420203 | 0.0 | 0.0 | 69990 |
| repaglinide | 69073 | 818 | 71 | 28 | 917 | 0 | 0 | 98.68981283040435 | 1.1687383911987428 | 0.1014430632947564 | 0.04000571510215745 | 1.3101871695956566 | 0.0 | 0.0 | 69990 |
| nateglinide | 69499 | 467 | 16 | 8 | 491 | 0 | 0 | 99.29847121017288 | 0.6672381768824118 | 0.022860408629804256 | 0.011430204314902128 | 0.7015287898271182 | 0.0 | 0.0 | 69990 |
| chlorpropamide | 69919 | 66 | 4 | 1 | 71 | 0 | 0 | 99.89855693670525 | 0.09429918559794256 | 0.005715102157451064 | 0.001428775539362766 | 0.1014430632947564 | 0.0 | 0.0 | 69990 |
| glimepiride | 66292 | 3332 | 230 | 136 | 3698 | 0 | 0 | 94.7163880554365 | 4.760680097156737 | 0.3286183740534362 | 0.19431347335333618 | 5.283611944563509 | 0.0 | 0.0 | 69990 |
| glipizide | 60980 | 8066 | 573 | 371 | 9010 | 0 | 0 | 87.12673239034147 | 11.52450350050007 | 0.818688384054865 | 0.5300757251035862 | 12.873267609658523 | 0.0 | 0.0 | 69990 |
| glyburide | 62214 | 6745 | 613 | 418 | 7776 | 0 | 0 | 88.88984140591513 | 9.637091013001857 | 0.8758394056293757 | 0.5972281754536363 | 11.110158594084869 | 0.0 | 0.0 | 69990 |
| pioglitazone | 64724 | 5007 | 178 | 81 | 5266 | 0 | 0 | 92.47606800971568 | 7.15387912558937 | 0.2543220460065724 | 0.11573081868838406 | 7.523931990284327 | 0.0 | 0.0 | 69990 |
| rosiglitazone | 65329 | 4455 | 132 | 74 | 4661 | 0 | 0 | 93.34047721103015 | 6.365195027861123 | 0.18859837119588513 | 0.1057293899128447 | 6.659522788969853 | 0.0 | 0.0 | 69990 |
| acarbose | 69790 | 190 | 10 | 0 | 200 | 0 | 0 | 99.71424489212745 | 0.27146735247892556 | 0.014287755393627661 | 0.0 | 0.2857551078725532 | 0.0 | 0.0 | 69990 |
| insulin | 34268 | 21621 | 6777 | 7324 | 35722 | 0 | 0 | 48.96128018288327 | 30.891555936562366 | 9.682811830261466 | 10.464352050292899 | 51.03871981711673 | 0.0 | 0.0 | 69990 |
| glyburide-metformin | 69494 | 485 | 7 | 4 | 496 | 0 | 0 | 99.29132733247607 | 0.6929561365909416 | 0.010001428775539363 | 0.005715102157451064 | 0.708672667523932 | 0.0 | 0.0 | 69990 |

</details>

### Table medication_count_distribution

Distribution of the number of retained medications with a recorded or adjusted status.

[Download the complete CSV](assets/tables/eda/medication_count_distribution.csv)

<details>
<summary>Show all 26 rows and 7 columns</summary>

| measure | medications | patients | cohort_size | percent_of_cohort | patients_with_unknown_retained_status | small_cell |
| --- | --- | --- | --- | --- | --- | --- |
| recorded_status | 0 | 16720 | 69990 | 23.889127018145448 | 0 | False |
| recorded_status | 1 | 31141 | 69990 | 44.4934990712959 | 0 | False |
| recorded_status | 2 | 15419 | 69990 | 22.03029004143449 | 0 | False |
| recorded_status | 3 | 5662 | 69990 | 8.089727103871981 | 0 | False |
| recorded_status | 4 | 995 | 69990 | 1.4216316616659523 | 0 | False |
| recorded_status | 5 | 50 | 69990 | 0.0714387769681383 | 0 | False |
| recorded_status | 6 | 3 | 69990 | 0.0042863266180882984 | 0 | True |
| recorded_status | 7 | 0 | 69990 | 0.0 | 0 | True |
| recorded_status | 8 | 0 | 69990 | 0.0 | 0 | True |
| recorded_status | 9 | 0 | 69990 | 0.0 | 0 | True |
| recorded_status | 10 | 0 | 69990 | 0.0 | 0 | True |
| recorded_status | 11 | 0 | 69990 | 0.0 | 0 | True |
| recorded_status | 12 | 0 | 69990 | 0.0 | 0 | True |
| up_or_down | 0 | 52740 | 69990 | 75.35362194599229 | 0 | False |
| up_or_down | 1 | 16255 | 69990 | 23.224746392341764 | 0 | False |
| up_or_down | 2 | 918 | 69990 | 1.3116159451350193 | 0 | False |
| up_or_down | 3 | 74 | 69990 | 0.1057293899128447 | 0 | False |
| up_or_down | 4 | 3 | 69990 | 0.0042863266180882984 | 0 | True |
| up_or_down | 5 | 0 | 69990 | 0.0 | 0 | True |
| up_or_down | 6 | 0 | 69990 | 0.0 | 0 | True |
| up_or_down | 7 | 0 | 69990 | 0.0 | 0 | True |
| up_or_down | 8 | 0 | 69990 | 0.0 | 0 | True |
| up_or_down | 9 | 0 | 69990 | 0.0 | 0 | True |
| up_or_down | 10 | 0 | 69990 | 0.0 | 0 | True |
| up_or_down | 11 | 0 | 69990 | 0.0 | 0 | True |
| up_or_down | 12 | 0 | 69990 | 0.0 | 0 | True |

</details>

### Table insulin_medication_pairs

Each medication among patients with recorded insulin, expressed relative to the insulin group.

[Download the complete CSV](assets/tables/eda/insulin_medication_pairs.csv)

| medication | patients_with_medication | pair_patients | insulin_patients | cohort_size | percent_of_insulin_patients | percent_of_cohort | insulin_patients_with_unknown_medication_status | small_cell |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| metformin | 14905 | 7298 | 35722 | 69990 | 20.42998712278148 | 10.427203886269467 | 0 | False |
| glipizide | 9010 | 4340 | 35722 | 69990 | 12.149375734841275 | 6.200885840834405 | 0 | False |
| glyburide | 7776 | 3228 | 35722 | 69990 | 9.036448127204524 | 4.612087441063009 | 0 | False |
| pioglitazone | 5266 | 2841 | 35722 | 69990 | 7.953082134259 | 4.059151307329619 | 0 | False |
| rosiglitazone | 4661 | 2466 | 35722 | 69990 | 6.903308885280779 | 3.523360480068581 | 0 | False |
| glimepiride | 3698 | 1936 | 35722 | 69990 | 5.419629360058227 | 2.766109444206315 | 0 | False |
| repaglinide | 917 | 500 | 35722 | 69990 | 1.3996976653042943 | 0.7143877696813831 | 0 | False |
| glyburide-metformin | 496 | 280 | 35722 | 69990 | 0.7838306925704048 | 0.4000571510215745 | 0 | False |
| nateglinide | 491 | 253 | 35722 | 69990 | 0.7082470186439729 | 0.36148021145877984 | 0 | False |
| acarbose | 200 | 83 | 35722 | 69990 | 0.23234981244051284 | 0.11858836976710958 | 0 | False |
| chlorpropamide | 71 | 15 | 35722 | 69990 | 0.04199092995912883 | 0.021431633090441493 | 0 | True |

### Table medication_flags

The source flags change and diabetesMed compared with retained medication statuses.

[Download the complete CSV](assets/tables/eda/medication_flags.csv)

| source_flag | measure | flag_value | retained_status | patients | flag_group_size | cohort_size | percent_of_flag_group | percent_of_cohort |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| diabetesMed | Retained medications with a recorded non-No status | No | 0 | 16686 | 16686 | 69990 | 100.0 | 23.840548649807115 |
| diabetesMed | Retained medications with a recorded non-No status | Yes | 0 | 34 | 53304 | 69990 | 0.06378508179498724 | 0.048578368338334045 |
| diabetesMed | Retained medications with a recorded non-No status | Yes | 1 | 31141 | 53304 | 69990 | 58.42150682875582 | 44.4934990712959 |
| diabetesMed | Retained medications with a recorded non-No status | Yes | 2 | 15419 | 53304 | 69990 | 28.926534594026716 | 22.03029004143449 |
| diabetesMed | Retained medications with a recorded non-No status | Yes | 3 | 5662 | 53304 | 69990 | 10.622092150682876 | 8.089727103871981 |
| diabetesMed | Retained medications with a recorded non-No status | Yes | 4 | 995 | 53304 | 69990 | 1.8666516584121267 | 1.4216316616659523 |
| diabetesMed | Retained medications with a recorded non-No status | Yes | 5 | 50 | 53304 | 69990 | 0.09380159087498124 | 0.0714387769681383 |
| diabetesMed | Retained medications with a recorded non-No status | Yes | 6 | 3 | 53304 | 69990 | 0.005628095452498875 | 0.0042863266180882984 |
| change | Any retained medication with Up or Down (0 = no, 1 = yes) | Ch | 0 | 14247 | 31497 | 69990 | 45.23287932184017 | 20.355765109301327 |
| change | Any retained medication with Up or Down (0 = no, 1 = yes) | Ch | 1 | 17250 | 31497 | 69990 | 54.76712067815983 | 24.646378054007716 |
| change | Any retained medication with Up or Down (0 = no, 1 = yes) | No | 0 | 38493 | 38493 | 69990 | 100.0 | 54.99785683669096 |

### Table medication_flag_reconciliation

Cases in which a source flag and retained fields differ, compared with medication fields omitted from the model.

[Download the complete CSV](assets/tables/eda/medication_flag_reconciliation.csv)

<details>
<summary>Show all 6 rows and 12 columns</summary>

| source_flag | flag_value | retained_criterion | flag_group_patients | comparison_patients | excluded_status | patients | percent_of_comparison_group | matching_excluded_columns | patients_with_unknown_retained_status | patients_with_unknown_excluded_status | small_cell |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| diabetesMed | Yes | no recorded non-No status | 53304 | 34 | matching_status_recorded | 34 | 100.0 | tolbutamide, miglitol, tolazamide, glipizide-metformin | 0 | 0 | False |
| diabetesMed | Yes | no recorded non-No status | 53304 | 34 | no_matching_status_recorded | 0 | 0.0 | — | 0 | 0 | True |
| diabetesMed | Yes | no recorded non-No status | 53304 | 34 | unknown | 0 | 0.0 | — | 0 | 0 | True |
| change | Ch | no recorded Up or Down status | 31497 | 14247 | matching_status_recorded | 1 | 0.007019021548396153 | miglitol | 0 | 0 | True |
| change | Ch | no recorded Up or Down status | 31497 | 14247 | no_matching_status_recorded | 14246 | 99.9929809784516 | — | 0 | 0 | False |
| change | Ch | no recorded Up or Down status | 31497 | 14247 | unknown | 0 | 0.0 | — | 0 | 0 | True |

</details>

### Figure lab_recording_by_prior_history

![Each bar uses the size of its own prior-history group as its denominator.](assets/figures/eda/lab_recording_by_prior_history.png)

Each bar uses the size of its own prior-history group as its denominator.

### Figure lab_recording_by_admission_type

![Each bar uses the number of patients in that admission type.](assets/figures/eda/lab_recording_by_admission_type.png)

Each bar uses the number of patients in that admission type.

### Figure medication_distributions

![Medication counts use valid non-No statuses. The change and diabetesMed flags are separate source summaries.](assets/figures/eda/medication_distributions.png)

Medication counts use valid non-No statuses. The change and diabetesMed flags are separate source summaries.

## Diagnosis counts, positions and coverage

`number_diagnoses` records the total diagnosis count. The source also supplies three ICD-9 positions. Exactly nine diagnoses are recorded for 30,719 patients (43.89% of the cohort), and 73 have more than nine. The source does not explain the concentration at nine.

The Circulatory group occurs at one or more positions for 40,740 patients and contains 57 distinct source codes. Diabetes appears in the primary position for 5,748 patients and at any position for 27,578. Considering all three positions identifies another 21,830 patients, equivalent to 31.19 percentage points of the cohort.

Among the 68,706 patients with all three positions mapped, 38,430 have a repeated diagnosis group. Circulatory and Diabetes occur together for 13,607 patients. A patient is counted once per pair and can contribute to more than one pair.

### Table diagnosis_summary

Counts by diagnosis group and position, including counts at any position. Position columns can overlap.

[Download the complete CSV](assets/tables/eda/diagnosis_summary.csv)

<details>
<summary>Show all 13 rows and 7 columns</summary>

| group | diag_1_group_patients | diag_2_group_patients | diag_3_group_patients | patients_at_any_position | cohort_size | percent_at_any_position |
| --- | --- | --- | --- | --- | --- | --- |
| Diabetes | 5748 | 9700 | 12547 | 27578 | 69990 | 39.40277182454636 |
| Circulatory | 21390 | 22084 | 20867 | 40740 | 69990 | 58.20831547363909 |
| Respiratory | 9491 | 6928 | 4652 | 17500 | 69990 | 25.003571938848406 |
| Digestive | 6488 | 2856 | 2700 | 9733 | 69990 | 13.906272324617802 |
| Genitourinary | 3441 | 5330 | 4049 | 11134 | 69990 | 15.907986855265039 |
| Musculoskeletal | 4064 | 1295 | 1368 | 5860 | 69990 | 8.37262466066581 |
| Injury | 4696 | 1824 | 1410 | 6868 | 69990 | 9.812830404343478 |
| Neoplasms | 2538 | 1600 | 1146 | 4146 | 69990 | 5.923703386198028 |
| Other_numeric | 11205 | 16293 | 16510 | 33325 | 69990 | 47.61394484926418 |
| Other_V | 918 | 1217 | 2586 | 4362 | 69990 | 6.232318902700386 |
| Other_E | 1 | 570 | 931 | 1373 | 69990 | 1.961708815545078 |
| Missing | 10 | 293 | 1224 | 1284 | 69990 | 1.8345477925417917 |
| Unmapped | 0 | 0 | 0 | 0 | 69990 | 0.0 |

</details>

### Table diagnosis_coverage

Patients by the number of mapped positions from zero to three.

[Download the complete CSV](assets/tables/eda/diagnosis_coverage.csv)

| positions_with_mapped_codes | patients | cohort_size | percent |
| --- | --- | --- | --- |
| 0 | 0 | 69990 | 0.0 |
| 1 | 243 | 69990 | 0.34719245606515214 |
| 2 | 1041 | 69990 | 1.4873553364766394 |
| 3 | 68706 | 69990 | 98.1654522074582 |

### Table diagnosis_position_depth

Mapped positions, distinct mapped groups, missing positions and unmapped positions.

[Download the complete CSV](assets/tables/eda/diagnosis_position_depth.csv)

| mapped_positions | distinct_mapped_groups | missing_positions | unmapped_positions | patients | cohort_size | percent_of_cohort | small_cell |
| --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | 1 | 2 | 0 | 243 | 69990 | 0.34719245606515214 | False |
| 2 | 1 | 1 | 0 | 34 | 69990 | 0.048578368338334045 | False |
| 2 | 2 | 1 | 0 | 1007 | 69990 | 1.4387769681383056 | False |
| 3 | 1 | 0 | 0 | 7360 | 69990 | 10.515787969709958 | False |
| 3 | 2 | 0 | 0 | 31070 | 69990 | 44.39205600800114 | False |
| 3 | 3 | 0 | 0 | 30276 | 69990 | 43.257608229747106 | False |

### Table diagnosis_group_gain

Coverage at the primary position versus any position. additional_patients is the gain.

[Download the complete CSV](assets/tables/eda/diagnosis_group_gain.csv)

<details>
<summary>Show all 11 rows and 10 columns</summary>

| group | patients_at_primary_position | patients_at_any_position | cohort_size | additional_patients | primary_percent_of_cohort | any_position_percent_of_cohort | additional_percent_of_cohort | small_primary_cell | small_any_position_cell |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| Diabetes | 5748 | 27578 | 69990 | 21830 | 8.212601800257179 | 39.40277182454636 | 31.190170024289184 | False | False |
| Circulatory | 21390 | 40740 | 69990 | 19350 | 30.56150878696957 | 58.20831547363909 | 27.646806686669525 | False | False |
| Respiratory | 9491 | 17500 | 69990 | 8009 | 13.560508644092014 | 25.003571938848406 | 11.443063294756394 | False | False |
| Digestive | 6488 | 9733 | 69990 | 3245 | 9.269895699385627 | 13.906272324617802 | 4.636376625232176 | False | False |
| Genitourinary | 3441 | 11134 | 69990 | 7693 | 4.916416630947278 | 15.907986855265039 | 10.99157022431776 | False | False |
| Musculoskeletal | 4064 | 5860 | 69990 | 1796 | 5.806543791970282 | 8.37262466066581 | 2.566080868695528 | False | False |
| Injury | 4696 | 6868 | 69990 | 2172 | 6.709529932847549 | 9.812830404343478 | 3.103300471495928 | False | False |
| Neoplasms | 2538 | 4146 | 69990 | 1608 | 3.6262323189027006 | 5.923703386198028 | 2.297471067295328 | False | False |
| Other_numeric | 11205 | 33325 | 69990 | 22120 | 16.009429918559793 | 47.61394484926418 | 31.604514930704386 | False | False |
| Other_V | 918 | 4362 | 69990 | 3444 | 1.3116159451350193 | 6.232318902700386 | 4.920702957565367 | False | False |
| Other_E | 1 | 1373 | 69990 | 1372 | 0.001428775539362766 | 1.961708815545078 | 1.9602800400057152 | True | False |

</details>

### Table diagnosis_group_pairs

Patients with each pair of diagnosis groups across the three positions.

[Download the complete CSV](assets/tables/eda/diagnosis_group_pairs.csv)

<details>
<summary>Show all 55 rows and 6 columns</summary>

| group_1 | group_2 | patients | cohort_size | percent_of_cohort | small_cell |
| --- | --- | --- | --- | --- | --- |
| Circulatory | Diabetes | 13607 | 69990 | 19.441348764109158 | False |
| Circulatory | Other_numeric | 13408 | 69990 | 19.157022431775967 | False |
| Diabetes | Other_numeric | 12578 | 69990 | 17.971138734104873 | False |
| Circulatory | Respiratory | 9607 | 69990 | 13.726246606658094 | False |
| Other_numeric | Respiratory | 6173 | 69990 | 8.819831404486354 | False |
| Diabetes | Respiratory | 5129 | 69990 | 7.328189741391627 | False |
| Genitourinary | Other_numeric | 5123 | 69990 | 7.319617088155451 | False |
| Circulatory | Genitourinary | 4859 | 69990 | 6.94242034576368 | False |
| Digestive | Other_numeric | 4613 | 69990 | 6.59094156308044 | False |
| Circulatory | Digestive | 3327 | 69990 | 4.753536219459923 | False |
| Diabetes | Digestive | 3249 | 69990 | 4.642091727389627 | False |
| Circulatory | Injury | 2771 | 69990 | 3.959137019574225 | False |
| Diabetes | Genitourinary | 2755 | 69990 | 3.9362766109444207 | False |
| Diabetes | Musculoskeletal | 2686 | 69990 | 3.83769109872839 | False |
| Injury | Other_numeric | 2625 | 69990 | 3.750535790827261 | False |
| Circulatory | Musculoskeletal | 2439 | 69990 | 3.4847835405057865 | False |
| Musculoskeletal | Other_numeric | 2320 | 69990 | 3.3147592513216173 | False |
| Circulatory | Other_V | 2079 | 69990 | 2.9704243463351907 | False |
| Genitourinary | Respiratory | 1716 | 69990 | 2.4517788255465067 | False |
| Diabetes | Injury | 1578 | 69990 | 2.254607801114445 | False |
| Diabetes | Other_V | 1446 | 69990 | 2.0660094299185596 | False |
| Neoplasms | Other_numeric | 1434 | 69990 | 2.0488641234462066 | False |
| Other_V | Other_numeric | 1390 | 69990 | 1.985997999714245 | False |
| Digestive | Respiratory | 1374 | 69990 | 1.9631375910844406 | False |
| Circulatory | Neoplasms | 1353 | 69990 | 1.9331333047578225 | False |
| Digestive | Genitourinary | 1097 | 69990 | 1.5673667666809543 | False |
| Diabetes | Neoplasms | 1053 | 69990 | 1.5045006429489927 | False |
| Injury | Other_E | 962 | 69990 | 1.374482068866981 | False |
| Genitourinary | Injury | 870 | 69990 | 1.2430347192456066 | False |
| Neoplasms | Respiratory | 794 | 69990 | 1.1344477782540363 | False |
| Injury | Respiratory | 771 | 69990 | 1.1015859408486928 | False |
| Musculoskeletal | Respiratory | 760 | 69990 | 1.0858694099157022 | False |
| Other_V | Respiratory | 673 | 69990 | 0.9615659379911415 | False |
| Digestive | Neoplasms | 598 | 69990 | 0.8544077725389342 | False |
| Genitourinary | Neoplasms | 558 | 69990 | 0.7972567509644235 | False |
| Genitourinary | Musculoskeletal | 472 | 69990 | 0.6743820545792256 | False |
| Other_E | Other_numeric | 471 | 69990 | 0.6729532790398628 | False |
| Injury | Musculoskeletal | 470 | 69990 | 0.6715245035005001 | False |
| Digestive | Injury | 451 | 69990 | 0.6443777682526075 | False |
| Digestive | Other_V | 380 | 69990 | 0.5429347049578511 | False |
| Musculoskeletal | Other_V | 362 | 69990 | 0.5172167452493214 | False |
| Genitourinary | Other_V | 359 | 69990 | 0.512930418631233 | False |
| Circulatory | Other_E | 328 | 69990 | 0.4686383769109873 | False |
| Injury | Other_V | 308 | 69990 | 0.44006286612373197 | False |
| Digestive | Musculoskeletal | 303 | 69990 | 0.4329189884269181 | False |
| Neoplasms | Other_V | 251 | 69990 | 0.3586226603800543 | False |
| Diabetes | Other_E | 248 | 69990 | 0.354336333761966 | False |
| Injury | Neoplasms | 221 | 69990 | 0.3157593941991713 | False |
| Musculoskeletal | Neoplasms | 111 | 69990 | 0.15859408486926704 | False |
| Digestive | Other_E | 103 | 69990 | 0.1471638805543649 | False |
| Other_E | Respiratory | 101 | 69990 | 0.14430632947563937 | False |
| Genitourinary | Other_E | 86 | 69990 | 0.12287469638519788 | False |
| Musculoskeletal | Other_E | 52 | 69990 | 0.07429632804686384 | False |
| Neoplasms | Other_E | 32 | 69990 | 0.04572081725960851 | False |
| Other_E | Other_V | 21 | 69990 | 0.03000428632661809 | True |

</details>

### Table diagnosis_source_code_summary

Distinct source codes and the most common code within each group.

[Download the complete CSV](assets/tables/eda/diagnosis_source_code_summary.csv)

| group | group_patients | distinct_source_codes | most_common_source_code | patients_with_most_common_code | most_common_code_percent_of_group |
| --- | --- | --- | --- | --- | --- |
| Circulatory | 40740 | 57 | 428 | 10482 | 25.72901325478645 |
| Diabetes | 27578 | 34 | 250 | 14177 | 51.40691855827109 |
| Digestive | 9733 | 49 | 574 | 1081 | 11.106544744683037 |
| Genitourinary | 11134 | 43 | 599 | 4373 | 39.276091252020834 |
| Injury | 6868 | 151 | 996 | 1549 | 22.553873034362258 |
| Musculoskeletal | 5860 | 29 | 715 | 2132 | 36.382252559726965 |
| Neoplasms | 4146 | 80 | 162 | 587 | 14.158224794983116 |
| Other_E | 1373 | 81 | E849 | 230 | 16.751638747268753 |
| Other_V | 4362 | 47 | V45 | 1144 | 26.226501604768455 |
| Other_numeric | 33325 | 277 | 276 | 8413 | 25.245311327831956 |
| Respiratory | 17500 | 46 | 786 | 3834 | 21.908571428571427 |

### Table diagnosis_source_code_detail

Each source ICD-9 code within its group. percent_of_group uses patients in that group.

[Download the complete CSV](assets/tables/eda/diagnosis_source_code_detail.csv)

<details>
<summary>Show all 894 rows and 6 columns</summary>

| group | source_code | patients | group_patients | percent_of_group | small_cell |
| --- | --- | --- | --- | --- | --- |
| Circulatory | 428 | 10482 | 40740 | 25.72901325478645 | False |
| Circulatory | 401 | 9876 | 40740 | 24.241531664212076 | False |
| Circulatory | 414 | 9429 | 40740 | 23.144329896907216 | False |
| Circulatory | 427 | 7508 | 40740 | 18.42906234658812 | False |
| Circulatory | 410 | 3252 | 40740 | 7.982326951399116 | False |
| Circulatory | 403 | 3145 | 40740 | 7.719685812469318 | False |
| Circulatory | 411 | 2524 | 40740 | 6.195385370643103 | False |
| Circulatory | 424 | 1671 | 40740 | 4.101620029455081 | False |
| Circulatory | 434 | 1660 | 40740 | 4.074619538537064 | False |
| Circulatory | 425 | 1639 | 40740 | 4.023073146784487 | False |
| Circulatory | 413 | 1141 | 40740 | 2.8006872852233675 | False |
| Circulatory | 440 | 975 | 40740 | 2.393225331369661 | False |
| Circulatory | 435 | 857 | 40740 | 2.103583701521846 | False |
| Circulatory | 402 | 831 | 40740 | 2.039764359351988 | False |
| Circulatory | 433 | 817 | 40740 | 2.0054000981836033 | False |
| Circulatory | 453 | 692 | 40740 | 1.6985763377515954 | False |
| Circulatory | 426 | 655 | 40740 | 1.6077565046637212 | False |
| Circulatory | 785 | 602 | 40740 | 1.47766323024055 | False |
| Circulatory | 458 | 557 | 40740 | 1.367206676485027 | False |
| Circulatory | 415 | 394 | 40740 | 0.9671084928816888 | False |
| Circulatory | 404 | 356 | 40740 | 0.8738340697103584 | False |
| Circulatory | 412 | 337 | 40740 | 0.8271968581246931 | False |
| Circulatory | 396 | 334 | 40740 | 0.819833087874325 | False |
| Circulatory | 438 | 324 | 40740 | 0.7952871870397643 | False |
| Circulatory | 443 | 240 | 40740 | 0.5891016200294551 | False |
| Circulatory | 416 | 213 | 40740 | 0.5228276877761414 | False |
| Circulatory | 444 | 206 | 40740 | 0.5056455571919489 | False |
| Circulatory | 437 | 187 | 40740 | 0.45900834560628373 | False |
| Circulatory | 397 | 170 | 40740 | 0.4172803141875307 | False |
| Circulatory | 459 | 169 | 40740 | 0.41482572410407464 | False |
| Circulatory | 441 | 163 | 40740 | 0.40009818360333826 | False |
| Circulatory | 436 | 157 | 40740 | 0.3853706431026019 | False |
| Circulatory | 455 | 141 | 40740 | 0.34609720176730485 | False |
| Circulatory | 431 | 125 | 40740 | 0.3068237604320079 | False |
| Circulatory | 398 | 109 | 40740 | 0.26755031909671084 | False |
| Circulatory | 429 | 90 | 40740 | 0.22091310751104565 | False |
| Circulatory | 447 | 86 | 40740 | 0.2110947471772214 | False |
| Circulatory | 456 | 83 | 40740 | 0.2037309769268532 | False |
| Circulatory | 432 | 73 | 40740 | 0.1791850760922926 | False |
| Circulatory | 423 | 72 | 40740 | 0.17673048600883653 | False |
| Circulatory | 420 | 71 | 40740 | 0.17427589592538045 | False |
| Circulatory | 451 | 66 | 40740 | 0.16200294550810015 | False |
| Circulatory | 446 | 61 | 40740 | 0.14972999509081983 | False |
| Circulatory | 442 | 49 | 40740 | 0.12027491408934708 | False |
| Circulatory | 394 | 35 | 40740 | 0.0859106529209622 | False |
| Circulatory | 421 | 29 | 40740 | 0.07118311242022582 | True |
| Circulatory | 457 | 26 | 40740 | 0.06381934216985763 | True |
| Circulatory | 430 | 25 | 40740 | 0.06136475208640157 | True |
| Circulatory | 454 | 17 | 40740 | 0.041728031418753066 | True |
| Circulatory | 405 | 13 | 40740 | 0.031909671084928815 | True |
| Circulatory | 452 | 12 | 40740 | 0.029455081001472753 | True |
| Circulatory | 395 | 9 | 40740 | 0.022091310751104567 | True |
| Circulatory | 445 | 7 | 40740 | 0.01718213058419244 | True |
| Circulatory | 417 | 5 | 40740 | 0.012272950417280314 | True |
| Circulatory | 422 | 5 | 40740 | 0.012272950417280314 | True |
| Circulatory | 448 | 4 | 40740 | 0.009818360333824251 | True |
| Circulatory | 391 | 2 | 40740 | 0.004909180166912126 | True |
| Diabetes | 250 | 14177 | 27578 | 51.40691855827109 | False |
| Diabetes | 250.02 | 2959 | 27578 | 10.729567046196243 | False |
| Diabetes | 250.6 | 1875 | 27578 | 6.7988976720574374 | False |
| Diabetes | 250.01 | 1809 | 27578 | 6.559576474001015 | False |
| Diabetes | 250.8 | 1421 | 27578 | 5.15265791572993 | False |
| Diabetes | 250.7 | 683 | 27578 | 2.4766117920081223 | False |
| Diabetes | 250.13 | 590 | 27578 | 2.1393864674740737 | False |
| Diabetes | 250.4 | 543 | 27578 | 1.9689607658278339 | False |
| Diabetes | 250.11 | 493 | 27578 | 1.787656827906302 | False |
| Diabetes | 250.82 | 437 | 27578 | 1.5845964174341867 | False |
| Diabetes | 250.03 | 432 | 27578 | 1.5664660236420336 | False |
| Diabetes | 250.12 | 384 | 27578 | 1.3924142432373632 | False |
| Diabetes | 250.92 | 290 | 27578 | 1.0515628399448835 | False |
| Diabetes | 250.41 | 280 | 27578 | 1.0153020523605774 | False |
| Diabetes | 250.1 | 246 | 27578 | 0.8920153745739358 | False |
| Diabetes | 250.81 | 197 | 27578 | 0.7143375154108347 | False |
| Diabetes | 250.42 | 180 | 27578 | 0.6526941765175139 | False |
| Diabetes | 250.22 | 152 | 27578 | 0.5511639712814562 | False |
| Diabetes | 250.51 | 134 | 27578 | 0.48589455362970485 | False |
| Diabetes | 250.5 | 126 | 27578 | 0.45688592356225977 | False |
| Diabetes | 250.83 | 111 | 27578 | 0.4024947421858003 | False |
| Diabetes | 250.52 | 106 | 27578 | 0.38436434839364714 | False |
| Diabetes | 250.2 | 105 | 27578 | 0.38073826963521645 | False |
| Diabetes | 250.43 | 66 | 27578 | 0.2393211980564218 | False |
| Diabetes | 250.53 | 41 | 27578 | 0.14866922909565597 | False |
| Diabetes | 250.93 | 35 | 27578 | 0.12691275654507217 | False |
| Diabetes | 250.23 | 24 | 27578 | 0.0870258902023352 | True |
| Diabetes | 250.9 | 21 | 27578 | 0.0761476539270433 | True |
| Diabetes | 250.32 | 17 | 27578 | 0.061643338893320763 | True |
| Diabetes | 250.33 | 17 | 27578 | 0.061643338893320763 | True |
| Diabetes | 250.3 | 15 | 27578 | 0.0543911813764595 | True |
| Diabetes | 250.91 | 12 | 27578 | 0.0435129451011676 | True |
| Diabetes | 250.31 | 9 | 27578 | 0.0326347088258757 | True |
| Diabetes | 250.21 | 8 | 27578 | 0.029008630067445064 | True |
| Digestive | 574 | 1081 | 9733 | 11.106544744683037 | False |
| Digestive | 560 | 1021 | 9733 | 10.490085276893044 | False |
| Digestive | 530 | 998 | 9733 | 10.253775814240214 | False |
| Digestive | 577 | 968 | 9733 | 9.945546080345217 | False |
| Digestive | 562 | 950 | 9733 | 9.760608240008219 | False |
| Digestive | 578 | 789 | 9733 | 8.106442001438406 | False |
| Digestive | 535 | 616 | 9733 | 6.328983869310592 | False |
| Digestive | 571 | 575 | 9733 | 5.907736566320764 | False |
| Digestive | 787 | 546 | 9733 | 5.609781156888935 | False |
| Digestive | 558 | 383 | 9733 | 3.9350662693927876 | False |
| Digestive | 569 | 367 | 9733 | 3.7706770779821226 | False |
| Digestive | 536 | 303 | 9733 | 3.1131203123394635 | False |
| Digestive | 531 | 286 | 9733 | 2.9384567964656325 | False |
| Digestive | 553 | 275 | 9733 | 2.8254392273708 | False |
| Digestive | 564 | 250 | 9733 | 2.5685811157916367 | False |
| Digestive | 575 | 234 | 9733 | 2.4041919243809717 | False |
| Digestive | 552 | 232 | 9733 | 2.383643275454639 | False |
| Digestive | 532 | 202 | 9733 | 2.0754135415596426 | False |
| Digestive | 540 | 178 | 9733 | 1.8288297544436454 | False |
| Digestive | 572 | 173 | 9733 | 1.7774581321278127 | False |
| Digestive | 557 | 160 | 9733 | 1.6438919141066475 | False |
| Digestive | 576 | 154 | 9733 | 1.582245967327648 | False |
| Digestive | 568 | 117 | 9733 | 1.2020959621904859 | False |
| Digestive | 567 | 102 | 9733 | 1.0479810952429878 | False |
| Digestive | 573 | 102 | 9733 | 1.0479810952429878 | False |
| Digestive | 537 | 98 | 9733 | 1.0068837973903215 | False |
| Digestive | 566 | 94 | 9733 | 0.9657864995376554 | False |
| Digestive | 555 | 68 | 9733 | 0.6986540634953252 | False |
| Digestive | 556 | 59 | 9733 | 0.6061851433268263 | False |
| Digestive | 550 | 54 | 9733 | 0.5548135210109936 | False |
| Digestive | 522 | 35 | 9733 | 0.3596013562108291 | False |
| Digestive | 533 | 34 | 9733 | 0.3493270317476626 | False |
| Digestive | 528 | 28 | 9733 | 0.2876810849686633 | True |
| Digestive | 527 | 25 | 9733 | 0.25685811157916366 | True |
| Digestive | 521 | 24 | 9733 | 0.24658378711599713 | True |
| Digestive | 534 | 23 | 9733 | 0.23630946265283057 | True |
| Digestive | 570 | 18 | 9733 | 0.18493784033699784 | True |
| Digestive | 565 | 17 | 9733 | 0.1746635158738313 | True |
| Digestive | 579 | 14 | 9733 | 0.14384054248433165 | True |
| Digestive | 524 | 11 | 9733 | 0.11301756909483202 | True |
| Digestive | 526 | 6 | 9733 | 0.06164594677899928 | True |
| Digestive | 529 | 6 | 9733 | 0.06164594677899928 | True |
| Digestive | 541 | 6 | 9733 | 0.06164594677899928 | True |
| Digestive | 542 | 6 | 9733 | 0.06164594677899928 | True |
| Digestive | 543 | 6 | 9733 | 0.06164594677899928 | True |
| Digestive | 551 | 5 | 9733 | 0.051371622315832734 | True |
| Digestive | 523 | 3 | 9733 | 0.03082297338949964 | True |
| Digestive | 525 | 3 | 9733 | 0.03082297338949964 | True |
| Digestive | 520 | 1 | 9733 | 0.010274324463166546 | True |
| Genitourinary | 599 | 4373 | 11134 | 39.276091252020834 | False |
| Genitourinary | 584 | 2512 | 11134 | 22.561523262080115 | False |
| Genitourinary | 585 | 1870 | 11134 | 16.79540147296569 | False |
| Genitourinary | 788 | 572 | 11134 | 5.137416921142447 | False |
| Genitourinary | 593 | 402 | 11134 | 3.6105622417819294 | False |
| Genitourinary | 590 | 380 | 11134 | 3.4129692832764507 | False |
| Genitourinary | 592 | 370 | 11134 | 3.3231543021375964 | False |
| Genitourinary | 591 | 291 | 11134 | 2.61361595114065 | False |
| Genitourinary | 600 | 252 | 11134 | 2.2633375246991196 | False |
| Genitourinary | 618 | 179 | 11134 | 1.607688162385486 | False |
| Genitourinary | 595 | 148 | 11134 | 1.3292617208550386 | False |
| Genitourinary | 625 | 143 | 11134 | 1.2843542302856117 | False |
| Genitourinary | 596 | 126 | 11134 | 1.1316687623495598 | False |
| Genitourinary | 626 | 113 | 11134 | 1.0149092868690497 | False |
| Genitourinary | 581 | 108 | 11134 | 0.9700017962996228 | False |
| Genitourinary | 620 | 82 | 11134 | 0.7364828453386025 | False |
| Genitourinary | 583 | 74 | 11134 | 0.6646308604275193 | False |
| Genitourinary | 608 | 66 | 11134 | 0.5927788755164362 | False |
| Genitourinary | 616 | 63 | 11134 | 0.5658343811747799 | False |
| Genitourinary | 617 | 55 | 11134 | 0.4939823962636968 | False |
| Genitourinary | 614 | 54 | 11134 | 0.4850008981498114 | False |
| Genitourinary | 611 | 53 | 11134 | 0.47601940003592597 | False |
| Genitourinary | 601 | 47 | 11134 | 0.42213041135261364 | False |
| Genitourinary | 607 | 41 | 11134 | 0.36824142266930127 | False |
| Genitourinary | 627 | 39 | 11134 | 0.35027842644153045 | False |
| Genitourinary | 621 | 38 | 11134 | 0.3412969283276451 | False |
| Genitourinary | 604 | 37 | 11134 | 0.33231543021375964 | False |
| Genitourinary | 586 | 30 | 11134 | 0.2694449434165619 | False |
| Genitourinary | 588 | 26 | 11134 | 0.2335189509610203 | True |
| Genitourinary | 594 | 23 | 11134 | 0.2065744566193641 | True |
| Genitourinary | 598 | 18 | 11134 | 0.16166696604993713 | True |
| Genitourinary | 580 | 11 | 11134 | 0.09879647925273936 | True |
| Genitourinary | 610 | 10 | 11134 | 0.08981498113885396 | True |
| Genitourinary | 623 | 10 | 11134 | 0.08981498113885396 | True |
| Genitourinary | 582 | 9 | 11134 | 0.08083348302496857 | True |
| Genitourinary | 619 | 9 | 11134 | 0.08083348302496857 | True |
| Genitourinary | 605 | 8 | 11134 | 0.07185198491108317 | True |
| Genitourinary | 622 | 8 | 11134 | 0.07185198491108317 | True |
| Genitourinary | 603 | 7 | 11134 | 0.06287048679719777 | True |
| Genitourinary | 602 | 5 | 11134 | 0.04490749056942698 | True |
| Genitourinary | 597 | 2 | 11134 | 0.017962996227770794 | True |
| Genitourinary | 615 | 2 | 11134 | 0.017962996227770794 | True |
| Genitourinary | 624 | 2 | 11134 | 0.017962996227770794 | True |
| Injury | 996 | 1549 | 6868 | 22.553873034362258 | False |
| Injury | 998 | 1051 | 6868 | 15.302853814793243 | False |
| Injury | 820 | 844 | 6868 | 12.288875946418171 | False |
| Injury | 997 | 788 | 6868 | 11.47350029120559 | False |
| Injury | 995 | 310 | 6868 | 4.513686662783925 | False |
| Injury | 824 | 284 | 6868 | 4.135119394292371 | False |
| Injury | 812 | 227 | 6868 | 3.3051834595224228 | False |
| Injury | 805 | 203 | 6868 | 2.955736750145603 | False |
| Injury | 821 | 144 | 6868 | 2.09668025626092 | False |
| Injury | 808 | 128 | 6868 | 1.8637157833430402 | False |
| Injury | 807 | 125 | 6868 | 1.8200349446709376 | False |
| Injury | 823 | 121 | 6868 | 1.7617938264414676 | False |
| Injury | 813 | 99 | 6868 | 1.4414676761793825 | False |
| Injury | 852 | 90 | 6868 | 1.3104251601630752 | False |
| Injury | 924 | 86 | 6868 | 1.2521840419336052 | False |
| Injury | 850 | 82 | 6868 | 1.193942923704135 | False |
| Injury | 873 | 82 | 6868 | 1.193942923704135 | False |
| Injury | 920 | 59 | 6868 | 0.8590564938846826 | False |
| Injury | 999 | 58 | 6868 | 0.844496214327315 | False |
| Injury | 969 | 57 | 6868 | 0.8299359347699475 | False |
| Injury | 959 | 52 | 6868 | 0.7571345369831101 | False |
| Injury | 962 | 50 | 6868 | 0.7280139778683751 | False |
| Injury | 802 | 47 | 6868 | 0.6843331391962726 | False |
| Injury | 922 | 47 | 6868 | 0.6843331391962726 | False |
| Injury | 860 | 46 | 6868 | 0.6697728596389051 | False |
| Injury | 822 | 45 | 6868 | 0.6552125800815376 | False |
| Injury | 965 | 43 | 6868 | 0.6260920209668026 | False |
| Injury | 958 | 35 | 6868 | 0.5096097845078625 | False |
| Injury | 825 | 34 | 6868 | 0.49504950495049505 | False |
| Injury | 840 | 34 | 6868 | 0.49504950495049505 | False |
| Injury | 851 | 30 | 6868 | 0.43680838672102507 | False |
| Injury | 801 | 29 | 6868 | 0.4222481071636575 | True |
| Injury | 844 | 25 | 6868 | 0.36400698893418754 | True |
| Injury | 861 | 25 | 6868 | 0.36400698893418754 | True |
| Injury | 867 | 22 | 6868 | 0.32032615026208505 | True |
| Injury | 882 | 22 | 6868 | 0.32032615026208505 | True |
| Injury | 923 | 22 | 6868 | 0.32032615026208505 | True |
| Injury | 845 | 21 | 6868 | 0.30576587070471756 | True |
| Injury | 881 | 21 | 6868 | 0.30576587070471756 | True |
| Injury | 905 | 21 | 6868 | 0.30576587070471756 | True |
| Injury | 883 | 20 | 6868 | 0.29120559114735 | True |
| Injury | 810 | 19 | 6868 | 0.2766453115899825 | True |
| Injury | 816 | 19 | 6868 | 0.2766453115899825 | True |
| Injury | 945 | 19 | 6868 | 0.2766453115899825 | True |
| Injury | 891 | 18 | 6868 | 0.262085032032615 | True |
| Injury | 836 | 17 | 6868 | 0.24752475247524752 | True |
| Injury | 892 | 17 | 6868 | 0.24752475247524752 | True |
| Injury | 972 | 17 | 6868 | 0.24752475247524752 | True |
| Injury | 847 | 16 | 6868 | 0.23296447291788003 | True |
| Injury | 864 | 15 | 6868 | 0.21840419336051253 | True |
| Injury | 865 | 15 | 6868 | 0.21840419336051253 | True |
| Injury | 916 | 15 | 6868 | 0.21840419336051253 | True |
| Injury | 933 | 15 | 6868 | 0.21840419336051253 | True |
| Injury | 989 | 15 | 6868 | 0.21840419336051253 | True |
| Injury | 853 | 14 | 6868 | 0.203843913803145 | True |
| Injury | 815 | 13 | 6868 | 0.18928363424577752 | True |
| Injury | 907 | 13 | 6868 | 0.18928363424577752 | True |
| Injury | 967 | 12 | 6868 | 0.17472335468841002 | True |
| Injury | 991 | 12 | 6868 | 0.17472335468841002 | True |
| Injury | 934 | 11 | 6868 | 0.16016307513104253 | True |
| Injury | 966 | 11 | 6868 | 0.16016307513104253 | True |
| Injury | 977 | 11 | 6868 | 0.16016307513104253 | True |
| Injury | 831 | 10 | 6868 | 0.145602795573675 | True |
| Injury | 814 | 9 | 6868 | 0.1310425160163075 | True |
| Injury | 868 | 9 | 6868 | 0.1310425160163075 | True |
| Injury | 910 | 9 | 6868 | 0.1310425160163075 | True |
| Injury | 921 | 9 | 6868 | 0.1310425160163075 | True |
| Injury | 935 | 9 | 6868 | 0.1310425160163075 | True |
| Injury | 970 | 9 | 6868 | 0.1310425160163075 | True |
| Injury | 992 | 9 | 6868 | 0.1310425160163075 | True |
| Injury | 909 | 8 | 6868 | 0.11648223645894001 | True |
| Injury | 913 | 8 | 6868 | 0.11648223645894001 | True |
| Injury | 917 | 8 | 6868 | 0.11648223645894001 | True |
| Injury | 952 | 8 | 6868 | 0.11648223645894001 | True |
| Injury | 826 | 7 | 6868 | 0.1019219569015725 | True |
| Injury | 842 | 7 | 6868 | 0.1019219569015725 | True |
| Injury | 843 | 7 | 6868 | 0.1019219569015725 | True |
| Injury | 866 | 7 | 6868 | 0.1019219569015725 | True |
| Injury | 893 | 7 | 6868 | 0.1019219569015725 | True |
| Injury | 906 | 7 | 6868 | 0.1019219569015725 | True |
| Injury | 800 | 6 | 6868 | 0.08736167734420501 | True |
| Injury | 854 | 6 | 6868 | 0.08736167734420501 | True |
| Injury | 862 | 6 | 6868 | 0.08736167734420501 | True |
| Injury | 890 | 6 | 6868 | 0.08736167734420501 | True |
| Injury | 964 | 6 | 6868 | 0.08736167734420501 | True |
| Injury | 968 | 6 | 6868 | 0.08736167734420501 | True |
| Injury | 835 | 5 | 6868 | 0.0728013977868375 | True |
| Injury | 879 | 5 | 6868 | 0.0728013977868375 | True |
| Injury | 908 | 5 | 6868 | 0.0728013977868375 | True |
| Injury | 915 | 5 | 6868 | 0.0728013977868375 | True |
| Injury | 919 | 5 | 6868 | 0.0728013977868375 | True |
| Injury | 987 | 5 | 6868 | 0.0728013977868375 | True |
| Injury | 837 | 4 | 6868 | 0.05824111822947001 | True |
| Injury | 863 | 4 | 6868 | 0.05824111822947001 | True |
| Injury | 870 | 4 | 6868 | 0.05824111822947001 | True |
| Injury | 871 | 4 | 6868 | 0.05824111822947001 | True |
| Injury | 880 | 4 | 6868 | 0.05824111822947001 | True |
| Injury | 886 | 4 | 6868 | 0.05824111822947001 | True |
| Injury | 911 | 4 | 6868 | 0.05824111822947001 | True |
| Injury | 918 | 4 | 6868 | 0.05824111822947001 | True |
| Injury | 928 | 4 | 6868 | 0.05824111822947001 | True |
| Injury | 942 | 4 | 6868 | 0.05824111822947001 | True |
| Injury | 846 | 3 | 6868 | 0.043680838672102505 | True |
| Injury | 872 | 3 | 6868 | 0.043680838672102505 | True |
| Injury | 875 | 3 | 6868 | 0.043680838672102505 | True |
| Injury | 948 | 3 | 6868 | 0.043680838672102505 | True |
| Injury | 955 | 3 | 6868 | 0.043680838672102505 | True |
| Injury | 980 | 3 | 6868 | 0.043680838672102505 | True |
| Injury | 986 | 3 | 6868 | 0.043680838672102505 | True |
| Injury | 806 | 2 | 6868 | 0.029120559114735003 | True |
| Injury | 811 | 2 | 6868 | 0.029120559114735003 | True |
| Injury | 832 | 2 | 6868 | 0.029120559114735003 | True |
| Injury | 833 | 2 | 6868 | 0.029120559114735003 | True |
| Injury | 834 | 2 | 6868 | 0.029120559114735003 | True |
| Injury | 838 | 2 | 6868 | 0.029120559114735003 | True |
| Injury | 869 | 2 | 6868 | 0.029120559114735003 | True |
| Injury | 897 | 2 | 6868 | 0.029120559114735003 | True |
| Injury | 912 | 2 | 6868 | 0.029120559114735003 | True |
| Injury | 914 | 2 | 6868 | 0.029120559114735003 | True |
| Injury | 936 | 2 | 6868 | 0.029120559114735003 | True |
| Injury | 941 | 2 | 6868 | 0.029120559114735003 | True |
| Injury | 944 | 2 | 6868 | 0.029120559114735003 | True |
| Injury | 953 | 2 | 6868 | 0.029120559114735003 | True |
| Injury | 956 | 2 | 6868 | 0.029120559114735003 | True |
| Injury | 963 | 2 | 6868 | 0.029120559114735003 | True |
| Injury | 971 | 2 | 6868 | 0.029120559114735003 | True |
| Injury | 983 | 2 | 6868 | 0.029120559114735003 | True |
| Injury | 990 | 2 | 6868 | 0.029120559114735003 | True |
| Injury | 994 | 2 | 6868 | 0.029120559114735003 | True |
| Injury | 803 | 1 | 6868 | 0.014560279557367502 | True |
| Injury | 817 | 1 | 6868 | 0.014560279557367502 | True |
| Injury | 839 | 1 | 6868 | 0.014560279557367502 | True |
| Injury | 841 | 1 | 6868 | 0.014560279557367502 | True |
| Injury | 848 | 1 | 6868 | 0.014560279557367502 | True |
| Injury | 876 | 1 | 6868 | 0.014560279557367502 | True |
| Injury | 877 | 1 | 6868 | 0.014560279557367502 | True |
| Injury | 878 | 1 | 6868 | 0.014560279557367502 | True |
| Injury | 885 | 1 | 6868 | 0.014560279557367502 | True |
| Injury | 903 | 1 | 6868 | 0.014560279557367502 | True |
| Injury | 904 | 1 | 6868 | 0.014560279557367502 | True |
| Injury | 927 | 1 | 6868 | 0.014560279557367502 | True |
| Injury | 930 | 1 | 6868 | 0.014560279557367502 | True |
| Injury | 939 | 1 | 6868 | 0.014560279557367502 | True |
| Injury | 943 | 1 | 6868 | 0.014560279557367502 | True |
| Injury | 947 | 1 | 6868 | 0.014560279557367502 | True |
| Injury | 951 | 1 | 6868 | 0.014560279557367502 | True |
| Injury | 957 | 1 | 6868 | 0.014560279557367502 | True |
| Injury | 974 | 1 | 6868 | 0.014560279557367502 | True |
| Injury | 975 | 1 | 6868 | 0.014560279557367502 | True |
| Injury | 976 | 1 | 6868 | 0.014560279557367502 | True |
| Injury | 982 | 1 | 6868 | 0.014560279557367502 | True |
| Musculoskeletal | 715 | 2132 | 5860 | 36.382252559726965 | False |
| Musculoskeletal | 722 | 779 | 5860 | 13.293515358361775 | False |
| Musculoskeletal | 724 | 517 | 5860 | 8.822525597269625 | False |
| Musculoskeletal | 733 | 475 | 5860 | 8.10580204778157 | False |
| Musculoskeletal | 730 | 404 | 5860 | 6.8941979522184305 | False |
| Musculoskeletal | 728 | 255 | 5860 | 4.351535836177474 | False |
| Musculoskeletal | 729 | 253 | 5860 | 4.3174061433447095 | False |
| Musculoskeletal | 721 | 230 | 5860 | 3.9249146757679183 | False |
| Musculoskeletal | 710 | 223 | 5860 | 3.8054607508532423 | False |
| Musculoskeletal | 719 | 166 | 5860 | 2.832764505119454 | False |
| Musculoskeletal | 731 | 135 | 5860 | 2.303754266211604 | False |
| Musculoskeletal | 716 | 130 | 5860 | 2.218430034129693 | False |
| Musculoskeletal | 723 | 125 | 5860 | 2.1331058020477816 | False |
| Musculoskeletal | 714 | 122 | 5860 | 2.0819112627986347 | False |
| Musculoskeletal | 726 | 118 | 5860 | 2.013651877133106 | False |
| Musculoskeletal | 711 | 98 | 5860 | 1.6723549488054608 | False |
| Musculoskeletal | 727 | 87 | 5860 | 1.484641638225256 | False |
| Musculoskeletal | 738 | 84 | 5860 | 1.4334470989761092 | False |
| Musculoskeletal | 736 | 45 | 5860 | 0.7679180887372014 | False |
| Musculoskeletal | 737 | 33 | 5860 | 0.5631399317406144 | False |
| Musculoskeletal | 718 | 31 | 5860 | 0.5290102389078498 | False |
| Musculoskeletal | 717 | 20 | 5860 | 0.3412969283276451 | True |
| Musculoskeletal | 725 | 20 | 5860 | 0.3412969283276451 | True |
| Musculoskeletal | 713 | 11 | 5860 | 0.18771331058020477 | True |
| Musculoskeletal | 712 | 9 | 5860 | 0.15358361774744028 | True |
| Musculoskeletal | 734 | 7 | 5860 | 0.11945392491467577 | True |
| Musculoskeletal | 720 | 4 | 5860 | 0.06825938566552901 | True |
| Musculoskeletal | 735 | 4 | 5860 | 0.06825938566552901 | True |
| Musculoskeletal | 732 | 2 | 5860 | 0.034129692832764506 | True |
| Neoplasms | 162 | 587 | 4146 | 14.158224794983116 | False |
| Neoplasms | 197 | 579 | 4146 | 13.965267727930536 | False |
| Neoplasms | 198 | 453 | 4146 | 10.926193921852388 | False |
| Neoplasms | 153 | 342 | 4146 | 8.24891461649783 | False |
| Neoplasms | 196 | 263 | 4146 | 6.343463579353593 | False |
| Neoplasms | 202 | 242 | 4146 | 5.836951278340569 | False |
| Neoplasms | 211 | 209 | 4146 | 5.041003376748673 | False |
| Neoplasms | 185 | 208 | 4146 | 5.016883743367101 | False |
| Neoplasms | 218 | 182 | 4146 | 4.389773275446213 | False |
| Neoplasms | 174 | 168 | 4146 | 4.052098408104197 | False |
| Neoplasms | 189 | 141 | 4146 | 3.4008683068017365 | False |
| Neoplasms | 204 | 140 | 4146 | 3.376748673420164 | False |
| Neoplasms | 157 | 135 | 4146 | 3.256150506512301 | False |
| Neoplasms | 154 | 115 | 4146 | 2.773757838880849 | False |
| Neoplasms | 203 | 108 | 4146 | 2.6049204052098407 | False |
| Neoplasms | 182 | 104 | 4146 | 2.5084418716835506 | False |
| Neoplasms | 188 | 96 | 4146 | 2.3154848046309695 | False |
| Neoplasms | 238 | 80 | 4146 | 1.929570670525808 | False |
| Neoplasms | 205 | 64 | 4146 | 1.5436565364206465 | False |
| Neoplasms | 151 | 63 | 4146 | 1.5195369030390737 | False |
| Neoplasms | 155 | 55 | 4146 | 1.326579835986493 | False |
| Neoplasms | 150 | 52 | 4146 | 1.2542209358417753 | False |
| Neoplasms | 227 | 51 | 4146 | 1.2301013024602026 | False |
| Neoplasms | 225 | 50 | 4146 | 1.20598166907863 | False |
| Neoplasms | 220 | 48 | 4146 | 1.1577424023154848 | False |
| Neoplasms | 191 | 44 | 4146 | 1.0612638687891944 | False |
| Neoplasms | 233 | 41 | 4146 | 0.9889049686444766 | False |
| Neoplasms | 199 | 40 | 4146 | 0.964785335262904 | False |
| Neoplasms | 183 | 38 | 4146 | 0.9165460684997588 | False |
| Neoplasms | 239 | 30 | 4146 | 0.723589001447178 | False |
| Neoplasms | 193 | 28 | 4146 | 0.6753497346840328 | True |
| Neoplasms | 235 | 28 | 4146 | 0.6753497346840328 | True |
| Neoplasms | 200 | 26 | 4146 | 0.6271104679208876 | True |
| Neoplasms | 201 | 25 | 4146 | 0.602990834539315 | True |
| Neoplasms | 156 | 23 | 4146 | 0.5547515677761699 | True |
| Neoplasms | 226 | 21 | 4146 | 0.5065123010130246 | True |
| Neoplasms | 208 | 16 | 4146 | 0.3859141341051616 | True |
| Neoplasms | 214 | 15 | 4146 | 0.361794500723589 | True |
| Neoplasms | 152 | 13 | 4146 | 0.3135552339604438 | True |
| Neoplasms | 228 | 13 | 4146 | 0.3135552339604438 | True |
| Neoplasms | 161 | 11 | 4146 | 0.2653159671972986 | True |
| Neoplasms | 171 | 11 | 4146 | 0.2653159671972986 | True |
| Neoplasms | 172 | 11 | 4146 | 0.2653159671972986 | True |
| Neoplasms | 163 | 10 | 4146 | 0.241196333815726 | True |
| Neoplasms | 184 | 10 | 4146 | 0.241196333815726 | True |
| Neoplasms | 158 | 9 | 4146 | 0.2170767004341534 | True |
| Neoplasms | 180 | 9 | 4146 | 0.2170767004341534 | True |
| Neoplasms | 230 | 9 | 4146 | 0.2170767004341534 | True |
| Neoplasms | 141 | 8 | 4146 | 0.1929570670525808 | True |
| Neoplasms | 179 | 8 | 4146 | 0.1929570670525808 | True |
| Neoplasms | 212 | 8 | 4146 | 0.1929570670525808 | True |
| Neoplasms | 223 | 8 | 4146 | 0.1929570670525808 | True |
| Neoplasms | 210 | 7 | 4146 | 0.1688374336710082 | True |
| Neoplasms | 215 | 7 | 4146 | 0.1688374336710082 | True |
| Neoplasms | 170 | 6 | 4146 | 0.1447178002894356 | True |
| Neoplasms | 192 | 6 | 4146 | 0.1447178002894356 | True |
| Neoplasms | 237 | 6 | 4146 | 0.1447178002894356 | True |
| Neoplasms | 173 | 5 | 4146 | 0.120598166907863 | True |
| Neoplasms | 142 | 4 | 4146 | 0.0964785335262904 | True |
| Neoplasms | 164 | 4 | 4146 | 0.0964785335262904 | True |
| Neoplasms | 175 | 4 | 4146 | 0.0964785335262904 | True |
| Neoplasms | 217 | 4 | 4146 | 0.0964785335262904 | True |
| Neoplasms | 195 | 3 | 4146 | 0.0723589001447178 | True |
| Neoplasms | 216 | 3 | 4146 | 0.0723589001447178 | True |
| Neoplasms | 145 | 2 | 4146 | 0.0482392667631452 | True |
| Neoplasms | 146 | 2 | 4146 | 0.0482392667631452 | True |
| Neoplasms | 147 | 2 | 4146 | 0.0482392667631452 | True |
| Neoplasms | 148 | 2 | 4146 | 0.0482392667631452 | True |
| Neoplasms | 149 | 2 | 4146 | 0.0482392667631452 | True |
| Neoplasms | 187 | 2 | 4146 | 0.0482392667631452 | True |
| Neoplasms | 194 | 2 | 4146 | 0.0482392667631452 | True |
| Neoplasms | 236 | 2 | 4146 | 0.0482392667631452 | True |
| Neoplasms | 140 | 1 | 4146 | 0.0241196333815726 | True |
| Neoplasms | 143 | 1 | 4146 | 0.0241196333815726 | True |
| Neoplasms | 160 | 1 | 4146 | 0.0241196333815726 | True |
| Neoplasms | 186 | 1 | 4146 | 0.0241196333815726 | True |
| Neoplasms | 207 | 1 | 4146 | 0.0241196333815726 | True |
| Neoplasms | 219 | 1 | 4146 | 0.0241196333815726 | True |
| Neoplasms | 229 | 1 | 4146 | 0.0241196333815726 | True |
| Neoplasms | 232 | 1 | 4146 | 0.0241196333815726 | True |
| Other_E | E849 | 230 | 1373 | 16.751638747268753 | False |
| Other_E | E878 | 187 | 1373 | 13.619810633648944 | False |
| Other_E | E885 | 183 | 1373 | 13.328477785870357 | False |
| Other_E | E888 | 183 | 1373 | 13.328477785870357 | False |
| Other_E | E932 | 82 | 1373 | 5.972323379461034 | False |
| Other_E | E942 | 57 | 1373 | 4.151493080844865 | False |
| Other_E | E879 | 48 | 1373 | 3.4959941733430444 | False |
| Other_E | E935 | 43 | 1373 | 3.1318281136198105 | False |
| Other_E | E880 | 37 | 1373 | 2.69482884195193 | False |
| Other_E | E884 | 34 | 1373 | 2.47632920611799 | False |
| Other_E | E947 | 34 | 1373 | 2.47632920611799 | False |
| Other_E | E944 | 26 | 1373 | 1.8936635105608157 | True |
| Other_E | E812 | 25 | 1373 | 1.820830298616169 | True |
| Other_E | E939 | 24 | 1373 | 1.7479970866715222 | True |
| Other_E | E934 | 21 | 1373 | 1.529497450837582 | True |
| Other_E | E950 | 21 | 1373 | 1.529497450837582 | True |
| Other_E | E928 | 19 | 1373 | 1.3838310269482885 | True |
| Other_E | E933 | 18 | 1373 | 1.3109978150036417 | True |
| Other_E | E930 | 17 | 1373 | 1.238164603058995 | True |
| Other_E | E931 | 13 | 1373 | 0.9468317552804079 | True |
| Other_E | E816 | 12 | 1373 | 0.8739985433357611 | True |
| Other_E | E881 | 12 | 1373 | 0.8739985433357611 | True |
| Other_E | E819 | 10 | 1373 | 0.7283321194464676 | True |
| Other_E | E870 | 9 | 1373 | 0.6554989075018208 | True |
| Other_E | E927 | 9 | 1373 | 0.6554989075018208 | True |
| Other_E | E917 | 8 | 1373 | 0.5826656955571741 | True |
| Other_E | E936 | 8 | 1373 | 0.5826656955571741 | True |
| Other_E | E906 | 7 | 1373 | 0.5098324836125273 | True |
| Other_E | E929 | 7 | 1373 | 0.5098324836125273 | True |
| Other_E | E858 | 6 | 1373 | 0.43699927166788055 | True |
| Other_E | E905 | 6 | 1373 | 0.43699927166788055 | True |
| Other_E | E937 | 6 | 1373 | 0.43699927166788055 | True |
| Other_E | E938 | 6 | 1373 | 0.43699927166788055 | True |
| Other_E | E818 | 5 | 1373 | 0.3641660597232338 | True |
| Other_E | E850 | 5 | 1373 | 0.3641660597232338 | True |
| Other_E | E887 | 5 | 1373 | 0.3641660597232338 | True |
| Other_E | E916 | 5 | 1373 | 0.3641660597232338 | True |
| Other_E | E924 | 4 | 1373 | 0.29133284777858703 | True |
| Other_E | E941 | 4 | 1373 | 0.29133284777858703 | True |
| Other_E | E817 | 3 | 1373 | 0.21849963583394028 | True |
| Other_E | E853 | 3 | 1373 | 0.21849963583394028 | True |
| Other_E | E919 | 3 | 1373 | 0.21849963583394028 | True |
| Other_E | E956 | 3 | 1373 | 0.21849963583394028 | True |
| Other_E | E980 | 3 | 1373 | 0.21849963583394028 | True |
| Other_E | E813 | 2 | 1373 | 0.14566642388929352 | True |
| Other_E | E814 | 2 | 1373 | 0.14566642388929352 | True |
| Other_E | E826 | 2 | 1373 | 0.14566642388929352 | True |
| Other_E | E854 | 2 | 1373 | 0.14566642388929352 | True |
| Other_E | E882 | 2 | 1373 | 0.14566642388929352 | True |
| Other_E | E883 | 2 | 1373 | 0.14566642388929352 | True |
| Other_E | E900 | 2 | 1373 | 0.14566642388929352 | True |
| Other_E | E920 | 2 | 1373 | 0.14566642388929352 | True |
| Other_E | E946 | 2 | 1373 | 0.14566642388929352 | True |
| Other_E | E965 | 2 | 1373 | 0.14566642388929352 | True |
| Other_E | E815 | 1 | 1373 | 0.07283321194464676 | True |
| Other_E | E821 | 1 | 1373 | 0.07283321194464676 | True |
| Other_E | E822 | 1 | 1373 | 0.07283321194464676 | True |
| Other_E | E825 | 1 | 1373 | 0.07283321194464676 | True |
| Other_E | E828 | 1 | 1373 | 0.07283321194464676 | True |
| Other_E | E829 | 1 | 1373 | 0.07283321194464676 | True |
| Other_E | E852 | 1 | 1373 | 0.07283321194464676 | True |
| Other_E | E855 | 1 | 1373 | 0.07283321194464676 | True |
| Other_E | E861 | 1 | 1373 | 0.07283321194464676 | True |
| Other_E | E865 | 1 | 1373 | 0.07283321194464676 | True |
| Other_E | E868 | 1 | 1373 | 0.07283321194464676 | True |
| Other_E | E886 | 1 | 1373 | 0.07283321194464676 | True |
| Other_E | E890 | 1 | 1373 | 0.07283321194464676 | True |
| Other_E | E892 | 1 | 1373 | 0.07283321194464676 | True |
| Other_E | E894 | 1 | 1373 | 0.07283321194464676 | True |
| Other_E | E901 | 1 | 1373 | 0.07283321194464676 | True |
| Other_E | E904 | 1 | 1373 | 0.07283321194464676 | True |
| Other_E | E909 | 1 | 1373 | 0.07283321194464676 | True |
| Other_E | E912 | 1 | 1373 | 0.07283321194464676 | True |
| Other_E | E915 | 1 | 1373 | 0.07283321194464676 | True |
| Other_E | E918 | 1 | 1373 | 0.07283321194464676 | True |
| Other_E | E922 | 1 | 1373 | 0.07283321194464676 | True |
| Other_E | E943 | 1 | 1373 | 0.07283321194464676 | True |
| Other_E | E945 | 1 | 1373 | 0.07283321194464676 | True |
| Other_E | E949 | 1 | 1373 | 0.07283321194464676 | True |
| Other_E | E966 | 1 | 1373 | 0.07283321194464676 | True |
| Other_E | E968 | 1 | 1373 | 0.07283321194464676 | True |
| Other_V | V45 | 1144 | 4362 | 26.226501604768455 | False |
| Other_V | V57 | 659 | 4362 | 15.1077487391105 | False |
| Other_V | V58 | 568 | 4362 | 13.0215497478221 | False |
| Other_V | V15 | 316 | 4362 | 7.24438331040807 | False |
| Other_V | V42 | 308 | 4362 | 7.0609812012838145 | False |
| Other_V | V10 | 263 | 4362 | 6.0293443374598805 | False |
| Other_V | V43 | 227 | 4362 | 5.2040348464007335 | False |
| Other_V | V85 | 198 | 4362 | 4.53920220082531 | False |
| Other_V | V12 | 181 | 4362 | 4.149472718936268 | False |
| Other_V | V54 | 105 | 4362 | 2.407152682255846 | False |
| Other_V | V09 | 67 | 4362 | 1.535992663915635 | False |
| Other_V | V62 | 63 | 4362 | 1.4442916093535076 | False |
| Other_V | V64 | 52 | 4362 | 1.192113709307657 | False |
| Other_V | V55 | 50 | 4362 | 1.1462631820265934 | False |
| Other_V | V46 | 43 | 4362 | 0.9857863365428703 | False |
| Other_V | V49 | 42 | 4362 | 0.9628610729023384 | False |
| Other_V | V63 | 42 | 4362 | 0.9628610729023384 | False |
| Other_V | V65 | 39 | 4362 | 0.8940852819807428 | False |
| Other_V | V53 | 37 | 4362 | 0.848234754699679 | False |
| Other_V | V27 | 32 | 4362 | 0.7336084364970197 | False |
| Other_V | V17 | 30 | 4362 | 0.687757909215956 | False |
| Other_V | V44 | 26 | 4362 | 0.5960568546538285 | True |
| Other_V | V18 | 23 | 4362 | 0.5272810637322329 | True |
| Other_V | V72 | 21 | 4362 | 0.4814305364511692 | True |
| Other_V | V08 | 19 | 4362 | 0.4355800091701055 | True |
| Other_V | V14 | 13 | 4362 | 0.29802842732691426 | True |
| Other_V | V56 | 11 | 4362 | 0.2521779000458505 | True |
| Other_V | V70 | 10 | 4362 | 0.22925263640531865 | True |
| Other_V | V16 | 9 | 4362 | 0.2063273727647868 | True |
| Other_V | V71 | 8 | 4362 | 0.18340210912425492 | True |
| Other_V | V23 | 7 | 4362 | 0.16047684548372307 | True |
| Other_V | V02 | 6 | 4362 | 0.1375515818431912 | True |
| Other_V | V13 | 6 | 4362 | 0.1375515818431912 | True |
| Other_V | V66 | 6 | 4362 | 0.1375515818431912 | True |
| Other_V | V60 | 5 | 4362 | 0.11462631820265932 | True |
| Other_V | V61 | 5 | 4362 | 0.11462631820265932 | True |
| Other_V | V86 | 5 | 4362 | 0.11462631820265932 | True |
| Other_V | V03 | 4 | 4362 | 0.09170105456212746 | True |
| Other_V | V25 | 4 | 4362 | 0.09170105456212746 | True |
| Other_V | V11 | 2 | 4362 | 0.04585052728106373 | True |
| Other_V | V26 | 2 | 4362 | 0.04585052728106373 | True |
| Other_V | V01 | 1 | 4362 | 0.022925263640531865 | True |
| Other_V | V06 | 1 | 4362 | 0.022925263640531865 | True |
| Other_V | V07 | 1 | 4362 | 0.022925263640531865 | True |
| Other_V | V50 | 1 | 4362 | 0.022925263640531865 | True |
| Other_V | V51 | 1 | 4362 | 0.022925263640531865 | True |
| Other_V | V67 | 1 | 4362 | 0.022925263640531865 | True |
| Other_numeric | 276 | 8413 | 33325 | 25.245311327831956 | False |
| Other_numeric | 780 | 3221 | 33325 | 9.665416354088523 | False |
| Other_numeric | 682 | 2843 | 33325 | 8.5311327831958 | False |
| Other_numeric | 285 | 2155 | 33325 | 6.466616654163541 | False |
| Other_numeric | 707 | 2050 | 33325 | 6.151537884471118 | False |
| Other_numeric | 272 | 1978 | 33325 | 5.935483870967742 | False |
| Other_numeric | 38 | 1314 | 33325 | 3.942985746436609 | False |
| Other_numeric | 305 | 1177 | 33325 | 3.5318829707426858 | False |
| Other_numeric | 278 | 1136 | 33325 | 3.4088522130532635 | False |
| Other_numeric | 280 | 928 | 33325 | 2.784696174043511 | False |
| Other_numeric | 296 | 866 | 33325 | 2.5986496624156037 | False |
| Other_numeric | 41 | 786 | 33325 | 2.358589647411853 | False |
| Other_numeric | 295 | 754 | 33325 | 2.2625656414103528 | False |
| Other_numeric | 789 | 742 | 33325 | 2.22655663915979 | False |
| Other_numeric | 287 | 559 | 33325 | 1.6774193548387097 | False |
| Other_numeric | 648 | 554 | 33325 | 1.6624156039009752 | False |
| Other_numeric | 244 | 541 | 33325 | 1.6234058514628658 | False |
| Other_numeric | 8 | 500 | 33325 | 1.5003750937734435 | False |
| Other_numeric | 799 | 432 | 33325 | 1.296324081020255 | False |
| Other_numeric | 784 | 418 | 33325 | 1.2543135783945987 | False |
| Other_numeric | 294 | 398 | 33325 | 1.194298574643661 | False |
| Other_numeric | 70 | 379 | 33325 | 1.13728432108027 | False |
| Other_numeric | 303 | 375 | 33325 | 1.1252813203300824 | False |
| Other_numeric | 357 | 359 | 33325 | 1.0772693173293324 | False |
| Other_numeric | 790 | 358 | 33325 | 1.0742685671417855 | False |
| Other_numeric | 331 | 331 | 33325 | 0.9932483120780196 | False |
| Other_numeric | 300 | 324 | 33325 | 0.9722430607651913 | False |
| Other_numeric | 342 | 314 | 33325 | 0.9422355588897224 | False |
| Other_numeric | 112 | 312 | 33325 | 0.9362340585146287 | False |
| Other_numeric | 781 | 276 | 33325 | 0.8282070517629407 | False |
| Other_numeric | 311 | 251 | 33325 | 0.7531882970742686 | False |
| Other_numeric | 263 | 247 | 33325 | 0.741185296324081 | False |
| Other_numeric | 284 | 210 | 33325 | 0.6301575393848462 | False |
| Other_numeric | 348 | 209 | 33325 | 0.6271567891972993 | False |
| Other_numeric | 782 | 202 | 33325 | 0.6061515378844711 | False |
| Other_numeric | 304 | 188 | 33325 | 0.5641410352588146 | False |
| Other_numeric | 286 | 182 | 33325 | 0.5461365341335334 | False |
| Other_numeric | 288 | 182 | 33325 | 0.5461365341335334 | False |
| Other_numeric | 292 | 177 | 33325 | 0.5311327831957989 | False |
| Other_numeric | 681 | 170 | 33325 | 0.5101275318829708 | False |
| Other_numeric | 794 | 152 | 33325 | 0.4561140285071268 | False |
| Other_numeric | 291 | 151 | 33325 | 0.45311327831957987 | False |
| Other_numeric | 386 | 148 | 33325 | 0.4441110277569392 | False |
| Other_numeric | 290 | 147 | 33325 | 0.44111027756939236 | False |
| Other_numeric | 293 | 141 | 33325 | 0.423105776444111 | False |
| Other_numeric | 135 | 140 | 33325 | 0.42010502625656415 | False |
| Other_numeric | 340 | 139 | 33325 | 0.41710427606901723 | False |
| Other_numeric | 274 | 138 | 33325 | 0.41410352588147037 | False |
| Other_numeric | 242 | 132 | 33325 | 0.396099024756189 | False |
| Other_numeric | 79 | 129 | 33325 | 0.3870967741935484 | False |
| Other_numeric | 332 | 124 | 33325 | 0.37209302325581395 | False |
| Other_numeric | 275 | 119 | 33325 | 0.3570892723180795 | False |
| Other_numeric | 345 | 117 | 33325 | 0.35108777194298574 | False |
| Other_numeric | 255 | 105 | 33325 | 0.3150787696924231 | False |
| Other_numeric | 642 | 105 | 33325 | 0.3150787696924231 | False |
| Other_numeric | 301 | 102 | 33325 | 0.30607651912978245 | False |
| Other_numeric | 346 | 100 | 33325 | 0.30007501875468867 | False |
| Other_numeric | 337 | 97 | 33325 | 0.291072768192048 | False |
| Other_numeric | 42 | 97 | 33325 | 0.291072768192048 | False |
| Other_numeric | 654 | 95 | 33325 | 0.28507126781695424 | False |
| Other_numeric | 327 | 94 | 33325 | 0.2820705176294073 | False |
| Other_numeric | 309 | 93 | 33325 | 0.27906976744186046 | False |
| Other_numeric | 344 | 87 | 33325 | 0.26106526631657917 | False |
| Other_numeric | 253 | 86 | 33325 | 0.25806451612903225 | False |
| Other_numeric | 277 | 85 | 33325 | 0.2550637659414854 | False |
| Other_numeric | 362 | 85 | 33325 | 0.2550637659414854 | False |
| Other_numeric | 298 | 84 | 33325 | 0.25206301575393847 | False |
| Other_numeric | 53 | 79 | 33325 | 0.23705926481620404 | False |
| Other_numeric | 282 | 78 | 33325 | 0.23405851462865718 | False |
| Other_numeric | 241 | 68 | 33325 | 0.2040510127531883 | False |
| Other_numeric | 289 | 68 | 33325 | 0.2040510127531883 | False |
| Other_numeric | 783 | 68 | 33325 | 0.2040510127531883 | False |
| Other_numeric | 368 | 59 | 33325 | 0.17704426106526633 | False |
| Other_numeric | 349 | 56 | 33325 | 0.16804201050262565 | False |
| Other_numeric | 659 | 56 | 33325 | 0.16804201050262565 | False |
| Other_numeric | 333 | 53 | 33325 | 0.159039759939985 | False |
| Other_numeric | 252 | 52 | 33325 | 0.15603900975243812 | False |
| Other_numeric | 358 | 45 | 33325 | 0.1350337584396099 | False |
| Other_numeric | 338 | 43 | 33325 | 0.12903225806451613 | False |
| Other_numeric | 281 | 41 | 33325 | 0.12303075768942236 | False |
| Other_numeric | 9 | 41 | 33325 | 0.12303075768942236 | False |
| Other_numeric | 307 | 38 | 33325 | 0.1140285071267817 | False |
| Other_numeric | 351 | 38 | 33325 | 0.1140285071267817 | False |
| Other_numeric | 283 | 37 | 33325 | 0.1110277569392348 | False |
| Other_numeric | 94 | 37 | 33325 | 0.1110277569392348 | False |
| Other_numeric | 680 | 36 | 33325 | 0.10802700675168792 | False |
| Other_numeric | 378 | 35 | 33325 | 0.10502625656414104 | False |
| Other_numeric | 664 | 35 | 33325 | 0.10502625656414104 | False |
| Other_numeric | 693 | 34 | 33325 | 0.10202550637659415 | False |
| Other_numeric | 319 | 33 | 33325 | 0.09902475618904726 | False |
| Other_numeric | 644 | 33 | 33325 | 0.09902475618904726 | False |
| Other_numeric | 696 | 33 | 33325 | 0.09902475618904726 | False |
| Other_numeric | 312 | 31 | 33325 | 0.09302325581395349 | False |
| Other_numeric | 656 | 31 | 33325 | 0.09302325581395349 | False |
| Other_numeric | 138 | 30 | 33325 | 0.0900225056264066 | False |
| Other_numeric | 745 | 30 | 33325 | 0.0900225056264066 | False |
| Other_numeric | 746 | 30 | 33325 | 0.0900225056264066 | False |
| Other_numeric | 756 | 30 | 33325 | 0.0900225056264066 | False |
| Other_numeric | 355 | 29 | 33325 | 0.08702175543885972 | True |
| Other_numeric | 356 | 29 | 33325 | 0.08702175543885972 | True |
| Other_numeric | 380 | 29 | 33325 | 0.08702175543885972 | True |
| Other_numeric | 658 | 29 | 33325 | 0.08702175543885972 | True |
| Other_numeric | 661 | 29 | 33325 | 0.08702175543885972 | True |
| Other_numeric | 251 | 28 | 33325 | 0.08402100525131283 | True |
| Other_numeric | 54 | 28 | 33325 | 0.08402100525131283 | True |
| Other_numeric | 646 | 27 | 33325 | 0.08102025506376594 | True |
| Other_numeric | 753 | 25 | 33325 | 0.07501875468867217 | True |
| Other_numeric | 310 | 24 | 33325 | 0.07201800450112528 | True |
| Other_numeric | 365 | 24 | 33325 | 0.07201800450112528 | True |
| Other_numeric | 47 | 24 | 33325 | 0.07201800450112528 | True |
| Other_numeric | 359 | 23 | 33325 | 0.0690172543135784 | True |
| Other_numeric | 792 | 23 | 33325 | 0.0690172543135784 | True |
| Other_numeric | 110 | 22 | 33325 | 0.06601650412603151 | True |
| Other_numeric | 261 | 22 | 33325 | 0.06601650412603151 | True |
| Other_numeric | 266 | 22 | 33325 | 0.06601650412603151 | True |
| Other_numeric | 354 | 22 | 33325 | 0.06601650412603151 | True |
| Other_numeric | 369 | 22 | 33325 | 0.06601650412603151 | True |
| Other_numeric | 117 | 21 | 33325 | 0.06301575393848462 | True |
| Other_numeric | 652 | 21 | 33325 | 0.06301575393848462 | True |
| Other_numeric | 663 | 21 | 33325 | 0.06301575393848462 | True |
| Other_numeric | 297 | 20 | 33325 | 0.06001500375093773 | True |
| Other_numeric | 273 | 19 | 33325 | 0.05701425356339085 | True |
| Other_numeric | 382 | 19 | 33325 | 0.05701425356339085 | True |
| Other_numeric | 692 | 19 | 33325 | 0.05701425356339085 | True |
| Other_numeric | 709 | 19 | 33325 | 0.05701425356339085 | True |
| Other_numeric | 647 | 18 | 33325 | 0.05401350337584396 | True |
| Other_numeric | 660 | 18 | 33325 | 0.05401350337584396 | True |
| Other_numeric | 796 | 18 | 33325 | 0.05401350337584396 | True |
| Other_numeric | 34 | 17 | 33325 | 0.05101275318829707 | True |
| Other_numeric | 343 | 17 | 33325 | 0.05101275318829707 | True |
| Other_numeric | 791 | 17 | 33325 | 0.05101275318829707 | True |
| Other_numeric | 793 | 17 | 33325 | 0.05101275318829707 | True |
| Other_numeric | 279 | 16 | 33325 | 0.04801200300075019 | True |
| Other_numeric | 317 | 16 | 33325 | 0.04801200300075019 | True |
| Other_numeric | 323 | 16 | 33325 | 0.04801200300075019 | True |
| Other_numeric | 695 | 16 | 33325 | 0.04801200300075019 | True |
| Other_numeric | 389 | 15 | 33325 | 0.0450112528132033 | True |
| Other_numeric | 686 | 15 | 33325 | 0.0450112528132033 | True |
| Other_numeric | 694 | 15 | 33325 | 0.0450112528132033 | True |
| Other_numeric | 705 | 15 | 33325 | 0.0450112528132033 | True |
| Other_numeric | 747 | 15 | 33325 | 0.0450112528132033 | True |
| Other_numeric | 335 | 14 | 33325 | 0.042010502625656414 | True |
| Other_numeric | 35 | 14 | 33325 | 0.042010502625656414 | True |
| Other_numeric | 376 | 14 | 33325 | 0.042010502625656414 | True |
| Other_numeric | 383 | 14 | 33325 | 0.042010502625656414 | True |
| Other_numeric | 698 | 14 | 33325 | 0.042010502625656414 | True |
| Other_numeric | 708 | 14 | 33325 | 0.042010502625656414 | True |
| Other_numeric | 306 | 13 | 33325 | 0.03900975243810953 | True |
| Other_numeric | 314 | 13 | 33325 | 0.03900975243810953 | True |
| Other_numeric | 701 | 13 | 33325 | 0.03900975243810953 | True |
| Other_numeric | 706 | 13 | 33325 | 0.03900975243810953 | True |
| Other_numeric | 136 | 12 | 33325 | 0.03600900225056264 | True |
| Other_numeric | 318 | 12 | 33325 | 0.03600900225056264 | True |
| Other_numeric | 5 | 12 | 33325 | 0.03600900225056264 | True |
| Other_numeric | 751 | 12 | 33325 | 0.03600900225056264 | True |
| Other_numeric | 78 | 12 | 33325 | 0.03600900225056264 | True |
| Other_numeric | 245 | 11 | 33325 | 0.033008252063015754 | True |
| Other_numeric | 260 | 11 | 33325 | 0.033008252063015754 | True |
| Other_numeric | 299 | 11 | 33325 | 0.033008252063015754 | True |
| Other_numeric | 759 | 11 | 33325 | 0.033008252063015754 | True |
| Other_numeric | 11 | 10 | 33325 | 0.030007501875468866 | True |
| Other_numeric | 131 | 10 | 33325 | 0.030007501875468866 | True |
| Other_numeric | 262 | 10 | 33325 | 0.030007501875468866 | True |
| Other_numeric | 3 | 10 | 33325 | 0.030007501875468866 | True |
| Other_numeric | 336 | 10 | 33325 | 0.030007501875468866 | True |
| Other_numeric | 350 | 10 | 33325 | 0.030007501875468866 | True |
| Other_numeric | 372 | 10 | 33325 | 0.030007501875468866 | True |
| Other_numeric | 388 | 10 | 33325 | 0.030007501875468866 | True |
| Other_numeric | 641 | 10 | 33325 | 0.030007501875468866 | True |
| Other_numeric | 649 | 10 | 33325 | 0.030007501875468866 | True |
| Other_numeric | 741 | 10 | 33325 | 0.030007501875468866 | True |
| Other_numeric | 240 | 9 | 33325 | 0.02700675168792198 | True |
| Other_numeric | 246 | 9 | 33325 | 0.02700675168792198 | True |
| Other_numeric | 320 | 9 | 33325 | 0.02700675168792198 | True |
| Other_numeric | 353 | 9 | 33325 | 0.02700675168792198 | True |
| Other_numeric | 379 | 9 | 33325 | 0.02700675168792198 | True |
| Other_numeric | 685 | 9 | 33325 | 0.02700675168792198 | True |
| Other_numeric | 322 | 8 | 33325 | 0.024006001500375095 | True |
| Other_numeric | 655 | 8 | 33325 | 0.024006001500375095 | True |
| Other_numeric | 66 | 8 | 33325 | 0.024006001500375095 | True |
| Other_numeric | 665 | 8 | 33325 | 0.024006001500375095 | True |
| Other_numeric | 758 | 8 | 33325 | 0.024006001500375095 | True |
| Other_numeric | 88 | 8 | 33325 | 0.024006001500375095 | True |
| Other_numeric | 366 | 7 | 33325 | 0.021005251312828207 | True |
| Other_numeric | 40 | 7 | 33325 | 0.021005251312828207 | True |
| Other_numeric | 704 | 7 | 33325 | 0.021005251312828207 | True |
| Other_numeric | 750 | 7 | 33325 | 0.021005251312828207 | True |
| Other_numeric | 795 | 7 | 33325 | 0.021005251312828207 | True |
| Other_numeric | 797 | 7 | 33325 | 0.021005251312828207 | True |
| Other_numeric | 256 | 6 | 33325 | 0.01800450112528132 | True |
| Other_numeric | 308 | 6 | 33325 | 0.01800450112528132 | True |
| Other_numeric | 324 | 6 | 33325 | 0.01800450112528132 | True |
| Other_numeric | 360 | 6 | 33325 | 0.01800450112528132 | True |
| Other_numeric | 361 | 6 | 33325 | 0.01800450112528132 | True |
| Other_numeric | 373 | 6 | 33325 | 0.01800450112528132 | True |
| Other_numeric | 374 | 6 | 33325 | 0.01800450112528132 | True |
| Other_numeric | 377 | 6 | 33325 | 0.01800450112528132 | True |
| Other_numeric | 49 | 6 | 33325 | 0.01800450112528132 | True |
| Other_numeric | 742 | 6 | 33325 | 0.01800450112528132 | True |
| Other_numeric | 752 | 6 | 33325 | 0.01800450112528132 | True |
| Other_numeric | 82 | 6 | 33325 | 0.01800450112528132 | True |
| Other_numeric | 258 | 5 | 33325 | 0.015003750937734433 | True |
| Other_numeric | 259 | 5 | 33325 | 0.015003750937734433 | True |
| Other_numeric | 270 | 5 | 33325 | 0.015003750937734433 | True |
| Other_numeric | 341 | 5 | 33325 | 0.015003750937734433 | True |
| Other_numeric | 347 | 5 | 33325 | 0.015003750937734433 | True |
| Other_numeric | 653 | 5 | 33325 | 0.015003750937734433 | True |
| Other_numeric | 703 | 5 | 33325 | 0.015003750937734433 | True |
| Other_numeric | 334 | 4 | 33325 | 0.012003000750187547 | True |
| Other_numeric | 352 | 4 | 33325 | 0.012003000750187547 | True |
| Other_numeric | 370 | 4 | 33325 | 0.012003000750187547 | True |
| Other_numeric | 381 | 4 | 33325 | 0.012003000750187547 | True |
| Other_numeric | 384 | 4 | 33325 | 0.012003000750187547 | True |
| Other_numeric | 633 | 4 | 33325 | 0.012003000750187547 | True |
| Other_numeric | 645 | 4 | 33325 | 0.012003000750187547 | True |
| Other_numeric | 691 | 4 | 33325 | 0.012003000750187547 | True |
| Other_numeric | 7 | 4 | 33325 | 0.012003000750187547 | True |
| Other_numeric | 115 | 3 | 33325 | 0.00900225056264066 | True |
| Other_numeric | 268 | 3 | 33325 | 0.00900225056264066 | True |
| Other_numeric | 27 | 3 | 33325 | 0.00900225056264066 | True |
| Other_numeric | 31 | 3 | 33325 | 0.00900225056264066 | True |
| Other_numeric | 385 | 3 | 33325 | 0.00900225056264066 | True |
| Other_numeric | 634 | 3 | 33325 | 0.00900225056264066 | True |
| Other_numeric | 643 | 3 | 33325 | 0.00900225056264066 | True |
| Other_numeric | 657 | 3 | 33325 | 0.00900225056264066 | True |
| Other_numeric | 670 | 3 | 33325 | 0.00900225056264066 | True |
| Other_numeric | 674 | 3 | 33325 | 0.00900225056264066 | True |
| Other_numeric | 683 | 3 | 33325 | 0.00900225056264066 | True |
| Other_numeric | 684 | 3 | 33325 | 0.00900225056264066 | True |
| Other_numeric | 702 | 3 | 33325 | 0.00900225056264066 | True |
| Other_numeric | 75 | 3 | 33325 | 0.00900225056264066 | True |
| Other_numeric | 755 | 3 | 33325 | 0.00900225056264066 | True |
| Other_numeric | 114 | 2 | 33325 | 0.006001500375093774 | True |
| Other_numeric | 123 | 2 | 33325 | 0.006001500375093774 | True |
| Other_numeric | 269 | 2 | 33325 | 0.006001500375093774 | True |
| Other_numeric | 271 | 2 | 33325 | 0.006001500375093774 | True |
| Other_numeric | 313 | 2 | 33325 | 0.006001500375093774 | True |
| Other_numeric | 36 | 2 | 33325 | 0.006001500375093774 | True |
| Other_numeric | 39 | 2 | 33325 | 0.006001500375093774 | True |
| Other_numeric | 48 | 2 | 33325 | 0.006001500375093774 | True |
| Other_numeric | 57 | 2 | 33325 | 0.006001500375093774 | True |
| Other_numeric | 632 | 2 | 33325 | 0.006001500375093774 | True |
| Other_numeric | 669 | 2 | 33325 | 0.006001500375093774 | True |
| Other_numeric | 690 | 2 | 33325 | 0.006001500375093774 | True |
| Other_numeric | 10 | 1 | 33325 | 0.003000750187546887 | True |
| Other_numeric | 111 | 1 | 33325 | 0.003000750187546887 | True |
| Other_numeric | 122 | 1 | 33325 | 0.003000750187546887 | True |
| Other_numeric | 133 | 1 | 33325 | 0.003000750187546887 | True |
| Other_numeric | 137 | 1 | 33325 | 0.003000750187546887 | True |
| Other_numeric | 139 | 1 | 33325 | 0.003000750187546887 | True |
| Other_numeric | 14 | 1 | 33325 | 0.003000750187546887 | True |
| Other_numeric | 17 | 1 | 33325 | 0.003000750187546887 | True |
| Other_numeric | 243 | 1 | 33325 | 0.003000750187546887 | True |
| Other_numeric | 265 | 1 | 33325 | 0.003000750187546887 | True |
| Other_numeric | 302 | 1 | 33325 | 0.003000750187546887 | True |
| Other_numeric | 315 | 1 | 33325 | 0.003000750187546887 | True |
| Other_numeric | 316 | 1 | 33325 | 0.003000750187546887 | True |
| Other_numeric | 325 | 1 | 33325 | 0.003000750187546887 | True |
| Other_numeric | 363 | 1 | 33325 | 0.003000750187546887 | True |
| Other_numeric | 365.44 | 1 | 33325 | 0.003000750187546887 | True |
| Other_numeric | 375 | 1 | 33325 | 0.003000750187546887 | True |
| Other_numeric | 387 | 1 | 33325 | 0.003000750187546887 | True |
| Other_numeric | 46 | 1 | 33325 | 0.003000750187546887 | True |
| Other_numeric | 52 | 1 | 33325 | 0.003000750187546887 | True |
| Other_numeric | 61 | 1 | 33325 | 0.003000750187546887 | True |
| Other_numeric | 637 | 1 | 33325 | 0.003000750187546887 | True |
| Other_numeric | 640 | 1 | 33325 | 0.003000750187546887 | True |
| Other_numeric | 671 | 1 | 33325 | 0.003000750187546887 | True |
| Other_numeric | 697 | 1 | 33325 | 0.003000750187546887 | True |
| Other_numeric | 700 | 1 | 33325 | 0.003000750187546887 | True |
| Other_numeric | 744 | 1 | 33325 | 0.003000750187546887 | True |
| Other_numeric | 748 | 1 | 33325 | 0.003000750187546887 | True |
| Other_numeric | 754 | 1 | 33325 | 0.003000750187546887 | True |
| Other_numeric | 757 | 1 | 33325 | 0.003000750187546887 | True |
| Other_numeric | 84 | 1 | 33325 | 0.003000750187546887 | True |
| Other_numeric | 98 | 1 | 33325 | 0.003000750187546887 | True |
| Other_numeric | 99 | 1 | 33325 | 0.003000750187546887 | True |
| Respiratory | 786 | 3834 | 17500 | 21.908571428571427 | False |
| Respiratory | 496 | 3825 | 17500 | 21.857142857142858 | False |
| Respiratory | 486 | 3524 | 17500 | 20.13714285714286 | False |
| Respiratory | 491 | 2538 | 17500 | 14.502857142857144 | False |
| Respiratory | 518 | 1820 | 17500 | 10.4 | False |
| Respiratory | 493 | 1801 | 17500 | 10.291428571428572 | False |
| Respiratory | 511 | 682 | 17500 | 3.8971428571428572 | False |
| Respiratory | 507 | 450 | 17500 | 2.5714285714285716 | False |
| Respiratory | 466 | 348 | 17500 | 1.9885714285714287 | False |
| Respiratory | 492 | 313 | 17500 | 1.7885714285714285 | False |
| Respiratory | 515 | 291 | 17500 | 1.6628571428571428 | False |
| Respiratory | 482 | 280 | 17500 | 1.6 | False |
| Respiratory | 490 | 144 | 17500 | 0.8228571428571428 | False |
| Respiratory | 465 | 125 | 17500 | 0.7142857142857143 | False |
| Respiratory | 487 | 104 | 17500 | 0.5942857142857143 | False |
| Respiratory | 481 | 90 | 17500 | 0.5142857142857142 | False |
| Respiratory | 512 | 88 | 17500 | 0.5028571428571429 | False |
| Respiratory | 473 | 81 | 17500 | 0.46285714285714286 | False |
| Respiratory | 478 | 73 | 17500 | 0.41714285714285715 | False |
| Respiratory | 519 | 72 | 17500 | 0.4114285714285714 | False |
| Respiratory | 516 | 45 | 17500 | 0.2571428571428571 | False |
| Respiratory | 461 | 41 | 17500 | 0.2342857142857143 | False |
| Respiratory | 462 | 40 | 17500 | 0.22857142857142856 | False |
| Respiratory | 485 | 40 | 17500 | 0.22857142857142856 | False |
| Respiratory | 510 | 33 | 17500 | 0.18857142857142858 | False |
| Respiratory | 517 | 33 | 17500 | 0.18857142857142858 | False |
| Respiratory | 514 | 30 | 17500 | 0.17142857142857143 | False |
| Respiratory | 494 | 26 | 17500 | 0.14857142857142858 | True |
| Respiratory | 477 | 18 | 17500 | 0.10285714285714286 | True |
| Respiratory | 480 | 18 | 17500 | 0.10285714285714286 | True |
| Respiratory | 464 | 14 | 17500 | 0.08 | True |
| Respiratory | 475 | 14 | 17500 | 0.08 | True |
| Respiratory | 513 | 13 | 17500 | 0.07428571428571429 | True |
| Respiratory | 501 | 12 | 17500 | 0.06857142857142857 | True |
| Respiratory | 470 | 10 | 17500 | 0.05714285714285714 | True |
| Respiratory | 495 | 10 | 17500 | 0.05714285714285714 | True |
| Respiratory | 463 | 9 | 17500 | 0.05142857142857143 | True |
| Respiratory | 508 | 8 | 17500 | 0.045714285714285714 | True |
| Respiratory | 474 | 6 | 17500 | 0.03428571428571429 | True |
| Respiratory | 500 | 6 | 17500 | 0.03428571428571429 | True |
| Respiratory | 472 | 5 | 17500 | 0.02857142857142857 | True |
| Respiratory | 483 | 4 | 17500 | 0.022857142857142857 | True |
| Respiratory | 506 | 4 | 17500 | 0.022857142857142857 | True |
| Respiratory | 484 | 3 | 17500 | 0.017142857142857144 | True |
| Respiratory | 460 | 2 | 17500 | 0.011428571428571429 | True |
| Respiratory | 471 | 1 | 17500 | 0.005714285714285714 | True |

</details>

### Figure diagnosis_group_distributions

![The left panel separates the three positions. The right counts a patient once per group if the code occurs at any position.](assets/figures/eda/diagnosis_group_distributions.png)

The left panel separates the three positions. The right counts a patient once per group if the code occurs at any position.

### Figure diagnosis_group_gain

![The increase in coverage when both secondary positions are considered.](assets/figures/eda/diagnosis_group_gain.png)

The increase in coverage when both secondary positions are considered.

## Outcome and directions for Analysis

The source labels are `NO` for 41,479 patients, `<30` for 6,285 and `>30` for 22,226. The latter two form 28,511 patients in class `readmitted`, or 40.74% of the cohort. The remaining 41,479 are `not_readmitted`. The negative label reflects the observation coverage of the source.

EDA records 18 findings and four directions for outcome analysis. The analysis starts with the cohort and baseline rate, then examines service history, clinical documentation and diagnosis representation. EDA and Analysis describe the full cohort, including patients subsequently assigned to Test.

### Table outcome_distribution

Counts and percentages for the three source labels and two Any Readmission classes.

[Download the complete CSV](assets/tables/eda/outcome_distribution.csv)

| representation | label | any_readmission_class | patients | cohort_size | percent |
| --- | --- | --- | --- | --- | --- |
| Original | NO | not_readmitted | 41479 | 69990 | 59.264180597228176 |
| Original | &lt;30 | readmitted | 6285 | 69990 | 8.979854264894986 |
| Original | &gt;30 | readmitted | 22226 | 69990 | 31.75596513787684 |
| Any Readmission | not_readmitted | not_readmitted | 41479 | 69990 | 59.264180597228176 |
| Any Readmission | readmitted | readmitted | 28511 | 69990 | 40.735819402771824 |

### Table eda_findings

Eighteen findings with evidence, interpretation, limitations and source tables.

[Download the complete CSV](assets/tables/eda/eda_findings.csv)

<details>
<summary>Show all 18 rows and 5 columns</summary>

| finding | evidence | interpretation | limitation | source_table |
| --- | --- | --- | --- | --- |
| Cohort selection | 69,990 patients with one representative encounter each. 3,252 encounters have unclear discharge descriptions. | The patient is the unit of the EDA summaries. | Encounter IDs establish the selection rule. Clinical chronology remains unverified. | cohort_flow.csv, eda_manifest.json |
| Discharge eligibility | 871 patients have both eligible and excluded encounters, and 1,528 have only excluded encounters. Ages 80 to under 90 account for 763/2,423 (31.49%) of excluded encounters and 16,434/99,343 (16.54%) of eligible encounters. | A patient can contribute an eligible representative encounter even if another encounter was excluded. | The overlap counts patients. The two age percentages count encounters and can include repeat visits. | discharge_patient_overlap.csv, discharge_eligibility_profile.csv |
| Multiple eligible encounters | 16,341/69,990 (23.35%) patients have more than one eligible encounter. | The representative encounter rule limits contributions to one encounter per eligible patient. | Encounter identifiers alone cannot establish clinical chronology. | eligible_encounters_per_patient.csv, representative_encounter_profile.csv |
| Empty fields | 1,922 empty fields across 1,920 patients. | Field counts measure missing cells. Patient counts account for overlap across columns. | Special source categories require separate counts. | missing_summary.csv, missing_patterns.csv |
| Laboratory coverage | 54,041/69,990 (77.21%) patients have neither result recorded. | Distributions of result levels apply to patients with a result for the relevant test. | The source records result availability. Whether the tests were performed is unknown. | lab_recording_patterns.csv, laboratory_results.csv |
| Laboratory coverage by prior visits | Neither result is recorded for 39,726/51,784 (76.71%) patients with zero recorded prior visits and 14,315/18,206 (78.63%) patients with at least one recorded prior visit. | The denominators are the two prior service history groups. | Recorded visits cover outpatient, emergency, and inpatient services in the prior year. | lab_recording_by_prior_history.csv |
| Laboratory coverage by admission type | Admission type code 6 (NULL) accounts for 215/246 (87.40%) patients with both results recorded. Within code 6, 215/4,516 (4.76%) patients have both results recorded. | The two percentages quantify concentration among patients with both results and coverage within the code. | Code 6 has an unclear lookup description. | lab_recording_by_characteristic.csv, admission_lookup.csv |
| Admission type and source | The Emergency Room is the recorded source for 31,456/35,480 (88.66%) Emergency admissions. | The source percentage is conditional on admission type. | Admission codes with unclear descriptions and groups with few patients require separate interpretation. | admission_type_source.csv |
| Prior service use | 51,784/69,990 (73.99%) patients have zero visits recorded across all three service types. | The positive-count distributions describe prior use among patients with a recorded visit. | The counts cover the year preceding the representative encounter. | prior_visit_coverage.csv, prior_visit_positive_profile.csv |
| Service use by stay length | Median number of medications by stay length: 10 for 1 day(s) (n = 10,470) and 24 for 14 days (n = 642). | The stay-specific quartiles describe the spread within each group. | Both measures describe the same encounter. Their relationship is descriptive. | stay_service_summary.csv |
| Medication status | Chlorpropamide Down: 1 of 69,990 patients. | Exact counts preserve the scale of rare levels. | The matrix covers the 12 retained medication fields. | medication_status.csv |
| Diagnosis count distribution | 30,719/69,990 (43.89%) patients have exactly nine diagnoses recorded. 73/69,990 (0.10%) patients have more than nine. | The distribution is concentrated at nine and the groups above nine contain few patients. | The source provides no explanation for the concentration at nine. | numeric_frequency.csv |
| Diagnosis groups | 40,740 patients have Circulatory at one or more positions. The group contains 57 distinct source codes. | A patient contributes once to each group in the any-position summary. | A broad diagnosis group can combine clinically distinct source codes. | diagnosis_summary.csv, diagnosis_source_code_summary.csv |
| Diabetes diagnosis group coverage | The Diabetes group increases from 5,748 patients at the primary position to 27,578 patients at any position. The additional 21,830 patients represent 31.19 percentage points of the cohort. | This gain measures coverage of the Diabetes code group within an existing diabetes cohort. | The definition covers three recorded diagnosis positions at the representative encounter. | diagnosis_group_gain.csv |
| Diagnosis depth and overlap | Among patients with three mapped positions, 38,430/68,706 (55.93%) have a repeated diagnosis group. Circulatory and Diabetes occur together in 13,607/69,990 (19.44%) patients across the full cohort. | Repeated groups and co-occurring groups describe different aspects of the same encounter. | Each pair counts a patient once. Patients may contribute to several pairs. | diagnosis_position_depth.csv, diagnosis_group_pairs.csv |
| Insulin and metformin records | 22,129/69,990 (31.62%) patients have a recorded status of Steady, Up, or Down for two or more retained medications. Metformin is recorded alongside insulin for 7,298/35,722 (20.43%) patients with recorded insulin. | Patients can contribute to more than one insulin and medication pair. | The recorded statuses give no information about the timing or sequence of treatment. | insulin_medication_pairs.csv, medication_count_distribution.csv |
| Medication flag reconciliation | Excluded fields contain a matching medication status for 34/34 (100.00%) patients with diabetesMed = Yes and no recorded non-No status in the retained fields. A matching Up or Down status appears for 1/14,247 (0.01%) patients with change = Ch and no retained Up or Down status. | Each denominator is the subgroup without the specified retained medication status. | The comparisons cannot establish why the flags were set. | medication_flag_reconciliation.csv, medication_flags.csv |
| Any Readmission | 28,511/69,990 (40.74%) patients have a recorded readmission. | The binary target combines the source timing categories &lt;30 and &gt;30. | NO refers to the source's observation coverage. The exact interval is unavailable. | outcome_distribution.csv |

</details>

### Table eda_analysis_directions

Four analysis directions, the required denominators and their contribution.

[Download the complete CSV](assets/tables/eda/eda_analysis_directions.csv)

| direction | supporting_findings | analysis_scope | denominators_and_checks | contribution_to_synthesis |
| --- | --- | --- | --- | --- |
| Cohort composition and outcome coverage | Cohort selection, Discharge eligibility, Multiple eligible encounters, Empty fields, Any Readmission | Establish the patient-level baseline. Trace how discharge exclusions and representative encounter selection shape age composition. Describe patients with unclear discharge information in the source cohort. | Use encounter denominators for selection effects. Use eligible patients and recorded readmissions for the baseline and subgroup outcome counts. | Establish the population to which all subsequent comparisons apply and identify gaps in documentation. |
| Prior service use and admission context | Prior service use, Admission type and source, Service use by stay length | Compare readmission across prior inpatient, emergency and outpatient use. Examine the mix of ages and admission sources, then compare stay length and encounter services within common admission types. | For each group report readmissions per patient count and its share of all recorded readmissions. Show patients with zero prior visits and retain unclear admission codes. | Distinguish groups with a high readmission rate from groups accounting for many cases. Examine whether the same contrasts persist within admission contexts. |
| Laboratory recording and treatment documentation | Laboratory coverage, Laboratory coverage by prior visits, Laboratory coverage by admission type, Medication status, Insulin and metformin records, Medication flag reconciliation | Compare lab recording patterns across prior use and admission type. Within those contexts, examine recorded results and medication combinations, then reconcile retained medication fields with source flags. | Show recording coverage in each group before comparing result levels among patients with that result. For medication pairs, use patients with recorded insulin and show small or unknown groups separately. | Identify which outcome contrasts have adequate documentation. Retain limits from selective recording, sparse medication statuses and the absence of treatment timing. |
| Diagnosis burden and coding coverage | Diagnosis count distribution, Diagnosis groups, Diabetes diagnosis group coverage, Diagnosis depth and overlap | Compare outcome counts by diagnosis count, position of the Diabetes group and common co-occurring groups. Examine which contrasts persist within comparable prior-use or admission groups. | Count each patient once within each comparison. Distinguish primary, secondary-only and absent Diabetes codes. Show missing positions, repeated groups and sparse counts above nine. | Assess how the choice of diagnosis representation affects the apparent readmission pattern and identify where overlapping groups preclude adding case counts. |

### Figure outcome_distributions

![The same cohort before and after the three source labels are mapped to two classes.](assets/figures/eda/outcome_distributions.png)

The same cohort before and after the three source labels are mapped to two classes.
