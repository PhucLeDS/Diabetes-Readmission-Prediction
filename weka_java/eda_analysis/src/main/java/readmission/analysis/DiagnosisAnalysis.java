package readmission.analysis;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.function.Function;
import readmission.analysis.AnalysisData.Patient;
import readmission.shared.CsvTable;

import static readmission.analysis.AnalysisData.*;
import static readmission.analysis.OutcomeTable.*;
import static readmission.eda.EdaValues.DIAGNOSES;
import static readmission.eda.EdaValues.DIAGNOSIS_LEVELS;

final class DiagnosisAnalysis {
    private static final String POSITION = "diabetes_position";
    private static final String PAIR = "diagnosis_pair";
    private static final List<String> POSITIONS = List.of("primary", "secondary_only", "not_observed");
    private static final List<String> PAIRS = List.of("circulatory_only", "diabetes_only", "both", "neither_observed");

    private DiagnosisAnalysis() {}

    private record Coding(Patient patient, int missing, int unmapped, String position, String pair) {
        boolean complete() { return missing == 0 && unmapped == 0; }
        List<String> coverage() {
            return List.of(Integer.toString(DIAGNOSES.size() - missing - unmapped),
                    Integer.toString(missing), Integer.toString(unmapped));
        }
    }

    static void addTables(AnalysisData data, Map<String, CsvTable> tables) {
        var counts = group(data.patients, p -> List.of(present(p.count(data.diagnosisCount))));
        var order = new TreeSet<>(NUMBER_ORDER);
        counts.keySet().forEach(key -> order.add(key.getFirst()));
        order.addAll(List.of("9", MISSING));
        var totals = new ArrayList<Map<String, Object>>();
        var reference = count(counts, List.of("9"));
        for (String level : order) {
            var observed = count(counts, List.of(level));
            var row = outcome(data, observed, data.diagnosisCount, level);
            reference(data, row, "9", observed, reference);
            totals.add(row);
        }
        tables.put("diagnosis_count_outcomes", csv(totals));

        var coding = data.patients.stream().map(DiagnosisAnalysis::coding).toList();
        var coverage = groupCoding(coding, Coding::coverage);
        tables.put("diagnosis_position_coverage", summarize(data,
                List.of("mapped_positions", "missing_positions", "unmapped_positions"),
                coverage.keySet().stream().sorted(KEY_ORDER).toList(), coverage));

        var positions = new ArrayList<Map<String, Object>>();
        for (String scope : List.of("full_cohort", "all_three_mapped")) {
            var members = scope.equals("full_cohort") ? coding : coding.stream().filter(Coding::complete).toList();
            var groups = groupCoding(members, item -> List.of(item.position()));
            for (String level : POSITIONS) {
                var row = category(data, groups, POSITION, level, "not_observed");
                row.put("scope", scope);
                row.put("scope_patients", members.size());
                positions.add(row);
            }
        }
        tables.put("diabetes_diagnosis_position_outcomes", csv(positions));

        var histories = new ArrayList<>(levels(data.patients, Patient::history, Comparator.naturalOrder()));
        histories.addFirst("all_patients");
        var pairs = new ArrayList<Map<String, Object>>();
        for (String history : histories) {
            var members = "all_patients".equals(history) ? coding : coding.stream()
                    .filter(item -> item.patient().history().equals(history)).toList();
            var groups = groupCoding(members, item -> List.of(item.pair()));
            for (String level : PAIRS) {
                var row = category(data, groups, PAIR, level, "neither_observed");
                row.put("history_group", history);
                pairs.add(row);
            }
        }
        tables.put("diagnosis_pair_outcomes", csv(pairs));
    }

    private static Coding coding(Patient patient) {
        var groups = DIAGNOSES.stream().map(patient::text).map(value -> value.isEmpty() ? "Missing" : value).toList();
        if (!DIAGNOSIS_LEVELS.containsAll(groups)) {
            throw new IllegalArgumentException("A prepared diagnosis group is outside the allowed domain.");
        }
        int missing = java.util.Collections.frequency(groups, "Missing");
        int unmapped = java.util.Collections.frequency(groups, "Unmapped");
        boolean diabetes = groups.contains("Diabetes");
        boolean circulatory = groups.contains("Circulatory");
        String position = !diabetes ? "not_observed" : groups.getFirst().equals("Diabetes") ? "primary" : "secondary_only";
        String pair = circulatory ? diabetes ? "both" : "circulatory_only" : diabetes ? "diabetes_only" : "neither_observed";
        return new Coding(patient, missing, unmapped, position, pair);
    }

    private static Map<List<String>, Count> groupCoding(List<Coding> rows, Function<Coding, List<String>> key) {
        var groups = new LinkedHashMap<List<String>, Count>();
        for (var row : rows) {
            groups.computeIfAbsent(key.apply(row), ignored -> new Count()).add(row.patient(), !row.complete());
        }
        return groups;
    }

    private static Map<String, Object> category(AnalysisData data, Map<List<String>, Count> groups,
                                                 String column, String label, String baseline) {
        var observed = count(groups, List.of(label));
        var row = outcome(data, observed, column, label);
        row.put("patients_with_incomplete_coding", observed.incomplete());
        reference(data, row, baseline, observed, count(groups, List.of(baseline)));
        return row;
    }
}
