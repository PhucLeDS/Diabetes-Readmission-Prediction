# Readmission Analysis

[Glossary of fields and measures](glossary.md)

The scope is the full cohort of 69,990 patients. The analysis examines within-group readmission rates, case coverage and the context of observed differences.

## Comparisons

For a group with n patients and y recorded readmissions, the within-group rate is y/n. The group’s share of all cases is y/28,511. A difference in percentage points subtracts the reference rate, with each rate using its own denominator.

A group is flagged as small when it has fewer than 30 patients or fewer than five patients in either outcome class under the Analysis configuration. Rates with a zero denominator are empty. The results are observational comparisons. Weka comparisons must be recalculated on the same evaluation patients.

## How to read the tables

Column names match the exported CSVs. Depending on the table, a row can describe a patient group, a value or a comparison. Each table is introduced in context. Wide or long tables are collapsed and can be expanded to see every row and column. The complete CSV is linked with each table.

Common fields include `patients` for group size, `readmissions` for recorded cases, `cohort_size` for the full denominator and `cohort_readmissions` for all cohort cases. `percent_of_group` and `readmission_rate_percent` use the stated group as denominator. `coverage_percent` is the group’s share of the cohort. `share_of_readmissions_percent` is the group’s share of all recorded cases. A `difference_pp` field is a difference in percentage points, not a relative percentage change.

Some rates are empty when a denominator is zero or the rate is undefined. Small-cell and small-group fields flag sparse results under the policy used by the table. CSV values retain their original precision; the narrative rounds where appropriate.


## Cohort composition and discharge information

The following comparisons describe all 69,990 patients, including those assigned to Test. There are 28,511 recorded readmissions (40.74%) and 41,479 patients in the negative class. Exact follow-up time and the availability time of every predictor are not fully established by the source.

Among 3,252 patients with an unclear discharge description, 1,136 have a recorded readmission (34.93%). Among 66,738 with a clear description, 27,375 have a recorded readmission (41.02%). Restricting the calculation to the latter group raises the full-cohort rate by 0.28 percentage points.

The Cleaned and Eligible stages in the composition table count encounters. The Cohort stage counts one patient per row. For example, the 80–89 age band contributes 17,197/101,766 Cleaned encounters, 16,434/99,343 Eligible encounters and 11,110/69,990 patients in the cohort.

### Table cohort_stage_composition

Age and discharge composition by stage. The unit column distinguishes encounters from patients.

[Download the complete CSV](assets/tables/analysis/cohort_stage_composition.csv)

<details>
<summary>Show all 104 rows and 8 columns</summary>

| stage | unit | attribute | level | description | count | stage_total | percent_of_stage |
| --- | --- | --- | --- | --- | --- | --- | --- |
| cleaned | encounters | age | [0-10) | — | 161 | 101766 | 0.15820608061631586 |
| cleaned | encounters | age | [10-20) | — | 691 | 101766 | 0.6790087062476662 |
| cleaned | encounters | age | [20-30) | — | 1657 | 101766 | 1.6282451899455614 |
| cleaned | encounters | age | [30-40) | — | 3775 | 101766 | 3.7094903995440522 |
| cleaned | encounters | age | [40-50) | — | 9685 | 101766 | 9.516930998565336 |
| cleaned | encounters | age | [50-60) | — | 17256 | 101766 | 16.956547373386 |
| cleaned | encounters | age | [60-70) | — | 22483 | 101766 | 22.092840437867263 |
| cleaned | encounters | age | [70-80) | — | 26068 | 101766 | 25.615628009354793 |
| cleaned | encounters | age | [80-90) | — | 17197 | 101766 | 16.898571232042137 |
| cleaned | encounters | age | [90-100) | — | 2793 | 101766 | 2.744531572430871 |
| cleaned | encounters | discharge_disposition_id | 1 | Discharged to home | 60234 | 101766 | 59.18872707977124 |
| cleaned | encounters | discharge_disposition_id | 10 | Neonate discharged to another hospital for neonatal aftercare | 6 | 101766 | 0.005895878780732268 |
| cleaned | encounters | discharge_disposition_id | 11 | Expired | 1642 | 101766 | 1.6135054929937307 |
| cleaned | encounters | discharge_disposition_id | 12 | Still patient or expected to return for outpatient services | 3 | 101766 | 0.002947939390366134 |
| cleaned | encounters | discharge_disposition_id | 13 | Hospice / home | 399 | 101766 | 0.39207593891869585 |
| cleaned | encounters | discharge_disposition_id | 14 | Hospice / medical facility | 372 | 101766 | 0.3655444844054006 |
| cleaned | encounters | discharge_disposition_id | 15 | Discharged/transferred within this institution to Medicare approved swing bed | 63 | 101766 | 0.06190672719768882 |
| cleaned | encounters | discharge_disposition_id | 16 | Discharged/transferred/referred another institution for outpatient services | 11 | 101766 | 0.010809111098009158 |
| cleaned | encounters | discharge_disposition_id | 17 | Discharged/transferred/referred to this institution for outpatient services | 14 | 101766 | 0.013757050488375293 |
| cleaned | encounters | discharge_disposition_id | 18 | NULL | 3691 | 101766 | 3.6269480966138 |
| cleaned | encounters | discharge_disposition_id | 19 | Expired at home. Medicaid only, hospice. | 8 | 101766 | 0.007861171707643024 |
| cleaned | encounters | discharge_disposition_id | 2 | Discharged/transferred to another short term hospital | 2128 | 101766 | 2.0910716742330444 |
| cleaned | encounters | discharge_disposition_id | 20 | Expired in a medical facility. Medicaid only, hospice. | 2 | 101766 | 0.001965292926910756 |
| cleaned | encounters | discharge_disposition_id | 22 | Discharged/transferred to another rehab fac including rehab units of a hospital . | 1993 | 101766 | 1.9584144016665683 |
| cleaned | encounters | discharge_disposition_id | 23 | Discharged/transferred to a long term care hospital. | 412 | 101766 | 0.40485034294361577 |
| cleaned | encounters | discharge_disposition_id | 24 | Discharged/transferred to a nursing facility certified under Medicaid but not certified under Medicare. | 48 | 101766 | 0.047167030245858145 |
| cleaned | encounters | discharge_disposition_id | 25 | Not Mapped | 989 | 101766 | 0.9718373523573689 |
| cleaned | encounters | discharge_disposition_id | 27 | Discharged/transferred to a federal health care facility. | 5 | 101766 | 0.0049132323172768905 |
| cleaned | encounters | discharge_disposition_id | 28 | Discharged/transferred/referred to a psychiatric hospital of psychiatric distinct part unit of a hospital | 139 | 101766 | 0.13658785842029755 |
| cleaned | encounters | discharge_disposition_id | 3 | Discharged/transferred to SNF | 13954 | 101766 | 13.711848751056346 |
| cleaned | encounters | discharge_disposition_id | 4 | Discharged/transferred to ICF | 815 | 101766 | 0.8008568677161331 |
| cleaned | encounters | discharge_disposition_id | 5 | Discharged/transferred to another type of inpatient care institution | 1184 | 101766 | 1.1634534127311675 |
| cleaned | encounters | discharge_disposition_id | 6 | Discharged/transferred to home with home health service | 12902 | 101766 | 12.678104671501288 |
| cleaned | encounters | discharge_disposition_id | 7 | Left AMA | 623 | 101766 | 0.6121887467327005 |
| cleaned | encounters | discharge_disposition_id | 8 | Discharged/transferred to home under care of Home IV provider | 108 | 101766 | 0.10612581805318083 |
| cleaned | encounters | discharge_disposition_id | 9 | Admitted as an inpatient to this hospital | 21 | 101766 | 0.020635575732562937 |
| cleaned | encounters | discharge_status | clear_description | — | 97086 | 101766 | 95.40121455102883 |
| cleaned | encounters | discharge_status | unclear_description | — | 4680 | 101766 | 4.598785448971169 |
| eligible | encounters | age | [0-10) | — | 160 | 99343 | 0.16105815205902782 |
| eligible | encounters | age | [10-20) | — | 690 | 99343 | 0.6945632807545574 |
| eligible | encounters | age | [20-30) | — | 1649 | 99343 | 1.6599055796583555 |
| eligible | encounters | age | [30-40) | — | 3764 | 99343 | 3.7888930271886294 |
| eligible | encounters | age | [40-50) | — | 9607 | 99343 | 9.670535417694252 |
| eligible | encounters | age | [50-60) | — | 17060 | 99343 | 17.17282546329384 |
| eligible | encounters | age | [60-70) | — | 22059 | 99343 | 22.20488610168809 |
| eligible | encounters | age | [70-80) | — | 25331 | 99343 | 25.49852531129521 |
| eligible | encounters | age | [80-90) | — | 16434 | 99343 | 16.542685443362895 |
| eligible | encounters | age | [90-100) | — | 2589 | 99343 | 2.6061222230051437 |
| eligible | encounters | discharge_disposition_id | 1 | Discharged to home | 60234 | 99343 | 60.63235456952176 |
| eligible | encounters | discharge_disposition_id | 10 | Neonate discharged to another hospital for neonatal aftercare | 6 | 99343 | 0.006039680702213543 |
| eligible | encounters | discharge_disposition_id | 12 | Still patient or expected to return for outpatient services | 3 | 99343 | 0.0030198403511067715 |
| eligible | encounters | discharge_disposition_id | 15 | Discharged/transferred within this institution to Medicare approved swing bed | 63 | 99343 | 0.06341664737324221 |
| eligible | encounters | discharge_disposition_id | 16 | Discharged/transferred/referred another institution for outpatient services | 11 | 99343 | 0.011072747954058161 |
| eligible | encounters | discharge_disposition_id | 17 | Discharged/transferred/referred to this institution for outpatient services | 14 | 99343 | 0.014092588305164933 |
| eligible | encounters | discharge_disposition_id | 18 | NULL | 3691 | 99343 | 3.715410245311698 |
| eligible | encounters | discharge_disposition_id | 2 | Discharged/transferred to another short term hospital | 2128 | 99343 | 2.14207342238507 |
| eligible | encounters | discharge_disposition_id | 22 | Discharged/transferred to another rehab fac including rehab units of a hospital . | 1993 | 99343 | 2.006180606585265 |
| eligible | encounters | discharge_disposition_id | 23 | Discharged/transferred to a long term care hospital. | 412 | 99343 | 0.4147247415519966 |
| eligible | encounters | discharge_disposition_id | 24 | Discharged/transferred to a nursing facility certified under Medicaid but not certified under Medicare. | 48 | 99343 | 0.04831744561770834 |
| eligible | encounters | discharge_disposition_id | 25 | Not Mapped | 989 | 99343 | 0.9955407024148657 |
| eligible | encounters | discharge_disposition_id | 27 | Discharged/transferred to a federal health care facility. | 5 | 99343 | 0.005033067251844619 |
| eligible | encounters | discharge_disposition_id | 28 | Discharged/transferred/referred to a psychiatric hospital of psychiatric distinct part unit of a hospital | 139 | 99343 | 0.1399192696012804 |
| eligible | encounters | discharge_disposition_id | 3 | Discharged/transferred to SNF | 13954 | 99343 | 14.046284086447963 |
| eligible | encounters | discharge_disposition_id | 4 | Discharged/transferred to ICF | 815 | 99343 | 0.8203899620506729 |
| eligible | encounters | discharge_disposition_id | 5 | Discharged/transferred to another type of inpatient care institution | 1184 | 99343 | 1.1918303252368059 |
| eligible | encounters | discharge_disposition_id | 6 | Discharged/transferred to home with home health service | 12902 | 99343 | 12.987326736659854 |
| eligible | encounters | discharge_disposition_id | 7 | Left AMA | 623 | 99343 | 0.6271201795798396 |
| eligible | encounters | discharge_disposition_id | 8 | Discharged/transferred to home under care of Home IV provider | 108 | 99343 | 0.10871425263984377 |
| eligible | encounters | discharge_disposition_id | 9 | Admitted as an inpatient to this hospital | 21 | 99343 | 0.0211388824577474 |
| eligible | encounters | discharge_status | clear_description | — | 94663 | 99343 | 95.28904905227344 |
| eligible | encounters | discharge_status | unclear_description | — | 4680 | 99343 | 4.710950947726563 |
| cohort | patients | age | [0-10) | — | 153 | 69990 | 0.2186026575225032 |
| cohort | patients | age | [10-20) | — | 534 | 69990 | 0.7629661380197171 |
| cohort | patients | age | [20-30) | — | 1121 | 69990 | 1.6016573796256608 |
| cohort | patients | age | [30-40) | — | 2692 | 69990 | 3.846263751964566 |
| cohort | patients | age | [40-50) | — | 6828 | 69990 | 9.755679382768967 |
| cohort | patients | age | [50-60) | — | 12351 | 69990 | 17.646806686669525 |
| cohort | patients | age | [60-70) | — | 15689 | 69990 | 22.416059437062437 |
| cohort | patients | age | [70-80) | — | 17751 | 69990 | 25.362194599228463 |
| cohort | patients | age | [80-90) | — | 11110 | 69990 | 15.873696242320332 |
| cohort | patients | age | [90-100) | — | 1761 | 69990 | 2.516073724817831 |
| cohort | patients | discharge_disposition_id | 1 | Discharged to home | 44322 | 69990 | 63.326189455636516 |
| cohort | patients | discharge_disposition_id | 10 | Neonate discharged to another hospital for neonatal aftercare | 6 | 69990 | 0.008572653236176597 |
| cohort | patients | discharge_disposition_id | 12 | Still patient or expected to return for outpatient services | 2 | 69990 | 0.002857551078725532 |
| cohort | patients | discharge_disposition_id | 15 | Discharged/transferred within this institution to Medicare approved swing bed | 40 | 69990 | 0.057151021574510644 |
| cohort | patients | discharge_disposition_id | 16 | Discharged/transferred/referred another institution for outpatient services | 3 | 69990 | 0.0042863266180882984 |
| cohort | patients | discharge_disposition_id | 17 | Discharged/transferred/referred to this institution for outpatient services | 8 | 69990 | 0.011430204314902128 |
| cohort | patients | discharge_disposition_id | 18 | NULL | 2474 | 69990 | 3.5347906843834833 |
| cohort | patients | discharge_disposition_id | 2 | Discharged/transferred to another short term hospital | 1541 | 69990 | 2.2017431061580224 |
| cohort | patients | discharge_disposition_id | 22 | Discharged/transferred to another rehab fac including rehab units of a hospital . | 1411 | 69990 | 2.016002286040863 |
| cohort | patients | discharge_disposition_id | 23 | Discharged/transferred to a long term care hospital. | 260 | 69990 | 0.3714816402343192 |
| cohort | patients | discharge_disposition_id | 24 | Discharged/transferred to a nursing facility certified under Medicaid but not certified under Medicare. | 25 | 69990 | 0.03571938848406915 |
| cohort | patients | discharge_disposition_id | 25 | Not Mapped | 778 | 69990 | 1.111587369624232 |
| cohort | patients | discharge_disposition_id | 27 | Discharged/transferred to a federal health care facility. | 3 | 69990 | 0.0042863266180882984 |
| cohort | patients | discharge_disposition_id | 28 | Discharged/transferred/referred to a psychiatric hospital of psychiatric distinct part unit of a hospital | 90 | 69990 | 0.12858979854264896 |
| cohort | patients | discharge_disposition_id | 3 | Discharged/transferred to SNF | 8790 | 69990 | 12.558936990998713 |
| cohort | patients | discharge_disposition_id | 4 | Discharged/transferred to ICF | 542 | 69990 | 0.7743963423346192 |
| cohort | patients | discharge_disposition_id | 5 | Discharged/transferred to another type of inpatient care institution | 913 | 69990 | 1.3044720674382055 |
| cohort | patients | discharge_disposition_id | 6 | Discharged/transferred to home with home health service | 8291 | 69990 | 11.845977996856695 |
| cohort | patients | discharge_disposition_id | 7 | Left AMA | 409 | 69990 | 0.5843691955993714 |
| cohort | patients | discharge_disposition_id | 8 | Discharged/transferred to home under care of Home IV provider | 73 | 69990 | 0.10430061437348193 |
| cohort | patients | discharge_disposition_id | 9 | Admitted as an inpatient to this hospital | 9 | 69990 | 0.012858979854264894 |
| cohort | patients | discharge_status | clear_description | — | 66738 | 69990 | 95.35362194599229 |
| cohort | patients | discharge_status | unclear_description | — | 3252 | 69990 | 4.646378054007715 |

</details>

### Table discharge_status_sensitivity

Patients, recorded readmissions and rates by clarity of discharge description, with a full-cohort row.

[Download the complete CSV](assets/tables/analysis/discharge_status_sensitivity.csv)

<details>
<summary>Show all 3 rows and 14 columns</summary>

| discharge_status | patients | readmissions | no_recorded_readmission | cohort_size | cohort_readmissions | coverage_percent | readmission_rate_percent | share_of_readmissions_percent | small_group | reference_rate_percent | reference_small_group | reference_group | readmission_rate_difference_pp |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| all_patients | 69990 | 28511 | 41479 | 69990 | 28511 | 100.0 | 40.735819402771824 | 100.0 | False | 41.01861008720669 | False | clear_description | -0.28279068443486466 |
| clear_description | 66738 | 27375 | 39363 | 69990 | 28511 | 95.35362194599229 | 41.01861008720669 | 96.01557293676125 | False | 41.01861008720669 | False | clear_description | 0.0 |
| unclear_description | 3252 | 1136 | 2116 | 69990 | 28511 | 4.646378054007715 | 34.932349323493234 | 3.98442706323875 | False | 41.01861008720669 | False | clear_description | -6.0862607637134545 |

</details>

## Prior service use and admission context

Among patients with at least one recorded prior service visit, 9,849/18,206 have a recorded readmission (54.10%). Among those with zero recorded visits, 18,662/51,784 have a recorded readmission (36.04%). The latter group contributes 65.46% of all 28,511 cases, so within-group rate and case coverage must be read together.

An alert for any recorded prior visit produces 18,206 alerts, including 9,849 true positives and 8,357 false positives. It misses 18,662 cases, giving a full-cohort recall of 34.54%. For prior inpatient visits alone, rates are 23,569/61,795 at zero, 3,238/5,798 at one and 1,704/2,397 at two or more.

The overall gap of 18.06 percentage points between history groups remains positive within the three most common admission types. It is 18.01 points for Emergency, 20.76 for Urgent and 17.10 for Elective. Together they cover 62,070/69,990 patients. Within stays of 1–3, 4–7 and 8–14 days, the gaps are 18.08, 18.15 and 17.06 points.

A prior inpatient condition matches 4,942 cases among 8,195 patients. Adding a stay of 8–14 days leaves 959 cases among 1,578 patients. Confidence rises by 0.47 percentage points while the number of matched cases falls by 3,983.

### Table prior_visit_summary

Prior-history groups with patients, cases, within-group rates and shares of all cases.

[Download the complete CSV](assets/tables/analysis/prior_visit_summary.csv)

<details>
<summary>Show all 2 rows and 10 columns</summary>

| history_group | patients | readmissions | no_recorded_readmission | cohort_size | cohort_readmissions | coverage_percent | readmission_rate_percent | share_of_readmissions_percent | small_group |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| no_recorded_prior_visits | 51784 | 18662 | 33122 | 69990 | 28511 | 73.98771253036148 | 36.038158504557394 | 65.45543825190278 | False |
| any_recorded_prior_visit | 18206 | 9849 | 8357 | 69990 | 28511 | 26.01228746963852 | 54.09755025815665 | 34.54456174809722 | False |

</details>

### Table history_rule_confusion_matrix

Alerts, true positives, false positives, false negatives and true negatives for the fixed history alert.

[Download the complete CSV](assets/tables/analysis/history_rule_confusion_matrix.csv)

<details>
<summary>Show all 1 rows and 11 columns</summary>

| cohort_size | evaluated_patients | unknown_history_patients | unknown_history_readmissions | alerts | true_positives | false_positives | false_negatives | true_negatives | precision_percent | recall_percent |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 69990 | 69990 | 0 | 0 | 18206 | 9849 | 8357 | 18662 | 33122 | 54.09755025815665 | 34.54456174809722 |

</details>

### Table prior_inpatient_levels

Outcomes for zero, one and two or more prior inpatient visits.

[Download the complete CSV](assets/tables/analysis/prior_inpatient_levels.csv)

<details>
<summary>Show all 3 rows and 10 columns</summary>

| inpatient_level | patients | readmissions | no_recorded_readmission | cohort_size | cohort_readmissions | coverage_percent | readmission_rate_percent | share_of_readmissions_percent | small_group |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 0 | 61795 | 23569 | 38226 | 69990 | 28511 | 88.29118445492213 | 38.14062626426086 | 82.66633930763565 | False |
| 1 | 5798 | 3238 | 2560 | 69990 | 28511 | 8.284040577225317 | 55.84684373922042 | 11.357020097506226 | False |
| 2+ | 2397 | 1704 | 693 | 69990 | 28511 | 3.4247749678525503 | 71.08886107634544 | 5.976640594858125 | False |

</details>

### Table prior_service_count_outcomes

Outcomes by recorded prior visit count. Values in the tail can have few patients.

[Download the complete CSV](assets/tables/analysis/prior_service_count_outcomes.csv)

<details>
<summary>Show all 64 rows and 15 columns</summary>

| visit_count | patients | readmissions | no_recorded_readmission | cohort_size | cohort_readmissions | coverage_percent | readmission_rate_percent | share_of_readmissions_percent | small_group | reference_rate_percent | reference_small_group | reference_group | readmission_rate_difference_pp | service |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 0 | 60868 | 23795 | 37073 | 69990 | 28511 | 86.96670952993284 | 39.09279095748176 | 83.45901581845604 | False | 39.09279095748176 | False | 0 | 0.0 | number_outpatient |
| 1 | 4780 | 2437 | 2343 | 69990 | 28511 | 6.829547078154022 | 50.98326359832636 | 8.54757812774017 | False | 39.09279095748176 | False | 0 | 11.8904726408446 | number_outpatient |
| 2 | 1982 | 1050 | 932 | 69990 | 28511 | 2.8318331190170025 | 52.976791120080726 | 3.682789098944267 | False | 39.09279095748176 | False | 0 | 13.884000162598966 | number_outpatient |
| 3 | 1096 | 546 | 550 | 69990 | 28511 | 1.5659379911415916 | 49.81751824817518 | 1.915050331451019 | False | 39.09279095748176 | False | 0 | 10.724727290693423 | number_outpatient |
| 4 | 574 | 299 | 275 | 69990 | 28511 | 0.8201171595942277 | 52.09059233449477 | 1.0487180386517485 | False | 39.09279095748176 | False | 0 | 12.997801377013012 | number_outpatient |
| 5 | 279 | 153 | 126 | 69990 | 28511 | 0.39862837548221175 | 54.83870967741935 | 0.5366349829890218 | False | 39.09279095748176 | False | 0 | 15.745918719937592 | number_outpatient |
| 6 | 122 | 67 | 55 | 69990 | 28511 | 0.17431061580225746 | 54.91803278688525 | 0.23499701869453896 | False | 39.09279095748176 | False | 0 | 15.825241829403488 | number_outpatient |
| 7 | 72 | 44 | 28 | 69990 | 28511 | 0.10287183883411916 | 61.111111111111114 | 0.15432640033671213 | False | 39.09279095748176 | False | 0 | 22.018320153629354 | number_outpatient |
| 8 | 56 | 23 | 33 | 69990 | 28511 | 0.0800114302043149 | 41.07142857142857 | 0.08067061835782681 | False | 39.09279095748176 | False | 0 | 1.978637613946809 | number_outpatient |
| 9 | 36 | 17 | 19 | 69990 | 28511 | 0.05143591941705958 | 47.22222222222222 | 0.05962610922100242 | False | 39.09279095748176 | False | 0 | 8.129431264740461 | number_outpatient |
| 10 | 28 | 21 | 7 | 69990 | 28511 | 0.04000571510215745 | 75.0 | 0.07365578197888534 | True | 39.09279095748176 | False | 0 | 35.90720904251824 | number_outpatient |
| 11 | 18 | 8 | 10 | 69990 | 28511 | 0.02571795970852979 | 44.44444444444444 | 0.028059345515765846 | True | 39.09279095748176 | False | 0 | 5.351653486962682 | number_outpatient |
| 12 | 13 | 7 | 6 | 69990 | 28511 | 0.01857408201171596 | 53.84615384615385 | 0.024551927326295114 | True | 39.09279095748176 | False | 0 | 14.753362888672086 | number_outpatient |
| 13 | 13 | 7 | 6 | 69990 | 28511 | 0.01857408201171596 | 53.84615384615385 | 0.024551927326295114 | True | 39.09279095748176 | False | 0 | 14.753362888672086 | number_outpatient |
| 14 | 10 | 8 | 2 | 69990 | 28511 | 0.014287755393627661 | 80.0 | 0.028059345515765846 | True | 39.09279095748176 | False | 0 | 40.90720904251824 | number_outpatient |
| 15 | 10 | 7 | 3 | 69990 | 28511 | 0.014287755393627661 | 70.0 | 0.024551927326295114 | True | 39.09279095748176 | False | 0 | 30.90720904251824 | number_outpatient |
| 16 | 7 | 4 | 3 | 69990 | 28511 | 0.010001428775539363 | 57.142857142857146 | 0.014029672757882923 | True | 39.09279095748176 | False | 0 | 18.050066185375385 | number_outpatient |
| 17 | 4 | 2 | 2 | 69990 | 28511 | 0.005715102157451064 | 50.0 | 0.0070148363789414615 | True | 39.09279095748176 | False | 0 | 10.90720904251824 | number_outpatient |
| 18 | 2 | 1 | 1 | 69990 | 28511 | 0.002857551078725532 | 50.0 | 0.0035074181894707308 | True | 39.09279095748176 | False | 0 | 10.90720904251824 | number_outpatient |
| 19 | 1 | 1 | 0 | 69990 | 28511 | 0.001428775539362766 | 100.0 | 0.0035074181894707308 | True | 39.09279095748176 | False | 0 | 60.90720904251824 | number_outpatient |
| 20 | 3 | 2 | 1 | 69990 | 28511 | 0.0042863266180882984 | 66.66666666666667 | 0.0070148363789414615 | True | 39.09279095748176 | False | 0 | 27.57387570918491 | number_outpatient |
| 21 | 1 | 1 | 0 | 69990 | 28511 | 0.001428775539362766 | 100.0 | 0.0035074181894707308 | True | 39.09279095748176 | False | 0 | 60.90720904251824 | number_outpatient |
| 22 | 2 | 2 | 0 | 69990 | 28511 | 0.002857551078725532 | 100.0 | 0.0070148363789414615 | True | 39.09279095748176 | False | 0 | 60.90720904251824 | number_outpatient |
| 23 | 1 | 1 | 0 | 69990 | 28511 | 0.001428775539362766 | 100.0 | 0.0035074181894707308 | True | 39.09279095748176 | False | 0 | 60.90720904251824 | number_outpatient |
| 24 | 2 | 1 | 1 | 69990 | 28511 | 0.002857551078725532 | 50.0 | 0.0035074181894707308 | True | 39.09279095748176 | False | 0 | 10.90720904251824 | number_outpatient |
| 25 | 1 | 1 | 0 | 69990 | 28511 | 0.001428775539362766 | 100.0 | 0.0035074181894707308 | True | 39.09279095748176 | False | 0 | 60.90720904251824 | number_outpatient |
| 26 | 1 | 0 | 1 | 69990 | 28511 | 0.001428775539362766 | 0.0 | 0.0 | True | 39.09279095748176 | False | 0 | -39.09279095748176 | number_outpatient |
| 27 | 2 | 2 | 0 | 69990 | 28511 | 0.002857551078725532 | 100.0 | 0.0070148363789414615 | True | 39.09279095748176 | False | 0 | 60.90720904251824 | number_outpatient |
| 29 | 1 | 1 | 0 | 69990 | 28511 | 0.001428775539362766 | 100.0 | 0.0035074181894707308 | True | 39.09279095748176 | False | 0 | 60.90720904251824 | number_outpatient |
| 33 | 2 | 2 | 0 | 69990 | 28511 | 0.002857551078725532 | 100.0 | 0.0070148363789414615 | True | 39.09279095748176 | False | 0 | 60.90720904251824 | number_outpatient |
| 35 | 1 | 0 | 1 | 69990 | 28511 | 0.001428775539362766 | 0.0 | 0.0 | True | 39.09279095748176 | False | 0 | -39.09279095748176 | number_outpatient |
| 36 | 1 | 0 | 1 | 69990 | 28511 | 0.001428775539362766 | 0.0 | 0.0 | True | 39.09279095748176 | False | 0 | -39.09279095748176 | number_outpatient |
| 42 | 1 | 1 | 0 | 69990 | 28511 | 0.001428775539362766 | 100.0 | 0.0035074181894707308 | True | 39.09279095748176 | False | 0 | 60.90720904251824 | number_outpatient |
| 0 | 64889 | 25633 | 39256 | 69990 | 28511 | 92.71181597371053 | 39.50284331704911 | 89.90565045070323 | False | 39.50284331704911 | False | 0 | 0.0 | number_emergency |
| 1 | 3883 | 2088 | 1795 | 69990 | 28511 | 5.547935419345621 | 53.77285603914499 | 7.323489179614885 | False | 39.50284331704911 | False | 0 | 14.270012722095878 | number_emergency |
| 2 | 789 | 497 | 292 | 69990 | 28511 | 1.1273039005572225 | 62.99112801013942 | 1.743186840166953 | False | 39.50284331704911 | False | 0 | 23.488284693090307 | number_emergency |
| 3 | 242 | 154 | 88 | 69990 | 28511 | 0.3457636805257894 | 63.63636363636363 | 0.5401424011784925 | False | 39.50284331704911 | False | 0 | 24.13352031931452 | number_emergency |
| 4 | 95 | 72 | 23 | 69990 | 28511 | 0.13573367623946278 | 75.78947368421052 | 0.2525341096418926 | False | 39.50284331704911 | False | 0 | 36.28663036716141 | number_emergency |
| 5 | 32 | 22 | 10 | 69990 | 28511 | 0.04572081725960851 | 68.75 | 0.07716320016835607 | False | 39.50284331704911 | False | 0 | 29.247156682950887 | number_emergency |
| 6 | 26 | 19 | 7 | 69990 | 28511 | 0.03714816402343192 | 73.07692307692308 | 0.06664094559994388 | True | 39.50284331704911 | False | 0 | 33.57407975987397 | number_emergency |
| 7 | 8 | 7 | 1 | 69990 | 28511 | 0.011430204314902128 | 87.5 | 0.024551927326295114 | True | 39.50284331704911 | False | 0 | 47.99715668295089 | number_emergency |
| 8 | 9 | 6 | 3 | 69990 | 28511 | 0.012858979854264894 | 66.66666666666667 | 0.021044509136824385 | True | 39.50284331704911 | False | 0 | 27.16382334961756 | number_emergency |
| 9 | 4 | 4 | 0 | 69990 | 28511 | 0.005715102157451064 | 100.0 | 0.014029672757882923 | True | 39.50284331704911 | False | 0 | 60.49715668295089 | number_emergency |
| 10 | 5 | 5 | 0 | 69990 | 28511 | 0.0071438776968138305 | 100.0 | 0.017537090947353652 | True | 39.50284331704911 | False | 0 | 60.49715668295089 | number_emergency |
| 11 | 2 | 2 | 0 | 69990 | 28511 | 0.002857551078725532 | 100.0 | 0.0070148363789414615 | True | 39.50284331704911 | False | 0 | 60.49715668295089 | number_emergency |
| 13 | 1 | 1 | 0 | 69990 | 28511 | 0.001428775539362766 | 100.0 | 0.0035074181894707308 | True | 39.50284331704911 | False | 0 | 60.49715668295089 | number_emergency |
| 16 | 1 | 0 | 1 | 69990 | 28511 | 0.001428775539362766 | 0.0 | 0.0 | True | 39.50284331704911 | False | 0 | -39.50284331704911 | number_emergency |
| 20 | 1 | 0 | 1 | 69990 | 28511 | 0.001428775539362766 | 0.0 | 0.0 | True | 39.50284331704911 | False | 0 | -39.50284331704911 | number_emergency |
| 25 | 1 | 0 | 1 | 69990 | 28511 | 0.001428775539362766 | 0.0 | 0.0 | True | 39.50284331704911 | False | 0 | -39.50284331704911 | number_emergency |
| 37 | 1 | 0 | 1 | 69990 | 28511 | 0.001428775539362766 | 0.0 | 0.0 | True | 39.50284331704911 | False | 0 | -39.50284331704911 | number_emergency |
| 42 | 1 | 1 | 0 | 69990 | 28511 | 0.001428775539362766 | 100.0 | 0.0035074181894707308 | True | 39.50284331704911 | False | 0 | 60.49715668295089 | number_emergency |
| 0 | 61795 | 23569 | 38226 | 69990 | 28511 | 88.29118445492213 | 38.14062626426086 | 82.66633930763565 | False | 38.14062626426086 | False | 0 | 0.0 | number_inpatient |
| 1 | 5798 | 3238 | 2560 | 69990 | 28511 | 8.284040577225317 | 55.84684373922042 | 11.357020097506226 | False | 38.14062626426086 | False | 0 | 17.70621747495956 | number_inpatient |
| 2 | 1501 | 1011 | 490 | 69990 | 28511 | 2.144592084583512 | 67.35509660226516 | 3.5459997895549087 | False | 38.14062626426086 | False | 0 | 29.214470338004304 | number_inpatient |
| 3 | 463 | 343 | 120 | 69990 | 28511 | 0.6615230747249607 | 74.08207343412526 | 1.2030444389884607 | False | 38.14062626426086 | False | 0 | 35.941447169864404 | number_inpatient |
| 4 | 228 | 178 | 50 | 69990 | 28511 | 0.32576082297471065 | 78.0701754385965 | 0.62432043772579 | False | 38.14062626426086 | False | 0 | 39.929549174335634 | number_inpatient |
| 5 | 102 | 81 | 21 | 69990 | 28511 | 0.14573510501500214 | 79.41176470588235 | 0.2841008733471292 | False | 38.14062626426086 | False | 0 | 41.27113844162149 | number_inpatient |
| 6 | 55 | 49 | 6 | 69990 | 28511 | 0.07858265466495214 | 89.0909090909091 | 0.1718634912840658 | False | 38.14062626426086 | False | 0 | 50.950282826648234 | number_inpatient |
| 7 | 19 | 17 | 2 | 69990 | 28511 | 0.027146735247892555 | 89.47368421052632 | 0.05962610922100242 | True | 38.14062626426086 | False | 0 | 51.333057946265455 | number_inpatient |
| 8 | 13 | 11 | 2 | 69990 | 28511 | 0.01857408201171596 | 84.61538461538461 | 0.03858160008417803 | True | 38.14062626426086 | False | 0 | 46.474758351123754 | number_inpatient |
| 9 | 7 | 6 | 1 | 69990 | 28511 | 0.010001428775539363 | 85.71428571428571 | 0.021044509136824385 | True | 38.14062626426086 | False | 0 | 47.57365945002485 | number_inpatient |
| 10 | 5 | 4 | 1 | 69990 | 28511 | 0.0071438776968138305 | 80.0 | 0.014029672757882923 | True | 38.14062626426086 | False | 0 | 41.85937373573914 | number_inpatient |
| 11 | 2 | 2 | 0 | 69990 | 28511 | 0.002857551078725532 | 100.0 | 0.0070148363789414615 | True | 38.14062626426086 | False | 0 | 61.85937373573914 | number_inpatient |
| 12 | 2 | 2 | 0 | 69990 | 28511 | 0.002857551078725532 | 100.0 | 0.0070148363789414615 | True | 38.14062626426086 | False | 0 | 61.85937373573914 | number_inpatient |

</details>

### Table prior_visit_combinations

Eight combinations of outpatient, emergency and inpatient history. Patients with complete histories belong to one combination.

[Download the complete CSV](assets/tables/analysis/prior_visit_combinations.csv)

<details>
<summary>Show all 8 rows and 12 columns</summary>

| prior_outpatient | prior_emergency | prior_inpatient | patients | readmissions | no_recorded_readmission | cohort_size | cohort_readmissions | coverage_percent | readmission_rate_percent | share_of_readmissions_percent | small_group |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| no | no | no | 51784 | 18662 | 33122 | 69990 | 28511 | 73.98771253036148 | 36.038158504557394 | 65.45543825190278 | False |
| no | no | yes | 5532 | 3192 | 2340 | 69990 | 28511 | 7.903986283754822 | 57.70065075921909 | 11.195678860790572 | False |
| no | yes | no | 2669 | 1355 | 1314 | 69990 | 28511 | 3.813401914559223 | 50.768077931809664 | 4.75255164673284 | False |
| no | yes | yes | 883 | 586 | 297 | 69990 | 28511 | 1.2616088012573226 | 66.36466591166477 | 2.055347059029848 | False |
| yes | no | no | 6285 | 2962 | 3323 | 69990 | 28511 | 8.979854264894986 | 47.12808273667462 | 10.388972677212305 | False |
| yes | no | yes | 1288 | 817 | 471 | 69990 | 28511 | 1.8402628946992428 | 63.43167701863354 | 2.8655606607975868 | False |
| yes | yes | no | 1057 | 590 | 467 | 69990 | 28511 | 1.5102157451064437 | 55.81835383159886 | 2.069376731787731 | False |
| yes | yes | yes | 492 | 347 | 145 | 69990 | 28511 | 0.7029575653664809 | 70.52845528455285 | 1.2170741117463435 | False |

</details>

### Table prior_history_by_age

The two history groups within each age band.

[Download the complete CSV](assets/tables/analysis/prior_history_by_age.csv)

<details>
<summary>Show all 20 rows and 16 columns</summary>

| age | history_group | patients | readmissions | no_recorded_readmission | cohort_size | cohort_readmissions | coverage_percent | readmission_rate_percent | share_of_readmissions_percent | small_group | reference_rate_percent | reference_small_group | reference_group | readmission_rate_difference_pp | percent_of_history_group |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| [0-10) | no_recorded_prior_visits | 144 | 25 | 119 | 69990 | 28511 | 0.2057436776682383 | 17.36111111111111 | 0.08768545473676827 | False | 17.36111111111111 | False | no_recorded_prior_visits | 0.0 | 0.2780781708635872 |
| [0-10) | any_recorded_prior_visit | 9 | 2 | 7 | 69990 | 28511 | 0.012858979854264894 | 22.22222222222222 | 0.0070148363789414615 | True | 17.36111111111111 | False | no_recorded_prior_visits | 4.861111111111111 | 0.04943425244424915 |
| [10-20) | no_recorded_prior_visits | 446 | 127 | 319 | 69990 | 28511 | 0.6372338905557937 | 28.475336322869953 | 0.4454421100627828 | False | 28.475336322869953 | False | no_recorded_prior_visits | 0.0 | 0.8612698903136103 |
| [10-20) | any_recorded_prior_visit | 88 | 41 | 47 | 69990 | 28511 | 0.12573224746392342 | 46.59090909090909 | 0.14380414576829995 | False | 28.475336322869953 | False | no_recorded_prior_visits | 18.11557276803914 | 0.48335713501043615 |
| [20-30) | no_recorded_prior_visits | 840 | 207 | 633 | 69990 | 28511 | 1.2001714530647236 | 24.642857142857142 | 0.7260355652204412 | False | 24.642857142857142 | False | no_recorded_prior_visits | 0.0 | 1.6221226633709254 |
| [20-30) | any_recorded_prior_visit | 281 | 153 | 128 | 69990 | 28511 | 0.4014859265609373 | 54.44839857651245 | 0.5366349829890218 | False | 24.642857142857142 | False | no_recorded_prior_visits | 29.80554143365531 | 1.543447215203779 |
| [30-40) | no_recorded_prior_visits | 2027 | 550 | 1477 | 69990 | 28511 | 2.896128018288327 | 27.13369511593488 | 1.9290800042089018 | False | 27.13369511593488 | False | no_recorded_prior_visits | 0.0 | 3.914336474586745 |
| [30-40) | any_recorded_prior_visit | 665 | 327 | 338 | 69990 | 28511 | 0.9501357336762395 | 49.17293233082707 | 1.1469257479569288 | False | 27.13369511593488 | False | no_recorded_prior_visits | 22.039237214892186 | 3.652641986158409 |
| [40-50) | no_recorded_prior_visits | 5155 | 1616 | 3539 | 69990 | 28511 | 7.36533790541506 | 31.34820562560621 | 5.6679877941847 | False | 31.34820562560621 | False | no_recorded_prior_visits | 0.0 | 9.954812297234668 |
| [40-50) | any_recorded_prior_visit | 1673 | 833 | 840 | 69990 | 28511 | 2.390341477353908 | 49.7907949790795 | 2.9216793518291184 | False | 31.34820562560621 | False | no_recorded_prior_visits | 18.44258935347329 | 9.189278259914314 |
| [50-60) | no_recorded_prior_visits | 9291 | 3014 | 6277 | 69990 | 28511 | 13.27475353621946 | 32.439995694758366 | 10.571358423064781 | False | 32.439995694758366 | False | no_recorded_prior_visits | 0.0 | 17.9418353159277 |
| [50-60) | any_recorded_prior_visit | 3060 | 1600 | 1460 | 69990 | 28511 | 4.372053150450064 | 52.287581699346404 | 5.611869103153169 | False | 32.439995694758366 | False | no_recorded_prior_visits | 19.847586004588038 | 16.80764583104471 |
| [60-70) | no_recorded_prior_visits | 11650 | 4170 | 7480 | 69990 | 28511 | 16.645235033576224 | 35.79399141630901 | 14.625933850092947 | False | 35.79399141630901 | False | no_recorded_prior_visits | 0.0 | 22.497296462227716 |
| [60-70) | any_recorded_prior_visit | 4039 | 2193 | 1846 | 69990 | 28511 | 5.770824403486213 | 54.29561772716019 | 7.691768089509313 | False | 35.79399141630901 | False | no_recorded_prior_visits | 18.50162631085118 | 22.18499395803581 |
| [70-80) | no_recorded_prior_visits | 12962 | 5214 | 7748 | 69990 | 28511 | 18.519788541220173 | 40.22527387748804 | 18.28767843990039 | False | 40.22527387748804 | False | no_recorded_prior_visits | 0.0 | 25.030897574540397 |
| [70-80) | any_recorded_prior_visit | 4789 | 2731 | 2058 | 69990 | 28511 | 6.842406058008287 | 57.026519106285235 | 9.578759075444566 | False | 40.22527387748804 | False | no_recorded_prior_visits | 16.801245228797193 | 26.304514995056575 |
| [80-90) | no_recorded_prior_visits | 7949 | 3282 | 4667 | 69990 | 28511 | 11.357336762394628 | 41.28821235375519 | 11.511346497842938 | False | 41.28821235375519 | False | no_recorded_prior_visits | 0.0 | 15.35030125135177 |
| [80-90) | any_recorded_prior_visit | 3161 | 1779 | 1382 | 69990 | 28511 | 4.516359479925704 | 56.27965833596963 | 6.2396969590684295 | False | 41.28821235375519 | False | no_recorded_prior_visits | 14.991445982214437 | 17.362407997363505 |
| [90-100) | no_recorded_prior_visits | 1320 | 457 | 863 | 69990 | 28511 | 1.8859837119588512 | 34.621212121212125 | 1.6028901125881239 | False | 34.621212121212125 | False | no_recorded_prior_visits | 0.0 | 2.5490498995828825 |
| [90-100) | any_recorded_prior_visit | 441 | 190 | 251 | 69990 | 28511 | 0.6300900128589798 | 43.08390022675737 | 0.6664094559994388 | False | 34.621212121212125 | False | no_recorded_prior_visits | 8.462688105545247 | 2.4222783697682084 |

</details>

### Table prior_history_by_admission_source

The two history groups within each admission source.

[Download the complete CSV](assets/tables/analysis/prior_history_by_admission_source.csv)

<details>
<summary>Show all 34 rows and 18 columns</summary>

| admission_source_id | history_group | patients | readmissions | no_recorded_readmission | cohort_size | cohort_readmissions | coverage_percent | readmission_rate_percent | share_of_readmissions_percent | small_group | reference_rate_percent | reference_small_group | reference_group | readmission_rate_difference_pp | description | lookup_status | percent_of_history_group |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | no_recorded_prior_visits | 16164 | 5464 | 10700 | 69990 | 28511 | 23.094727818259752 | 33.8035139816877 | 19.16453298726807 | False | 33.8035139816877 | False | no_recorded_prior_visits | 0.0 | Physician Referral | mapped | 31.214274679437665 |
| 1 | any_recorded_prior_visit | 5585 | 2844 | 2741 | 69990 | 28511 | 7.979711387341049 | 50.92211280214861 | 9.975097330854759 | False | 33.8035139816877 | False | no_recorded_prior_visits | 17.11859882046091 | Physician Referral | mapped | 30.67669998901461 |
| 10 | no_recorded_prior_visits | 6 | 1 | 5 | 69990 | 28511 | 0.008572653236176597 | 16.666666666666668 | 0.0035074181894707308 | True | 16.666666666666668 | True | no_recorded_prior_visits | 0.0 | Transfer from critial access hospital | mapped | 0.011586590452649467 |
| 10 | any_recorded_prior_visit | 1 | 1 | 0 | 69990 | 28511 | 0.001428775539362766 | 100.0 | 0.0035074181894707308 | True | 16.666666666666668 | True | no_recorded_prior_visits | 83.33333333333333 | Transfer from critial access hospital | mapped | 0.0054926947160276835 |
| 11 | no_recorded_prior_visits | 1 | 0 | 1 | 69990 | 28511 | 0.001428775539362766 | 0.0 | 0.0 | True | 0.0 | True | no_recorded_prior_visits | 0.0 | Normal Delivery | mapped | 0.001931098408774911 |
| 11 | any_recorded_prior_visit | 0 | 0 | 0 | 69990 | 28511 | 0.0 | — | 0.0 | True | 0.0 | True | no_recorded_prior_visits | — | Normal Delivery | mapped | 0.0 |
| 13 | no_recorded_prior_visits | 1 | 0 | 1 | 69990 | 28511 | 0.001428775539362766 | 0.0 | 0.0 | True | 0.0 | True | no_recorded_prior_visits | 0.0 | Sick Baby | mapped | 0.001931098408774911 |
| 13 | any_recorded_prior_visit | 0 | 0 | 0 | 69990 | 28511 | 0.0 | — | 0.0 | True | 0.0 | True | no_recorded_prior_visits | — | Sick Baby | mapped | 0.0 |
| 14 | no_recorded_prior_visits | 2 | 0 | 2 | 69990 | 28511 | 0.002857551078725532 | 0.0 | 0.0 | True | 0.0 | True | no_recorded_prior_visits | 0.0 | Extramural Birth | mapped | 0.003862196817549822 |
| 14 | any_recorded_prior_visit | 0 | 0 | 0 | 69990 | 28511 | 0.0 | — | 0.0 | True | 0.0 | True | no_recorded_prior_visits | — | Extramural Birth | mapped | 0.0 |
| 17 | no_recorded_prior_visits | 2845 | 1130 | 1715 | 69990 | 28511 | 4.0648664094870695 | 39.71880492091388 | 3.9633825541019254 | False | 39.71880492091388 | False | no_recorded_prior_visits | 0.0 | NULL | unclear_description | 5.493974972964622 |
| 17 | any_recorded_prior_visit | 1976 | 1022 | 954 | 69990 | 28511 | 2.823260465780826 | 51.72064777327935 | 3.584581389639087 | False | 39.71880492091388 | False | no_recorded_prior_visits | 12.00184285236547 | NULL | unclear_description | 10.853564758870702 |
| 2 | no_recorded_prior_visits | 704 | 207 | 497 | 69990 | 28511 | 1.0058579797113874 | 29.40340909090909 | 0.7260355652204412 | False | 29.40340909090909 | False | no_recorded_prior_visits | 0.0 | Clinic Referral | mapped | 1.3594932797775374 |
| 2 | any_recorded_prior_visit | 204 | 109 | 95 | 69990 | 28511 | 0.2914702100300043 | 53.431372549019606 | 0.38230858265230966 | False | 29.40340909090909 | False | no_recorded_prior_visits | 24.027963458110516 | Clinic Referral | mapped | 1.1205097220696474 |
| 20 | no_recorded_prior_visits | 103 | 59 | 44 | 69990 | 28511 | 0.1471638805543649 | 57.28155339805825 | 0.2069376731787731 | False | 57.28155339805825 | False | no_recorded_prior_visits | 0.0 | Not Mapped | unclear_description | 0.19890313610381585 |
| 20 | any_recorded_prior_visit | 50 | 38 | 12 | 69990 | 28511 | 0.0714387769681383 | 76.0 | 0.13328189119988776 | False | 57.28155339805825 | False | no_recorded_prior_visits | 18.71844660194175 | Not Mapped | unclear_description | 0.27463473580138414 |
| 22 | no_recorded_prior_visits | 1 | 0 | 1 | 69990 | 28511 | 0.001428775539362766 | 0.0 | 0.0 | True | 0.0 | True | no_recorded_prior_visits | 0.0 | Transfer from hospital inpt/same fac reslt in a sep claim | mapped | 0.001931098408774911 |
| 22 | any_recorded_prior_visit | 3 | 0 | 3 | 69990 | 28511 | 0.0042863266180882984 | 0.0 | 0.0 | True | 0.0 | True | no_recorded_prior_visits | 0.0 | Transfer from hospital inpt/same fac reslt in a sep claim | mapped | 0.01647808414808305 |
| 25 | no_recorded_prior_visits | 2 | 0 | 2 | 69990 | 28511 | 0.002857551078725532 | 0.0 | 0.0 | True | 0.0 | True | no_recorded_prior_visits | 0.0 | Transfer from Ambulatory Surgery Center | mapped | 0.003862196817549822 |
| 25 | any_recorded_prior_visit | 0 | 0 | 0 | 69990 | 28511 | 0.0 | — | 0.0 | True | 0.0 | True | no_recorded_prior_visits | — | Transfer from Ambulatory Surgery Center | mapped | 0.0 |
| 3 | no_recorded_prior_visits | 116 | 46 | 70 | 69990 | 28511 | 0.16573796256608087 | 39.6551724137931 | 0.16134123671565362 | False | 39.6551724137931 | False | no_recorded_prior_visits | 0.0 | HMO Referral | mapped | 0.22400741541788968 |
| 3 | any_recorded_prior_visit | 20 | 13 | 7 | 69990 | 28511 | 0.028575510787255322 | 65.0 | 0.0455964364631195 | True | 39.6551724137931 | False | no_recorded_prior_visits | 25.344827586206897 | HMO Referral | mapped | 0.10985389432055366 |
| 4 | no_recorded_prior_visits | 2079 | 486 | 1593 | 69990 | 28511 | 2.9704243463351907 | 23.376623376623378 | 1.7046052400827751 | False | 23.376623376623378 | False | no_recorded_prior_visits | 0.0 | Transfer from a hospital | mapped | 4.01475359184304 |
| 4 | any_recorded_prior_visit | 451 | 239 | 212 | 69990 | 28511 | 0.6443777682526075 | 52.993348115299334 | 0.8382729472835047 | False | 23.376623376623378 | False | no_recorded_prior_visits | 29.616724738675956 | Transfer from a hospital | mapped | 2.4772053169284853 |
| 5 | no_recorded_prior_visits | 341 | 116 | 225 | 69990 | 28511 | 0.48721245892270326 | 34.01759530791789 | 0.40686050997860473 | False | 34.01759530791789 | False | no_recorded_prior_visits | 0.0 | Transfer from a Skilled Nursing Facility (SNF) | mapped | 0.6585045573922447 |
| 5 | any_recorded_prior_visit | 171 | 78 | 93 | 69990 | 28511 | 0.24432061723103302 | 45.6140350877193 | 0.273578618778717 | False | 34.01759530791789 | False | no_recorded_prior_visits | 11.596439779801415 | Transfer from a Skilled Nursing Facility (SNF) | mapped | 0.9392507964407338 |
| 6 | no_recorded_prior_visits | 1626 | 368 | 1258 | 69990 | 28511 | 2.3231890270038575 | 22.63222632226322 | 1.290729893725229 | False | 22.63222632226322 | False | no_recorded_prior_visits | 0.0 | Transfer from another health care facility | mapped | 3.1399660126680056 |
| 6 | any_recorded_prior_visit | 159 | 82 | 77 | 69990 | 28511 | 0.2271753107586798 | 51.57232704402516 | 0.2876082915365999 | False | 22.63222632226322 | False | no_recorded_prior_visits | 28.940100721761937 | Transfer from another health care facility | mapped | 0.8733384598484016 |
| 7 | no_recorded_prior_visits | 27688 | 10767 | 16921 | 69990 | 28511 | 39.55993713387627 | 38.8868824039295 | 37.76437164603136 | False | 38.8868824039295 | False | no_recorded_prior_visits | 0.0 | Emergency Room | mapped | 53.46825274215974 |
| 7 | any_recorded_prior_visit | 9585 | 5423 | 4162 | 69990 | 28511 | 13.694813544792114 | 56.57798643714137 | 19.02072884149977 | False | 38.8868824039295 | False | no_recorded_prior_visits | 17.69110403321187 | Emergency Room | mapped | 52.64747885312534 |
| 8 | no_recorded_prior_visits | 10 | 2 | 8 | 69990 | 28511 | 0.014287755393627661 | 20.0 | 0.0070148363789414615 | True | 20.0 | True | no_recorded_prior_visits | 0.0 | Court/Law Enforcement | mapped | 0.019310984087749113 |
| 8 | any_recorded_prior_visit | 1 | 0 | 1 | 69990 | 28511 | 0.001428775539362766 | 0.0 | 0.0 | True | 20.0 | True | no_recorded_prior_visits | -20.0 | Court/Law Enforcement | mapped | 0.0054926947160276835 |
| 9 | no_recorded_prior_visits | 95 | 16 | 79 | 69990 | 28511 | 0.13573367623946278 | 16.842105263157894 | 0.05611869103153169 | False | 16.842105263157894 | False | no_recorded_prior_visits | 0.0 | Not Available | unclear_description | 0.18345434883361655 |
| 9 | any_recorded_prior_visit | 0 | 0 | 0 | 69990 | 28511 | 0.0 | — | 0.0 | True | 16.842105263157894 | False | no_recorded_prior_visits | — | Not Available | unclear_description | 0.0 |

</details>

### Table prior_history_by_admission_type

The history groups within each admission type, including the gap from zero visits.

[Download the complete CSV](assets/tables/analysis/prior_history_by_admission_type.csv)

<details>
<summary>Show all 16 rows and 20 columns</summary>

| admission_type_id | history_group | patients | readmissions | no_recorded_readmission | cohort_size | cohort_readmissions | coverage_percent | readmission_rate_percent | share_of_readmissions_percent | small_group | reference_rate_percent | reference_small_group | reference_group | readmission_rate_difference_pp | description | lookup_status | selected_for_detail | overall_difference_pp | change_from_overall_pp |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | no_recorded_prior_visits | 26603 | 9822 | 16781 | 69990 | 28511 | 38.009715673667664 | 36.92064804721272 | 34.449861456981516 | False | 36.92064804721272 | False | no_recorded_prior_visits | 0.0 | Emergency | mapped | True | 0.0 | 0.0 |
| 1 | any_recorded_prior_visit | 8877 | 4876 | 4001 | 69990 | 28511 | 12.683240462923274 | 54.92846682437761 | 17.102171091859283 | False | 36.92064804721272 | False | no_recorded_prior_visits | 18.007818777164886 | Emergency | mapped | True | 18.059391753599257 | -0.05157297643437175 |
| 2 | no_recorded_prior_visits | 9720 | 3477 | 6243 | 69990 | 28511 | 13.887698242606087 | 35.77160493827161 | 12.19529304478973 | False | 35.77160493827161 | False | no_recorded_prior_visits | 0.0 | Urgent | mapped | True | 0.0 | 0.0 |
| 2 | any_recorded_prior_visit | 3083 | 1743 | 1340 | 69990 | 28511 | 4.404914987855408 | 56.53584171261758 | 6.113429904247483 | False | 35.77160493827161 | False | no_recorded_prior_visits | 20.764236774345974 | Urgent | mapped | True | 18.059391753599257 | 2.704845020746717 |
| 3 | no_recorded_prior_visits | 10596 | 3325 | 7271 | 69990 | 28511 | 15.139305615087869 | 31.379765949414875 | 11.662165479990179 | False | 31.379765949414875 | False | no_recorded_prior_visits | 0.0 | Elective | mapped | True | 0.0 | 0.0 |
| 3 | any_recorded_prior_visit | 3191 | 1547 | 1644 | 69990 | 28511 | 4.559222746106586 | 48.480100282043246 | 5.42597593911122 | False | 31.379765949414875 | False | no_recorded_prior_visits | 17.10033433262837 | Elective | mapped | True | 18.059391753599257 | -0.9590574209708862 |
| 4 | no_recorded_prior_visits | 8 | 2 | 6 | 69990 | 28511 | 0.011430204314902128 | 25.0 | 0.0070148363789414615 | True | 25.0 | True | no_recorded_prior_visits | 0.0 | Newborn | mapped | False | 0.0 | 0.0 |
| 4 | any_recorded_prior_visit | 1 | 1 | 0 | 69990 | 28511 | 0.001428775539362766 | 100.0 | 0.0035074181894707308 | True | 25.0 | True | no_recorded_prior_visits | 75.0 | Newborn | mapped | False | 18.059391753599257 | 56.94060824640074 |
| 5 | no_recorded_prior_visits | 1657 | 635 | 1022 | 69990 | 28511 | 2.3674810687241035 | 38.32226916113458 | 2.227210550313914 | False | 38.32226916113458 | False | no_recorded_prior_visits | 0.0 | Not Available | unclear_description | False | 0.0 | 0.0 |
| 5 | any_recorded_prior_visit | 1429 | 668 | 761 | 69990 | 28511 | 2.0417202457493926 | 46.74597620713786 | 2.342955350566448 | False | 38.32226916113458 | False | no_recorded_prior_visits | 8.42370704600328 | Not Available | unclear_description | False | 18.059391753599257 | -9.635684707595978 |
| 6 | no_recorded_prior_visits | 2994 | 1357 | 1637 | 69990 | 28511 | 4.2777539648521214 | 45.323981295925186 | 4.759566483111781 | False | 45.323981295925186 | False | no_recorded_prior_visits | 0.0 | NULL | unclear_description | False | 0.0 | 0.0 |
| 6 | any_recorded_prior_visit | 1522 | 968 | 554 | 69990 | 28511 | 2.17459637091013 | 63.600525624178715 | 3.3951808074076673 | False | 45.323981295925186 | False | no_recorded_prior_visits | 18.27654432825353 | NULL | unclear_description | False | 18.059391753599257 | 0.2171525746542713 |
| 7 | no_recorded_prior_visits | 18 | 0 | 18 | 69990 | 28511 | 0.02571795970852979 | 0.0 | 0.0 | True | 0.0 | True | no_recorded_prior_visits | 0.0 | Trauma Center | mapped | False | 0.0 | 0.0 |
| 7 | any_recorded_prior_visit | 0 | 0 | 0 | 69990 | 28511 | 0.0 | — | 0.0 | True | 0.0 | True | no_recorded_prior_visits | — | Trauma Center | mapped | False | 18.059391753599257 | — |
| 8 | no_recorded_prior_visits | 188 | 44 | 144 | 69990 | 28511 | 0.2686098014002 | 23.404255319148938 | 0.15432640033671213 | False | 23.404255319148938 | False | no_recorded_prior_visits | 0.0 | Not Mapped | unclear_description | False | 0.0 | 0.0 |
| 8 | any_recorded_prior_visit | 103 | 46 | 57 | 69990 | 28511 | 0.1471638805543649 | 44.66019417475728 | 0.16134123671565362 | False | 23.404255319148938 | False | no_recorded_prior_visits | 21.255938855608342 | Not Mapped | unclear_description | False | 18.059391753599257 | 3.1965471020090845 |

</details>

### Table stay_by_history

Outcomes by stay band and history group.

[Download the complete CSV](assets/tables/analysis/stay_by_history.csv)

<details>
<summary>Show all 6 rows and 11 columns</summary>

| history_group | stay_group | patients | readmissions | no_recorded_readmission | cohort_size | cohort_readmissions | coverage_percent | readmission_rate_percent | share_of_readmissions_percent | small_group |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| no_recorded_prior_visits | 1-3 | 26203 | 8671 | 17532 | 69990 | 28511 | 37.438205457922564 | 33.091630729305805 | 30.412823120900704 | False |
| no_recorded_prior_visits | 4-7 | 18487 | 7056 | 11431 | 69990 | 28511 | 26.413773396199456 | 38.167360848163575 | 24.748342744905475 | False |
| no_recorded_prior_visits | 8-14 | 7094 | 2935 | 4159 | 69990 | 28511 | 10.135733676239463 | 41.372991260219905 | 10.294272386096594 | False |
| any_recorded_prior_visit | 1-3 | 8943 | 4576 | 4367 | 69990 | 28511 | 12.777539648521218 | 51.168511685116854 | 16.049945635018062 | False |
| any_recorded_prior_visit | 4-7 | 6588 | 3710 | 2878 | 69990 | 28511 | 9.412773253321904 | 56.31451123254402 | 13.01252148293641 | False |
| any_recorded_prior_visit | 8-14 | 2675 | 1563 | 1112 | 69990 | 28511 | 3.821974567795399 | 58.429906542056074 | 5.482094630142752 | False |

</details>

### Table stay_by_admission_type_and_history

Outcomes stratified by admission type, stay band and history.

[Download the complete CSV](assets/tables/analysis/stay_by_admission_type_and_history.csv)

<details>
<summary>Show all 18 rows and 18 columns</summary>

| admission_type_id | stay_group | history_group | patients | readmissions | no_recorded_readmission | cohort_size | cohort_readmissions | coverage_percent | readmission_rate_percent | share_of_readmissions_percent | small_group | reference_rate_percent | reference_small_group | reference_group | readmission_rate_difference_pp | description | lookup_status |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | 1-3 | no_recorded_prior_visits | 13242 | 4452 | 8790 | 69990 | 28511 | 18.919845692241747 | 33.6202990484821 | 15.615025779523693 | False | 33.6202990484821 | False | no_recorded_prior_visits | 0.0 | Emergency | mapped |
| 1 | 1-3 | any_recorded_prior_visit | 4366 | 2298 | 2068 | 69990 | 28511 | 6.238034004857837 | 52.633989922125515 | 8.060046999403738 | False | 33.6202990484821 | False | no_recorded_prior_visits | 19.013690873643412 | Emergency | mapped |
| 1 | 4-7 | no_recorded_prior_visits | 9696 | 3822 | 5874 | 69990 | 28511 | 13.85340762966138 | 39.41831683168317 | 13.405352320157132 | False | 39.41831683168317 | False | no_recorded_prior_visits | 0.0 | Emergency | mapped |
| 1 | 4-7 | any_recorded_prior_visit | 3288 | 1874 | 1414 | 69990 | 28511 | 4.697813973424775 | 56.99513381995134 | 6.572901687068149 | False | 39.41831683168317 | False | no_recorded_prior_visits | 17.57681698826817 | Emergency | mapped |
| 1 | 8-14 | no_recorded_prior_visits | 3665 | 1548 | 2117 | 69990 | 28511 | 5.236462351764538 | 42.23738062755798 | 5.429483357300691 | False | 42.23738062755798 | False | no_recorded_prior_visits | 0.0 | Emergency | mapped |
| 1 | 8-14 | any_recorded_prior_visit | 1223 | 704 | 519 | 69990 | 28511 | 1.747392484640663 | 57.563368765331155 | 2.469222405387394 | False | 42.23738062755798 | False | no_recorded_prior_visits | 15.325988137773173 | Emergency | mapped |
| 2 | 1-3 | no_recorded_prior_visits | 4716 | 1553 | 3163 | 69990 | 28511 | 6.738105443634805 | 32.930449533502966 | 5.447020448248044 | False | 32.930449533502966 | False | no_recorded_prior_visits | 0.0 | Urgent | mapped |
| 2 | 1-3 | any_recorded_prior_visit | 1408 | 774 | 634 | 69990 | 28511 | 2.0117159594227747 | 54.97159090909091 | 2.7147416786503453 | False | 32.930449533502966 | False | no_recorded_prior_visits | 22.04114137558794 | Urgent | mapped |
| 2 | 4-7 | no_recorded_prior_visits | 3527 | 1322 | 2205 | 69990 | 28511 | 5.039291327332476 | 37.48227955769776 | 4.636806846480306 | False | 37.48227955769776 | False | no_recorded_prior_visits | 0.0 | Urgent | mapped |
| 2 | 4-7 | any_recorded_prior_visit | 1162 | 667 | 495 | 69990 | 28511 | 1.6602371767395343 | 57.40103270223752 | 2.3394479323769772 | False | 37.48227955769776 | False | no_recorded_prior_visits | 19.918753144539764 | Urgent | mapped |
| 2 | 8-14 | no_recorded_prior_visits | 1477 | 602 | 875 | 69990 | 28511 | 2.1103014716388055 | 40.758293838862556 | 2.1114657500613796 | False | 40.758293838862556 | False | no_recorded_prior_visits | 0.0 | Urgent | mapped |
| 2 | 8-14 | any_recorded_prior_visit | 513 | 302 | 211 | 69990 | 28511 | 0.732961851693099 | 58.86939571150098 | 1.0592402932201606 | False | 40.758293838862556 | False | no_recorded_prior_visits | 18.11110187263842 | Urgent | mapped |
| 3 | 1-3 | no_recorded_prior_visits | 5720 | 1688 | 4032 | 69990 | 28511 | 8.172596085155023 | 29.51048951048951 | 5.920521903826593 | False | 29.51048951048951 | False | no_recorded_prior_visits | 0.0 | Elective | mapped |
| 3 | 1-3 | any_recorded_prior_visit | 1593 | 724 | 869 | 69990 | 28511 | 2.276039434204886 | 45.448838669177654 | 2.539370769176809 | False | 29.51048951048951 | False | no_recorded_prior_visits | 15.938349158688144 | Elective | mapped |
| 3 | 4-7 | no_recorded_prior_visits | 3581 | 1176 | 2405 | 69990 | 28511 | 5.116445206458065 | 32.83998882993577 | 4.124723790817579 | False | 32.83998882993577 | False | no_recorded_prior_visits | 0.0 | Elective | mapped |
| 3 | 4-7 | any_recorded_prior_visit | 1102 | 555 | 547 | 69990 | 28511 | 1.5745106443777683 | 50.362976406533576 | 1.9466170951562556 | False | 32.83998882993577 | False | no_recorded_prior_visits | 17.522987576597806 | Elective | mapped |
| 3 | 8-14 | no_recorded_prior_visits | 1295 | 461 | 834 | 69990 | 28511 | 1.8502643234747822 | 35.5984555984556 | 1.6169197853460069 | False | 35.5984555984556 | False | no_recorded_prior_visits | 0.0 | Elective | mapped |
| 3 | 8-14 | any_recorded_prior_visit | 496 | 268 | 228 | 69990 | 28511 | 0.708672667523932 | 54.03225806451613 | 0.9399880747781558 | False | 35.5984555984556 | False | no_recorded_prior_visits | 18.433802466060527 | Elective | mapped |

</details>

### Table current_services_by_admission_type_and_history

Current-encounter service percentiles within the same admission, history and stay context.

[Download the complete CSV](assets/tables/analysis/current_services_by_admission_type_and_history.csv)

<details>
<summary>Show all 54 rows and 15 columns</summary>

| admission_type_id | history_group | stay_group | measure | patients | valid | zero_count | q1 | median | q3 | missing | zero_percent_of_valid | small_group | description | lookup_status |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | any_recorded_prior_visit | 1-3 | num_lab_procedures | 4366 | 4366 | 0 | 34.0 | 44.0 | 56.0 | 0 | 0.0 | False | Emergency | mapped |
| 1 | any_recorded_prior_visit | 1-3 | num_medications | 4366 | 4366 | 0 | 9.0 | 12.0 | 16.0 | 0 | 0.0 | False | Emergency | mapped |
| 1 | any_recorded_prior_visit | 1-3 | num_procedures | 4366 | 4366 | 2964 | 0.0 | 0.0 | 1.0 | 0 | 67.8882272102611 | False | Emergency | mapped |
| 1 | any_recorded_prior_visit | 4-7 | num_lab_procedures | 3288 | 3288 | 0 | 42.0 | 53.0 | 64.0 | 0 | 0.0 | False | Emergency | mapped |
| 1 | any_recorded_prior_visit | 4-7 | num_medications | 3288 | 3288 | 0 | 13.0 | 16.0 | 21.0 | 0 | 0.0 | False | Emergency | mapped |
| 1 | any_recorded_prior_visit | 4-7 | num_procedures | 3288 | 3288 | 1711 | 0.0 | 0.0 | 2.0 | 0 | 52.037712895377126 | False | Emergency | mapped |
| 1 | any_recorded_prior_visit | 8-14 | num_lab_procedures | 1223 | 1223 | 0 | 48.0 | 60.0 | 71.0 | 0 | 0.0 | False | Emergency | mapped |
| 1 | any_recorded_prior_visit | 8-14 | num_medications | 1223 | 1223 | 0 | 17.0 | 22.0 | 28.0 | 0 | 0.0 | False | Emergency | mapped |
| 1 | any_recorded_prior_visit | 8-14 | num_procedures | 1223 | 1223 | 375 | 0.0 | 1.0 | 3.0 | 0 | 30.662305805396567 | False | Emergency | mapped |
| 1 | no_recorded_prior_visits | 1-3 | num_lab_procedures | 13242 | 13242 | 0 | 33.0 | 43.0 | 53.0 | 0 | 0.0 | False | Emergency | mapped |
| 1 | no_recorded_prior_visits | 1-3 | num_medications | 13242 | 13242 | 0 | 8.0 | 11.0 | 14.0 | 0 | 0.0 | False | Emergency | mapped |
| 1 | no_recorded_prior_visits | 1-3 | num_procedures | 13242 | 13242 | 8997 | 0.0 | 0.0 | 1.0 | 0 | 67.94290892614409 | False | Emergency | mapped |
| 1 | no_recorded_prior_visits | 4-7 | num_lab_procedures | 9696 | 9696 | 0 | 40.0 | 50.0 | 61.0 | 0 | 0.0 | False | Emergency | mapped |
| 1 | no_recorded_prior_visits | 4-7 | num_medications | 9696 | 9696 | 0 | 11.0 | 15.0 | 20.0 | 0 | 0.0 | False | Emergency | mapped |
| 1 | no_recorded_prior_visits | 4-7 | num_procedures | 9696 | 9696 | 4874 | 0.0 | 0.0 | 2.0 | 0 | 50.26815181518152 | False | Emergency | mapped |
| 1 | no_recorded_prior_visits | 8-14 | num_lab_procedures | 3665 | 3665 | 0 | 47.0 | 59.0 | 70.0 | 0 | 0.0 | False | Emergency | mapped |
| 1 | no_recorded_prior_visits | 8-14 | num_medications | 3665 | 3665 | 0 | 15.0 | 21.0 | 27.0 | 0 | 0.0 | False | Emergency | mapped |
| 1 | no_recorded_prior_visits | 8-14 | num_procedures | 3665 | 3665 | 1028 | 0.0 | 2.0 | 3.0 | 0 | 28.04911323328786 | False | Emergency | mapped |
| 2 | any_recorded_prior_visit | 1-3 | num_lab_procedures | 1408 | 1408 | 0 | 21.0 | 38.0 | 50.0 | 0 | 0.0 | False | Urgent | mapped |
| 2 | any_recorded_prior_visit | 1-3 | num_medications | 1408 | 1408 | 0 | 9.0 | 12.0 | 16.0 | 0 | 0.0 | False | Urgent | mapped |
| 2 | any_recorded_prior_visit | 1-3 | num_procedures | 1408 | 1408 | 629 | 0.0 | 1.0 | 2.0 | 0 | 44.67329545454545 | False | Urgent | mapped |
| 2 | any_recorded_prior_visit | 4-7 | num_lab_procedures | 1162 | 1162 | 0 | 34.0 | 47.0 | 60.0 | 0 | 0.0 | False | Urgent | mapped |
| 2 | any_recorded_prior_visit | 4-7 | num_medications | 1162 | 1162 | 0 | 12.0 | 16.0 | 20.0 | 0 | 0.0 | False | Urgent | mapped |
| 2 | any_recorded_prior_visit | 4-7 | num_procedures | 1162 | 1162 | 476 | 0.0 | 1.0 | 2.0 | 0 | 40.963855421686745 | False | Urgent | mapped |
| 2 | any_recorded_prior_visit | 8-14 | num_lab_procedures | 513 | 513 | 0 | 37.0 | 50.0 | 66.0 | 0 | 0.0 | False | Urgent | mapped |
| 2 | any_recorded_prior_visit | 8-14 | num_medications | 513 | 513 | 0 | 15.0 | 19.0 | 26.0 | 0 | 0.0 | False | Urgent | mapped |
| 2 | any_recorded_prior_visit | 8-14 | num_procedures | 513 | 513 | 130 | 0.0 | 2.0 | 3.0 | 0 | 25.341130604288498 | False | Urgent | mapped |
| 2 | no_recorded_prior_visits | 1-3 | num_lab_procedures | 4716 | 4716 | 0 | 22.0 | 36.0 | 47.0 | 0 | 0.0 | False | Urgent | mapped |
| 2 | no_recorded_prior_visits | 1-3 | num_medications | 4716 | 4716 | 0 | 7.0 | 10.0 | 14.0 | 0 | 0.0 | False | Urgent | mapped |
| 2 | no_recorded_prior_visits | 1-3 | num_procedures | 4716 | 4716 | 2170 | 0.0 | 1.0 | 2.0 | 0 | 46.013570822731126 | False | Urgent | mapped |
| 2 | no_recorded_prior_visits | 4-7 | num_lab_procedures | 3527 | 3527 | 0 | 32.0 | 45.0 | 58.0 | 0 | 0.0 | False | Urgent | mapped |
| 2 | no_recorded_prior_visits | 4-7 | num_medications | 3527 | 3527 | 0 | 11.0 | 15.0 | 19.0 | 0 | 0.0 | False | Urgent | mapped |
| 2 | no_recorded_prior_visits | 4-7 | num_procedures | 3527 | 3527 | 1270 | 0.0 | 1.0 | 3.0 | 0 | 36.007938758151404 | False | Urgent | mapped |
| 2 | no_recorded_prior_visits | 8-14 | num_lab_procedures | 1477 | 1477 | 0 | 39.0 | 53.0 | 67.0 | 0 | 0.0 | False | Urgent | mapped |
| 2 | no_recorded_prior_visits | 8-14 | num_medications | 1477 | 1477 | 0 | 15.0 | 21.0 | 28.0 | 0 | 0.0 | False | Urgent | mapped |
| 2 | no_recorded_prior_visits | 8-14 | num_procedures | 1477 | 1477 | 320 | 1.0 | 2.0 | 4.0 | 0 | 21.665538253215978 | False | Urgent | mapped |
| 3 | any_recorded_prior_visit | 1-3 | num_lab_procedures | 1593 | 1593 | 0 | 17.0 | 30.0 | 39.0 | 0 | 0.0 | False | Elective | mapped |
| 3 | any_recorded_prior_visit | 1-3 | num_medications | 1593 | 1593 | 0 | 11.0 | 15.0 | 20.0 | 0 | 0.0 | False | Elective | mapped |
| 3 | any_recorded_prior_visit | 1-3 | num_procedures | 1593 | 1593 | 288 | 1.0 | 1.0 | 3.0 | 0 | 18.07909604519774 | False | Elective | mapped |
| 3 | any_recorded_prior_visit | 4-7 | num_lab_procedures | 1102 | 1102 | 0 | 29.0 | 39.0 | 50.0 | 0 | 0.0 | False | Elective | mapped |
| 3 | any_recorded_prior_visit | 4-7 | num_medications | 1102 | 1102 | 0 | 15.0 | 19.0 | 26.0 | 0 | 0.0 | False | Elective | mapped |
| 3 | any_recorded_prior_visit | 4-7 | num_procedures | 1102 | 1102 | 240 | 1.0 | 2.0 | 3.0 | 0 | 21.77858439201452 | False | Elective | mapped |
| 3 | any_recorded_prior_visit | 8-14 | num_lab_procedures | 496 | 496 | 0 | 34.0 | 44.0 | 57.0 | 0 | 0.0 | False | Elective | mapped |
| 3 | any_recorded_prior_visit | 8-14 | num_medications | 496 | 496 | 0 | 15.0 | 21.0 | 29.0 | 0 | 0.0 | False | Elective | mapped |
| 3 | any_recorded_prior_visit | 8-14 | num_procedures | 496 | 496 | 107 | 1.0 | 2.0 | 3.0 | 0 | 21.572580645161292 | False | Elective | mapped |
| 3 | no_recorded_prior_visits | 1-3 | num_lab_procedures | 5720 | 5720 | 0 | 14.0 | 29.0 | 38.0 | 0 | 0.0 | False | Elective | mapped |
| 3 | no_recorded_prior_visits | 1-3 | num_medications | 5720 | 5720 | 0 | 10.0 | 14.0 | 19.0 | 0 | 0.0 | False | Elective | mapped |
| 3 | no_recorded_prior_visits | 1-3 | num_procedures | 5720 | 5720 | 1011 | 1.0 | 2.0 | 3.0 | 0 | 17.674825174825173 | False | Elective | mapped |
| 3 | no_recorded_prior_visits | 4-7 | num_lab_procedures | 3581 | 3581 | 0 | 28.0 | 40.0 | 52.0 | 0 | 0.0 | False | Elective | mapped |
| 3 | no_recorded_prior_visits | 4-7 | num_medications | 3581 | 3581 | 0 | 14.0 | 20.0 | 27.0 | 0 | 0.0 | False | Elective | mapped |
| 3 | no_recorded_prior_visits | 4-7 | num_procedures | 3581 | 3581 | 658 | 1.0 | 2.0 | 3.0 | 0 | 18.374755654845014 | False | Elective | mapped |
| 3 | no_recorded_prior_visits | 8-14 | num_lab_procedures | 1295 | 1295 | 0 | 39.0 | 50.0 | 61.0 | 0 | 0.0 | False | Elective | mapped |
| 3 | no_recorded_prior_visits | 8-14 | num_medications | 1295 | 1295 | 0 | 16.0 | 23.0 | 34.0 | 0 | 0.0 | False | Elective | mapped |
| 3 | no_recorded_prior_visits | 8-14 | num_procedures | 1295 | 1295 | 301 | 1.0 | 3.0 | 5.0 | 0 | 23.243243243243242 | False | Elective | mapped |

</details>

### Table rule_comparisons

History and stay conditions with matched patients, cases, support, confidence, lift and differences.

[Download the complete CSV](assets/tables/analysis/rule_comparisons.csv)

<details>
<summary>Show all 6 rows and 16 columns</summary>

| history_condition | stay_group | condition | matched_patients | matched_readmissions | matched_no_recorded_readmission | unknown_condition_patients | cohort_size | cohort_readmissions | coverage_percent | support_percent | confidence_percent | lift | small_group | confidence_difference_vs_a_pp | confidence_difference_vs_b_pp |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| prior_inpatient | 8-14 | A | 8195 | 4942 | 3253 | 0 | 69990 | 28511 | 11.708815545077869 | 7.06100871553079 | 60.30506406345333 | 1.480394035214864 | False | — | — |
| prior_inpatient | 8-14 | B | 9769 | 4498 | 5271 | 0 | 69990 | 28511 | 13.957708244034862 | 6.426632376053722 | 46.043607329306994 | 1.1302978068037588 | False | — | — |
| prior_inpatient | 8-14 | A_and_B | 1578 | 959 | 619 | 0 | 69990 | 28511 | 2.254607801114445 | 1.3701957422488926 | 60.773130544993656 | 1.4918843277486256 | False | 0.46806648154032615 | 14.729523215686662 |
| no_recorded_prior_visits | 8-14 | A | 51784 | 18662 | 33122 | 0 | 69990 | 28511 | 73.98771253036148 | 26.66380911558794 | 36.038158504557394 | 0.8846798476847435 | False | — | — |
| no_recorded_prior_visits | 8-14 | B | 9769 | 4498 | 5271 | 0 | 69990 | 28511 | 13.957708244034862 | 6.426632376053722 | 46.043607329306994 | 1.1302978068037588 | False | — | — |
| no_recorded_prior_visits | 8-14 | A_and_B | 7094 | 2935 | 4159 | 0 | 69990 | 28511 | 10.135733676239463 | 4.193456208029718 | 41.372991260219905 | 1.0156415623102633 | False | 5.334832755662511 | -4.670616069087089 |

</details>

### Figure prior_visit_summary

![The left panel shows within-group readmission rates. The right shows the number of cases in each group.](assets/figures/analysis/prior_visit_summary.png)

The left panel shows within-group readmission rates. The right shows the number of cases in each group.

### Figure prior_history_by_admission_type

![The three plotted admission types cover 62,070 patients. Each gap compares history groups within one type.](assets/figures/analysis/prior_history_by_admission_type.png)

The three plotted admission types cover 62,070 patients. Each gap compares history groups within one type.

### Figure stay_by_history

![Bars show readmission rates within each history and stay group.](assets/figures/analysis/stay_by_history.png)

Bars show readmission rates within each history and stay group.

## Laboratory and treatment documentation

Patients with both laboratory results have 137/246 recorded readmissions (55.69%). Those with neither have 22,206/54,041 (41.09%). The overall gap is 14.60 percentage points, but patients with both results contribute only 137/28,511 cases (0.48%).

Within admission type code 6, the rates are 120/215 (55.81%) and 1,359/2,686 (50.60%), a gap of 5.22 points. Code 6 has the lookup description `NULL`, so the comparison describes the observed code group.

For result levels, the outcome rate uses patients at that level. Glucose `>300` has 355/712 cases (49.86%); glucose `Norm` has 717/1,701 (42.15%). `None` indicates no result recorded in the field.

Among 35,722 patients with recorded insulin status, the group with recorded metformin has 2,813/7,298 cases (38.54%). The metformin `No` group has 12,337/28,424 (43.40%). The groups can differ in characteristics and treatment context. These data do not establish a treatment effect.

The source-flag reconciliation finds a matching excluded medication status for all 34 patients with `diabetesMed = Yes` but no valid non-No status in retained fields. A matching adjustment occurs for 1/14,247 patients with `change = Ch` and no retained `Up` or `Down` status. The comparisons describe documentation rather than treatment effects.

### Table lab_recording_by_outcome

Counts and rates for the four laboratory recording patterns.

[Download the complete CSV](assets/tables/analysis/lab_recording_by_outcome.csv)

<details>
<summary>Show all 4 rows and 10 columns</summary>

| recording_pattern | patients | readmissions | no_recorded_readmission | cohort_size | cohort_readmissions | coverage_percent | readmission_rate_percent | share_of_readmissions_percent | small_group |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| neither | 54041 | 22206 | 31835 | 69990 | 28511 | 77.21245892270325 | 41.09102348217095 | 77.88572831538704 | False |
| a1c_only | 12600 | 4803 | 7797 | 69990 | 28511 | 18.00257179597085 | 38.11904761904762 | 16.84612956402792 | False |
| glucose_only | 3103 | 1365 | 1738 | 69990 | 28511 | 4.433490498642663 | 43.98968739929101 | 4.787625828627547 | False |
| both | 246 | 137 | 109 | 69990 | 28511 | 0.35147878268324045 | 55.6910569105691 | 0.48051629195749007 | False |

</details>

### Table lab_recording_by_context

Recording patterns within history and admission-type strata, with both directions of the denominator.

[Download the complete CSV](assets/tables/analysis/lab_recording_by_context.csv)

<details>
<summary>Show all 50 rows and 22 columns</summary>

| stratum | recording_pattern | patients | readmissions | no_recorded_readmission | cohort_size | cohort_readmissions | coverage_percent | readmission_rate_percent | share_of_readmissions_percent | small_group | reference_rate_percent | reference_small_group | reference_group | readmission_rate_difference_pp | stratum_patients | pattern_patients | percent_of_stratum | percent_of_pattern | stratification | description | lookup_status |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| any_recorded_prior_visit | neither | 14315 | 7751 | 6564 | 69990 | 28511 | 20.452921845977997 | 54.14600069856794 | 27.185998386587634 | False | 54.14600069856794 | False | neither | 0.0 | 18206 | 54041 | 78.62792485993629 | 26.48914712903166 | history_group | — | — |
| any_recorded_prior_visit | a1c_only | 2527 | 1377 | 1150 | 69990 | 28511 | 3.61051578796971 | 54.49149188761377 | 4.829714846901196 | False | 54.14600069856794 | False | neither | 0.34549118904583054 | 18206 | 12600 | 13.880039547401955 | 20.055555555555557 | history_group | — | — |
| any_recorded_prior_visit | glucose_only | 1301 | 674 | 627 | 69990 | 28511 | 1.8588369767109587 | 51.80630284396618 | 2.3639998597032723 | False | 54.14600069856794 | False | neither | -2.3396978546017593 | 18206 | 3103 | 7.145995825552016 | 41.92716725749275 | history_group | — | — |
| any_recorded_prior_visit | both | 63 | 47 | 16 | 69990 | 28511 | 0.09001285897985427 | 74.60317460317461 | 0.16484865490512435 | False | 54.14600069856794 | False | neither | 20.45717390460667 | 18206 | 246 | 0.34603976710974405 | 25.609756097560975 | history_group | — | — |
| any_recorded_prior_visit | unknown | 0 | 0 | 0 | 69990 | 28511 | 0.0 | — | 0.0 | True | 54.14600069856794 | False | neither | — | 18206 | 0 | 0.0 | — | history_group | — | — |
| no_recorded_prior_visits | neither | 39726 | 14455 | 25271 | 69990 | 28511 | 56.759537076725245 | 36.38674923224085 | 50.699729928799414 | False | 36.38674923224085 | False | neither | 0.0 | 51784 | 54041 | 76.71481538699211 | 73.51085287096834 | history_group | — | — |
| no_recorded_prior_visits | a1c_only | 10073 | 3426 | 6647 | 69990 | 28511 | 14.392056008001143 | 34.011714484264864 | 12.016414717126723 | False | 36.38674923224085 | False | neither | -2.375034747975988 | 51784 | 12600 | 19.45195427158968 | 79.94444444444444 | history_group | — | — |
| no_recorded_prior_visits | glucose_only | 1802 | 691 | 1111 | 69990 | 28511 | 2.5746535219317046 | 38.34628190899001 | 2.423625968924275 | False | 36.38674923224085 | False | neither | 1.9595326767491557 | 51784 | 3103 | 3.4798393326123898 | 58.07283274250725 | history_group | — | — |
| no_recorded_prior_visits | both | 183 | 90 | 93 | 69990 | 28511 | 0.26146592370338617 | 49.18032786885246 | 0.3156676370523658 | False | 36.38674923224085 | False | neither | 12.793578636611606 | 51784 | 246 | 0.35339100880580876 | 74.39024390243902 | history_group | — | — |
| no_recorded_prior_visits | unknown | 0 | 0 | 0 | 69990 | 28511 | 0.0 | — | 0.0 | True | 36.38674923224085 | False | neither | — | 51784 | 0 | 0.0 | — | history_group | — | — |
| 1 | neither | 27289 | 11607 | 15682 | 69990 | 28511 | 38.98985569367053 | 42.533621605775224 | 40.71060292518677 | False | 42.533621605775224 | False | neither | 0.0 | 35480 | 54041 | 76.91375422773393 | 50.496844988064616 | admission_type_id | Emergency | mapped |
| 1 | a1c_only | 7725 | 2895 | 4830 | 69990 | 28511 | 11.037291041577369 | 37.47572815533981 | 10.153975658517766 | False | 42.533621605775224 | False | neither | -5.057893450435415 | 35480 | 12600 | 21.7728297632469 | 61.30952380952381 | admission_type_id | Emergency | mapped |
| 1 | glucose_only | 437 | 179 | 258 | 69990 | 28511 | 0.6243749107015288 | 40.961098398169334 | 0.6278278559152608 | False | 42.533621605775224 | False | neither | -1.5725232076058901 | 35480 | 3103 | 1.2316798196166854 | 14.083145343216243 | admission_type_id | Emergency | mapped |
| 1 | both | 29 | 17 | 12 | 69990 | 28511 | 0.041434490641520216 | 58.62068965517241 | 0.05962610922100242 | True | 42.533621605775224 | False | neither | 16.08706804939719 | 35480 | 246 | 0.08173618940248027 | 11.788617886178862 | admission_type_id | Emergency | mapped |
| 1 | unknown | 0 | 0 | 0 | 69990 | 28511 | 0.0 | — | 0.0 | True | 42.533621605775224 | False | neither | — | 35480 | 0 | 0.0 | — | admission_type_id | Emergency | mapped |
| 2 | neither | 10336 | 4291 | 6045 | 69990 | 28511 | 14.76782397485355 | 41.51509287925697 | 15.050331451018906 | False | 41.51509287925697 | False | neither | 0.0 | 12803 | 54041 | 80.7310786534406 | 19.126218981884126 | admission_type_id | Urgent | mapped |
| 2 | a1c_only | 2348 | 876 | 1472 | 69990 | 28511 | 3.3547649664237746 | 37.30834752981261 | 3.07249833397636 | False | 41.51509287925697 | False | neither | -4.206745349444361 | 12803 | 12600 | 18.33945169100992 | 18.634920634920636 | admission_type_id | Urgent | mapped |
| 2 | glucose_only | 118 | 53 | 65 | 69990 | 28511 | 0.1685955136448064 | 44.91525423728814 | 0.18589316404194872 | False | 41.51509287925697 | False | neither | 3.40016135803117 | 12803 | 3103 | 0.9216589861751152 | 3.8027715114405414 | admission_type_id | Urgent | mapped |
| 2 | both | 1 | 0 | 1 | 69990 | 28511 | 0.001428775539362766 | 0.0 | 0.0 | True | 41.51509287925697 | False | neither | -41.51509287925697 | 12803 | 246 | 0.007810669374365383 | 0.4065040650406504 | admission_type_id | Urgent | mapped |
| 2 | unknown | 0 | 0 | 0 | 69990 | 28511 | 0.0 | — | 0.0 | True | 41.51509287925697 | False | neither | — | 12803 | 0 | 0.0 | — | admission_type_id | Urgent | mapped |
| 3 | neither | 12345 | 4387 | 7958 | 69990 | 28511 | 17.63823403343335 | 35.53665451599838 | 15.387043597208095 | False | 35.53665451599838 | False | neither | 0.0 | 13787 | 54041 | 89.54087183578734 | 22.843766769674875 | admission_type_id | Elective | mapped |
| 3 | a1c_only | 1431 | 479 | 952 | 69990 | 28511 | 2.0445777968281185 | 33.47309573724668 | 1.6800533127564798 | False | 35.53665451599838 | False | neither | -2.0635587787516982 | 13787 | 12600 | 10.379342859215203 | 11.357142857142858 | admission_type_id | Elective | mapped |
| 3 | glucose_only | 10 | 6 | 4 | 69990 | 28511 | 0.014287755393627661 | 60.0 | 0.021044509136824385 | True | 35.53665451599838 | False | neither | 24.46334548400162 | 13787 | 3103 | 0.07253209545223761 | 0.3222687721559781 | admission_type_id | Elective | mapped |
| 3 | both | 1 | 0 | 1 | 69990 | 28511 | 0.001428775539362766 | 0.0 | 0.0 | True | 35.53665451599838 | False | neither | -35.53665451599838 | 13787 | 246 | 0.007253209545223761 | 0.4065040650406504 | admission_type_id | Elective | mapped |
| 3 | unknown | 0 | 0 | 0 | 69990 | 28511 | 0.0 | — | 0.0 | True | 35.53665451599838 | False | neither | — | 13787 | 0 | 0.0 | — | admission_type_id | Elective | mapped |
| 4 | neither | 7 | 3 | 4 | 69990 | 28511 | 0.010001428775539363 | 42.857142857142854 | 0.010522254568412192 | True | 42.857142857142854 | True | neither | 0.0 | 9 | 54041 | 77.77777777777777 | 0.01295312818045558 | admission_type_id | Newborn | mapped |
| 4 | a1c_only | 2 | 0 | 2 | 69990 | 28511 | 0.002857551078725532 | 0.0 | 0.0 | True | 42.857142857142854 | True | neither | -42.857142857142854 | 9 | 12600 | 22.22222222222222 | 0.015873015873015872 | admission_type_id | Newborn | mapped |
| 4 | glucose_only | 0 | 0 | 0 | 69990 | 28511 | 0.0 | — | 0.0 | True | 42.857142857142854 | True | neither | — | 9 | 3103 | 0.0 | 0.0 | admission_type_id | Newborn | mapped |
| 4 | both | 0 | 0 | 0 | 69990 | 28511 | 0.0 | — | 0.0 | True | 42.857142857142854 | True | neither | — | 9 | 246 | 0.0 | 0.0 | admission_type_id | Newborn | mapped |
| 4 | unknown | 0 | 0 | 0 | 69990 | 28511 | 0.0 | — | 0.0 | True | 42.857142857142854 | True | neither | — | 9 | 0 | 0.0 | — | admission_type_id | Newborn | mapped |
| 5 | neither | 1125 | 482 | 643 | 69990 | 28511 | 1.6073724817831119 | 42.84444444444444 | 1.6905755673248921 | False | 42.84444444444444 | False | neither | 0.0 | 3086 | 54041 | 36.4549578742709 | 2.081752743287504 | admission_type_id | Not Available | unclear_description |
| 5 | a1c_only | 340 | 175 | 165 | 69990 | 28511 | 0.4857836833833405 | 51.470588235294116 | 0.6137981831573779 | False | 42.84444444444444 | False | neither | 8.626143790849675 | 3086 | 12600 | 11.01749837977965 | 2.6984126984126986 | admission_type_id | Not Available | unclear_description |
| 5 | glucose_only | 1621 | 646 | 975 | 69990 | 28511 | 2.316045149307044 | 39.85194324491055 | 2.265792150398092 | False | 42.84444444444444 | False | neither | -2.9925011995338906 | 3086 | 3103 | 52.52754374594945 | 52.239767966484045 | admission_type_id | Not Available | unclear_description |
| 5 | both | 0 | 0 | 0 | 69990 | 28511 | 0.0 | — | 0.0 | True | 42.84444444444444 | False | neither | — | 3086 | 246 | 0.0 | 0.0 | admission_type_id | Not Available | unclear_description |
| 5 | unknown | 0 | 0 | 0 | 69990 | 28511 | 0.0 | — | 0.0 | True | 42.84444444444444 | False | neither | — | 3086 | 0 | 0.0 | — | admission_type_id | Not Available | unclear_description |
| 6 | neither | 2686 | 1359 | 1327 | 69990 | 28511 | 3.83769109872839 | 50.59568131049888 | 4.766581319490723 | False | 50.59568131049888 | False | neither | 0.0 | 4516 | 54041 | 59.47741364038973 | 4.970300327529098 | admission_type_id | NULL | unclear_description |
| 6 | a1c_only | 698 | 365 | 333 | 69990 | 28511 | 0.9972853264752107 | 52.29226361031519 | 1.2802076391568167 | False | 50.59568131049888 | False | neither | 1.6965822998163063 | 4516 | 12600 | 15.45615589016829 | 5.5396825396825395 | admission_type_id | NULL | unclear_description |
| 6 | glucose_only | 917 | 481 | 436 | 69990 | 28511 | 1.3101871695956566 | 52.453653217012 | 1.6870681491354214 | False | 50.59568131049888 | False | neither | 1.8579719065131144 | 4516 | 3103 | 20.305580159433127 | 29.55204640670319 | admission_type_id | NULL | unclear_description |
| 6 | both | 215 | 120 | 95 | 69990 | 28511 | 0.3071867409629947 | 55.81395348837209 | 0.42089018273648765 | False | 50.59568131049888 | False | neither | 5.21827217787321 | 4516 | 246 | 4.760850310008857 | 87.39837398373983 | admission_type_id | NULL | unclear_description |
| 6 | unknown | 0 | 0 | 0 | 69990 | 28511 | 0.0 | — | 0.0 | True | 50.59568131049888 | False | neither | — | 4516 | 0 | 0.0 | — | admission_type_id | NULL | unclear_description |
| 7 | neither | 14 | 0 | 14 | 69990 | 28511 | 0.020002857551078727 | 0.0 | 0.0 | True | 0.0 | True | neither | 0.0 | 18 | 54041 | 77.77777777777777 | 0.02590625636091116 | admission_type_id | Trauma Center | mapped |
| 7 | a1c_only | 4 | 0 | 4 | 69990 | 28511 | 0.005715102157451064 | 0.0 | 0.0 | True | 0.0 | True | neither | 0.0 | 18 | 12600 | 22.22222222222222 | 0.031746031746031744 | admission_type_id | Trauma Center | mapped |
| 7 | glucose_only | 0 | 0 | 0 | 69990 | 28511 | 0.0 | — | 0.0 | True | 0.0 | True | neither | — | 18 | 3103 | 0.0 | 0.0 | admission_type_id | Trauma Center | mapped |
| 7 | both | 0 | 0 | 0 | 69990 | 28511 | 0.0 | — | 0.0 | True | 0.0 | True | neither | — | 18 | 246 | 0.0 | 0.0 | admission_type_id | Trauma Center | mapped |
| 7 | unknown | 0 | 0 | 0 | 69990 | 28511 | 0.0 | — | 0.0 | True | 0.0 | True | neither | — | 18 | 0 | 0.0 | — | admission_type_id | Trauma Center | mapped |
| 8 | neither | 239 | 77 | 162 | 69990 | 28511 | 0.3414773539077011 | 32.21757322175732 | 0.2700712005892463 | False | 32.21757322175732 | False | neither | 0.0 | 291 | 54041 | 82.13058419243987 | 0.44225680501841197 | admission_type_id | Not Mapped | unclear_description |
| 8 | a1c_only | 52 | 13 | 39 | 69990 | 28511 | 0.07429632804686384 | 25.0 | 0.0455964364631195 | False | 32.21757322175732 | False | neither | -7.21757322175732 | 291 | 12600 | 17.869415807560138 | 0.4126984126984127 | admission_type_id | Not Mapped | unclear_description |
| 8 | glucose_only | 0 | 0 | 0 | 69990 | 28511 | 0.0 | — | 0.0 | True | 32.21757322175732 | False | neither | — | 291 | 3103 | 0.0 | 0.0 | admission_type_id | Not Mapped | unclear_description |
| 8 | both | 0 | 0 | 0 | 69990 | 28511 | 0.0 | — | 0.0 | True | 32.21757322175732 | False | neither | — | 291 | 246 | 0.0 | 0.0 | admission_type_id | Not Mapped | unclear_description |
| 8 | unknown | 0 | 0 | 0 | 69990 | 28511 | 0.0 | — | 0.0 | True | 32.21757322175732 | False | neither | — | 291 | 0 | 0.0 | — | admission_type_id | Not Mapped | unclear_description |

</details>

### Table lab_results_by_outcome

Outcomes by HbA1c and glucose level, with a separate recorded-result denominator for each test.

[Download the complete CSV](assets/tables/analysis/lab_results_by_outcome.csv)

<details>
<summary>Show all 8 rows and 14 columns</summary>

| column | value | value_status | patients | readmissions | no_recorded_readmission | cohort_size | cohort_readmissions | coverage_percent | readmission_rate_percent | share_of_readmissions_percent | small_group | recorded_result_patients | percent_of_recorded_results |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| A1Cresult | Norm | recorded | 3741 | 1362 | 2379 | 69990 | 28511 | 5.345049292756108 | 36.40737770649559 | 4.777103574059135 | False | 12846 | 29.12190565156469 |
| A1Cresult | &gt;7 | recorded | 2866 | 1109 | 1757 | 69990 | 28511 | 4.094870695813688 | 38.6950453593859 | 3.88972677212304 | False | 12846 | 22.310446831698584 |
| A1Cresult | &gt;8 | recorded | 6239 | 2469 | 3770 | 69990 | 28511 | 8.914130590084298 | 39.573649623337076 | 8.659815509803234 | False | 12846 | 48.56764751673673 |
| A1Cresult | None | no_recorded_result | 57144 | 23571 | 33573 | 69990 | 28511 | 81.6459494213459 | 41.24842503149937 | 82.6733541440146 | False | 12846 | — |
| max_glu_serum | Norm | recorded | 1701 | 717 | 984 | 69990 | 28511 | 2.430347192456065 | 42.151675485008816 | 2.5148188418505137 | False | 3349 | 50.79128097939684 |
| max_glu_serum | &gt;200 | recorded | 936 | 430 | 506 | 69990 | 28511 | 1.337333904843549 | 45.94017094017094 | 1.508189821472414 | False | 3349 | 27.948641385488205 |
| max_glu_serum | &gt;300 | recorded | 712 | 355 | 357 | 69990 | 28511 | 1.0172881840262895 | 49.859550561797754 | 1.2451334572621093 | False | 3349 | 21.26007763511496 |
| max_glu_serum | None | no_recorded_result | 66641 | 27009 | 39632 | 69990 | 28511 | 95.2150307186741 | 40.5291037049264 | 94.73185787941496 | False | 3349 | — |

</details>

### Table treatment_by_outcome

Outcomes by insulin, change and diabetesMed levels.

[Download the complete CSV](assets/tables/analysis/treatment_by_outcome.csv)

<details>
<summary>Show all 8 rows and 12 columns</summary>

| column | value | value_status | patients | readmissions | no_recorded_readmission | cohort_size | cohort_readmissions | coverage_percent | readmission_rate_percent | share_of_readmissions_percent | small_group |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| insulin | No | recorded | 34268 | 13361 | 20907 | 69990 | 28511 | 48.96128018288327 | 38.98972802614684 | 46.86261442951843 | False |
| insulin | Steady | recorded | 21621 | 8826 | 12795 | 69990 | 28511 | 30.891555936562366 | 40.82142361592896 | 30.956472940268668 | False |
| insulin | Up | recorded | 6777 | 3005 | 3772 | 69990 | 28511 | 9.682811830261466 | 44.34115390290689 | 10.539791659359546 | False |
| insulin | Down | recorded | 7324 | 3319 | 4005 | 69990 | 28511 | 10.464352050292899 | 45.31676679410158 | 11.641120970853354 | False |
| change | No | recorded | 38493 | 15062 | 23431 | 69990 | 28511 | 54.99785683669096 | 39.12919232068168 | 52.82873276980814 | False |
| change | Ch | recorded | 31497 | 13449 | 18048 | 69990 | 28511 | 45.00214316330904 | 42.699304695685306 | 47.17126723019186 | False |
| diabetesMed | No | recorded | 16686 | 5902 | 10784 | 69990 | 28511 | 23.840548649807115 | 35.370969675176795 | 20.700782154256252 | False |
| diabetesMed | Yes | recorded | 53304 | 22609 | 30695 | 69990 | 28511 | 76.15945135019288 | 42.41520336184902 | 79.29921784574375 | False |

</details>

### Table retained_medication_status_outcomes

Outcomes by status for each of the 12 retained medications.

[Download the complete CSV](assets/tables/analysis/retained_medication_status_outcomes.csv)

<details>
<summary>Show all 48 rows and 16 columns</summary>

| column | value | value_status | patients | readmissions | no_recorded_readmission | cohort_size | cohort_readmissions | coverage_percent | readmission_rate_percent | share_of_readmissions_percent | small_group | reference_rate_percent | reference_small_group | reference_group | readmission_rate_difference_pp |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| metformin | No | recorded | 55085 | 22774 | 32311 | 69990 | 28511 | 78.70410058579797 | 41.343378415176545 | 79.87794184700641 | False | 41.343378415176545 | False | No | 0.0 |
| metformin | Steady | recorded | 13636 | 5258 | 8378 | 69990 | 28511 | 19.48278325475068 | 38.559694925198 | 18.4420048402371 | False | 41.343378415176545 | False | No | -2.783683489978543 |
| metformin | Up | recorded | 834 | 308 | 526 | 69990 | 28511 | 1.1915987998285469 | 36.930455635491604 | 1.080284802356985 | False | 41.343378415176545 | False | No | -4.412922779684941 |
| metformin | Down | recorded | 435 | 171 | 264 | 69990 | 28511 | 0.6215173596228033 | 39.310344827586206 | 0.599768510399495 | False | 41.343378415176545 | False | No | -2.0330335875903387 |
| repaglinide | No | recorded | 69073 | 28057 | 41016 | 69990 | 28511 | 98.68981283040435 | 40.61934475120525 | 98.40763214198029 | False | 40.61934475120525 | False | No | 0.0 |
| repaglinide | Steady | recorded | 818 | 411 | 407 | 69990 | 28511 | 1.1687383911987428 | 50.24449877750611 | 1.4415488758724704 | False | 40.61934475120525 | False | No | 9.625154026300862 |
| repaglinide | Up | recorded | 71 | 31 | 40 | 69990 | 28511 | 0.1014430632947564 | 43.66197183098591 | 0.10872996387359264 | False | 40.61934475120525 | False | No | 3.042627079780665 |
| repaglinide | Down | recorded | 28 | 12 | 16 | 69990 | 28511 | 0.04000571510215745 | 42.857142857142854 | 0.04208901827364877 | True | 40.61934475120525 | False | No | 2.237798105937607 |
| nateglinide | No | recorded | 69499 | 28298 | 41201 | 69990 | 28511 | 99.29847121017288 | 40.71713262061325 | 99.25291992564273 | False | 40.71713262061325 | False | No | 0.0 |
| nateglinide | Steady | recorded | 467 | 205 | 262 | 69990 | 28511 | 0.6672381768824118 | 43.897216274089935 | 0.7190207288414998 | False | 40.71713262061325 | False | No | 3.180083653476686 |
| nateglinide | Up | recorded | 16 | 5 | 11 | 69990 | 28511 | 0.022860408629804256 | 31.25 | 0.017537090947353652 | True | 40.71713262061325 | False | No | -9.46713262061325 |
| nateglinide | Down | recorded | 8 | 3 | 5 | 69990 | 28511 | 0.011430204314902128 | 37.5 | 0.010522254568412192 | True | 40.71713262061325 | False | No | -3.217132620613249 |
| chlorpropamide | No | recorded | 69919 | 28480 | 41439 | 69990 | 28511 | 99.89855693670525 | 40.732848009839955 | 99.89127003612641 | False | 40.732848009839955 | False | No | 0.0 |
| chlorpropamide | Steady | recorded | 66 | 28 | 38 | 69990 | 28511 | 0.09429918559794256 | 42.42424242424242 | 0.09820770930518045 | False | 40.732848009839955 | False | No | 1.6913944144024669 |
| chlorpropamide | Up | recorded | 4 | 3 | 1 | 69990 | 28511 | 0.005715102157451064 | 75.0 | 0.010522254568412192 | True | 40.732848009839955 | False | No | 34.267151990160045 |
| chlorpropamide | Down | recorded | 1 | 0 | 1 | 69990 | 28511 | 0.001428775539362766 | 0.0 | 0.0 | True | 40.732848009839955 | False | No | -40.732848009839955 |
| glimepiride | No | recorded | 66292 | 26978 | 39314 | 69990 | 28511 | 94.7163880554365 | 40.69570988957943 | 94.62312791554137 | False | 40.69570988957943 | False | No | 0.0 |
| glimepiride | Steady | recorded | 3332 | 1382 | 1950 | 69990 | 28511 | 4.760680097156737 | 41.4765906362545 | 4.84725193784855 | False | 40.69570988957943 | False | No | 0.7808807466750665 |
| glimepiride | Up | recorded | 230 | 89 | 141 | 69990 | 28511 | 0.3286183740534362 | 38.69565217391305 | 0.312160218862895 | False | 40.69570988957943 | False | No | -2.0000577156663866 |
| glimepiride | Down | recorded | 136 | 62 | 74 | 69990 | 28511 | 0.19431347335333618 | 45.588235294117645 | 0.21745992774718528 | False | 40.69570988957943 | False | No | 4.892525404538212 |
| glipizide | No | recorded | 60980 | 24530 | 36450 | 69990 | 28511 | 87.12673239034147 | 40.22630370613316 | 86.03696818771702 | False | 40.22630370613316 | False | No | 0.0 |
| glipizide | Steady | recorded | 8066 | 3539 | 4527 | 69990 | 28511 | 11.52450350050007 | 43.87552690304984 | 12.412752972536916 | False | 40.22630370613316 | False | No | 3.6492231969166795 |
| glipizide | Up | recorded | 573 | 257 | 316 | 69990 | 28511 | 0.818688384054865 | 44.85165794066317 | 0.9014064746939777 | False | 40.22630370613316 | False | No | 4.625354234530015 |
| glipizide | Down | recorded | 371 | 185 | 186 | 69990 | 28511 | 0.5300757251035862 | 49.86522911051213 | 0.6488723650520851 | False | 40.22630370613316 | False | No | 9.638925404378973 |
| glyburide | No | recorded | 62214 | 25257 | 36957 | 69990 | 28511 | 88.88984140591513 | 40.59697174269457 | 88.58686121146225 | False | 40.59697174269457 | False | No | 0.0 |
| glyburide | Steady | recorded | 6745 | 2804 | 3941 | 69990 | 28511 | 9.637091013001857 | 41.57153446997776 | 9.834800603275928 | False | 40.59697174269457 | False | No | 0.9745627272831925 |
| glyburide | Up | recorded | 613 | 258 | 355 | 69990 | 28511 | 0.8758394056293757 | 42.08809135399674 | 0.9049138928834485 | False | 40.59697174269457 | False | No | 1.4911196113021674 |
| glyburide | Down | recorded | 418 | 192 | 226 | 69990 | 28511 | 0.5972281754536363 | 45.933014354066984 | 0.6734242923783803 | False | 40.59697174269457 | False | No | 5.336042611372413 |
| pioglitazone | No | recorded | 64724 | 26230 | 38494 | 69990 | 28511 | 92.47606800971568 | 40.52592546814165 | 91.99957910981726 | False | 40.52592546814165 | False | No | 0.0 |
| pioglitazone | Steady | recorded | 5007 | 2148 | 2859 | 69990 | 28511 | 7.15387912558937 | 42.89994008388256 | 7.53393427098313 | False | 40.52592546814165 | False | No | 2.3740146157409114 |
| pioglitazone | Up | recorded | 178 | 89 | 89 | 69990 | 28511 | 0.2543220460065724 | 50.0 | 0.312160218862895 | False | 40.52592546814165 | False | No | 9.47407453185835 |
| pioglitazone | Down | recorded | 81 | 44 | 37 | 69990 | 28511 | 0.11573081868838406 | 54.32098765432099 | 0.15432640033671213 | False | 40.52592546814165 | False | No | 13.795062186179337 |
| rosiglitazone | No | recorded | 65329 | 26441 | 38888 | 69990 | 28511 | 93.34047721103015 | 40.47360284100476 | 92.73964434779559 | False | 40.47360284100476 | False | No | 0.0 |
| rosiglitazone | Steady | recorded | 4455 | 1998 | 2457 | 69990 | 28511 | 6.365195027861123 | 44.84848484848485 | 7.00782154256252 | False | 40.47360284100476 | False | No | 4.374882007480089 |
| rosiglitazone | Up | recorded | 132 | 50 | 82 | 69990 | 28511 | 0.18859837119588513 | 37.878787878787875 | 0.17537090947353653 | False | 40.47360284100476 | False | No | -2.594814962216887 |
| rosiglitazone | Down | recorded | 74 | 22 | 52 | 69990 | 28511 | 0.1057293899128447 | 29.72972972972973 | 0.07716320016835607 | False | 40.47360284100476 | False | No | -10.743873111275033 |
| acarbose | No | recorded | 69790 | 28409 | 41381 | 69990 | 28511 | 99.71424489212745 | 40.70640492907293 | 99.64224334467399 | False | 40.70640492907293 | False | No | 0.0 |
| acarbose | Steady | recorded | 190 | 96 | 94 | 69990 | 28511 | 0.27146735247892556 | 50.526315789473685 | 0.33671214618919015 | False | 40.70640492907293 | False | No | 9.819910860400753 |
| acarbose | Up | recorded | 10 | 6 | 4 | 69990 | 28511 | 0.014287755393627661 | 60.0 | 0.021044509136824385 | True | 40.70640492907293 | False | No | 19.29359507092707 |
| acarbose | Down | recorded | 0 | 0 | 0 | 69990 | 28511 | 0.0 | — | 0.0 | True | 40.70640492907293 | False | No | — |
| insulin | No | recorded | 34268 | 13361 | 20907 | 69990 | 28511 | 48.96128018288327 | 38.98972802614684 | 46.86261442951843 | False | 38.98972802614684 | False | No | 0.0 |
| insulin | Steady | recorded | 21621 | 8826 | 12795 | 69990 | 28511 | 30.891555936562366 | 40.82142361592896 | 30.956472940268668 | False | 38.98972802614684 | False | No | 1.8316955897821146 |
| insulin | Up | recorded | 6777 | 3005 | 3772 | 69990 | 28511 | 9.682811830261466 | 44.34115390290689 | 10.539791659359546 | False | 38.98972802614684 | False | No | 5.351425876760047 |
| insulin | Down | recorded | 7324 | 3319 | 4005 | 69990 | 28511 | 10.464352050292899 | 45.31676679410158 | 11.641120970853354 | False | 38.98972802614684 | False | No | 6.32703876795474 |
| glyburide-metformin | No | recorded | 69494 | 28304 | 41190 | 69990 | 28511 | 99.29132733247607 | 40.728696002532594 | 99.27396443477956 | False | 40.728696002532594 | False | No | 0.0 |
| glyburide-metformin | Steady | recorded | 485 | 205 | 280 | 69990 | 28511 | 0.6929561365909416 | 42.2680412371134 | 0.7190207288414998 | False | 40.728696002532594 | False | No | 1.5393452345808072 |
| glyburide-metformin | Up | recorded | 7 | 1 | 6 | 69990 | 28511 | 0.010001428775539363 | 14.285714285714286 | 0.0035074181894707308 | True | 40.728696002532594 | False | No | -26.44298171681831 |
| glyburide-metformin | Down | recorded | 4 | 1 | 3 | 69990 | 28511 | 0.005715102157451064 | 25.0 | 0.0035074181894707308 | True | 40.728696002532594 | False | No | -15.728696002532594 |

</details>

### Table medication_count_outcomes

Outcomes by the number of medications with a recorded status.

[Download the complete CSV](assets/tables/analysis/medication_count_outcomes.csv)

<details>
<summary>Show all 28 rows and 15 columns</summary>

| medication_count | patients | readmissions | no_recorded_readmission | cohort_size | cohort_readmissions | coverage_percent | readmission_rate_percent | share_of_readmissions_percent | small_group | reference_rate_percent | reference_small_group | reference_group | readmission_rate_difference_pp | measure |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 0 | 16720 | 5916 | 10804 | 69990 | 28511 | 23.889127018145448 | 35.38277511961722 | 20.74988600890884 | False | 35.38277511961722 | False | 0 | 0.0 | recorded_status |
| 1 | 31141 | 13367 | 17774 | 69990 | 28511 | 44.4934990712959 | 42.92411932821682 | 46.88365893865526 | False | 35.38277511961722 | False | 0 | 7.541344208599597 | recorded_status |
| 2 | 15419 | 6475 | 8944 | 69990 | 28511 | 22.03029004143449 | 41.99364420520138 | 22.71053277682298 | False | 35.38277511961722 | False | 0 | 6.610869085584156 | recorded_status |
| 3 | 5662 | 2337 | 3325 | 69990 | 28511 | 8.089727103871981 | 41.2751677852349 | 8.196836308793097 | False | 35.38277511961722 | False | 0 | 5.8923926656176775 | recorded_status |
| 4 | 995 | 398 | 597 | 69990 | 28511 | 1.4216316616659523 | 40.0 | 1.3959524394093508 | False | 35.38277511961722 | False | 0 | 4.6172248803827785 | recorded_status |
| 5 | 50 | 15 | 35 | 69990 | 28511 | 0.0714387769681383 | 30.0 | 0.052611272842060956 | False | 35.38277511961722 | False | 0 | -5.3827751196172215 | recorded_status |
| 6 | 3 | 3 | 0 | 69990 | 28511 | 0.0042863266180882984 | 100.0 | 0.010522254568412192 | True | 35.38277511961722 | False | 0 | 64.61722488038278 | recorded_status |
| 7 | 0 | 0 | 0 | 69990 | 28511 | 0.0 | — | 0.0 | True | 35.38277511961722 | False | 0 | — | recorded_status |
| 8 | 0 | 0 | 0 | 69990 | 28511 | 0.0 | — | 0.0 | True | 35.38277511961722 | False | 0 | — | recorded_status |
| 9 | 0 | 0 | 0 | 69990 | 28511 | 0.0 | — | 0.0 | True | 35.38277511961722 | False | 0 | — | recorded_status |
| 10 | 0 | 0 | 0 | 69990 | 28511 | 0.0 | — | 0.0 | True | 35.38277511961722 | False | 0 | — | recorded_status |
| 11 | 0 | 0 | 0 | 69990 | 28511 | 0.0 | — | 0.0 | True | 35.38277511961722 | False | 0 | — | recorded_status |
| 12 | 0 | 0 | 0 | 69990 | 28511 | 0.0 | — | 0.0 | True | 35.38277511961722 | False | 0 | — | recorded_status |
| unknown | 0 | 0 | 0 | 69990 | 28511 | 0.0 | — | 0.0 | True | 35.38277511961722 | False | 0 | — | recorded_status |
| 0 | 52740 | 20866 | 31874 | 69990 | 28511 | 75.35362194599229 | 39.56389836935912 | 73.18578794149626 | False | 39.56389836935912 | False | 0 | 0.0 | up_or_down |
| 1 | 16255 | 7207 | 9048 | 69990 | 28511 | 23.224746392341764 | 44.33712703783451 | 25.277962891515557 | False | 39.56389836935912 | False | 0 | 4.77322866847539 | up_or_down |
| 2 | 918 | 408 | 510 | 69990 | 28511 | 1.3116159451350193 | 44.44444444444444 | 1.431026621304058 | False | 39.56389836935912 | False | 0 | 4.88054607508532 | up_or_down |
| 3 | 74 | 30 | 44 | 69990 | 28511 | 0.1057293899128447 | 40.54054054054054 | 0.10522254568412191 | False | 39.56389836935912 | False | 0 | 0.9766421711814175 | up_or_down |
| 4 | 3 | 0 | 3 | 69990 | 28511 | 0.0042863266180882984 | 0.0 | 0.0 | True | 39.56389836935912 | False | 0 | -39.56389836935912 | up_or_down |
| 5 | 0 | 0 | 0 | 69990 | 28511 | 0.0 | — | 0.0 | True | 39.56389836935912 | False | 0 | — | up_or_down |
| 6 | 0 | 0 | 0 | 69990 | 28511 | 0.0 | — | 0.0 | True | 39.56389836935912 | False | 0 | — | up_or_down |
| 7 | 0 | 0 | 0 | 69990 | 28511 | 0.0 | — | 0.0 | True | 39.56389836935912 | False | 0 | — | up_or_down |
| 8 | 0 | 0 | 0 | 69990 | 28511 | 0.0 | — | 0.0 | True | 39.56389836935912 | False | 0 | — | up_or_down |
| 9 | 0 | 0 | 0 | 69990 | 28511 | 0.0 | — | 0.0 | True | 39.56389836935912 | False | 0 | — | up_or_down |
| 10 | 0 | 0 | 0 | 69990 | 28511 | 0.0 | — | 0.0 | True | 39.56389836935912 | False | 0 | — | up_or_down |
| 11 | 0 | 0 | 0 | 69990 | 28511 | 0.0 | — | 0.0 | True | 39.56389836935912 | False | 0 | — | up_or_down |
| 12 | 0 | 0 | 0 | 69990 | 28511 | 0.0 | — | 0.0 | True | 39.56389836935912 | False | 0 | — | up_or_down |
| unknown | 0 | 0 | 0 | 69990 | 28511 | 0.0 | — | 0.0 | True | 39.56389836935912 | False | 0 | — | up_or_down |

</details>

### Table insulin_metformin_outcomes

Metformin status among patients with recorded insulin.

[Download the complete CSV](assets/tables/analysis/insulin_metformin_outcomes.csv)

<details>
<summary>Show all 3 rows and 16 columns</summary>

| metformin_status | patients | readmissions | no_recorded_readmission | cohort_size | cohort_readmissions | coverage_percent | readmission_rate_percent | share_of_readmissions_percent | small_group | insulin_patients | percent_of_insulin_patients | reference_rate_percent | reference_small_group | reference_group | readmission_rate_difference_pp |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| no_recorded_status | 28424 | 12337 | 16087 | 69990 | 28511 | 40.61151593084726 | 43.40346186321418 | 43.271018203500404 | False | 35722 | 79.57001287721852 | 43.40346186321418 | False | no_recorded_status | 0.0 |
| recorded | 7298 | 2813 | 4485 | 69990 | 28511 | 10.427203886269467 | 38.544806796382574 | 9.866367366981166 | False | 35722 | 20.42998712278148 | 43.40346186321418 | False | no_recorded_status | -4.858655066831609 |
| unknown | 0 | 0 | 0 | 69990 | 28511 | 0.0 | — | 0.0 | True | 35722 | 0.0 | 43.40346186321418 | False | no_recorded_status | — |

</details>

### Table medication_flag_reconciliation

Source flags and retained medication fields compared with omitted source medication fields.

[Download the complete CSV](assets/tables/analysis/medication_flag_reconciliation.csv)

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

### Figure lab_recording_by_outcome

![Read rates alongside the patient counts. The group with both recorded results is small.](assets/figures/analysis/lab_recording_by_outcome.png)

Read rates alongside the patient counts. The group with both recorded results is small.

## Diagnosis count, position and co-occurrence

Among 30,719 patients with exactly nine diagnoses, 13,955 have a recorded readmission (45.43%). Only 73 patients have 10–16 diagnoses. At exactly nine, the rate is 8,606/21,237 (40.52%) with no recorded service history and 5,349/9,482 (56.41%) with recorded history.

The Diabetes position groups are mutually exclusive. The primary-position group has 2,462/5,748 cases (42.83%), the secondary-only group has 8,304/21,830 (38.04%), and the group with no observed Diabetes code in the three positions has 17,745/42,412 (41.84%). All patients in the cohort already have diabetes. The groups describe positions of the supplied codes.

Of the 68,706 patients with all three positions mapped, 28,167 have a recorded readmission (41.00%). The 1,284 with at least one unmapped or missing position have 344 cases (26.79%). The ordering of the three position-group rates is retained when restricted to complete mapping, in a subset with a different outcome composition.

For Circulatory and Diabetes, the four mutually exclusive groups have 11,818/27,133 cases for Circulatory only, 5,251/13,971 for Diabetes only, 5,515/13,607 for both and 5,927/15,279 for neither observed. Relative to neither, Diabetes only is 1.21 percentage points lower overall, 2.13 points higher among patients with history and 1.32 points lower among those without recorded history.

### Table diagnosis_count_outcomes

Outcomes by total diagnosis count, including missing or out-of-range groups if present.

[Download the complete CSV](assets/tables/analysis/diagnosis_count_outcomes.csv)

<details>
<summary>Show all 17 rows and 14 columns</summary>

| number_diagnoses | patients | readmissions | no_recorded_readmission | cohort_size | cohort_readmissions | coverage_percent | readmission_rate_percent | share_of_readmissions_percent | small_group | reference_rate_percent | reference_small_group | reference_group | readmission_rate_difference_pp |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | 193 | 34 | 159 | 69990 | 28511 | 0.27575367909701387 | 17.616580310880828 | 0.11925221844200484 | False | 45.42791106481331 | False | 9 | -27.81133075393248 |
| 2 | 881 | 251 | 630 | 69990 | 28511 | 1.258751250178597 | 28.490351872871738 | 0.8803619655571534 | False | 45.42791106481331 | False | 9 | -16.93755919194157 |
| 3 | 2357 | 702 | 1655 | 69990 | 28511 | 3.3676239462780395 | 29.78362324989393 | 2.462207569008453 | False | 45.42791106481331 | False | 9 | -15.644287814919377 |
| 4 | 4442 | 1452 | 2990 | 69990 | 28511 | 6.346620945849407 | 32.687978388113464 | 5.092771211111501 | False | 45.42791106481331 | False | 9 | -12.739932676699844 |
| 5 | 8881 | 2811 | 6070 | 69990 | 28511 | 12.688955565080725 | 31.651841008895396 | 9.859352530602223 | False | 45.42791106481331 | False | 9 | -13.776070055917913 |
| 6 | 7566 | 2979 | 4587 | 69990 | 28511 | 10.810115730818689 | 39.37351308485329 | 10.448598786433307 | False | 45.42791106481331 | False | 9 | -6.054397979960015 |
| 7 | 7487 | 3152 | 4335 | 69990 | 28511 | 10.69724246320903 | 42.09963937491652 | 11.055382133211744 | False | 45.42791106481331 | False | 9 | -3.3282716898967877 |
| 8 | 7391 | 3146 | 4245 | 69990 | 28511 | 10.560080011430204 | 42.56528209985117 | 11.034337624074919 | False | 45.42791106481331 | False | 9 | -2.8626289649621413 |
| 9 | 30719 | 13955 | 16764 | 69990 | 28511 | 43.89055579368481 | 45.42791106481331 | 48.94602083406404 | False | 45.42791106481331 | False | 9 | 0.0 |
| 10 | 9 | 3 | 6 | 69990 | 28511 | 0.012858979854264894 | 33.333333333333336 | 0.010522254568412192 | True | 45.42791106481331 | False | 9 | -12.094577731479973 |
| 11 | 6 | 4 | 2 | 69990 | 28511 | 0.008572653236176597 | 66.66666666666667 | 0.014029672757882923 | True | 45.42791106481331 | False | 9 | 21.238755601853363 |
| 12 | 6 | 3 | 3 | 69990 | 28511 | 0.008572653236176597 | 50.0 | 0.010522254568412192 | True | 45.42791106481331 | False | 9 | 4.572088935186692 |
| 13 | 10 | 4 | 6 | 69990 | 28511 | 0.014287755393627661 | 40.0 | 0.014029672757882923 | True | 45.42791106481331 | False | 9 | -5.427911064813308 |
| 14 | 5 | 3 | 2 | 69990 | 28511 | 0.0071438776968138305 | 60.0 | 0.010522254568412192 | True | 45.42791106481331 | False | 9 | 14.572088935186692 |
| 15 | 7 | 3 | 4 | 69990 | 28511 | 0.010001428775539363 | 42.857142857142854 | 0.010522254568412192 | True | 45.42791106481331 | False | 9 | -2.5707682076704543 |
| 16 | 30 | 9 | 21 | 69990 | 28511 | 0.042863266180882986 | 30.0 | 0.031566763705236575 | False | 45.42791106481331 | False | 9 | -15.427911064813308 |
| missing | 0 | 0 | 0 | 69990 | 28511 | 0.0 | — | 0.0 | True | 45.42791106481331 | False | 9 | — |

</details>

### Table diagnoses_count_by_history

Outcomes by diagnosis count within each prior-history group.

[Download the complete CSV](assets/tables/analysis/diagnoses_count_by_history.csv)

<details>
<summary>Show all 32 rows and 11 columns</summary>

| history_group | number_diagnoses | patients | readmissions | no_recorded_readmission | cohort_size | cohort_readmissions | coverage_percent | readmission_rate_percent | share_of_readmissions_percent | small_group |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| no_recorded_prior_visits | 1 | 177 | 23 | 154 | 69990 | 28511 | 0.2528932704672096 | 12.994350282485875 | 0.08067061835782681 | False |
| no_recorded_prior_visits | 2 | 736 | 177 | 559 | 69990 | 28511 | 1.0515787969709958 | 24.04891304347826 | 0.6208130195363193 | False |
| no_recorded_prior_visits | 3 | 1958 | 531 | 1427 | 69990 | 28511 | 2.797542506072296 | 27.119509703779368 | 1.8624390586089579 | False |
| no_recorded_prior_visits | 4 | 3617 | 1078 | 2539 | 69990 | 28511 | 5.167881125875125 | 29.80370472767487 | 3.7809968082494474 | False |
| no_recorded_prior_visits | 5 | 7391 | 2088 | 5303 | 69990 | 28511 | 10.560080011430204 | 28.250575023677445 | 7.323489179614885 | False |
| no_recorded_prior_visits | 6 | 5647 | 1951 | 3696 | 69990 | 28511 | 8.06829547078154 | 34.54931822206481 | 6.842972887657395 | False |
| no_recorded_prior_visits | 7 | 5599 | 2128 | 3471 | 69990 | 28511 | 7.999714244892127 | 38.00678692623683 | 7.4637859071937145 | False |
| no_recorded_prior_visits | 8 | 5381 | 2063 | 3318 | 69990 | 28511 | 7.688241177311045 | 38.33859877346218 | 7.235803724878117 | False |
| no_recorded_prior_visits | 9 | 21237 | 8606 | 12631 | 69990 | 28511 | 30.342906129447062 | 40.523614446484906 | 30.184840938585108 | False |
| no_recorded_prior_visits | 10 | 4 | 2 | 2 | 69990 | 28511 | 0.005715102157451064 | 50.0 | 0.0070148363789414615 | True |
| no_recorded_prior_visits | 11 | 3 | 2 | 1 | 69990 | 28511 | 0.0042863266180882984 | 66.66666666666667 | 0.0070148363789414615 | True |
| no_recorded_prior_visits | 12 | 3 | 2 | 1 | 69990 | 28511 | 0.0042863266180882984 | 66.66666666666667 | 0.0070148363789414615 | True |
| no_recorded_prior_visits | 13 | 6 | 1 | 5 | 69990 | 28511 | 0.008572653236176597 | 16.666666666666668 | 0.0035074181894707308 | True |
| no_recorded_prior_visits | 14 | 3 | 1 | 2 | 69990 | 28511 | 0.0042863266180882984 | 33.333333333333336 | 0.0035074181894707308 | True |
| no_recorded_prior_visits | 15 | 3 | 1 | 2 | 69990 | 28511 | 0.0042863266180882984 | 33.333333333333336 | 0.0035074181894707308 | True |
| no_recorded_prior_visits | 16 | 19 | 8 | 11 | 69990 | 28511 | 0.027146735247892555 | 42.10526315789474 | 0.028059345515765846 | True |
| any_recorded_prior_visit | 1 | 16 | 11 | 5 | 69990 | 28511 | 0.022860408629804256 | 68.75 | 0.03858160008417803 | True |
| any_recorded_prior_visit | 2 | 145 | 74 | 71 | 69990 | 28511 | 0.20717245320760108 | 51.03448275862069 | 0.25954894602083406 | False |
| any_recorded_prior_visit | 3 | 399 | 171 | 228 | 69990 | 28511 | 0.5700814402057437 | 42.857142857142854 | 0.599768510399495 | False |
| any_recorded_prior_visit | 4 | 825 | 374 | 451 | 69990 | 28511 | 1.178739819974282 | 45.333333333333336 | 1.3117744028620533 | False |
| any_recorded_prior_visit | 5 | 1490 | 723 | 767 | 69990 | 28511 | 2.1288755536505217 | 48.52348993288591 | 2.5358633509873383 | False |
| any_recorded_prior_visit | 6 | 1919 | 1028 | 891 | 69990 | 28511 | 2.741820260037148 | 53.5695674830641 | 3.605625898775911 | False |
| any_recorded_prior_visit | 7 | 1888 | 1024 | 864 | 69990 | 28511 | 2.6975282183169025 | 54.23728813559322 | 3.5915962260180283 | False |
| any_recorded_prior_visit | 8 | 2010 | 1083 | 927 | 69990 | 28511 | 2.87183883411916 | 53.88059701492537 | 3.7985338991968014 | False |
| any_recorded_prior_visit | 9 | 9482 | 5349 | 4133 | 69990 | 28511 | 13.547649664237749 | 56.41214933558321 | 18.76117989547894 | False |
| any_recorded_prior_visit | 10 | 5 | 1 | 4 | 69990 | 28511 | 0.0071438776968138305 | 20.0 | 0.0035074181894707308 | True |
| any_recorded_prior_visit | 11 | 3 | 2 | 1 | 69990 | 28511 | 0.0042863266180882984 | 66.66666666666667 | 0.0070148363789414615 | True |
| any_recorded_prior_visit | 12 | 3 | 1 | 2 | 69990 | 28511 | 0.0042863266180882984 | 33.333333333333336 | 0.0035074181894707308 | True |
| any_recorded_prior_visit | 13 | 4 | 3 | 1 | 69990 | 28511 | 0.005715102157451064 | 75.0 | 0.010522254568412192 | True |
| any_recorded_prior_visit | 14 | 2 | 2 | 0 | 69990 | 28511 | 0.002857551078725532 | 100.0 | 0.0070148363789414615 | True |
| any_recorded_prior_visit | 15 | 4 | 2 | 2 | 69990 | 28511 | 0.005715102157451064 | 50.0 | 0.0070148363789414615 | True |
| any_recorded_prior_visit | 16 | 11 | 1 | 10 | 69990 | 28511 | 0.015716530932990427 | 9.090909090909092 | 0.0035074181894707308 | True |

</details>

### Table primary_diagnosis_by_history

Outcomes by primary diagnosis group and prior history.

[Download the complete CSV](assets/tables/analysis/primary_diagnosis_by_history.csv)

<details>
<summary>Show all 24 rows and 11 columns</summary>

| history_group | diag_1_group | patients | readmissions | no_recorded_readmission | cohort_size | cohort_readmissions | coverage_percent | readmission_rate_percent | share_of_readmissions_percent | small_group |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| no_recorded_prior_visits | Circulatory | 16309 | 6228 | 10081 | 69990 | 28511 | 23.301900271467353 | 38.18750383223987 | 21.84420048402371 | False |
| no_recorded_prior_visits | Diabetes | 4325 | 1597 | 2728 | 69990 | 28511 | 6.179454207743963 | 36.92485549132948 | 5.601346848584757 | False |
| no_recorded_prior_visits | Digestive | 4754 | 1666 | 3088 | 69990 | 28511 | 6.79239891413059 | 35.044173327724025 | 5.843358703658237 | False |
| no_recorded_prior_visits | Genitourinary | 2477 | 839 | 1638 | 69990 | 28511 | 3.5390770110015715 | 33.871618893823175 | 2.942723860965943 | False |
| no_recorded_prior_visits | Injury | 3421 | 1177 | 2244 | 69990 | 28511 | 4.887841120160023 | 34.40514469453376 | 4.12823120900705 | False |
| no_recorded_prior_visits | Missing | 8 | 2 | 6 | 69990 | 28511 | 0.011430204314902128 | 25.0 | 0.0070148363789414615 | True |
| no_recorded_prior_visits | Musculoskeletal | 3098 | 983 | 2115 | 69990 | 28511 | 4.426346620945849 | 31.73014848289219 | 3.4477920802497284 | False |
| no_recorded_prior_visits | Neoplasms | 1937 | 564 | 1373 | 69990 | 28511 | 2.767538219745678 | 29.117191533298914 | 1.978183858861492 | False |
| no_recorded_prior_visits | Other_E | 1 | 0 | 1 | 69990 | 28511 | 0.001428775539362766 | 0.0 | 0.0 | True |
| no_recorded_prior_visits | Other_V | 425 | 145 | 280 | 69990 | 28511 | 0.6072296042291756 | 34.11764705882353 | 0.508575637473256 | False |
| no_recorded_prior_visits | Other_numeric | 7972 | 2785 | 5187 | 69990 | 28511 | 11.390198599799971 | 34.934771700953334 | 9.768159657675985 | False |
| no_recorded_prior_visits | Respiratory | 7057 | 2676 | 4381 | 69990 | 28511 | 10.08286898128304 | 37.91979594728638 | 9.385851075023675 | False |
| any_recorded_prior_visit | Circulatory | 5081 | 2873 | 2208 | 69990 | 28511 | 7.259608515502214 | 56.54398740405432 | 10.076812458349409 | False |
| any_recorded_prior_visit | Diabetes | 1423 | 865 | 558 | 69990 | 28511 | 2.0331475925132163 | 60.78706957132818 | 3.0339167338921817 | False |
| any_recorded_prior_visit | Digestive | 1734 | 903 | 831 | 69990 | 28511 | 2.4774967852550365 | 52.07612456747405 | 3.1671986250920696 | False |
| any_recorded_prior_visit | Genitourinary | 964 | 497 | 467 | 69990 | 28511 | 1.3773396199457066 | 51.55601659751037 | 1.743186840166953 | False |
| any_recorded_prior_visit | Injury | 1275 | 666 | 609 | 69990 | 28511 | 1.8216888126875268 | 52.23529411764706 | 2.3359405141875067 | False |
| any_recorded_prior_visit | Missing | 2 | 2 | 0 | 69990 | 28511 | 0.002857551078725532 | 100.0 | 0.0070148363789414615 | True |
| any_recorded_prior_visit | Musculoskeletal | 966 | 463 | 503 | 69990 | 28511 | 1.380197171024432 | 47.9296066252588 | 1.6239346217249482 | False |
| any_recorded_prior_visit | Neoplasms | 601 | 266 | 335 | 69990 | 28511 | 0.8586940991570224 | 44.25956738768719 | 0.9329732383992143 | False |
| any_recorded_prior_visit | Other_E | 0 | 0 | 0 | 69990 | 28511 | 0.0 | — | 0.0 | True |
| any_recorded_prior_visit | Other_V | 493 | 291 | 202 | 69990 | 28511 | 0.7043863409058437 | 59.026369168357 | 1.0206586931359827 | False |
| any_recorded_prior_visit | Other_numeric | 3233 | 1638 | 1595 | 69990 | 28511 | 4.619231318759823 | 50.665017012063096 | 5.7451509943530565 | False |
| any_recorded_prior_visit | Respiratory | 2434 | 1385 | 1049 | 69990 | 28511 | 3.4776396628089725 | 56.902218570254725 | 4.8577741924169615 | False |

</details>

### Table diabetes_diagnosis_position_outcomes

The three Diabetes position groups in the full cohort and in patients with all positions mapped.

[Download the complete CSV](assets/tables/analysis/diabetes_diagnosis_position_outcomes.csv)

<details>
<summary>Show all 6 rows and 17 columns</summary>

| diabetes_position | patients | readmissions | no_recorded_readmission | cohort_size | cohort_readmissions | coverage_percent | readmission_rate_percent | share_of_readmissions_percent | small_group | patients_with_incomplete_coding | reference_rate_percent | reference_small_group | reference_group | readmission_rate_difference_pp | scope | scope_patients |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| primary | 5748 | 2462 | 3286 | 69990 | 28511 | 8.212601800257179 | 42.832289491997216 | 8.635263582476938 | False | 525 | 41.83957370555503 | False | not_observed | 0.992715786442183 | full_cohort | 69990 |
| secondary_only | 21830 | 8304 | 13526 | 69990 | 28511 | 31.190170024289184 | 38.03939532753092 | 29.125600645364948 | False | 590 | 41.83957370555503 | False | not_observed | -3.800178378024114 | full_cohort | 69990 |
| not_observed | 42412 | 17745 | 24667 | 69990 | 28511 | 60.59722817545364 | 41.83957370555503 | 62.239135772158114 | False | 169 | 41.83957370555503 | False | not_observed | 0.0 | full_cohort | 69990 |
| primary | 5223 | 2333 | 2890 | 69990 | 28511 | 7.462494642091728 | 44.66781543174421 | 8.182806636035215 | False | 0 | 41.90516772009564 | False | not_observed | 2.762647711648569 | all_three_mapped | 68706 |
| secondary_only | 21240 | 8132 | 13108 | 69990 | 28511 | 30.34719245606515 | 38.28625235404896 | 28.52232471677598 | False | 0 | 41.90516772009564 | False | not_observed | -3.6189153660466786 | all_three_mapped | 68706 |
| not_observed | 42243 | 17702 | 24541 | 69990 | 28511 | 60.35576510930133 | 41.90516772009564 | 62.08831679001087 | False | 0 | 41.90516772009564 | False | not_observed | 0.0 | all_three_mapped | 68706 |

</details>

### Table diagnosis_position_coverage

Outcomes by completeness of the three supplied positions.

[Download the complete CSV](assets/tables/analysis/diagnosis_position_coverage.csv)

<details>
<summary>Show all 3 rows and 12 columns</summary>

| mapped_positions | missing_positions | unmapped_positions | patients | readmissions | no_recorded_readmission | cohort_size | cohort_readmissions | coverage_percent | readmission_rate_percent | share_of_readmissions_percent | small_group |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | 2 | 0 | 243 | 42 | 201 | 69990 | 28511 | 0.34719245606515214 | 17.28395061728395 | 0.14731156395777067 | False |
| 2 | 1 | 0 | 1041 | 302 | 739 | 69990 | 28511 | 1.4873553364766394 | 29.010566762728146 | 1.0592402932201606 | False |
| 3 | 0 | 0 | 68706 | 28167 | 40539 | 69990 | 28511 | 98.1654522074582 | 40.99641952667889 | 98.79344814282207 | False |

</details>

### Table diagnosis_pair_outcomes

Four Circulatory–Diabetes combinations for the full cohort and history strata.

[Download the complete CSV](assets/tables/analysis/diagnosis_pair_outcomes.csv)

<details>
<summary>Show all 12 rows and 16 columns</summary>

| diagnosis_pair | patients | readmissions | no_recorded_readmission | cohort_size | cohort_readmissions | coverage_percent | readmission_rate_percent | share_of_readmissions_percent | small_group | patients_with_incomplete_coding | reference_rate_percent | reference_small_group | reference_group | readmission_rate_difference_pp | history_group |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| circulatory_only | 27133 | 11818 | 15315 | 69990 | 28511 | 38.76696670952993 | 43.555817639037336 | 41.4506681631651 | False | 43 | 38.79180574644938 | False | neither_observed | 4.764011892587959 | all_patients |
| diabetes_only | 13971 | 5251 | 8720 | 69990 | 28511 | 19.961423060437205 | 37.58499749481068 | 18.417452912910807 | False | 981 | 38.79180574644938 | False | neither_observed | -1.206808251638698 | all_patients |
| both | 13607 | 5515 | 8092 | 69990 | 28511 | 19.441348764109158 | 40.53060924524142 | 19.34341131493108 | False | 134 | 38.79180574644938 | False | neither_observed | 1.7388034987920449 | all_patients |
| neither_observed | 15279 | 5927 | 9352 | 69990 | 28511 | 21.830261465923705 | 38.79180574644938 | 20.78846760899302 | False | 126 | 38.79180574644938 | False | neither_observed | 0.0 | all_patients |
| circulatory_only | 7317 | 4128 | 3189 | 69990 | 28511 | 10.45435062151736 | 56.41656416564166 | 14.478622286135176 | False | 8 | 50.74695472305217 | False | neither_observed | 5.66960944258949 | any_recorded_prior_visit |
| diabetes_only | 3374 | 1784 | 1590 | 69990 | 28511 | 4.8206886698099725 | 52.874925903971544 | 6.257234050015783 | False | 145 | 50.74695472305217 | False | neither_observed | 2.127971180919374 | any_recorded_prior_visit |
| both | 3164 | 1729 | 1435 | 69990 | 28511 | 4.520645806543792 | 54.64601769911504 | 6.064326049594893 | False | 19 | 50.74695472305217 | False | neither_observed | 3.899062976062872 | any_recorded_prior_visit |
| neither_observed | 4351 | 2208 | 2143 | 69990 | 28511 | 6.2166023717673955 | 50.74695472305217 | 7.744379362351373 | False | 11 | 50.74695472305217 | False | neither_observed | 0.0 | any_recorded_prior_visit |
| circulatory_only | 19816 | 7690 | 12126 | 69990 | 28511 | 28.31261608801257 | 38.80702462656439 | 26.972045877029917 | False | 35 | 34.031844802342604 | False | neither_observed | 4.775179824221787 | no_recorded_prior_visits |
| diabetes_only | 10597 | 3467 | 7130 | 69990 | 28511 | 15.140734390627232 | 32.71680664338964 | 12.160218862895023 | False | 836 | 34.031844802342604 | False | neither_observed | -1.3150381589529658 | no_recorded_prior_visits |
| both | 10443 | 3786 | 6657 | 69990 | 28511 | 14.920702957565366 | 36.25395001436369 | 13.279085265336185 | False | 115 | 34.031844802342604 | False | neither_observed | 2.2221052120210842 | no_recorded_prior_visits |
| neither_observed | 10928 | 3719 | 7209 | 69990 | 28511 | 15.613659094156308 | 34.031844802342604 | 13.044088246641648 | False | 115 | 34.031844802342604 | False | neither_observed | 0.0 | no_recorded_prior_visits |

</details>

### Table analysis_evaluation_map

The four analysis directions and the patient groups, metrics and source tables for Weka comparisons.

[Download the complete CSV](assets/tables/analysis/analysis_evaluation_map.csv)

| direction_id | direction | finding | limitation | weka_comparison | metrics | evaluation_dataset | source_tables |
| --- | --- | --- | --- | --- | --- | --- | --- |
| cohort_composition | Cohort composition and outcome coverage | Readmission was 40.74% (28,511/69,990) in the full cohort and 41.02% (27,375/66,738) among patients with a clear discharge description. | The representative cohort and source observation coverage define the scope of the rates. | Verify patient counts and class prevalence for the comparison split. If a discharge-description sensitivity check is reported, apply the same scope to all approaches without changing the evaluation cohort. | Patients, recorded readmissions, and class prevalence in the comparison split. | Validation, following development on Train | cohort_stage_composition.csv, discharge_status_sensitivity.csv |
| prior_service_use | Prior service use and admission context | The fixed prior-visit alert captured 9,849 of 28,511 recorded readmissions with complete histories and missed 18,662. | An alert uses recorded history. The two fixed condition pairs are descriptive references for mined rules. | Compare the fixed prior-visit alert with the model on the same patients and examine errors among patients with zero recorded visits. For mined history and stay rules, compare the intersection with its component conditions. | Precision, recall, alerts, false positives, and missed cases. For mined rules, matched patients, matched readmissions, coverage, support, confidence, and lift. | Validation, following development on Train | prior_visit_summary.csv, history_rule_confusion_matrix.csv, prior_history_by_admission_type.csv, stay_by_admission_type_and_history.csv, rule_comparisons.csv |
| clinical_documentation | Laboratory recording and treatment documentation | Admission code 6 accounted for 215/246 patients with both results. Within that code, the coverage was 215/4,516. | Some admission codes have unclear descriptions. Recording patterns and medication flags describe documentation. | Compare model performance across laboratory recording groups and assess coverage and positive cases reached by rules involving recorded tests or medications. | Patients and positives per group, precision and recall by recording pattern, and rule coverage. | Validation, following development on Train | lab_recording_by_context.csv, lab_results_by_outcome.csv, insulin_metformin_outcomes.csv, medication_flag_reconciliation.csv |
| diagnosis_coding | Diagnosis burden and coding coverage | The Diabetes code group appeared in the primary position for 5,748 patients and only in secondary positions for another 21,830. | These groups describe three supplied positions in a cohort of patients with diabetes. | Compare errors across diagnosis coding groups. When testing an alternative diagnosis representation, use the same development patients and report coverage alongside performance. | Patients, positive cases, and error counts by diagnosis coding group alongside precision and recall. | Validation, following development on Train | diagnosis_count_outcomes.csv, diabetes_diagnosis_position_outcomes.csv, diagnosis_pair_outcomes.csv |

### Figure diabetes_diagnosis_position_outcomes

![Compare the size and within-group readmission rate of each Diabetes position group.](assets/figures/analysis/diabetes_diagnosis_position_outcomes.png)

Compare the size and within-group readmission rate of each Diabetes position group.
