# Model Evaluation

[Glossary of fields and measures](glossary.md)

Model selection uses Validation. Final Test evaluates the refitted selected model.


## Selection and evaluation

The benchmark compares 14 settings from five model families, Logistic, NaiveBayes, J48, RandomForest and LogitBoost. Each is fitted on Train and evaluated on the same 11,198 Validation patients. Validation PR-AUC selects the model setting. Validation accuracy selects its decision threshold.

Validation has also been used to confirm the five rules, so its scores describe development. EDA and Analysis describe the full cohort, including patients assigned to Test. These facts define the scope of the held-out result.

| Model family | Settings compared on Train and Validation |
| --- | --- |
| Logistic | ridge of 1e-8, 1 or 100 |
| NaiveBayes | Supervised discretization on or off |
| J48 | minNumObj of 50, 200 or 500, with Laplace smoothing |
| RandomForest | 200 trees with minLeaf of 1, 25 or 100 |
| LogitBoost | 100, 200 or 500 iterations |

Logistic uses fitted missing-value replacement and nominal-to-binary filters within the classifier. J48 and RandomForest use class-balanced training weights. In development these steps use Train. They are fitted again with the selected classifier on Train + Validation.

Threshold selection evaluates 180 values from 0.050 through 0.945 in steps of 0.005. A patient is classified as `readmitted` when the estimated probability is greater than or equal to the threshold. The lower threshold is retained when accuracy ties. PR-AUC evaluates probability ranking over thresholds. Precision, recall, F1, accuracy and the confusion matrix use the selected threshold.

The console adds ZeroR as a majority-class baseline and displays 10-fold cross-validation on Development Train. Those folds use features already created on all of Train, so the CV scores describe classifier performance on that feature set. Validation PR-AUC determines which model is evaluated in the official Final Test tables.

## Validation results

`validation_results.csv` has one row for the best setting in each family. RandomForest with 200 trees and `minLeaf=100` has the highest Validation PR-AUC at 0.5517. At the selected threshold of 0.560, its Validation accuracy is 62.98% and its F1 is 0.4021. Nearby PR-AUC scores do not by themselves establish a statistically meaningful difference.

Validation contains 4,562 positive cases. The fixed alert for any prior service visit flags 2,926 patients, detects 1,596 cases and misses 2,966. RandomForest flags 2,371 patients, detects 1,394 cases and misses 3,168. The model's alerts have higher precision (58.79% versus 54.55%) and cover fewer recorded readmissions (30.56% recall versus 34.98%).

Among 8,272 patients with no recorded prior service, RandomForest detects 362 of 2,966 positive cases (12.20%). This group accounts for 2,604 of the model's 3,168 missed cases (82.20%). Among patients with recorded prior service, it detects 1,032 of 1,596 cases (64.66%). The [supplemental export](../docs/project_report.md#reproduce-the-supplemental-report-tables) recreates these comparisons from the locked model and its Validation predictions.

Both laboratory results are recorded for 33 Validation patients. The model flags 10 of them, including eight true positives and two false positives. It misses 14 of the 22 recorded readmissions in this group. The group is small, so report the counts alongside the rates.

Among patients with Diabetes coded in the primary position, the model misses 262 of 388 positive cases. It misses 1,023 of 1,325 in the secondary-only group and 1,883 of 2,849 in the group with no Diabetes code in the three positions. All three groups are drawn from a cohort of patients with diabetes. These are Validation comparisons.

![Validation PR-AUC for the five model families](assets/figures/model_training/validation_pr_auc.png)

Each bar shows the selected setting for one family. The dashed line gives the Validation positive-class prevalence.

## Final Test results

After locking RandomForest and the threshold of 0.560, the classifier is refitted on 55,992 Train + Validation patients. `test_for_train_validation` has 13,998 patients, including 5,702 positives (40.73%). PR-AUC is 0.5588 and ROC-AUC is 0.6504. At the locked threshold, accuracy is 63.19%, precision is 58.81%, recall is 32.13%, F1 is 0.4156 and specificity is 84.53%.

| Recorded outcome | Model alert | Patients |
| --- | --- | ---: |
| readmitted | Yes | 1,832 |
| not_readmitted | Yes | 1,283 |
| readmitted | No | 3,870 |
| not_readmitted | No | 7,013 |

The model flags 3,115 of 13,998 patients (22.25%). Of those flagged, 1,283 are false positives. It misses 3,870 of the 5,702 recorded readmissions (67.87%) and correctly classifies 7,013 of the 8,296 patients without a recorded readmission. These counts show the trade-off at the accuracy-selected threshold.

The availability of each predictor at the intended near-discharge prediction point has not been fully verified. This is an internal evaluation on a historical cohort. An independent hospital or period has not been evaluated. A controlled comparison on the same splits is also needed to quantify the separate contribution of the five rule flags and the cluster.


![Final Test confusion matrix](assets/figures/model_training/test_confusion.png)

Rows are actual classes and columns are predictions at threshold 0.560. The lower-left cell contains 1,283 false positives.

### Table validation_results

The best setting per family, Validation metrics and the selected flag.

[Download the complete CSV](assets/tables/model_training/validation_results.csv)

<details>
<summary>Show all 5 rows and 18 columns</summary>

| dataset | split | fit_scope | rows | positive_rows | positive_class | base_rate | model | parameters | threshold | pr_auc | roc_auc | precision | recall | f1 | accuracy | brier | selected |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| readmission_final | validation | train | 11198 | 4562 | readmitted | 0.4073941775317021 | Logistic | ridge=1.0E-8 | 0.515 | 0.5492098818214606 | 0.6414299838881828 | 0.6031914893617021 | 0.24857518632178868 | 0.3520645762185657 | 0.6272548669405251 | 0.22630775481191995 | False |
| readmission_final | validation | train | 11198 | 4562 | readmitted | 0.4073941775317021 | NaiveBayes | discretize=true | 0.67 | 0.5404327153340335 | 0.6335374859381652 | 0.5956196581196581 | 0.24441034633932485 | 0.346596207646876 | 0.6245758171101983 | 0.24621395224959702 | False |
| readmission_final | validation | train | 11198 | 4562 | readmitted | 0.4073941775317021 | J48 | minNumObj=500;laplace | 0.6 | 0.5165193688309658 | 0.6288805643179142 | 0.5674400314589068 | 0.316308636562911 | 0.40619282195636874 | 0.6232362921950348 | 0.23710827298377102 | False |
| readmission_final | validation | train | 11198 | 4562 | readmitted | 0.4073941775317021 | RandomForest | trees=200;minLeaf=100 | 0.56 | 0.551733765165042 | 0.6469568762471332 | 0.5879375790805568 | 0.30556773345024113 | 0.4021347180152892 | 0.629844615109841 | 0.23348867579589822 | True |
| readmission_final | validation | train | 11198 | 4562 | readmitted | 0.4073941775317021 | LogitBoost | iterations=200 | 0.485 | 0.549177850003865 | 0.6449017078737554 | 0.5734912995186968 | 0.3395440596229724 | 0.42654550461241914 | 0.6280585818896232 | 0.22603863435893373 | False |

</details>

### Table test_results

Metrics for the selected setting on Final Test. Threshold-dependent measures use 0.560.

[Download the complete CSV](assets/tables/model_training/test_results.csv)

<details>
<summary>Show all 1 rows and 17 columns</summary>

| dataset | split | fit_scope | rows | positive_rows | positive_class | base_rate | model | parameters | threshold | pr_auc | roc_auc | precision | recall | f1 | accuracy | brier |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| readmission_final | test | train_validation | 13998 | 5702 | readmitted | 0.40734390627232464 | RandomForest | trees=200;minLeaf=100 | 0.56 | 0.5587553528321844 | 0.6504342188888367 | 0.5881219903691813 | 0.3212907751666082 | 0.41556084836112056 | 0.6318759822831833 | 0.23307232064335381 |

</details>

### Table test_confusion_matrix

The four actual–predicted class combinations on Final Test.

[Download the complete CSV](assets/tables/model_training/test_confusion_matrix.csv)

| actual_class | predicted_class | rows |
| --- | --- | --- |
| readmitted | readmitted | 1832 |
| not_readmitted | readmitted | 1283 |
| readmitted | not_readmitted | 3870 |
| not_readmitted | not_readmitted | 7013 |

### Validation group comparisons

The following table was calculated from Validation predictions and the same patients’ predictors in matching order. In `fixed_history_alert`, alerts come from the prior-service rule. All other rows count alerts from the locked model. `tp`, `fp`, `fn` and `tn` are the four confusion-matrix cells. Laboratory and diagnosis groups are independent ways of partitioning patients and should not be added together.

### Table validation-group-outcomes

The supplemental export uses the locked threshold of 0.560 for the model's Validation predictions.

[Download the complete CSV](assets/tables/model_training/validation-group-outcomes.csv)

<details>
<summary>Show all 11 rows and 10 columns</summary>

| group | patients | recorded_readmissions | alerts | tp | fp | fn | tn | precision | recall |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| model_all | 11198 | 4562 | 2371 | 1394 | 977 | 3168 | 5659 | 0.5879375790805568 | 0.30556773345024113 |
| fixed_history_alert | 11198 | 4562 | 2926 | 1596 | 1330 | 2966 | 5306 | 0.5454545454545454 | 0.34984655852696184 |
| zero_prior | 8272 | 2966 | 677 | 362 | 315 | 2604 | 4991 | 0.534711964549483 | 0.12204989885367498 |
| lab_neither | 8623 | 3558 | 1848 | 1083 | 765 | 2475 | 4300 | 0.586038961038961 | 0.30438448566610454 |
| diag_secondary_only | 3460 | 1325 | 495 | 302 | 193 | 1023 | 1942 | 0.6101010101010101 | 0.22792452830188678 |
| diag_not_observed | 6842 | 2849 | 1681 | 966 | 715 | 1883 | 3278 | 0.5746579417013682 | 0.33906633906633904 |
| prior_positive | 2926 | 1596 | 1694 | 1032 | 662 | 564 | 668 | 0.6092089728453365 | 0.6466165413533834 |
| diag_primary | 896 | 388 | 195 | 126 | 69 | 262 | 439 | 0.6461538461538462 | 0.3247422680412371 |
| lab_a1c_only | 2048 | 773 | 397 | 234 | 163 | 539 | 1112 | 0.5894206549118388 | 0.3027166882276843 |
| lab_glucose_only | 494 | 209 | 116 | 69 | 47 | 140 | 238 | 0.5948275862068966 | 0.33014354066985646 |
| lab_both | 33 | 22 | 10 | 8 | 2 | 14 | 9 | 0.8 | 0.36363636363636365 |

</details>

[Locked model and threshold](assets/tables/model_training/model_selection.json) · [Evaluation manifest](assets/tables/model_training/model_evaluation_manifest.json)
