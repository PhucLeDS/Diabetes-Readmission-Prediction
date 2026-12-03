# Discretization

[Glossary of fields and measures](glossary.md)

Intervals are fitted on Train and applied to Validation for rule mining.


## Purpose and scope

Discretization converts eight numeric predictors into nominal intervals for Apriori. Cut points are determined using 44,794 Train patients and applied to 11,198 Validation patients. Class labels do not determine cut points. Clustering continues to use the original numeric values.

Domain-based cut points are fixed for length of stay, procedures and the three prior-visit counts. Equal-frequency cut points are learned from Train for laboratory procedures and medications. Optimized binning uses the Train distribution for diagnosis count, with at most ten bins. It stops at six bins on this data.

Intervals include their lower boundary and exclude their upper boundary. Since the observed values are integers, fewer than 2.5 days corresponds to at most two days, and at least 9.5 days corresponds to ten days or more. Bin IDs identify the conditions, while display labels explain the intervals.

For optimized binning, a candidate split requires both resulting groups to contain at least 1% of valid Train values. Among candidates, the algorithm selects the greatest gain using `2 × p_left × p_right`, where each p is the share of all valid Train values for the field. The gain must exceed 0.02. The process stops when no candidate meets the criteria or the maximum number of bins is reached. Class is not used.

Equal-frequency binning places cuts at Train quantiles and removes duplicate or non-interior cuts. Repeated values mean that bins do not necessarily contain identical numbers of patients.

## Results by variable

The cut-point table lists the method, requested and actual bin counts, and boundaries. The bin table gives Train and Validation counts separately.

For `number_inpatient`, cuts of 0.5, 1.5 and 2.5 create groups with zero, one, two and at least three prior inpatient visits. On Validation, 110/147 patients with at least three visits have a recorded readmission (74.83%). The 147 patients in that bin are the denominator. In the rate table, `baseline_rate_pct` uses rows with an observed value for that field and an observed class in the same split.

The tables progress from definitions to bin counts, outcomes and split summaries. Rates describe observed data and provide context for the rule-mining step.


![Validation readmission rates by prior inpatient bin](assets/figures/data_mining/inpatient_bins.png)

Labels show cases over patients in each bin. The group with at least three visits contains 110/147 cases (74.83%).

### Table discretization_cut_points

Eight variables, methods and ordered cut points.

[Download the complete CSV](assets/tables/data_mining/discretization_cut_points.csv)

| feature | strategy | requested_bins | actual_bins | cut_points |
| --- | --- | --- | --- | --- |
| time_in_hospital | domain_based | 4 | 4 | [2.5;5.5;9.5] |
| num_lab_procedures | equal_frequency | 5 | 5 | [27.0;39.0;48.0;60.0] |
| num_procedures | domain_based | 4 | 4 | [0.5;1.5;2.5] |
| num_medications | equal_frequency | 5 | 5 | [9.0;13.0;16.0;21.0] |
| number_outpatient | domain_based | 4 | 4 | [0.5;1.5;2.5] |
| number_emergency | domain_based | 4 | 4 | [0.5;1.5;2.5] |
| number_inpatient | domain_based | 4 | 4 | [0.5;1.5;2.5] |
| number_diagnoses | optimized_bins | 10 | 6 | [4.5;5.5;6.5;7.5;8.5] |

### Table discretization_bin_summary

One row per bin with boundaries, labels and counts in each split.

[Download the complete CSV](assets/tables/data_mining/discretization_bin_summary.csv)

<details>
<summary>Show all 36 rows and 12 columns</summary>

| feature | strategy | requested_bins | actual_bins | cut_points | bin_id | interval | display_name | count_train | share_train_pct | count_validation | share_validation_pct |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| time_in_hospital | domain_based | 4 | 4 | [2.5;5.5;9.5] | bin_0 | [-inf, 2.5) | ≤2 days | 14598 | 32.589186 | 3616 | 32.291481 |
| time_in_hospital | domain_based | 4 | 4 | [2.5;5.5;9.5] | bin_1 | [2.5, 5.5) | 3–5 days | 18087 | 40.378176 | 4654 | 41.560993 |
| time_in_hospital | domain_based | 4 | 4 | [2.5;5.5;9.5] | bin_2 | [5.5, 9.5) | 6–9 days | 8886 | 19.837478 | 2069 | 18.476514 |
| time_in_hospital | domain_based | 4 | 4 | [2.5;5.5;9.5] | bin_3 | [9.5, +inf) | ≥10 days | 3223 | 7.195160 | 859 | 7.671013 |
| num_lab_procedures | equal_frequency | 5 | 5 | [27.0;39.0;48.0;60.0] | bin_0 | [-inf, 27.0) | ≤26 lab procedures | 8846 | 19.748181 | 2298 | 20.521522 |
| num_lab_procedures | equal_frequency | 5 | 5 | [27.0;39.0;48.0;60.0] | bin_1 | [27.0, 39.0) | 27–38 lab procedures | 8230 | 18.372996 | 1947 | 17.387033 |
| num_lab_procedures | equal_frequency | 5 | 5 | [27.0;39.0;48.0;60.0] | bin_2 | [39.0, 48.0) | 39–47 lab procedures | 8889 | 19.844176 | 2156 | 19.253438 |
| num_lab_procedures | equal_frequency | 5 | 5 | [27.0;39.0;48.0;60.0] | bin_3 | [48.0, 60.0) | 48–59 lab procedures | 9601 | 21.433674 | 2396 | 21.396678 |
| num_lab_procedures | equal_frequency | 5 | 5 | [27.0;39.0;48.0;60.0] | bin_4 | [60.0, +inf) | ≥60 lab procedures | 9228 | 20.600973 | 2401 | 21.441329 |
| num_procedures | domain_based | 4 | 4 | [0.5;1.5;2.5] | bin_0 | [-inf, 0.5) | ≤0 procedures | 19613 | 43.784882 | 4933 | 44.052509 |
| num_procedures | domain_based | 4 | 4 | [0.5;1.5;2.5] | bin_1 | [0.5, 1.5) | 1 procedure | 9009 | 20.112069 | 2248 | 20.075013 |
| num_procedures | domain_based | 4 | 4 | [0.5;1.5;2.5] | bin_2 | [1.5, 2.5) | 2 procedures | 5798 | 12.943698 | 1388 | 12.395071 |
| num_procedures | domain_based | 4 | 4 | [0.5;1.5;2.5] | bin_3 | [2.5, +inf) | ≥3 procedures | 10374 | 23.159352 | 2629 | 23.477407 |
| num_medications | equal_frequency | 5 | 5 | [9.0;13.0;16.0;21.0] | bin_0 | [-inf, 9.0) | ≤8 medications | 7741 | 17.281332 | 1850 | 16.520807 |
| num_medications | equal_frequency | 5 | 5 | [9.0;13.0;16.0;21.0] | bin_1 | [9.0, 13.0) | 9–12 medications | 10130 | 22.614636 | 2498 | 22.307555 |
| num_medications | equal_frequency | 5 | 5 | [9.0;13.0;16.0;21.0] | bin_2 | [13.0, 16.0) | 13–15 medications | 7583 | 16.928607 | 2009 | 17.940704 |
| num_medications | equal_frequency | 5 | 5 | [9.0;13.0;16.0;21.0] | bin_3 | [16.0, 21.0) | 16–20 medications | 9428 | 21.047462 | 2409 | 21.512770 |
| num_medications | equal_frequency | 5 | 5 | [9.0;13.0;16.0;21.0] | bin_4 | [21.0, +inf) | ≥21 medications | 9912 | 22.127964 | 2432 | 21.718164 |
| number_outpatient | domain_based | 4 | 4 | [0.5;1.5;2.5] | bin_0 | [-inf, 0.5) | ≤0 outpatient visits | 38948 | 86.949145 | 9718 | 86.783354 |
| number_outpatient | domain_based | 4 | 4 | [0.5;1.5;2.5] | bin_1 | [0.5, 1.5) | 1 outpatient visit | 3074 | 6.862526 | 769 | 6.867298 |
| number_outpatient | domain_based | 4 | 4 | [0.5;1.5;2.5] | bin_2 | [1.5, 2.5) | 2 outpatient visits | 1243 | 2.774925 | 338 | 3.018396 |
| number_outpatient | domain_based | 4 | 4 | [0.5;1.5;2.5] | bin_3 | [2.5, +inf) | ≥3 outpatient visits | 1529 | 3.413404 | 373 | 3.330952 |
| number_emergency | domain_based | 4 | 4 | [0.5;1.5;2.5] | bin_0 | [-inf, 0.5) | ≤0 emergency visits | 41526 | 92.704380 | 10402 | 92.891588 |
| number_emergency | domain_based | 4 | 4 | [0.5;1.5;2.5] | bin_1 | [0.5, 1.5) | 1 emergency visit | 2497 | 5.574407 | 605 | 5.402750 |
| number_emergency | domain_based | 4 | 4 | [0.5;1.5;2.5] | bin_2 | [1.5, 2.5) | 2 emergency visits | 497 | 1.109524 | 117 | 1.044829 |
| number_emergency | domain_based | 4 | 4 | [0.5;1.5;2.5] | bin_3 | [2.5, +inf) | ≥3 emergency visits | 274 | 0.611689 | 74 | 0.660832 |
| number_inpatient | domain_based | 4 | 4 | [0.5;1.5;2.5] | bin_0 | [-inf, 0.5) | ≤0 inpatient visits | 39530 | 88.248426 | 9906 | 88.462225 |
| number_inpatient | domain_based | 4 | 4 | [0.5;1.5;2.5] | bin_1 | [0.5, 1.5) | 1 inpatient visit | 3705 | 8.271197 | 935 | 8.349705 |
| number_inpatient | domain_based | 4 | 4 | [0.5;1.5;2.5] | bin_2 | [1.5, 2.5) | 2 inpatient visits | 995 | 2.221280 | 210 | 1.875335 |
| number_inpatient | domain_based | 4 | 4 | [0.5;1.5;2.5] | bin_3 | [2.5, +inf) | ≥3 inpatient visits | 564 | 1.259097 | 147 | 1.312734 |
| number_diagnoses | optimized_bins | 10 | 6 | [4.5;5.5;6.5;7.5;8.5] | bin_0 | [-inf, 4.5) | ≤4 diagnoses | 5048 | 11.269366 | 1262 | 11.269870 |
| number_diagnoses | optimized_bins | 10 | 6 | [4.5;5.5;6.5;7.5;8.5] | bin_1 | [4.5, 5.5) | 5 diagnoses | 5678 | 12.675805 | 1430 | 12.770138 |
| number_diagnoses | optimized_bins | 10 | 6 | [4.5;5.5;6.5;7.5;8.5] | bin_2 | [5.5, 6.5) | 6 diagnoses | 4907 | 10.954592 | 1202 | 10.734060 |
| number_diagnoses | optimized_bins | 10 | 6 | [4.5;5.5;6.5;7.5;8.5] | bin_3 | [6.5, 7.5) | 7 diagnoses | 4724 | 10.546055 | 1220 | 10.894803 |
| number_diagnoses | optimized_bins | 10 | 6 | [4.5;5.5;6.5;7.5;8.5] | bin_4 | [7.5, 8.5) | 8 diagnoses | 4704 | 10.501406 | 1203 | 10.742990 |
| number_diagnoses | optimized_bins | 10 | 6 | [4.5;5.5;6.5;7.5;8.5] | bin_5 | [8.5, +inf) | ≥9 diagnoses | 19733 | 44.052775 | 4881 | 43.588141 |

</details>

### Table readmission_rates_by_bin

One bin and split per row. count is the bin denominator; positive_count is the number of readmitted patients.

[Download the complete CSV](assets/tables/data_mining/readmission_rates_by_bin.csv)

<details>
<summary>Show all 72 rows and 10 columns</summary>

| feature | bin_id | interval | display_name | split | count | positive_count | positive_rate_pct | share_pct | baseline_rate_pct |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| time_in_hospital | bin_0 | [-inf, 2.5) | ≤2 days | Train | 14598 | 5369 | 36.779011 | 32.589186 | 40.735366 |
| time_in_hospital | bin_1 | [2.5, 5.5) | 3–5 days | Train | 18087 | 7423 | 41.040526 | 40.378176 | 40.735366 |
| time_in_hospital | bin_2 | [5.5, 9.5) | 6–9 days | Train | 8886 | 3963 | 44.598244 | 19.837478 | 40.735366 |
| time_in_hospital | bin_3 | [9.5, +inf) | ≥10 days | Train | 3223 | 1492 | 46.292274 | 7.195160 | 40.735366 |
| time_in_hospital | bin_0 | [-inf, 2.5) | ≤2 days | Validation | 3616 | 1306 | 36.117257 | 32.291481 | 40.739418 |
| time_in_hospital | bin_1 | [2.5, 5.5) | 3–5 days | Validation | 4654 | 1918 | 41.211861 | 41.560993 | 40.739418 |
| time_in_hospital | bin_2 | [5.5, 9.5) | 6–9 days | Validation | 2069 | 957 | 46.254229 | 18.476514 | 40.739418 |
| time_in_hospital | bin_3 | [9.5, +inf) | ≥10 days | Validation | 859 | 381 | 44.353900 | 7.671013 | 40.739418 |
| num_lab_procedures | bin_0 | [-inf, 27.0) | ≤26 lab procedures | Train | 8846 | 3267 | 36.931947 | 19.748181 | 40.735366 |
| num_lab_procedures | bin_1 | [27.0, 39.0) | 27–38 lab procedures | Train | 8230 | 3171 | 38.529769 | 18.372996 | 40.735366 |
| num_lab_procedures | bin_2 | [39.0, 48.0) | 39–47 lab procedures | Train | 8889 | 3623 | 40.758241 | 19.844176 | 40.735366 |
| num_lab_procedures | bin_3 | [48.0, 60.0) | 48–59 lab procedures | Train | 9601 | 3991 | 41.568587 | 21.433674 | 40.735366 |
| num_lab_procedures | bin_4 | [60.0, +inf) | ≥60 lab procedures | Train | 9228 | 4195 | 45.459471 | 20.600973 | 40.735366 |
| num_lab_procedures | bin_0 | [-inf, 27.0) | ≤26 lab procedures | Validation | 2298 | 849 | 36.945170 | 20.521522 | 40.739418 |
| num_lab_procedures | bin_1 | [27.0, 39.0) | 27–38 lab procedures | Validation | 1947 | 759 | 38.983051 | 17.387033 | 40.739418 |
| num_lab_procedures | bin_2 | [39.0, 48.0) | 39–47 lab procedures | Validation | 2156 | 868 | 40.259740 | 19.253438 | 40.739418 |
| num_lab_procedures | bin_3 | [48.0, 60.0) | 48–59 lab procedures | Validation | 2396 | 993 | 41.444073 | 21.396678 | 40.739418 |
| num_lab_procedures | bin_4 | [60.0, +inf) | ≥60 lab procedures | Validation | 2401 | 1093 | 45.522699 | 21.441329 | 40.739418 |
| num_procedures | bin_0 | [-inf, 0.5) | ≤0 procedures | Train | 19613 | 8263 | 42.130220 | 43.784882 | 40.735366 |
| num_procedures | bin_1 | [0.5, 1.5) | 1 procedure | Train | 9009 | 3635 | 40.348540 | 20.112069 | 40.735366 |
| num_procedures | bin_2 | [1.5, 2.5) | 2 procedures | Train | 5798 | 2248 | 38.771990 | 12.943698 | 40.735366 |
| num_procedures | bin_3 | [2.5, +inf) | ≥3 procedures | Train | 10374 | 4101 | 39.531521 | 23.159352 | 40.735366 |
| num_procedures | bin_0 | [-inf, 0.5) | ≤0 procedures | Validation | 4933 | 2133 | 43.239408 | 44.052509 | 40.739418 |
| num_procedures | bin_1 | [0.5, 1.5) | 1 procedure | Validation | 2248 | 880 | 39.145907 | 20.075013 | 40.739418 |
| num_procedures | bin_2 | [1.5, 2.5) | 2 procedures | Validation | 1388 | 565 | 40.706052 | 12.395071 | 40.739418 |
| num_procedures | bin_3 | [2.5, +inf) | ≥3 procedures | Validation | 2629 | 984 | 37.428680 | 23.477407 | 40.739418 |
| num_medications | bin_0 | [-inf, 9.0) | ≤8 medications | Train | 7741 | 2600 | 33.587392 | 17.281332 | 40.735366 |
| num_medications | bin_1 | [9.0, 13.0) | 9–12 medications | Train | 10130 | 4047 | 39.950642 | 22.614636 | 40.735366 |
| num_medications | bin_2 | [13.0, 16.0) | 13–15 medications | Train | 7583 | 3170 | 41.804035 | 16.928607 | 40.735366 |
| num_medications | bin_3 | [16.0, 21.0) | 16–20 medications | Train | 9428 | 4174 | 44.272380 | 21.047462 | 40.735366 |
| num_medications | bin_4 | [21.0, +inf) | ≥21 medications | Train | 9912 | 4256 | 42.937853 | 22.127964 | 40.735366 |
| num_medications | bin_0 | [-inf, 9.0) | ≤8 medications | Validation | 1850 | 632 | 34.162162 | 16.520807 | 40.739418 |
| num_medications | bin_1 | [9.0, 13.0) | 9–12 medications | Validation | 2498 | 970 | 38.831065 | 22.307555 | 40.739418 |
| num_medications | bin_2 | [13.0, 16.0) | 13–15 medications | Validation | 2009 | 848 | 42.210055 | 17.940704 | 40.739418 |
| num_medications | bin_3 | [16.0, 21.0) | 16–20 medications | Validation | 2409 | 1059 | 43.960149 | 21.512770 | 40.739418 |
| num_medications | bin_4 | [21.0, +inf) | ≥21 medications | Validation | 2432 | 1053 | 43.297697 | 21.718164 | 40.739418 |
| number_outpatient | bin_0 | [-inf, 0.5) | ≤0 outpatient visits | Train | 38948 | 15228 | 39.098285 | 86.949145 | 40.735366 |
| number_outpatient | bin_1 | [0.5, 1.5) | 1 outpatient visit | Train | 3074 | 1585 | 51.561483 | 6.862526 | 40.735366 |
| number_outpatient | bin_2 | [1.5, 2.5) | 2 outpatient visits | Train | 1243 | 652 | 52.453741 | 2.774925 | 40.735366 |
| number_outpatient | bin_3 | [2.5, +inf) | ≥3 outpatient visits | Train | 1529 | 782 | 51.144539 | 3.413404 | 40.735366 |
| number_outpatient | bin_0 | [-inf, 0.5) | ≤0 outpatient visits | Validation | 9718 | 3780 | 38.896892 | 86.783354 | 40.739418 |
| number_outpatient | bin_1 | [0.5, 1.5) | 1 outpatient visit | Validation | 769 | 384 | 49.934980 | 6.867298 | 40.739418 |
| number_outpatient | bin_2 | [1.5, 2.5) | 2 outpatient visits | Validation | 338 | 189 | 55.917160 | 3.018396 | 40.739418 |
| number_outpatient | bin_3 | [2.5, +inf) | ≥3 outpatient visits | Validation | 373 | 209 | 56.032172 | 3.330952 | 40.739418 |
| number_emergency | bin_0 | [-inf, 0.5) | ≤0 emergency visits | Train | 41526 | 16399 | 39.490921 | 92.704380 | 40.735366 |
| number_emergency | bin_1 | [0.5, 1.5) | 1 emergency visit | Train | 2497 | 1340 | 53.664397 | 5.574407 | 40.735366 |
| number_emergency | bin_2 | [1.5, 2.5) | 2 emergency visits | Train | 497 | 323 | 64.989940 | 1.109524 | 40.735366 |
| number_emergency | bin_3 | [2.5, +inf) | ≥3 emergency visits | Train | 274 | 185 | 67.518248 | 0.611689 | 40.735366 |
| number_emergency | bin_0 | [-inf, 0.5) | ≤0 emergency visits | Validation | 10402 | 4106 | 39.473178 | 92.891588 | 40.739418 |
| number_emergency | bin_1 | [0.5, 1.5) | 1 emergency visit | Validation | 605 | 339 | 56.033058 | 5.402750 | 40.739418 |
| number_emergency | bin_2 | [1.5, 2.5) | 2 emergency visits | Validation | 117 | 66 | 56.410256 | 1.044829 | 40.739418 |
| number_emergency | bin_3 | [2.5, +inf) | ≥3 emergency visits | Validation | 74 | 51 | 68.918919 | 0.660832 | 40.739418 |
| number_inpatient | bin_0 | [-inf, 0.5) | ≤0 inpatient visits | Train | 39530 | 15080 | 38.148242 | 88.248426 | 40.735366 |
| number_inpatient | bin_1 | [0.5, 1.5) | 1 inpatient visit | Train | 3705 | 2073 | 55.951417 | 8.271197 | 40.735366 |
| number_inpatient | bin_2 | [1.5, 2.5) | 2 inpatient visits | Train | 995 | 659 | 66.231156 | 2.221280 | 40.735366 |
| number_inpatient | bin_3 | [2.5, +inf) | ≥3 inpatient visits | Train | 564 | 435 | 77.127660 | 1.259097 | 40.735366 |
| number_inpatient | bin_0 | [-inf, 0.5) | ≤0 inpatient visits | Validation | 9906 | 3789 | 38.249546 | 88.462225 | 40.739418 |
| number_inpatient | bin_1 | [0.5, 1.5) | 1 inpatient visit | Validation | 935 | 512 | 54.759358 | 8.349705 | 40.739418 |
| number_inpatient | bin_2 | [1.5, 2.5) | 2 inpatient visits | Validation | 210 | 151 | 71.904762 | 1.875335 | 40.739418 |
| number_inpatient | bin_3 | [2.5, +inf) | ≥3 inpatient visits | Validation | 147 | 110 | 74.829932 | 1.312734 | 40.739418 |
| number_diagnoses | bin_0 | [-inf, 4.5) | ≤4 diagnoses | Train | 5048 | 1594 | 31.576862 | 11.269366 | 40.735366 |
| number_diagnoses | bin_1 | [4.5, 5.5) | 5 diagnoses | Train | 5678 | 1799 | 31.683691 | 12.675805 | 40.735366 |
| number_diagnoses | bin_2 | [5.5, 6.5) | 6 diagnoses | Train | 4907 | 1908 | 38.883228 | 10.954592 | 40.735366 |
| number_diagnoses | bin_3 | [6.5, 7.5) | 7 diagnoses | Train | 4724 | 1969 | 41.680779 | 10.546055 | 40.735366 |
| number_diagnoses | bin_4 | [7.5, 8.5) | 8 diagnoses | Train | 4704 | 1961 | 41.687925 | 10.501406 | 40.735366 |
| number_diagnoses | bin_5 | [8.5, +inf) | ≥9 diagnoses | Train | 19733 | 9016 | 45.689961 | 44.052775 | 40.735366 |
| number_diagnoses | bin_0 | [-inf, 4.5) | ≤4 diagnoses | Validation | 1262 | 391 | 30.982567 | 11.269870 | 40.739418 |
| number_diagnoses | bin_1 | [4.5, 5.5) | 5 diagnoses | Validation | 1430 | 434 | 30.349650 | 12.770138 | 40.739418 |
| number_diagnoses | bin_2 | [5.5, 6.5) | 6 diagnoses | Validation | 1202 | 470 | 39.101498 | 10.734060 | 40.739418 |
| number_diagnoses | bin_3 | [6.5, 7.5) | 7 diagnoses | Validation | 1220 | 530 | 43.442623 | 10.894803 | 40.739418 |
| number_diagnoses | bin_4 | [7.5, 8.5) | 8 diagnoses | Validation | 1203 | 533 | 44.305902 | 10.742990 | 40.739418 |
| number_diagnoses | bin_5 | [8.5, +inf) | ≥9 diagnoses | Validation | 4881 | 2204 | 45.154681 | 43.588141 | 40.739418 |

</details>

### Table discretization_split_audit

Rows, attributes and outcome counts for the two discretized splits.

[Download the complete CSV](assets/tables/data_mining/discretization_split_audit.csv)

| split | rows | attributes | positive_label | positive_count | negative_count | missing_class | missing_discretization_values |
| --- | --- | --- | --- | --- | --- | --- | --- |
| Train | 44794 | 33 | readmitted | 18247 | 26547 | 0 | 0 |
| Validation | 11198 | 33 | readmitted | 4562 | 6636 | 0 | 0 |
