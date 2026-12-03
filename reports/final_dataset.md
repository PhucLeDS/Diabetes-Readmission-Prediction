# Final Dataset

[Glossary of fields and measures](glossary.md)

One 38-predictor schema is exported in two formats for two fitting scopes.


## Purpose and schema

The model-ready dataset joins two branches to the original predictors. The rule branch uses cut points and five conditions to create numeric flags. The clustering branch assigns a K=5 cluster from eight original numeric fields. The final order is 32 original predictors, `rule_01` through `rule_05`, `cluster_k5` and `class`, giving 38 predictors and one outcome.

Each rule flag is 1 when the record satisfies all antecedent conditions and 0 otherwise. A flag does not use the actual class. `cluster_k5` is a nominal value from c0 to c4. Its numeric suffix does not establish an ordering. Encounter and patient IDs are used to reconcile membership and row order and are excluded from predictors.

## Two fitting scopes

During Development, Discretization, standardization and K-Means are fitted on Train and applied to Validation. After model and threshold selection is locked, transformations requiring fitting are refitted on Train + Validation. The feature definition remains the same.

| File | Patients | Fit used for new features | Use |
| --- | ---: | --- | --- |
| train | 44,794 | Train | Development training |
| validation | 11,198 | Train | Rule confirmation and model selection |
| test | 13,998 | Train | Test compatible with a model fitted on Train |
| train_validation | 55,992 | Train + Validation | Refit after selection is locked |
| test_for_train_validation | 13,998 | Train + Validation | Final Test for the refitted model |

The two Test files contain the same patients, order and labels. A patient’s cluster ID can differ because the files use different fits. Evaluation must use the file matching the model’s fitting scope.

## CSV and ARFF

Each split has both CSV and ARFF representations. The schema records numeric and nominal fields, class and missing-value conventions. Nominal levels absent from the fitting split become missing in both model-ready formats. Validation has two such cells and each Test representation has two. Preparation CSVs retain the source values for traceability.

The following table gives counts of flag 1 per split from the final manifest. These are antecedent coverage counts, not counts of positive outcomes. For example, `rule_05` can be 1 for a patient in class `readmitted` because the flag represents its conditions. The Pattern Mining flag table also records rows with missing conditions for Train and Validation.


![Share of flag values equal to 1 across five files](assets/figures/data_mining/flag_coverage.png)

Each cell divides flag 1 counts by the number of patients in that file. The Test rows contain the same patients; cluster IDs depend on the fit.

| Split | Fit | Rule 01 | Rule 02 | Rule 03 | Rule 04 | Rule 05 |
| --- | --- | ---: | ---: | ---: | ---: | ---: |
| train | train | 3,705 | 995 | 2,497 | 3,223 | 13,202 |
| validation | train | 935 | 210 | 605 | 859 | 3,284 |
| test | train | 1,158 | 296 | 781 | 933 | 3,994 |
| train_validation | train_validation | 4,640 | 1,205 | 3,102 | 4,082 | 16,486 |
| test_for_train_validation | train_validation | 1,158 | 296 | 781 | 933 | 3,994 |

### Table rule_flag_counts

Development flag counts and rows with missing conditions.

[Download the complete CSV](assets/tables/data_mining/rule_flag_counts.csv)

| split | rule_id | rows | flag_1_count | flag_0_count | missing_condition_rows |
| --- | --- | --- | --- | --- | --- |
| train | rule_01 | 44794 | 3705 | 41089 | 0 |
| train | rule_02 | 44794 | 995 | 43799 | 0 |
| train | rule_03 | 44794 | 2497 | 42297 | 0 |
| train | rule_04 | 44794 | 3223 | 41571 | 0 |
| train | rule_05 | 44794 | 13202 | 31592 | 0 |
| validation | rule_01 | 11198 | 935 | 10263 | 0 |
| validation | rule_02 | 11198 | 210 | 10988 | 0 |
| validation | rule_03 | 11198 | 605 | 10593 | 0 |
| validation | rule_04 | 11198 | 859 | 10339 | 0 |
| validation | rule_05 | 11198 | 3284 | 7914 | 0 |

[Development manifest](assets/tables/data_mining/readmission_development_manifest.json) · [Final manifest](assets/tables/data_mining/final_dataset_manifest.json) · [Train schema](assets/tables/data_mining/train_schema.json) · [Train + Validation schema](assets/tables/data_mining/train_validation_schema.json)
