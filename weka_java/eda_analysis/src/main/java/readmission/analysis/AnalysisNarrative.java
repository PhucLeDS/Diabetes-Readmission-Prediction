package readmission.analysis;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import readmission.shared.CsvTable;
import readmission.shared.TableRows.Row;

import static readmission.analysis.EvaluationMap.*;

final class AnalysisNarrative {
    record Finding(String title, String text, List<String> sources) {
        Finding(String title, String text, String... sources) {
            this(title, text, List.of(sources));
        }
    }

    private final AnalysisData data;
    private final Map<String, CsvTable> tables;

    AnalysisNarrative(AnalysisData data, Map<String, CsvTable> tables) {
        this.data = data;
        this.tables = tables;
    }

    List<Finding> cohort() {
        var scope = rows(tables, "cohort_stage_composition");
        var ages = scope.stream().filter(row -> row.matches("attribute", "age") && row.matches("level", "[80-90)")).toList();
        var source = data.cohort;
        var outcomes = rows(tables, "discharge_status_sensitivity");
        var all = find(outcomes, "discharge_status", "all_patients");
        var clear = find(outcomes, "discharge_status", "clear_description");
        var unclear = find(outcomes, "discharge_status", "unclear_description");
        return List.of(new Finding("From encounters to patients",
                "Eligibility removed %s of %s cleaned encounters. Selecting the smallest eligible encounter ID per patient "
                        .formatted(integer(source.cleaned().rows().size() - source.eligible().rows().size()),
                                integer(source.cleaned().rows().size()))
                        + "reduced %s eligible encounters to %s representative records. The encounter ID establishes the selection rule. "
                        .formatted(integer(source.eligible().rows().size()), integer(data.patients.size()))
                        + "Encounter chronology is unavailable."
                        + (ages.size() == 3 ? " Ages 80 to 89 accounted for %s of cleaned encounters, %s of eligible encounters and %s of selected patients."
                        .formatted(stageShare(ages.get(0)), stageShare(ages.get(1)), stageShare(ages.get(2))) : ""),
                "cohort_stage_composition"),
                new Finding("Sensitivity to unclear discharge descriptions",
                        "The recorded readmission rate was %s among patients with an unclear description and %s among patients "
                                .formatted(rate(unclear), rate(clear))
                                + "with a clear description. Restricting the descriptive calculation to clear descriptions changes "
                                + "the full-cohort rate of %s by %s percentage points."
                                .formatted(rate(all), signed(clear.number("readmission_rate_percent") - all.number("readmission_rate_percent"))),
                        "discharge_status_sensitivity"));
    }

    List<Finding> service() {
        var history = rows(tables, "prior_visit_summary");
        var no = find(history, "history_group", data.noVisits());
        var any = find(history, "history_group", data.anyVisit());
        var alert = rows(tables, "history_rule_confusion_matrix").getFirst();
        var comparisonsByRule = rows(tables, "rule_comparisons");
        var rules = comparisonsByRule.stream().filter(row -> row.matches("history_condition", "prior_inpatient")).toList();
        var zeroVisitRules = comparisonsByRule.stream()
                .filter(row -> row.matches("history_condition", data.noVisits()) && row.matches("condition", "A_and_B")).toList();
        var comparisons = rows(tables, "prior_history_by_admission_type").stream()
                .filter(row -> row.matches("history_group", data.anyVisit()) && row.matches("selected_for_detail", "True"))
                .toList();
        var inpatient = rows(tables, "prior_inpatient_levels");
        return List.of(new Finding("A high rate can cover a minority of cases",
                "The rate was %s for at least one prior visit and %s for zero recorded visits. The zero-visit group "
                        .formatted(rate(any), rate(no))
                        + "accounted for %s of all recorded readmissions. The fixed prior-visit alert had %s precision "
                        .formatted(share(no.count("readmissions"), data.totalPositive), pct(alert.number("precision_percent")))
                        + "and %s recall, with %s false positives and %s missed cases. ".formatted(pct(alert.number("recall_percent")),
                        integer(alert.count("false_positives")), integer(alert.count("false_negatives")))
                        + "Rates by prior inpatient count were " + String.join(", ",
                        inpatient.stream().map(row -> row.text("inpatient_level") + " visits " + rate(row)).toList()) + ".",
                "prior_visit_summary", "history_rule_confusion_matrix", "prior_inpatient_levels"),
                new Finding("Admission context and services during the encounter",
                        "The full-cohort history gap was %s percentage points. In the selected admission types, the gaps were %s. "
                                .formatted(signed(any.number("readmission_rate_percent") - no.number("readmission_rate_percent")),
                                        String.join(", ", comparisons.stream().map(row -> row.text("description") + " "
                                                + signed(row.number("readmission_rate_difference_pp")) + " pp").toList()))
                                + emergencyStay()
                                + " Both the stay and service counts describe the same encounter. These contrasts can reflect patient composition "
                                + "and time available to record services.",
                        "prior_history_by_admission_type", "stay_by_history", "stay_by_admission_type_and_history",
                        "current_services_by_admission_type_and_history"),
                new Finding("Confidence and case coverage for the fixed rules",
                        ruleFinding(rules) + " " + zeroVisitRules.stream().map(row ->
                                "Combining zero recorded visits with a stay of %s days matched %s at %s confidence. Confidence differed from the history condition by %s points and the stay condition by %s points."
                                        .formatted(row.text("stay_group"), countMatch(row), pct(row.number("confidence_percent")),
                                                signed(row.number("confidence_difference_vs_a_pp")),
                                                signed(row.number("confidence_difference_vs_b_pp"))))
                                .collect(java.util.stream.Collectors.joining(" "))
                                + " Compare rule intersections with their component conditions on the same evaluation patients.",
                        "rule_comparisons"));
    }

    private String emergencyStay() {
        var stays = rows(tables, "stay_by_admission_type_and_history").stream()
                .filter(row -> row.matches("admission_type_id", "1") && row.matches("history_group", data.noVisits())).toList();
        var measures = rows(tables, "current_services_by_admission_type_and_history").stream()
                .filter(row -> row.matches("admission_type_id", "1") && row.matches("history_group", data.noVisits())
                        && row.matches("measure", "num_lab_procedures")).toList();
        if (!has(stays, "stay_group", "1-3", "8-14") || !has(measures, "stay_group", "1-3", "8-14")) {
            return "";
        }
        return "Among Emergency admissions with zero recorded prior visits, the rate was %s for 1–3 days and %s for 8–14 days. "
                .formatted(rate(find(stays, "stay_group", "1-3")), rate(find(stays, "stay_group", "8-14")))
                + "The median numbers of laboratory procedures were %s and %s, respectively."
                .formatted(compact(find(measures, "stay_group", "1-3").number("median")),
                        compact(find(measures, "stay_group", "8-14").number("median")));
    }

    private static String ruleFinding(List<Row> rules) {
        if (rules.isEmpty()) {
            return "The rule comparison table reports matched patients, recorded readmissions, coverage, confidence and lift.";
        }
        var baseline = find(rules, "condition", "A");
        var combined = find(rules, "condition", "A_and_B");
        return "The condition for a prior inpatient visit matched %s recorded readmissions among %s patients. "
                .formatted(integer(baseline.count("matched_readmissions")), integer(baseline.count("matched_patients")))
                + "Adding a stay of %s days changed confidence by %s percentage points to %s and left %s recorded readmissions among %s patients. "
                .formatted(combined.text("stay_group"), signed(combined.number("confidence_difference_vs_a_pp")),
                        pct(combined.number("confidence_percent")), integer(combined.count("matched_readmissions")), integer(combined.count("matched_patients")))
                + "The combined condition reached %s fewer recorded readmissions and covered %s of the cohort."
                .formatted(integer(baseline.count("matched_readmissions") - combined.count("matched_readmissions")),
                        pct(combined.number("coverage_percent")))
                + "Its confidence differed from the stay condition alone by %s percentage points."
                .formatted(signed(combined.number("confidence_difference_vs_b_pp")));
    }

    List<Finding> clinical() {
        var overall = rows(tables, "lab_recording_by_outcome");
        var both = find(overall, "recording_pattern", "both");
        var neither = find(overall, "recording_pattern", "neither");
        var context = rows(tables, "lab_recording_by_context").stream()
                .filter(row -> row.matches("stratification", "admission_type_id")).toList();
        var top = context.stream().filter(row -> row.matches("recording_pattern", "both"))
                .max(java.util.Comparator.comparingInt(row -> row.count("patients"))).orElseThrow();
        var within = context.stream().filter(row -> row.matches("stratum", top.text("stratum"))).toList();
        var withinNeither = find(within, "recording_pattern", "neither");
        var labHistory = rows(tables, "lab_recording_by_context").stream().filter(row ->
                row.matches("stratification", "history_group") && row.matches("recording_pattern", "both")).toList();
        var withHistory = find(labHistory, "stratum", data.anyVisit());
        var withoutHistory = find(labHistory, "stratum", data.noVisits());
        var scope = rows(tables, "insulin_metformin_outcomes");
        var recorded = find(scope, "metformin_status", "recorded");
        var none = find(scope, "metformin_status", "no_recorded_status");
        var experiments = rows(tables, "lab_results_by_outcome");
        var a1c = find(experiments, "column", "A1Cresult");
        var glucoseResults = experiments.stream().filter(row -> row.matches("column", "max_glu_serum")).toList();
        var glucose = glucoseResults.getFirst();
        var reconciliation = rows(tables, "medication_flag_reconciliation").stream()
                .filter(row -> row.matches("excluded_status", "matching_status_recorded")).toList();
        var prescribed = find(reconciliation, "source_flag", "diabetesMed");
        var changed = find(reconciliation, "source_flag", "change");
        return List.of(new Finding("Coverage and the contrast within admission type",
                "Both results were recorded for %s of the cohort. Admission type %s (%s) accounts for %s of patients with both results, "
                        .formatted(share(both.count("patients"), data.patients.size()), top.text("stratum"), top.text("description"),
                                share(top.count("patients"), top.count("pattern_patients")))
                        + "and %s of patients within that admission type had both results. ".formatted(
                                share(top.count("patients"), top.count("stratum_patients")))
                        + "Both results were also uncommon in the history groups, with %s for at least one prior visit and %s for zero recorded visits. "
                        .formatted(share(withHistory.count("patients"), withHistory.count("stratum_patients")),
                                share(withoutHistory.count("patients"), withoutHistory.count("stratum_patients")))
                        + "The readmission rates were %s with both results and %s with neither across the cohort, a gap of %s points. "
                        .formatted(rate(both), rate(neither), signed(both.number("readmission_rate_percent") - neither.number("readmission_rate_percent")))
                        + "Within that admission type, the rates were %s and %s, a gap of %s points. "
                        .formatted(rate(top), rate(withinNeither),
                                signed(top.number("readmission_rate_percent") - withinNeither.number("readmission_rate_percent")))
                        + "The lookup description and selective result recording limit interpretation.",
                "lab_recording_by_outcome", "lab_recording_by_context"),
                new Finding("Denominators for recorded result levels",
                        "Result coverage uses the full cohort. Result-level distributions use %s recorded HbA1c results or %s recorded glucose results. "
                                .formatted(integer(a1c.count("recorded_result_patients")), integer(glucose.count("recorded_result_patients")))
                                + "For glucose, the rate was %s at >300 and %s at Norm. Each rate uses patients at that result level. "
                                .formatted(rate(find(glucoseResults, "value", ">300")), rate(find(glucoseResults, "value", "Norm")))
                                + "Literal None means no result was recorded. Blank or unrecognized values are unknown.",
                        "lab_results_by_outcome"),
                new Finding("Medication documentation and source flags",
                        "Among patients with a recorded insulin status, %s also had a recorded metformin status. "
                                .formatted(share(recorded.count("patients"), recorded.count("insulin_patients")))
                                + "The rates were %s with recorded metformin and %s with metformin status No. "
                                .formatted(rate(recorded), rate(none))
                                + "The source fields outside the retained set supplied matching statuses for %s patients with diabetesMed = Yes "
                                .formatted(share(prescribed.count("patients"), prescribed.count("comparison_patients")))
                                + "and %s with change = Ch among patients without the corresponding retained status. "
                                .formatted(share(changed.count("patients"), changed.count("comparison_patients")))
                                + "Counts and dose adjustments use the retained medication fields. "
                                + "Differences describe documentation and patient groups. Treatment effects and timing remain unverified.",
                        "treatment_by_outcome", "insulin_metformin_outcomes", "medication_flag_reconciliation", "medication_count_outcomes"));
    }

    List<Finding> diagnoses() {
        var counts = rows(tables, "diagnosis_count_outcomes");
        var nine = find(counts, data.diagnosisCount, "9");
        int above = counts.stream().filter(row -> !row.matches(data.diagnosisCount, "missing")
                && row.number(data.diagnosisCount) > 9).mapToInt(row -> row.count("patients")).sum();
        var nineByHistory = rows(tables, "diagnoses_count_by_history").stream()
                .filter(row -> row.matches(data.diagnosisCount, "9")).toList();
        String historyContrast = "";
        if (has(nineByHistory, "history_group", data.noVisits(), data.anyVisit())) {
            historyContrast = "At nine diagnoses, the rates were %s with zero recorded prior visits and %s with at least one. "
                    .formatted(rate(find(nineByHistory, "history_group", data.noVisits())),
                            rate(find(nineByHistory, "history_group", data.anyVisit())));
        }
        var positions = rows(tables, "diabetes_diagnosis_position_outcomes");
        var coverage = rows(tables, "diagnosis_position_coverage");
        int complete = coverage.stream().filter(row -> row.count("mapped_positions") == 3).mapToInt(row -> row.count("patients")).sum();
        int completePositive = coverage.stream().filter(row -> row.count("mapped_positions") == 3).mapToInt(row -> row.count("readmissions")).sum();
        var pairs = rows(tables, "diagnosis_pair_outcomes").stream().filter(row -> row.matches("diagnosis_pair", "diabetes_only")).toList();
        return List.of(new Finding("Total diagnosis count and supplied positions",
                "Exactly nine diagnoses accounted for %s patients with a readmission rate of %s. "
                        .formatted(integer(nine.count("patients")), rate(nine))
                        + historyContrast
                        + "%s patients had more than nine diagnoses. The source supplies only three ICD-9 positions for code-level analysis."
                        .formatted(integer(above)),
                "diagnosis_count_outcomes", "diagnoses_count_by_history", "diagnosis_position_coverage"),
                new Finding("Coverage sensitivity and Diabetes code position",
                        "Patients with at least one missing or unmapped position had a readmission rate of %s. "
                                .formatted(share(data.totalPositive - completePositive, data.patients.size() - complete))
                                + "Patients with three mapped positions had a rate of %s. Across the full cohort, the position rates were %s. "
                                .formatted(share(completePositive, complete), positionRates(positions, "full_cohort"))
                                + "With three mapped positions, the rates were %s. The supplied codes describe recorded positions in a cohort already defined by diabetes."
                                .formatted(positionRates(positions, "all_three_mapped")),
                        "diabetes_diagnosis_position_outcomes", "diagnosis_position_coverage"),
                new Finding("Co-occurrence and prior service history",
                        "Each patient belongs to one Circulatory–Diabetes co-occurrence group within each scope. "
                                + "Compared with neither code group observed, the Diabetes-only rate differed by %s points overall, "
                                .formatted(signed(find(pairs, "history_group", "all_patients").number("readmission_rate_difference_pp")))
                                + "%s points with a recorded prior visit and %s points with zero recorded visits."
                                .formatted(signed(find(pairs, "history_group", data.anyVisit()).number("readmission_rate_difference_pp")),
                                        signed(find(pairs, "history_group", data.noVisits()).number("readmission_rate_difference_pp"))),
                        "diagnosis_pair_outcomes"));
    }

    private static String positionRates(List<Row> rows, String scope) {
        return String.join(", ", rows.stream().filter(row -> row.matches("scope", scope)).map(row ->
                row.text("diabetes_position").replace('_', ' ') + " " + rate(row)).toList());
    }

    private static boolean has(List<Row> rows, String column, String... values) {
        return java.util.Arrays.stream(values).allMatch(value -> rows.stream().anyMatch(row -> row.matches(column, value)));
    }

    private static String countMatch(Row row) {
        return integer(row.count("matched_readmissions")) + "/" + integer(row.count("matched_patients"));
    }

    private static String stageShare(Row row) { return share(row.count("count"), row.count("stage_total")); }

    private static String share(int numerator, int denominator) {
        return pct(OutcomeTable.percent(numerator, denominator)) + " (" + integer(numerator) + "/" + integer(denominator) + ")";
    }

    private static String pct(double value) {
        return Double.isNaN(value) ? "undefined" : String.format(Locale.US, "%.2f%%", value);
    }

    private static String signed(double value) {
        return Double.isNaN(value) ? "undefined" : String.format(Locale.US, "%+.2f", value);
    }

    private static String compact(double value) {
        return Double.isNaN(value) ? "undefined" : java.math.BigDecimal.valueOf(value).stripTrailingZeros().toPlainString();
    }
}
