# Feature Selection

[Glossary of fields and measures](glossary.md)

Univariate ranking of the 32 original predictors on Train.


## Question and scope

Feature Selection explores the univariate association between each original predictor and Any Readmission on 44,794 Train patients. Symmetrical Uncertainty, SU, normalizes mutual information by entropy. A larger value indicates a larger univariate association under this measure.

Mutual information measures information shared between predictor X and class Y in the representation used for scoring. Entropy describes the distribution of each variable. The normalization is `SU = 2 × I(X; Y) / [H(X) + H(Y)]`.

For scoring, numeric fields are discretized on Train using equal-frequency bins with a requested maximum of ten. Missing nominal values are filled in the scoring data. These steps support ranking. Applying the selection retains original values of selected columns. When scores tie, original predictor order determines rank.

The ranking contains 32 rows and marks the first 20 as exploratory selections. It does not directly measure the predictive value of a group of variables together.

## Results

The first three variables are `number_inpatient` at 0.020313, `number_emergency` at 0.009129 and `number_outpatient` at 0.005883. They are followed by `number_diagnoses` and `admission_source_id`.

At the top-20 boundary, `max_glu_serum` scores about 0.000503 and `pioglitazone` about 0.000471, a difference of approximately 0.000032. Ranking alone does not measure how removing a column changes model performance. That requires a model comparison on the same splits.

The complete table lists all 32 scores. The benchmark dataset keeps all 32 original predictors and adds five rule flags and one cluster.


![Symmetrical Uncertainty ranking for the 32 predictors](assets/figures/data_mining/feature_ranking.png)

Bar length represents the univariate score. The first 20 are marked in blue.

### Table feature_selection_ranking

All 32 predictors ranked by Symmetrical Uncertainty. selected marks the first 20.

[Download the complete CSV](assets/tables/data_mining/feature_selection_ranking.csv)

<details>
<summary>Show all 32 rows and 5 columns</summary>

| fit_split | rank | predictor | symmetrical_uncertainty | selected |
| --- | --- | --- | --- | --- |
| train | 1 | number_inpatient | 0.020313157338006597 | True |
| train | 2 | number_emergency | 0.00912928019015052 | True |
| train | 3 | number_outpatient | 0.005883484512961379 | True |
| train | 4 | number_diagnoses | 0.005823224713372484 | True |
| train | 5 | admission_source_id | 0.004871237014850318 | True |
| train | 6 | age | 0.0030860580850497173 | True |
| train | 7 | admission_type_id | 0.002894953301797931 | True |
| train | 8 | diabetesMed | 0.002844629191207216 | True |
| train | 9 | num_medications | 0.0021284941388698955 | True |
| train | 10 | time_in_hospital | 0.0017628298045765356 | True |
| train | 11 | diag_3_group | 0.0014698009260395222 | True |
| train | 12 | num_lab_procedures | 0.00123471208460309 | True |
| train | 13 | diag_1_group | 0.0011867651733764425 | True |
| train | 14 | insulin | 0.0010110303490632965 | True |
| train | 15 | diag_2_group | 9.89964864833845E-4 | True |
| train | 16 | glipizide | 9.842089869780113E-4 | True |
| train | 17 | change | 9.189568959406685E-4 | True |
| train | 18 | race | 8.929106092837938E-4 | True |
| train | 19 | repaglinide | 6.805306750667954E-4 | True |
| train | 20 | max_glu_serum | 5.02900831090113E-4 | True |
| train | 21 | pioglitazone | 4.71323457341161E-4 | False |
| train | 22 | A1Cresult | 4.4159538713900345E-4 | False |
| train | 23 | rosiglitazone | 4.1401593218506384E-4 | False |
| train | 24 | num_procedures | 4.0443771771351823E-4 | False |
| train | 25 | metformin | 3.856214883537026E-4 | False |
| train | 26 | acarbose | 2.936740463766256E-4 | False |
| train | 27 | gender | 1.9499198959531787E-4 | False |
| train | 28 | glyburide-metformin | 1.6654418733740774E-4 | False |
| train | 29 | glyburide | 9.261969283424955E-5 | False |
| train | 30 | chlorpropamide | 4.98633053250999E-5 | False |
| train | 31 | nateglinide | 3.9379868827815475E-5 | False |
| train | 32 | glimepiride | 1.65613875947368E-5 | False |

</details>
