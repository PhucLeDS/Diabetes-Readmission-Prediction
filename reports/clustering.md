# Clustering

[Glossary of fields and measures](glossary.md)

Unsupervised clustering uses eight service-use and encounter-complexity fields.


## Purpose and inputs

Clustering describes service-use and encounter-complexity profiles. The eight inputs are `time_in_hospital`, `num_lab_procedures`, `num_procedures`, `num_medications`, `number_outpatient`, `number_emergency`, `number_inpatient` and `number_diagnoses`. They are taken in their original numeric form before Discretization. The outcome class does not participate in clustering.

The fields are standardized using the fitting split. K-Means++ with K=5 is run ten times using seeds 42–51 and at most 300 iterations. Among runs producing five clusters, the lowest sum of squared distances, SSE, is selected. On Train, seed 51 has SSE 223,911.69.

Euclidean distance compares each standardized eight-field record to a cluster center. K-Means++ uses the seed to initialize centers. SSE is calculated in standardized space. Cluster profiles below express means in original units. The resulting clusters do not carry clinical or risk names on their own.

## Read the cluster profiles

Profile means use original units such as days, procedures and visits. Cluster size is the number of assigned patients in the split named by `split`. The default profile contains Train and Validation assignments from the model fitted on Train.

On Train, c0 contains 18,662 patients, c1 1,370, c2 1,625, c3 14,058 and c4 9,079. c1 averages 4.77 prior outpatient visits, the highest of the five. c4 averages 7.99 hospital days and 25.42 recorded medications. These are group means; individual patients can differ.

## Two fitting scopes

After selection is locked using Validation, standardization and K-Means are fitted again on 55,992 Train + Validation patients. This fit also selects seed 51, with SSE 279,023.74. The two SSE values are calculated on different numbers of patients.

The labels c0–c4 identify centers within a particular fit. Across the same 13,998 Test patients, 3,801 have different raw cluster IDs between fits. After matching labels to maximize agreement, 53 patients change groups. A classifier must therefore receive cluster values from the fit used for its training data.

In the Train + Validation fit, c0–c4 contain 23,354, 2,004, 11,230, 17,676 and 1,728 patients respectively. In that fit, c2 averages 8.03 hospital days and 25.47 medications, while c4 averages 4.70 prior outpatient visits. Profiles must be matched by their characteristics when compared with c4 and c1 from the Train fit.

The first two tables show the ten Train initializations and the Train/Validation profiles. The additional tables include the Train + Validation refit, identified by `fit_split`. The [supplemental export](../docs/project_report.md#reproduce-the-supplemental-report-tables) reproduces both tables. Using a cluster as a predictor does not by itself establish that it improves the model.


![Train cluster size and mean length of stay](assets/figures/data_mining/clusters.png)

Both panels use 44,794 Train patients and the Train-fitted centers. The complete eight-field profiles follow.

### Table clustering_fit

Ten Train initializations. selected=True marks the selected run.

[Download the complete CSV](assets/tables/data_mining/clustering_fit.csv)

| fit_split | seed | requested_k | actual_clusters | max_iterations | squared_error | selected |
| --- | --- | --- | --- | --- | --- | --- |
| train | 42 | 5 | 5 | 300 | 228627.76881666222 | False |
| train | 43 | 5 | 5 | 300 | 228918.14629231853 | False |
| train | 44 | 5 | 5 | 300 | 228916.86515982845 | False |
| train | 45 | 5 | 5 | 300 | 228917.100891649 | False |
| train | 46 | 5 | 5 | 300 | 228916.86515982845 | False |
| train | 47 | 5 | 5 | 300 | 228627.76981457626 | False |
| train | 48 | 5 | 5 | 300 | 228918.37333342468 | False |
| train | 49 | 5 | 5 | 300 | 228627.76881666222 | False |
| train | 50 | 5 | 5 | 300 | 228627.76881666222 | False |
| train | 51 | 5 | 5 | 300 | 223911.69237301763 | True |

### Table cluster_profiles

Cluster size and means in original units for each fit and scored split.

[Download the complete CSV](assets/tables/data_mining/cluster_profiles.csv)

<details>
<summary>Show all 10 rows and 12 columns</summary>

| fit_split | split | cluster | rows | mean_time_in_hospital | mean_num_lab_procedures | mean_num_procedures | mean_num_medications | mean_number_outpatient | mean_number_emergency | mean_number_inpatient | mean_number_diagnoses |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| train | train | c0 | 18662 | 3.4864430393312613 | 40.279927124638306 | 0.9227842674954453 | 13.867591897974494 | 0.15003750937734434 | 0.0944700460829493 | 0.08927231807951988 | 8.496088307791233 |
| train | train | c1 | 1370 | 3.8153284671532846 | 41.807299270072996 | 1.2313868613138685 | 15.912408759124087 | 4.772262773722628 | 0.23503649635036497 | 0.2072992700729927 | 7.9218978102189785 |
| train | train | c2 | 1625 | 4.808 | 49.50584615384616 | 1.1612307692307693 | 16.396923076923077 | 0.37723076923076926 | 0.7378461538461538 | 2.566153846153846 | 7.728615384615384 |
| train | train | c3 | 14058 | 2.9121496656707926 | 36.70614596670935 | 1.1474605206999573 | 11.601081234884052 | 0.1039265898420828 | 0.05178546023616446 | 0.05811637501778347 | 4.810926163038839 |
| train | train | c4 | 9079 | 7.9855710981385615 | 56.864632668796126 | 2.9818261923119285 | 25.416125123912327 | 0.13140213679920695 | 0.07710100231303008 | 0.10695010463707456 | 8.141204978521863 |
| train | validation | c0 | 4684 | 3.4549530315969257 | 40.35866780529462 | 0.9365926558497011 | 13.877668659265584 | 0.15627668659265584 | 0.09222886421861656 | 0.08646456020495304 | 8.496797608881298 |
| train | validation | c1 | 338 | 4.056213017751479 | 44.023668639053255 | 1.3076923076923077 | 16.62130177514793 | 4.508875739644971 | 0.2603550295857988 | 0.20414201183431951 | 8.002958579881657 |
| train | validation | c2 | 367 | 4.940054495912807 | 49.67302452316076 | 1.1607629427792916 | 16.583106267029972 | 0.4223433242506812 | 0.5994550408719346 | 2.683923705722071 | 7.820163487738419 |
| train | validation | c3 | 3549 | 2.9016624401239786 | 36.234714003944774 | 1.1482107635953789 | 11.778529163144547 | 0.11045364891518737 | 0.055790363482671176 | 0.05691744153282615 | 4.815440969287123 |
| train | validation | c4 | 2260 | 8.141592920353983 | 57.17256637168141 | 2.9721238938053096 | 25.3570796460177 | 0.1252212389380531 | 0.07654867256637168 | 0.11814159292035398 | 8.127433628318585 |

</details>

### Table clustering_fit_including_refit

Both sets of ten seeds. fit_split distinguishes Train and Train + Validation.

[Download the complete CSV](assets/tables/data_mining/clustering_fit_including_refit.csv)

<details>
<summary>Show all 20 rows and 7 columns</summary>

| fit_split | seed | requested_k | actual_clusters | max_iterations | squared_error | selected |
| --- | --- | --- | --- | --- | --- | --- |
| train | 42 | 5 | 5 | 300 | 228627.76881666222 | False |
| train | 43 | 5 | 5 | 300 | 228918.14629231853 | False |
| train | 44 | 5 | 5 | 300 | 228916.86515982845 | False |
| train | 45 | 5 | 5 | 300 | 228917.100891649 | False |
| train | 46 | 5 | 5 | 300 | 228916.86515982845 | False |
| train | 47 | 5 | 5 | 300 | 228627.76981457626 | False |
| train | 48 | 5 | 5 | 300 | 228918.37333342468 | False |
| train | 49 | 5 | 5 | 300 | 228627.76881666222 | False |
| train | 50 | 5 | 5 | 300 | 228627.76881666222 | False |
| train | 51 | 5 | 5 | 300 | 223911.69237301763 | True |
| train_validation | 42 | 5 | 5 | 300 | 285686.65404538193 | False |
| train_validation | 43 | 5 | 5 | 300 | 285318.4255948778 | False |
| train_validation | 44 | 5 | 5 | 300 | 285780.7586729714 | False |
| train_validation | 45 | 5 | 5 | 300 | 287882.9118720733 | False |
| train_validation | 46 | 5 | 5 | 300 | 285780.7586729714 | False |
| train_validation | 47 | 5 | 5 | 300 | 285319.6224257305 | False |
| train_validation | 48 | 5 | 5 | 300 | 285319.6266959994 | False |
| train_validation | 49 | 5 | 5 | 300 | 285646.4235764225 | False |
| train_validation | 50 | 5 | 5 | 300 | 285686.65404538193 | False |
| train_validation | 51 | 5 | 5 | 300 | 279023.7353386101 | True |

</details>

### Table cluster_profiles_including_refit

Train, Validation and Train + Validation profiles with their fitting scope.

[Download the complete CSV](assets/tables/data_mining/cluster_profiles_including_refit.csv)

<details>
<summary>Show all 15 rows and 12 columns</summary>

| fit_split | split | cluster | rows | mean_time_in_hospital | mean_num_lab_procedures | mean_num_procedures | mean_num_medications | mean_number_outpatient | mean_number_emergency | mean_number_inpatient | mean_number_diagnoses |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| train | train | c0 | 18662 | 3.4864430393312613 | 40.279927124638306 | 0.9227842674954453 | 13.867591897974494 | 0.15003750937734434 | 0.0944700460829493 | 0.08927231807951988 | 8.496088307791233 |
| train | train | c1 | 1370 | 3.8153284671532846 | 41.807299270072996 | 1.2313868613138685 | 15.912408759124087 | 4.772262773722628 | 0.23503649635036497 | 0.2072992700729927 | 7.9218978102189785 |
| train | train | c2 | 1625 | 4.808 | 49.50584615384616 | 1.1612307692307693 | 16.396923076923077 | 0.37723076923076926 | 0.7378461538461538 | 2.566153846153846 | 7.728615384615384 |
| train | train | c3 | 14058 | 2.9121496656707926 | 36.70614596670935 | 1.1474605206999573 | 11.601081234884052 | 0.1039265898420828 | 0.05178546023616446 | 0.05811637501778347 | 4.810926163038839 |
| train | train | c4 | 9079 | 7.9855710981385615 | 56.864632668796126 | 2.9818261923119285 | 25.416125123912327 | 0.13140213679920695 | 0.07710100231303008 | 0.10695010463707456 | 8.141204978521863 |
| train | validation | c0 | 4684 | 3.4549530315969257 | 40.35866780529462 | 0.9365926558497011 | 13.877668659265584 | 0.15627668659265584 | 0.09222886421861656 | 0.08646456020495304 | 8.496797608881298 |
| train | validation | c1 | 338 | 4.056213017751479 | 44.023668639053255 | 1.3076923076923077 | 16.62130177514793 | 4.508875739644971 | 0.2603550295857988 | 0.20414201183431951 | 8.002958579881657 |
| train | validation | c2 | 367 | 4.940054495912807 | 49.67302452316076 | 1.1607629427792916 | 16.583106267029972 | 0.4223433242506812 | 0.5994550408719346 | 2.683923705722071 | 7.820163487738419 |
| train | validation | c3 | 3549 | 2.9016624401239786 | 36.234714003944774 | 1.1482107635953789 | 11.778529163144547 | 0.11045364891518737 | 0.055790363482671176 | 0.05691744153282615 | 4.815440969287123 |
| train | validation | c4 | 2260 | 8.141592920353983 | 57.17256637168141 | 2.9721238938053096 | 25.3570796460177 | 0.1252212389380531 | 0.07654867256637168 | 0.11814159292035398 | 8.127433628318585 |
| train_validation | train_validation | c0 | 23354 | 3.4932773828894406 | 40.43187462533185 | 0.9286203648197311 | 13.895649567525906 | 0.15123747537895008 | 0.09364562815791727 | 0.08859296052068168 | 8.50089920356256 |
| train_validation | train_validation | c1 | 2004 | 4.827345309381237 | 49.490518962075846 | 1.1591816367265468 | 16.41616766467066 | 0.3842315369261477 | 0.7265469061876247 | 2.5758483033932134 | 7.743512974051896 |
| train_validation | train_validation | c2 | 11230 | 8.033036509349955 | 56.94977738201246 | 2.989492430988424 | 25.468744434550313 | 0.12671415850400713 | 0.07506678539626002 | 0.10926090828138914 | 8.136420302760463 |
| train_validation | train_validation | c3 | 17676 | 2.9098212265218377 | 36.53004073319756 | 1.1479972844534962 | 11.633457795881421 | 0.10449196650825979 | 0.051595383570943655 | 0.057931658746322695 | 4.821283095723015 |
| train_validation | train_validation | c4 | 1728 | 3.8819444444444446 | 42.24363425925926 | 1.2563657407407407 | 16.10821759259259 | 4.69849537037037 | 0.24594907407407407 | 0.2048611111111111 | 7.929976851851852 |

</details>

[Manifest describing both fitting scopes](assets/tables/data_mining/final_dataset_manifest.json)
