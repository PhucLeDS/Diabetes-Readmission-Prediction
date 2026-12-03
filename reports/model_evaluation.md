# Model Evaluation

[Glossary of fields and measures](glossary.md)

Model selection uses Validation. Final Test evaluates the refitted selected model.


## Selection and evaluation

The benchmark compares 14 settings from five model families, Logistic, NaiveBayes, J48, RandomForest and LogitBoost. Each is fitted on Train and evaluated on the same 11,198 Validation patients. Validation PR-AUC selects the setting, and Validation F1 selects its threshold.

Validation has also been used to confirm the five rules, so its scores describe development. EDA and Analysis describe the full cohort, including patients assigned to Test. These facts define the scope of the held-out result.

| Model family | Settings compared on Train and Validation |
| --- | --- |
| Logistic | ridge of 1e-8, 1 or 100 |
| NaiveBayes | Supervised discretization on or off |
| J48 | minNumObj of 50, 200 or 500, with Laplace smoothing |
| RandomForest | 200 trees with minLeaf of 1, 25 or 100 |
| LogitBoost | 100, 200 or 500 iterations |

Logistic uses fitted missing-value replacement and nominal-to-binary filters within the classifier. J48 and RandomForest use class-balanced training weights. In development these steps use Train. They are fitted again with the selected classifier on Train + Validation.

Threshold selection evaluates 199 values from 0.005 through 0.995 in steps of 0.005. A probability greater than or equal to the threshold is classified as `readmitted`. The first threshold in the sequence is retained when F1 ties. PR-AUC evaluates probability ranking over thresholds. Precision, recall, F1, accuracy and the confusion matrix use the selected threshold.

## Validation results

`validation_results.csv` has one row for the best setting in each family. RandomForest with 200 trees and minLeaf 100 is selected with PR-AUC 0.5517. Its threshold is 0.395 and Validation F1 is 0.6003. Nearby scores do not by themselves establish a statistically meaningful difference.

Validation contains 4,562 positive cases. The fixed alert for any prior service visit makes 2,926 alerts, detects 1,596 cases and misses 2,966. RandomForest makes 9,428 alerts, detects 4,199 cases and misses 363. Precision is 54.55% and 44.54% respectively. Recall is 34.98% and 92.04%.

Among 8,272 patients with no recorded prior service, RandomForest detects 2,618/2,966 positive cases. This group accounts for 348/363 missed cases on Validation. The comparison uses predictions for the same patients and connects the EDA finding to model errors. The [supplemental export](../docs/project_report.md#reproduce-the-supplemental-report-tables) recreates the subgroup table from the locked model and its Validation predictions.

Only 33 Validation patients have both laboratory results recorded. The model alerts for all 33, including 22 positives and 11 negatives. This small group should be interpreted with its denominator.

Among patients with Diabetes coded in the primary position, the model misses 41/388 positive cases. It misses 187/1,325 in the secondary-only group and 135/2,849 in the group with no Diabetes code in the three positions. All three groups are drawn from a cohort of patients with diabetes. These are Validation development comparisons.

![Validation PR-AUC for the five model families](assets/figures/model_training/validation_pr_auc.png)

Each bar shows the selected setting for one family. The dashed line gives the Validation positive-class prevalence.

## Final Test results

After RandomForest and the threshold are locked, the classifier is refitted on 55,992 Train + Validation patients. `test_for_train_validation` has 13,998 patients, including 5,702 positives (40.73%). PR-AUC is 0.5588, ROC-AUC 0.6504, precision 44.26%, recall 91.49%, F1 0.5966 and specificity 20.82%.

| Recorded outcome | Model alert | Patients |
| --- | --- | ---: |
| readmitted | Yes | 5,217 |
| not_readmitted | Yes | 6,569 |
| readmitted | No | 485 |
| not_readmitted | No | 1,727 |

The model makes 11,786/13,998 alerts (84.20%), including 6,569 false positives. At the selected threshold, recall is high alongside a large number of alerts. Precision uses all alerts as its denominator, recall uses 5,702 actual positives, and specificity uses 8,296 actual negatives.

The availability of each predictor at the intended near-discharge prediction point has not been fully verified. This is an internal evaluation on a historical cohort. An independent hospital or period has not been evaluated. A controlled comparison on the same splits is also needed to quantify the separate contribution of the five rule flags and the cluster.


![Final Test confusion matrix](assets/figures/model_training/test_confusion.png)

Rows are actual classes and columns are predictions. The lower-left cell contains 6,569 false positives.

### Table validation_results

The best setting per family, Validation metrics and the selected flag.

[Download the complete CSV](assets/tables/model_training/validation_results.csv)

<details>
<summary>Show all 5 rows and 18 columns</summary>

| dataset | split | fit_scope | rows | positive_rows | positive_class | base_rate | model | parameters | threshold | pr_auc | roc_auc | precision | recall | f1 | accuracy | brier | selected |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| readmission_final | validation | train | 11198 | 4562 | readmitted | 0.4073941775317021 | Logistic | ridge=1.0E-8 | 0.315 | 0.5492098818214606 | 0.6414299838881828 | 0.45762514551804423 | 0.8616834721613328 | 0.5977798053527981 | 0.5275942132523664 | 0.22630775481191995 | False |
| readmission_final | validation | train | 11198 | 4562 | readmitted | 0.4073941775317021 | NaiveBayes | discretize=true | 0.14 | 0.5404327153340335 | 0.6335374859381652 | 0.44069583552978386 | 0.9162647961420429 | 0.5951448707909162 | 0.49214145383104124 | 0.24621395224959702 | False |
| readmission_final | validation | train | 11198 | 4562 | readmitted | 0.4073941775317021 | J48 | minNumObj=500;laplace | 0.29 | 0.5165193688309658 | 0.6288805643179142 | 0.41621921866321054 | 0.9855326611135466 | 0.5852642541004947 | 0.4309698160385783 | 0.23710827298377102 | False |
| readmission_final | validation | train | 11198 | 4562 | readmitted | 0.4073941775317021 | RandomForest | trees=200;minLeaf=100 | 0.395 | 0.551733765165042 | 0.6469568762471332 | 0.44537547730165467 | 0.9204296361245068 | 0.6002859185132238 | 0.5006251116270762 | 0.23348867579589822 | True |
| readmission_final | validation | train | 11198 | 4562 | readmitted | 0.4073941775317021 | LogitBoost | iterations=200 | 0.295 | 0.549177850003865 | 0.6449017078737554 | 0.44977445263505333 | 0.8960982025427444 | 0.5989304812834224 | 0.511073405965351 | 0.22603863435893373 | False |

</details>

### Table test_results

Metrics for the selected setting on Final Test. Threshold-dependent measures use 0.395.

[Download the complete CSV](assets/tables/model_training/test_results.csv)

<details>
<summary>Show all 1 rows and 17 columns</summary>

| dataset | split | fit_scope | rows | positive_rows | positive_class | base_rate | model | parameters | threshold | pr_auc | roc_auc | precision | recall | f1 | accuracy | brier |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| readmission_final | test | train_validation | 13998 | 5702 | readmitted | 0.40734390627232464 | RandomForest | trees=200;minLeaf=100 | 0.395 | 0.5587553528321844 | 0.6504342188888367 | 0.4426438146954013 | 0.9149421255699755 | 0.5966376944190301 | 0.49607086726675237 | 0.23307232064335381 |

</details>

### Table test_confusion_matrix

The four actual–predicted class combinations on Final Test.

[Download the complete CSV](assets/tables/model_training/test_confusion_matrix.csv)

| actual_class | predicted_class | rows |
| --- | --- | --- |
| readmitted | readmitted | 5217 |
| not_readmitted | readmitted | 6569 |
| readmitted | not_readmitted | 485 |
| not_readmitted | not_readmitted | 1727 |

### Validation group comparisons

The following table was calculated from Validation predictions and the same patients’ predictors in matching order. `alerts` counts model alerts. `tp`, `fp`, `fn` and `tn` are the four confusion-matrix cells. Laboratory and diagnosis groups are independent ways of partitioning patients and should not be added together.

### Table validation-group-outcomes

Same-patient Validation comparisons. This table was calculated separately for the review.

[Download the complete CSV](assets/tables/model_training/validation-group-outcomes.csv)

<details>
<summary>Show all 11 rows and 10 columns</summary>

| group | patients | recorded_readmissions | alerts | tp | fp | fn | tn | precision | recall |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| model_all | 11198 | 4562 | 9428 | 4199 | 5229 | 363 | 1407 | 0.44537547730165467 | 0.9204296361245068 |
| fixed_history_alert | 11198 | 4562 | 2926 | 1596 | 1330 | 2966 | 5306 | 0.5454545454545454 | 0.34984655852696184 |
| zero_prior | 8272 | 2966 | 6557 | 2618 | 3939 | 348 | 1367 | 0.3992679579075797 | 0.882670262980445 |
| lab_neither | 8623 | 3558 | 7203 | 3250 | 3953 | 308 | 1112 | 0.4512008885186728 | 0.9134345137717819 |
| diag_secondary_only | 3460 | 1325 | 2607 | 1138 | 1469 | 187 | 666 | 0.43651706942846186 | 0.8588679245283019 |
| diag_not_observed | 6842 | 2849 | 6123 | 2714 | 3409 | 135 | 584 | 0.44324677445696553 | 0.9526149526149527 |
| prior_positive | 2926 | 1596 | 2871 | 1581 | 1290 | 15 | 40 | 0.5506792058516197 | 0.9906015037593985 |
| diag_primary | 896 | 388 | 698 | 347 | 351 | 41 | 157 | 0.497134670487106 | 0.8943298969072165 |
| lab_a1c_only | 2048 | 773 | 1710 | 719 | 991 | 54 | 284 | 0.42046783625730993 | 0.9301423027166882 |
| lab_glucose_only | 494 | 209 | 482 | 208 | 274 | 1 | 11 | 0.4315352697095436 | 0.9952153110047847 |
| lab_both | 33 | 22 | 33 | 22 | 11 | 0 | 0 | 0.6666666666666666 | 1.0 |

</details>

[Locked model and threshold](assets/tables/model_training/model_selection.json) · [Evaluation manifest](assets/tables/model_training/model_evaluation_manifest.json)
