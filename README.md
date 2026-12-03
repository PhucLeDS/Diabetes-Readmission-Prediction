# Diabetes Readmission Prediction

This project studies whether a patient with diabetes has a recorded hospital readmission after an eligible inpatient encounter. The intended prediction point is near discharge. The workflow constructs a cohort from historical US hospital data, describes the records, analyzes outcomes, mines rules, clusters service-use profiles and evaluates a model.

Each patient contributes one representative encounter. The positive class `readmitted` combines the source labels `<30` and `>30`. `not_readmitted` maps from `NO`. The labels describe what the source recorded within its observation coverage.

## Research questions

- Who remains after eligibility filtering and representative encounter selection? Which fields are incomplete or selectively recorded?
- How do readmission rates and case counts differ across service history, laboratory and medication documentation, and diagnosis groups?
- Which conditions can be expressed as rules, and what service-use profiles are represented by clusters?
- With five rule flags and a cluster added to the original predictors, how many cases does the model detect and how many alerts does it produce?

## Data and population

The [Diabetes 130-US Hospitals for Years 1999–2008](https://archive.ics.uci.edu/dataset/296/diabetes-130-us-hospitals-for-years-1999-2008) source contains 101,766 encounters from 71,518 patients and 50 columns. The project uses `diabetic_data.csv` and `IDS_mapping.csv`. After normalization and exclusion of 2,423 encounters by discharge code, 99,343 eligible encounters remain. Selecting the smallest numeric encounter ID per patient produces a cohort of 69,990.

The cohort contains 28,511 recorded readmissions (40.74%). It includes 3,252 patients whose discharge description is unclear. Encounter IDs do not establish clinical chronology, and exact follow-up time per patient is unavailable.

| Source label | Model class | Patients |
| --- | --- | ---: |
| NO | not_readmitted | 41,479 |
| &lt;30 | readmitted | 6,285 |
| &gt;30 | readmitted | 22,226 |

## From source data to results

1. **Preparation** normalizes markers, applies eligibility, groups three ICD-9 fields and selects 32 predictors. Patients are assigned to Train, Validation and Test.
2. **EDA** describes all 69,990 patients, including cohort composition, completeness, distributions and documentation.
3. **Analysis** compares within-group readmission rates and case coverage across history, admission context, clinical records and diagnosis coding.
4. **Discretization and Pattern Mining** fit cuts on Train, mine on Train and confirm on Validation. Five selected conditions become numeric 0/1 flags.
5. **Clustering** fits standardization and K=5 clusters using eight original numeric fields from the relevant training scope.
6. **Final Dataset** combines 32 original predictors, five flags and one cluster. Each 38-predictor split is available in CSV and ARFF.
7. **Model Training** compares 14 settings from five families on Validation, locks one setting and threshold, refits on Train + Validation and evaluates the matching Test file.

Feature Selection is an exploratory branch. It ranks the 32 original predictors by Symmetrical Uncertainty and marks the top 20. The model-ready dataset keeps all 32 original predictors.

## Selected findings

No prior outpatient, emergency or inpatient visit is recorded for 51,784 patients. This group contains 18,662 recorded readmissions, or 65.46% of all cases. Patients with at least one prior visit have a higher within-group readmission rate, 54.10% versus 36.04%, while accounting for fewer cases. [Readmission Analysis](reports/analysis.md)

Patients with both HbA1c and glucose results have a 55.69% readmission rate across 246 patients, but account for only 137/28,511 cases. Admission type code 6 contains 215/246 patients with both results. Within code 6, 215/4,516 have both. The lookup description for that code is `NULL`. [Laboratory documentation](reports/analysis.md)

Validation selects RandomForest with 200 trees and minLeaf 100. After threshold 0.395 is locked and the classifier is refitted on Train + Validation, Final Test PR-AUC is 0.5588, recall is 91.49% and specificity is 20.82%. The model makes 11,786 alerts for 13,998 patients, including 6,569 false positives. [Model Evaluation](reports/model_evaluation.md)

## Read the results

Each report explains its purpose, scope, methods, tables, figures and limits. Complete aggregate CSVs are included with the report snapshot.

| Report | Contents |
| --- | --- |
| [Data Preparation](reports/preparation.md) | Source, cohort, ICD-9 groups, predictors, labels and splits |
| [EDA](reports/eda.md) | Composition, documentation, 42 tables and 14 figures |
| [Readmission Analysis](reports/analysis.md) | Outcome rates, case coverage and context |
| [Discretization](reports/discretization.md) | Cut points, intervals and bin counts |
| [Pattern Mining](reports/pattern_mining.md) | Selected rules, candidates, extensions and diagnosis groups |
| [Clustering](reports/clustering.md) | Eight inputs, K=5, fitting scopes and profiles |
| [Feature Selection](reports/feature_selection.md) | Symmetrical Uncertainty ranking of 32 predictors |
| [Final Dataset](reports/final_dataset.md) | 38 predictors, five splits, two scopes and two formats |
| [Model Evaluation](reports/model_evaluation.md) | Validation selection, Final Test and group errors |

The [glossary](reports/glossary.md) defines fields, denominators and metrics. The report assets are snapshots from the verified workflow, included so that the Markdown figures and tables remain readable in a clone. Locally generated datasets and outputs are kept in the project’s ignored `data/` and `outputs/` locations.

## Training and evaluation scopes

The patient split uses seed 42. Train contains 44,794 patients, Validation 11,198 and Test 13,998. Validation confirmed rules and selected the model and threshold. EDA and Analysis describe the full cohort, including Test patients.

| Transformation fit | Model training file | Compatible evaluation files |
| --- | --- | --- |
| Train | train | validation or test |
| Train + Validation | train_validation | test_for_train_validation |

The two Test files represent the same patients and labels. Cluster values can differ because they come from separate fits. CSV schemas and ARFF headers follow the matching fitting scope.

## Reading the measures

A readmission rate divides the cases in a group by the patients in that group. A group’s share of readmissions divides its cases by all cohort cases. Rule confidence uses antecedent matches as the denominator. Rule support uses all patients in the split. Model precision uses all alerts, recall uses all positive cases and specificity uses all negative cases.

PR-AUC summarizes precision and recall across thresholds. The threshold 0.395 is selected by Validation F1. Counts and denominators should be considered with rates, especially in small groups.

## Repository structure

| Location | Purpose |
| --- | --- |
| data/raw/ | Two source files, supplied locally |
| data/interim and data/processed | Cleaned cohort, CSVs and schemas |
| data/weka | Weka ARFF files and discretized splits |
| [config](config/) | Cohort, features, outcomes, split, analysis and rule policies |
| [src/preparation](src/preparation/), [src/eda](src/eda/) and [src/analysis](src/analysis/) | Python logic |
| [notebooks](notebooks/) | Python entry points from loading through Analysis |
| [weka_java/eda_analysis](weka_java/eda_analysis/) | Java EDA and Analysis |
| [weka_java/data_mining](weka_java/data_mining/) | Discretization, Pattern Mining, Clustering, Feature Selection and final dataset |
| [weka_java/model_training](weka_java/model_training/) | Model development and evaluation |
| outputs/preparation, outputs/eda and outputs/analysis | Generated audits, tables and figures |
| outputs/data_mining and outputs/model_training | Generated mining results, manifests and model metrics |
| outputs/index.html | Generated offline project report |
| [reports](reports/) | Detailed results and aggregate snapshots |
| [docs](docs/) | Stage-specific run guides |

## Run the workflow

The [workflow guides](docs/README.md) list prerequisites, execution order and commands for each stage. A complete environment setup guide will be added in the setup step. The two raw input files must be supplied locally before running Preparation.

## Limits

The availability of every predictor at the intended near-discharge prediction point has not been fully verified. EDA and Analysis comparisons are descriptive. Differences across laboratory and medication groups do not establish treatment effects. Diagnosis groups describe the three supplied ICD-9 positions in a cohort of patients with diabetes.

Final Test is an internal evaluation on the same historical source. Generalization to other hospitals, periods or patient groups needs separate evaluation. A controlled comparison on the same splits is needed to quantify the separate contribution of the five flags and cluster beyond the 32 original predictors.
