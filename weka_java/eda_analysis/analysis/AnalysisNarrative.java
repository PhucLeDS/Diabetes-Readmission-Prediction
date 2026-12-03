package analysis;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import shared.CsvTable;
import shared.TableRows.Row;

import static analysis.EvaluationMap.*;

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
        var admissionGaps = comparisons.stream()
                .filter(row -> Double.isFinite(row.number("readmission_rate_difference_pp")))
                .map(row -> row.text("description") + " " + signed(row.number("readmission_rate_difference_pp")) + " pp")
                .toList();
        double overallGap = any.number("readmission_rate_percent") - no.number("readmission_rate_percent");
        String historyGaps = Double.isFinite(overallGap)
                ? "The full-cohort history gap was %s percentage points. ".formatted(signed(overallGap))
                : "The full-cohort history gap is unavailable because one comparison group has no patients. ";
        String contextGaps = admissionGaps.isEmpty() ? "No selected admission type had both history groups. "
                : "In the selected admission types, the available gaps were %s. ".formatted(String.join(", ", admissionGaps));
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
                        historyGaps + contextGaps + stayContrast() + emergencyStay()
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

    private String stayContrast() {
        var stays = rows(tables, "stay_by_history");
        var gaps = new java.util.ArrayList<String>();
        for (var interval : data.stayGroups) {
            var band = stays.stream().filter(row -> row.matches("stay_group", interval.label())).toList();
            var no = find(band, "history_group", data.noVisits());
            var any = find(band, "history_group", data.anyVisit());
            double gap = any.number("readmission_rate_percent") - no.number("readmission_rate_percent");
            if (Double.isFinite(gap)) {
                gaps.add("%s pp for %s days".formatted(signed(gap), interval.label().replace("-", "–")));
            }
        }
        return gaps.isEmpty() ? "No stay interval had both history groups. "
                : "The within-stay readmission gap for any prior visit versus zero visits was %s. "
                        .formatted(String.join(", ", gaps));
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
                laboratoryContrast(),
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

    private String laboratoryContrast() {
        var overall = rows(tables, "lab_recording_by_outcome");
        var both = find(overall, "recording_pattern", "both");
        var neither = find(overall, "recording_pattern", "neither");
        String caseCoverage = "Of all recorded readmissions, %s had both results and %s had neither. "
                .formatted(share(both.count("readmissions"), data.totalPositive),
                        share(neither.count("readmissions"), data.totalPositive));
        if (both.count("patients") == 0) {
            return "No patient had both results recorded. "
                    + "The readmission rate with neither result was %s. ".formatted(rate(neither)) + caseCoverage;
        }

        var context = rows(tables, "lab_recording_by_context");
        var history = context.stream().filter(row -> row.matches("stratification", "history_group")
                && row.matches("recording_pattern", "both")).map(row -> "%s for %s"
                .formatted(share(row.count("patients"), row.count("stratum_patients")), historyLabel(row.text("stratum"))))
                .toList();
        String coverage = "Both results were recorded for %s of the cohort. "
                .formatted(share(both.count("patients"), data.patients.size()));
        String historyCoverage = history.isEmpty() ? ""
                : "Coverage by observed history group was %s. ".formatted(String.join(", ", history));
        return coverage + historyCoverage + labRates(both, neither, "Across the cohort") + caseCoverage
                + leadingAdmissionWithBothResults(context).map(top -> {
                    var within = context.stream().filter(row -> row.matches("stratification", "admission_type_id")
                            && row.matches("stratum", top.text("stratum"))).toList();
                    return "Admission type %s (%s) accounted for %s of patients with both results. "
                            .formatted(top.text("stratum"), top.text("description"),
                                    share(top.count("patients"), top.count("pattern_patients")))
                            + "Within that admission type, %s had both results. "
                            .formatted(share(top.count("patients"), top.count("stratum_patients")))
                            + labRates(top, find(within, "recording_pattern", "neither"), "Within that admission type");
                }).orElse("")
                + "The lookup description and selective result recording limit interpretation.";
    }

    private static String labRates(Row both, Row neither, String scope) {
        double gap = both.number("readmission_rate_percent") - neither.number("readmission_rate_percent");
        return "%s, the readmission rates were %s with both results and %s with neither"
                .formatted(scope, rate(both), rate(neither))
                + (Double.isFinite(gap) ? ", a gap of %s points. ".formatted(signed(gap)) : ". ");
    }

    private String historyLabel(String history) {
        if (history.equals(data.anyVisit())) {
            return "at least one prior visit";
        }
        return history.equals(data.noVisits()) ? "zero recorded prior visits" : "unknown history";
    }

    List<Finding> diagnoses() {
        var counts = rows(tables, "diagnosis_count_outcomes");
        var nine = find(counts, data.diagnosisCount, "9");
        int above = counts.stream().filter(row -> !row.matches(data.diagnosisCount, "missing")
                && row.number(data.diagnosisCount) > 9).mapToInt(row -> row.count("patients")).sum();
        var nineByHistory = rows(tables, "diagnoses_count_by_history").stream()
                .filter(row -> row.matches(data.diagnosisCount, "9")).toList();
        String historyContrast = "";
        long observedAtNine = nineByHistory.stream().filter(row -> row.count("patients") > 0
                && (row.matches("history_group", data.noVisits()) || row.matches("history_group", data.anyVisit()))).count();
        if (observedAtNine == 2) {
            historyContrast = "At nine diagnoses, the rates were %s with zero recorded prior visits and %s with at least one. "
                    .formatted(rate(find(nineByHistory, "history_group", data.noVisits())),
                            rate(find(nineByHistory, "history_group", data.anyVisit())));
        }
        var positions = rows(tables, "diabetes_diagnosis_position_outcomes");
        var coverage = rows(tables, "diagnosis_position_coverage");
        int complete = coverage.stream().filter(row -> row.count("mapped_positions") == 3).mapToInt(row -> row.count("patients")).sum();
        int completePositive = coverage.stream().filter(row -> row.count("mapped_positions") == 3).mapToInt(row -> row.count("readmissions")).sum();
        var pairs = rows(tables, "diagnosis_pair_outcomes").stream()
                .filter(row -> row.matches("diagnosis_pair", "diabetes_only")
                        && Double.isFinite(row.number("readmission_rate_difference_pp"))).toList();
        var pairGaps = pairs.stream().map(row -> "%s points %s".formatted(
                signed(row.number("readmission_rate_difference_pp")), row.matches("history_group", "all_patients")
                        ? "overall" : "for " + historyLabel(row.text("history_group")))).toList();
        String pairContrast = pairGaps.isEmpty() ? "No scope had enough observed groups to calculate the rate difference."
                : "Compared with neither code group observed, the Diabetes-only rate differed by "
                        + String.join(", ", pairGaps) + ".";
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
                                + pairContrast,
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
        return denominator == 0 ? "undefined"
                : pct(OutcomeTable.percent(numerator, denominator)) + " (" + integer(numerator) + "/" + integer(denominator) + ")";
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
