package analysis;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.function.Function;
import analysis.AnalysisData.Patient;
import shared.CsvTable;
import shared.NumericSummary;

import static analysis.AnalysisData.*;
import static analysis.OutcomeTable.*;

final class ServiceAnalysis {
    private static final String HISTORY = "history_group";
    private static final String TYPE = "admission_type_id";
    private static final String SOURCE = "admission_source_id";
    private static final String STAY = "stay_group";
    private static final List<String> STAY_DETAIL_COLUMNS = List.of(TYPE, STAY, HISTORY, "patients", "readmissions",
            "no_recorded_readmission", "cohort_size", "cohort_readmissions", "coverage_percent",
            "readmission_rate_percent", "share_of_readmissions_percent", "small_group", "reference_rate_percent",
            "reference_small_group", "reference_group", "readmission_rate_difference_pp", "description", "lookup_status");
    private static final List<String> SERVICE_DETAIL_COLUMNS = List.of(TYPE, HISTORY, STAY, "measure", "patients",
            "valid", "zero_count", "q1", "median", "q3", "missing", "zero_percent_of_valid", "small_group",
            "description", "lookup_status");

    private ServiceAnalysis() {}

    static void addTables(AnalysisData data, Map<String, CsvTable> tables) {
        var all = data.patients;
        var byHistory = group(all, p -> List.of(p.history()));
        tables.put("prior_visit_summary", summarize(data, List.of(HISTORY), single(data.histories), byHistory));

        var no = count(byHistory, List.of(data.noVisits()));
        var any = count(byHistory, List.of(data.anyVisit()));
        var unknown = count(byHistory, List.of(UNKNOWN));
        tables.put("history_rule_confusion_matrix", csv(List.of(fields("cohort_size", all.size(),
                "evaluated_patients", no.patients() + any.patients(), "unknown_history_patients", unknown.patients(),
                "unknown_history_readmissions", unknown.readmissions(), "alerts", any.patients(),
                "true_positives", any.readmissions(), "false_positives", any.negatives(),
                "false_negatives", no.readmissions(), "true_negatives", no.negatives(),
                "precision_percent", any.rate(), "recall_percent", percent(any.readmissions(), no.readmissions() + any.readmissions())))));

        List<List<String>> combinations = List.of(List.of());
        for (String ignored : data.visits) {
            combinations = cross(combinations, List.of("no", "yes"));
        }
        if (unknown.patients() > 0) {
            combinations = new ArrayList<>(combinations);
            combinations.add(java.util.Collections.nCopies(data.visits.size(), UNKNOWN));
        }
        var flags = group(all, p -> data.visits.stream()
                .map(column -> UNKNOWN.equals(p.history()) ? UNKNOWN : p.number(column) > 0 ? "yes" : "no").toList());
        tables.put("prior_visit_combinations", summarize(data, data.visits.stream()
                .map(column -> "prior_" + column.replaceFirst("^number_", "")).toList(), combinations, flags));

        var inpatient = group(all, p -> List.of(label(p.number(data.inpatient), data.inpatientGroups, UNKNOWN, "uncovered")));
        var levels = new ArrayList<>(data.inpatientGroups.stream().map(Interval::label).toList());
        if (inpatient.containsKey(List.of(UNKNOWN))) {
            levels.add(UNKNOWN);
        }
        tables.put("prior_inpatient_levels", summarize(data, List.of("inpatient_level"), single(levels), inpatient));

        String primary = data.diagnosis.get("primary_diagnosis_column").getAsString();
        addHistoryTable(data, tables, "stay_by_history", STAY, data.stayOrder(), Patient::stay);
        addHistoryTable(data, tables, "diagnoses_count_by_history", data.diagnosisCount,
                levels(all, p -> p.count(data.diagnosisCount), NUMBER_ORDER), p -> p.count(data.diagnosisCount));
        Function<Patient, String> primaryLabel = p -> p.text(primary).isEmpty() ? "Blank field" : p.text(primary);
        addHistoryTable(data, tables, "primary_diagnosis_by_history", primary,
                levels(all, primaryLabel, Comparator.naturalOrder()), primaryLabel);

        var measures = new ArrayList<Map<String, Object>>();
        for (String service : data.visits) {
            var counts = group(all, p -> List.of(present(p.count(service))));
            var serviceLevels = new TreeSet<>(NUMBER_ORDER);
            counts.keySet().forEach(key -> serviceLevels.add(key.getFirst()));
            serviceLevels.add("0");
            var reference = count(counts, List.of("0"));
            for (String level : serviceLevels) {
                var observed = count(counts, List.of(level));
                var row = outcome(data, observed, "visit_count", level);
                reference(data, row, "0", observed, reference);
                row.put("service", service);
                measures.add(row);
            }
        }
        tables.put("prior_service_count_outcomes", csv(measures));

        var context = data.service.getAsJsonObject("admission_context");
        var types = group(all, p -> List.of(present(p.text(TYPE))));
        var selected = types.entrySet().stream().filter(entry -> !entry.getKey().getFirst().equals(MISSING))
                .sorted(Comparator.<Map.Entry<List<String>, Count>>comparingInt(entry -> entry.getValue().patients())
                        .reversed().thenComparing(entry -> entry.getKey().getFirst()))
                .limit(context.get("detail_admission_type_count").getAsInt()).map(entry -> entry.getKey().getFirst()).toList();
        for (String column : List.of("age", SOURCE, TYPE)) {
            var rows = byStratum(data, all, List.of(column), p -> List.of(present(p.text(column))));
            for (var row : rows) {
                String history = (String) row.get(HISTORY);
                if (!column.equals("age")) {
                    data.addLookup(row, column, (String) row.get(column));
                }
                if (column.equals(TYPE)) {
                    double overallGap = count(byHistory, List.of(history)).rate() - no.rate();
                    row.put("selected_for_detail", selected.contains(row.get(TYPE)));
                    row.put("overall_difference_pp", overallGap);
                    row.put("change_from_overall_pp", (double) row.get("readmission_rate_difference_pp") - overallGap);
                } else {
                    row.put("percent_of_history_group", percent((int) row.get("patients"),
                            count(byHistory, List.of(history)).patients()));
                }
            }
            String suffix = column.replace("_id", "");
            tables.put("prior_history_by_" + suffix, csv(rows));
        }
        var detail = all.stream().filter(p -> selected.contains(p.text(TYPE))).toList();
        var stays = byStratum(data, detail, List.of(TYPE, STAY), p -> List.of(p.text(TYPE), p.stay()));
        stays.forEach(row -> data.addLookup(row, TYPE, (String) row.get(TYPE)));
        tables.put("stay_by_admission_type_and_history", csv(stays, STAY_DETAIL_COLUMNS));
        tables.put("current_services_by_admission_type_and_history", currentServices(data, detail,
                strings(context.getAsJsonArray("current_service_columns"))));
        tables.put("rule_comparisons", RuleAnalysis.build(data));
    }

    private static void addHistoryTable(AnalysisData data, Map<String, CsvTable> tables, String name,
                                        String column, List<String> values, Function<Patient, String> label) {
        tables.put(name, summarize(data, List.of(HISTORY, column), cross(single(data.histories), values),
                group(data.patients, p -> List.of(p.history(), label.apply(p)))));
    }

    private static List<Map<String, Object>> byStratum(AnalysisData data, List<Patient> patients,
                                                         List<String> columns, Function<Patient, List<String>> key) {
        var groups = group(patients, p -> extend(key.apply(p), p.history()));
        var keys = patients.stream().map(key).distinct().sorted(KEY_ORDER).toList();
        var rows = new ArrayList<Map<String, Object>>();
        for (var stratum : keys) {
            var baseline = count(groups, extend(stratum, data.noVisits()));
            for (String history : data.histories) {
                var observed = count(groups, extend(stratum, history));
                var keysAndValues = new ArrayList<Object>();
                for (int index = 0; index < columns.size(); index++) {
                    keysAndValues.add(columns.get(index));
                    keysAndValues.add(stratum.get(index));
                }
                keysAndValues.add(HISTORY);
                keysAndValues.add(history);
                var row = outcome(data, observed, keysAndValues.toArray());
                reference(data, row, data.noVisits(), observed, baseline);
                rows.add(row);
            }
        }
        return rows;
    }

    private static CsvTable currentServices(AnalysisData data, List<Patient> patients, List<String> measures) {
        var groups = new LinkedHashMap<List<String>, List<Patient>>();
        for (var patient : patients) {
            var key = List.of(patient.text(TYPE), patient.history(), patient.stay());
            groups.computeIfAbsent(key, ignored -> new ArrayList<>()).add(patient);
        }
        var rows = new ArrayList<Map<String, Object>>();
        for (var key : groups.keySet().stream().sorted(KEY_ORDER).toList()) {
            var members = groups.get(key);
            for (String measure : measures.stream().sorted().toList()) {
                var stats = NumericSummary.of(members.stream().mapToDouble(patient -> patient.number(measure)));
                var row = fields(TYPE, key.get(0), HISTORY, key.get(1), STAY, key.get(2), "measure", measure,
                        "patients", members.size(), "valid", stats.valid(), "zero_count", stats.zeros(),
                        "q1", stats.quantile(.25), "median", stats.quantile(.5), "q3", stats.quantile(.75),
                        "missing", members.size() - stats.valid(), "zero_percent_of_valid", percent(stats.zeros(), stats.valid()),
                        "small_group", stats.valid() < data.minimumPatients);
                data.addLookup(row, TYPE, key.getFirst());
                rows.add(row);
            }
        }
        return csv(rows, SERVICE_DETAIL_COLUMNS);
    }
}
