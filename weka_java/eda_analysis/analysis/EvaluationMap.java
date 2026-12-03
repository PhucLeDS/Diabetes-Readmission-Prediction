package analysis;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import shared.CsvTable;
import shared.ProfileTable;
import shared.TableRows;

final class EvaluationMap {
    private EvaluationMap() {}

    static CsvTable build(AnalysisData data, Map<String, CsvTable> tables) {
        var table = new ProfileTable("direction_id", "direction", "finding", "limitation", "weka_comparison",
                "metrics", "evaluation_dataset", "source_tables");
        var discharge = rows(tables, "discharge_status_sensitivity");
        var overall = find(discharge, "discharge_status", "all_patients");
        var clear = find(discharge, "discharge_status", "clear_description");
        add(table, data, "cohort_composition",
                "Readmission was %s in the full cohort and %s among patients with a clear discharge description."
                        .formatted(rate(overall), rate(clear)),
                "The representative cohort and source observation coverage define the scope of the rates.",
                "Patients, recorded readmissions, and class prevalence in the comparison split.",
                "cohort_stage_composition.csv, discharge_status_sensitivity.csv");

        var alert = rows(tables, "history_rule_confusion_matrix").getFirst();
        int captured = alert.count("true_positives");
        int missed = alert.count("false_negatives");
        add(table, data, "prior_service_use",
                "The fixed prior-visit alert captured %s of %s recorded readmissions with complete histories and missed %s."
                        .formatted(integer(captured), integer(captured + missed), integer(missed)),
                "An alert uses recorded history. The two fixed condition pairs are descriptive references for mined rules.",
                "Precision, recall, alerts, false positives, and missed cases. For mined rules, matched patients, "
                        + "matched readmissions, coverage, support, confidence, and lift.",
                "prior_visit_summary.csv, history_rule_confusion_matrix.csv, prior_history_by_admission_type.csv, "
                        + "stay_by_admission_type_and_history.csv, rule_comparisons.csv");

        String both = leadingAdmissionWithBothResults(rows(tables, "lab_recording_by_context"))
                .map(top -> ("Admission code %s accounted for %s/%s patients with both results. "
                        + "Within that code, the coverage was %s/%s.")
                        .formatted(top.text("stratum"), integer(top.count("patients")), integer(top.count("pattern_patients")),
                                integer(top.count("patients")), integer(top.count("stratum_patients"))))
                .orElse("No patient had both results recorded.");
        add(table, data, "clinical_documentation", both,
                "Some admission codes have unclear descriptions. Recording patterns and medication flags describe documentation.",
                "Patients and positives per group, precision and recall by recording pattern, and rule coverage.",
                "lab_recording_by_context.csv, lab_results_by_outcome.csv, insulin_metformin_outcomes.csv, medication_flag_reconciliation.csv");

        var positions = rows(tables, "diabetes_diagnosis_position_outcomes").stream()
                .filter(row -> row.matches("scope", "full_cohort")).toList();
        int primary = find(positions, "diabetes_position", "primary").count("patients");
        int secondary = find(positions, "diabetes_position", "secondary_only").count("patients");
        add(table, data, "diagnosis_coding",
                "The Diabetes code group appeared in the primary position for %s patients and only in secondary positions for another %s."
                        .formatted(integer(primary), integer(secondary)),
                "These groups describe three supplied positions in a cohort of patients with diabetes.",
                "Patients, positive cases, and error counts by diagnosis coding group alongside precision and recall.",
                "diagnosis_count_outcomes.csv, diabetes_diagnosis_position_outcomes.csv, diagnosis_pair_outcomes.csv");
        return table.csv();
    }

    private static void add(ProfileTable table, AnalysisData data, String id, String finding, String limitation,
                            String metrics, String sources) {
        var config = data.direction(id);
        table.add(id, config.get("title").getAsString(), finding, limitation, config.get("evaluation").getAsString(),
                metrics, "Validation, following development on Train", sources);
    }

    static Optional<TableRows.Row> leadingAdmissionWithBothResults(List<TableRows.Row> context) {
        return context.stream()
                .filter(row -> row.matches("stratification", "admission_type_id")
                        && row.matches("recording_pattern", "both") && row.count("patients") > 0)
                .min(Comparator.comparingInt((TableRows.Row row) -> row.count("patients")).reversed()
                        .thenComparing(row -> row.text("stratum")));
    }

    static List<TableRows.Row> rows(Map<String, CsvTable> tables, String table) {
        return TableRows.of(tables.get(table));
    }

    static TableRows.Row find(List<TableRows.Row> rows, String column, String value) {
        return rows.stream().filter(row -> row.matches(column, value)).findFirst().orElseThrow();
    }

    static String rate(TableRows.Row row) {
        return row.count("patients") == 0 ? "undefined" : String.format(Locale.US, "%.2f%% (%s/%s)",
                row.number("readmission_rate_percent"), integer(row.count("readmissions")), integer(row.count("patients")));
    }

    static String integer(int value) { return String.format(Locale.US, "%,d", value); }
}
