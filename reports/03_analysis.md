# Readmission Analysis

## Scope and Data

This analysis follows four directions identified in EDA. It traces cohort selection, compares prior service use and admission context, measures laboratory and treatment documentation, and examines how diagnosis coding changes the comparisons. The intended prediction point is near discharge. [EDA directions](02_eda.md#8-directions-for-readmission-analysis) · [Analysis notebook](../notebooks/04_analysis.ipynb) · [Analysis configuration](../config/analysis.json)

The prepared cohort contains **69,990 patients**, one representative encounter per patient, and **32 predictors**. **28,511 patients (40.74%)** had a recorded readmission. The positive class combines the source labels `<30` and `>30`. The other **41,479 patients (59.26%)** had no readmission recorded within the source observation coverage. The source lacks exact follow-up durations and timestamps that establish encounter chronology. [Target mapping](../config/target_mapping.json) · [Data preparation limitations](01_data_preparation.md#11-methodological-limitations)

The descriptive analysis includes patients assigned to Test. Develop and select features, thresholds, rules, and models using Train and Validation. Report any influence of the full-cohort findings on those choices when interpreting the final Test evaluation. The availability of individual encounter fields at the intended prediction point remains unverified.

## Statistical Conventions

Let N be the number of patients in the cohort, Y the number with a recorded readmission, n the number in a group, and y the recorded readmissions in that group.

| Measure | Calculation | Denominator |
| --- | --- | --- |
| Coverage | n/N | Full cohort |
| Within-group readmission rate | y/n | Patients in the group |
| Share of recorded readmissions | y/Y | All recorded readmissions in the cohort |
| Difference in readmission rates | Group rate minus reference rate | Each rate uses its own group |
| Rule support | y/N | Full cohort |
| Rule confidence | y/n | Confirmed matches to the condition |
| Rule lift | (y/n)/(Y/N) | Cohort readmission rate |

Outcome tables flag groups with fewer than 30 patients or fewer than 5 patients in either outcome class. Counts remain visible. Rates with a zero denominator are undefined and exported as empty CSV fields. Percentage-point differences use unrounded rates.

## Results

### Cohort Composition and Outcome Coverage

The discharge eligibility filter removed **2,423** of **101,766** cleaned encounters. Selecting the smallest eligible encounter ID per patient reduced the **99,343** eligible encounters to **69,990** representative records. Patients aged 80 to 89 accounted for **17,197/101,766 cleaned encounters (16.90%)**, **16,434/99,343 eligible encounters (16.54%)**, and **11,110/69,990 patients (15.87%)** in the selected cohort. The ID rule defines the representative record. Encounter chronology remains unknown. [Stage composition](../outputs/analysis/python/cohort_stage_composition.csv)

The cohort retained **3,252 patients** with an unclear discharge description. Of these, **1,136 (34.93%)** had a recorded readmission. Among patients with a clear description, **27,375/66,738 (41.02%)** had a recorded readmission. Restricting the calculation to clear descriptions increases the full-cohort rate by **0.28 percentage points**, from **40.74%** to **41.02%**. The subgroup contrast is larger than its effect on the overall rate. [Discharge sensitivity](../outputs/analysis/python/discharge_status_sensitivity.csv)

### Prior Service Use and Admission Context

The three counts describe recorded outpatient, emergency, and inpatient visits in the year before the representative encounter. Every patient in this cohort has all three counts. The analysis protocol groups incomplete histories separately.

| Recorded history | Patients | Recorded readmissions | Within-group rate | Share of recorded readmissions |
| --- | ---: | ---: | ---: | ---: |
| All three counts are zero | 51,784 | 18,662 | 36.04% | 65.46% |
| At least one recorded visit | 18,206 | 9,849 | 54.10% | 34.54% |

The fixed alert for any recorded prior visit raises **18,206** alerts with **9,849** true positives and **8,357** false positives. Its precision is **54.10%** and recall is **34.54%**, leaving **18,662** recorded readmissions outside the alert. For inpatient visits alone, the rates are **38.14% (23,569/61,795)** at zero, **55.85% (3,238/5,798)** at one, and **71.09% (1,704/2,397)** at two or more. The eight service combinations and the counts for each service keep these denominators visible. [History outcomes](../outputs/analysis/python/prior_visit_summary.csv) · [Fixed alert](../outputs/analysis/python/history_rule_confusion_matrix.csv) · [Inpatient levels](../outputs/analysis/python/prior_inpatient_levels.csv) · [Service combinations](../outputs/analysis/python/prior_visit_combinations.csv)

The **18.06-point** overall difference between the two history groups stayed positive within each of the three most common admission types. It was **18.01 points** for Emergency, **20.76** for Urgent, and **17.10** for Elective. Together, these three admission types covered **62,070/69,990 patients (88.68%)**. The age and admission-source tables show how the history groups differ in composition. Among Emergency admissions with zero recorded prior visits, the rate was **33.62% (4,452/13,242)** for stays of 1–3 days and **42.24% (1,548/3,665)** for stays of 8–14 days. In those same groups the median number of laboratory procedures was **43** and **59**, respectively. These descriptive comparisons are stratified by admission type. Differences in patient characteristics and the time available to record services can still affect them. [Admission history contrasts](../outputs/analysis/python/prior_history_by_admission_type.csv) · [Stay and history](../outputs/analysis/python/stay_by_admission_type_and_history.csv) · [Recorded services](../outputs/analysis/python/current_services_by_admission_type_and_history.csv)

The readmission-rate gap between patients with any recorded prior visit and those with zero was **18.08 percentage points** for stays of 1–3 days, **18.15** for 4–7 days, and **17.06** for 8–14 days. These are descriptive comparisons between history groups within each stay band. [Stay outcomes by history](../outputs/analysis/python/stay_by_history.csv)

The prior inpatient visit condition matched **4,942 recorded readmissions among 8,195 patients** at **60.31%** confidence. Adding a stay of 8–14 days increased confidence by **0.47 percentage points** to **60.77%**, leaving **959 recorded readmissions among 1,578 patients**. The combined rule reached **3,983 fewer recorded readmissions** and covered **2.25%** of the cohort. Its confidence was **14.73 points** above the stay band alone. The second combination, zero recorded visits and an 8–14 day stay, matched **2,935/7,094** for **41.37%** confidence. Its confidence was **5.33 points** above the history condition and **4.67 points** below the stay band. Use these fixed conditions as descriptive comparisons for Weka rules evaluated on the applicable split. [Combined condition comparisons](../outputs/analysis/python/rule_comparisons.csv)

### Laboratory Recording and Treatment Documentation

| Recorded results | Patients | Recorded readmissions | Within-group rate |
| --- | ---: | ---: | ---: |
| Neither result | 54,041 | 22,206 | 41.09% |
| HbA1c only | 12,600 | 4,803 | 38.12% |
| Glucose only | 3,103 | 1,365 | 43.99% |
| Both results | 246 | 137 | 55.69% |

Both results were recorded for **246/69,990 patients (0.35%)**. Admission type code `6` accounted for **215/246 (87.40%)** of them. Within that code, coverage was **215/4,516 (4.76%)**. Its lookup description is `NULL`, which limits interpretation of the concentration. Both results were also uncommon in each history group, with **63/18,206** among patients with recorded prior visits and **183/51,784** among those with zero. [Laboratory patterns](../outputs/analysis/python/lab_recording_by_outcome.csv) · [Recording by context](../outputs/analysis/python/lab_recording_by_context.csv)

Across the cohort, the readmission rate was **55.69% (137/246)** with both results and **41.09% (22,206/54,041)** with neither, a difference of **14.60 percentage points**. Within admission type code `6`, the corresponding rates were **55.81% (120/215)** and **50.60% (1,359/2,686)**, a narrower difference of **5.22 points**. The comparison describes the recorded groups within a code whose lookup description is `NULL`. Of the cohort's 28,511 recorded readmissions, **137 (0.48%)** were in the group with both results and **22,206 (77.89%)** were in the group with neither result. [Laboratory patterns](../outputs/analysis/python/lab_recording_by_outcome.csv) · [Recording by context](../outputs/analysis/python/lab_recording_by_context.csv)

The distribution of result levels uses the **12,846** recorded HbA1c results or **3,349** recorded glucose results, as applicable. A level's outcome rate uses the number of patients at that level. For glucose, `>300` had a readmission rate of **49.86% (355/712)** compared with **42.15% (717/1,701)** for `Norm`. Literal `None` means no result was recorded. Blank and unrecognized values are treated as unknown. The result field alone cannot establish whether a test took place. [Recorded result levels](../outputs/analysis/python/lab_results_by_outcome.csv)

Among **35,722** patients with a recorded insulin status, **7,298 (20.43%)** also had a recorded metformin status. The readmission rate was **38.54% (2,813/7,298)** in that group and **43.40% (12,337/28,424)** among patients with metformin status `No`. Medication counts and dose adjustments cover the 12 retained medication fields. The source reconciliation found matching excluded statuses in **34/34** cases with `diabetesMed = Yes` and no matching retained status, and **1/14,247** cases with `change = Ch` and no retained `Up` or `Down`. These comparisons describe documentation and patient groups. The data provide no basis for attributing the outcome differences to treatment. [Medication count outcomes](../outputs/analysis/python/medication_count_outcomes.csv) · [Insulin and metformin](../outputs/analysis/python/insulin_metformin_outcomes.csv) · [Source flag audit](../outputs/analysis/python/medication_flag_reconciliation.csv)

### Diagnosis Burden and Coding Coverage

The source total `number_diagnoses` and the three supplied ICD-9 positions describe different fields. Exactly nine diagnoses were recorded for **30,719** patients, of whom **13,955 (45.43%)** had a recorded readmission. Only **73** patients had counts from 10 through 16. The data show a concentration at nine, with each higher count represented by 30 or fewer patients. At exactly nine diagnoses, the rate was **40.52% (8,606/21,237)** with zero recorded prior visits and **56.41% (5,349/9,482)** with at least one. These groups account for all 13,955 recorded readmissions at nine diagnoses. The source supplies no explanation for the concentration at nine. [Diagnosis count outcomes](../outputs/analysis/python/diagnosis_count_outcomes.csv) · [Diagnosis counts by prior history](../outputs/analysis/python/diagnoses_count_by_history.csv)

| Diabetes group in the supplied positions | Patients | Recorded readmissions | Within-group rate | Rate with all three positions mapped |
| --- | ---: | ---: | ---: | ---: |
| Primary position | 5,748 | 2,462 | 42.83% | 44.67% (2,333/5,223) |
| Secondary positions only | 21,830 | 8,304 | 38.04% | 38.29% (8,132/21,240) |
| No Diabetes code observed | 42,412 | 17,745 | 41.84% | 41.91% (17,702/42,243) |

Using all three positions identifies **21,830** more patients with a recorded Diabetes code than using the primary position alone. Patients with at least one missing or unmapped position had a readmission rate of **26.79% (344/1,284)**. Patients with all three positions mapped had a rate of **41.00% (28,167/68,706)**. The restricted comparison retained the ordering of the three Diabetes position rates in a subset with a higher overall readmission rate. The cohort already consists of patients with diabetes. The position groups describe where the supplied codes occur. [Position coverage](../outputs/analysis/python/diagnosis_position_coverage.csv) · [Position outcomes](../outputs/analysis/python/diabetes_diagnosis_position_outcomes.csv)

The four groups for `Circulatory` and `Diabetes` count each patient once. The readmission rates were **43.56% (11,818/27,133)** for Circulatory only, **37.58% (5,251/13,971)** for Diabetes only, **40.53% (5,515/13,607)** for both, and **38.79% (5,927/15,279)** where neither was observed. Relative to neither observed, Diabetes only was **1.21 points lower** overall, **2.13 points higher** among patients with recorded prior visits, and **1.32 points lower** among those with zero recorded prior visits. The sign change shows why the pooled contrast and the history group contrasts should be read together. [Diagnosis overlap outcomes](../outputs/analysis/python/diagnosis_pair_outcomes.csv)

### Interpretation Across the Cohort

The history alert illustrates the difference between a high within-group rate and the number of cases a rule reaches. Admission context changes the size of that contrast. Laboratory recording limits the coverage of rules based on results, and diagnosis position changes which patients a diagnosis rule can match. These findings give Weka comparisons concrete points of reference for case coverage, missed cases, and differences across recorded subgroups.

## Weka Evaluation Reference

The generated `analysis_evaluation_map.csv` connects each direction to a finding, its limitation, the evaluation split, metrics, and source tables. Develop approaches on Train and recalculate every comparator on the same Validation patients. After choosing and locking an approach, fit on Train + Validation and report its final evaluation on the matching Test export.

| Direction | What to compare on Validation |
| --- | --- |
| Cohort composition and outcome coverage | Verify patient counts, outcome counts, and class prevalence on the comparison split. Use the same scope for each approach. |
| Prior service use and admission context | Compare the fixed alert with the model using precision, recall, alerts, false positives, and missed cases among patients with zero recorded visits. For combined rules, compare matches, coverage, support, confidence, and lift with those of the component conditions. |
| Laboratory recording and treatment documentation | Report group and positive-case counts, precision and recall by recording pattern, and how many patients and positive cases rules involving laboratory or medication records reach. |
| Diagnosis burden and coding coverage | Examine error counts by coding group. For alternative representations, keep the evaluation patients fixed and report coverage alongside performance. |

## Reproduction and Validation

Run the Preparation notebooks to generate the cleaned encounters, source cohort, prepared CSV, cohort audit, and Preparation manifest. Analysis verifies those inputs and reads the ID lookup and configuration. Open the [Analysis notebook](../notebooks/04_analysis.ipynb) with the project kernel, or run the exporter from the repository root with the project environment active.

```bash
python -m src.analysis.export
```

The notebook and CLI use the same table builder. The CLI writes **29 CSV tables**, **5 PNG figures** and one manifest to `outputs/analysis/python/`. Git ignores these generated artifacts. Use `--output-dir` to reproduce the export in a separate location, or `--overwrite` to replace differing artifacts after reviewing the change. The manifest records inputs, checksums, configuration, runtime versions, statistical conventions, and output hashes. [Python requirements](../requirements.txt)

The notebook executed **19 code cells** in a fresh Jupyter kernel and produced **5 figures**. All 29 tables constructed in the notebook matched their CLI exports. Two independent CLI runs reproduced all **35 files** byte for byte, and the raw and Preparation file checksums matched the Preparation manifest. In the 2026-12-02 Analysis validation run, all 121 Python tests and 33 Maven tests passed. Run the [repository test command](../README.md#reproducibility-and-validation) against the checkout whose results you are reproducing. [Analysis checks](../tests/analysis/)
