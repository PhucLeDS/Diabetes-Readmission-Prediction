package analysis;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.stream.IntStream;
import analysis.AnalysisData.Patient;
import shared.CsvTable;
import shared.ProfileTable;

final class OutcomeTable {
    private OutcomeTable() {}

    static final Comparator<List<String>> KEY_ORDER = (left, right) -> {
        for (int index = 0; index < left.size(); index++) {
            int order = left.get(index).compareTo(right.get(index));
            if (order != 0) {
                return order;
            }
        }
        return 0;
    };

    static final class Count {
        private int patients;
        private int readmissions;
        private int incomplete;

        int patients() { return patients; }
        int readmissions() { return readmissions; }
        int negatives() { return patients - readmissions; }
        int incomplete() { return incomplete; }
        double rate() { return percent(readmissions, patients); }

        void add(Patient patient, boolean incompleteCoding) {
            patients++;
            readmissions += patient.positive() ? 1 : 0;
            incomplete += incompleteCoding ? 1 : 0;
        }
    }

    static Map<List<String>, Count> group(List<Patient> rows, Function<Patient, List<String>> keys) {
        var result = new LinkedHashMap<List<String>, Count>();
        for (Patient patient : rows) {
            result.computeIfAbsent(keys.apply(patient), key -> new Count()).add(patient, false);
        }
        return result;
    }

    static Count count(Map<List<String>, Count> groups, List<String> key) {
        return groups.getOrDefault(key, new Count());
    }

    static List<String> levels(List<Patient> rows, Function<Patient, String> key, Comparator<String> order) {
        var levels = new TreeSet<>(order);
        rows.forEach(row -> levels.add(key.apply(row)));
        return List.copyOf(levels);
    }

    static List<String> extend(List<String> key, String last) {
        var values = new ArrayList<>(key);
        values.add(last);
        return values;
    }

    static List<List<String>> cross(List<List<String>> keys, List<String> levels) {
        return keys.stream().flatMap(key -> levels.stream().map(level -> extend(key, level))).toList();
    }

    static List<List<String>> single(List<String> labels) {
        return labels.stream().map(List::of).toList();
    }

    static double percent(int numerator, int denominator) {
        return denominator == 0 ? Double.NaN : 100.0 * numerator / denominator;
    }

    static LinkedHashMap<String, Object> fields(Object... pairs) {
        var row = new LinkedHashMap<String, Object>();
        for (int index = 0; index < pairs.length; index += 2) {
            row.put((String) pairs[index], pairs[index + 1]);
        }
        return row;
    }

    static LinkedHashMap<String, Object> outcome(AnalysisData data, Count count, Object... keyFields) {
        var row = fields(keyFields);
        row.put("patients", count.patients());
        row.put("readmissions", count.readmissions());
        row.put("no_recorded_readmission", count.negatives());
        row.put("cohort_size", data.patients.size());
        row.put("cohort_readmissions", data.totalPositive);
        row.put("coverage_percent", percent(count.patients(), data.patients.size()));
        row.put("readmission_rate_percent", count.rate());
        row.put("share_of_readmissions_percent", percent(count.readmissions(), data.totalPositive));
        row.put("small_group", data.small(count.patients(), count.readmissions()));
        return row;
    }

    static void reference(AnalysisData data, Map<String, Object> row, String label, Count count, Count reference) {
        row.put("reference_rate_percent", reference.rate());
        row.put("reference_small_group", data.small(reference.patients(), reference.readmissions()));
        row.put("reference_group", label);
        row.put("readmission_rate_difference_pp", count.rate() - reference.rate());
    }

    static CsvTable csv(List<? extends Map<String, Object>> rows) {
        return csv(rows, rows.stream().flatMap(row -> row.keySet().stream()).distinct().toList());
    }

    static CsvTable csv(List<? extends Map<String, Object>> rows, List<String> columns) {
        var table = new ProfileTable(columns.toArray(String[]::new));
        for (var row : rows) {
            table.add(columns.stream().map(row::get).toArray());
        }
        return table.csv();
    }

    static CsvTable summarize(AnalysisData data, List<String> columns, List<List<String>> order,
                              Map<List<String>, Count> groups) {
        if (!order.containsAll(groups.keySet())) {
            throw new IllegalArgumentException("The configured groups do not cover every patient: " + columns);
        }
        var rows = order.stream().map(key -> {
            var fields = IntStream.range(0, columns.size()).boxed()
                    .flatMap(index -> java.util.stream.Stream.of(columns.get(index), key.get(index))).toArray();
            return outcome(data, count(groups, key), fields);
        }).toList();
        return csv(rows);
    }
}
