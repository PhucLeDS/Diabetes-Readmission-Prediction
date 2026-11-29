package readmission.eda;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import readmission.shared.CsvTable;
import readmission.shared.PreparedCohort;
import readmission.shared.ProfileTable;

import static readmission.eda.EdaValues.ADMISSION;
import static readmission.eda.EdaValues.DIAGNOSES;
import static readmission.eda.EdaValues.LABS;
import static readmission.eda.EdaValues.LOOKUP_STATUSES;
import static readmission.eda.EdaValues.Recording;
import static readmission.eda.EdaValues.counts;
import static readmission.eda.EdaValues.lookupStatus;
import static readmission.eda.EdaValues.percent;
import static readmission.eda.EdaValues.recording;

final class CompletenessProfile {
    private CompletenessProfile() {}

    static void addTables(PreparedCohort data, Map<String, CsvTable> tables) {
        var cohort = data.prepared();
        int size = cohort.rows().size();
        int[] emptyByColumn = new int[cohort.columns().size()];
        var missingPatterns = new LinkedHashMap<List<String>, Integer>();
        var labPatterns = new LinkedHashMap<LabPair, Integer>();
        var a1c = cohort.column(LABS.getFirst());
        var glucose = cohort.column(LABS.getLast());
        for (var row : cohort.rows()) {
            List<String> missing = new ArrayList<>();
            for (int index = 0; index < row.size(); index++) {
                if (row.get(index).isEmpty()) {
                    missing.add(cohort.columns().get(index));
                    emptyByColumn[index]++;
                }
            }
            missingPatterns.merge(missing, 1, Integer::sum);
            labPatterns.merge(new LabPair(recording(LABS.getFirst(), row.get(a1c)),
                    recording(LABS.getLast(), row.get(glucose))), 1, Integer::sum);
        }
        var summary = new ProfileTable("column", "empty_fields", "nonempty_fields", "cohort_size", "empty_percent");
        for (int index = 0; index < emptyByColumn.length; index++) {
            int empty = emptyByColumn[index];
            summary.add(cohort.columns().get(index), empty, size - empty, size, percent(empty, size));
        }
        tables.put("missing_summary", summary.csv());

        var missing = new ProfileTable("pattern", "empty_fields_per_patient", "patients", "cohort_size", "percent");
        missingPatterns.keySet().stream().sorted(Comparator.<List<String>>comparingInt(List::size)
                .thenComparing(levels -> String.join(" + ", levels))).forEach(columns -> {
                    int count = missingPatterns.get(columns);
                    missing.add(columns.isEmpty() ? "No empty fields" : String.join(" + ", columns),
                            columns.size(), count, size, percent(count, size));
                });
        tables.put("missing_patterns", missing.csv());

        var labs = new ProfileTable("a1c_result_recorded", "glucose_result_recorded", "patients", "cohort_size", "percent");
        for (Recording a : List.of(Recording.YES, Recording.NO)) {
            for (Recording g : List.of(Recording.YES, Recording.NO)) {
                addLabPair(labs, new LabPair(a, g), labPatterns, size);
            }
        }
        labPatterns.keySet().stream().filter(pair -> pair.a1c() == Recording.UNKNOWN || pair.glucose() == Recording.UNKNOWN)
                .sorted(Comparator.comparingInt((LabPair pair) -> labPatterns.get(pair)).reversed())
                .forEach(pair -> addLabPair(labs, pair, labPatterns, size));
        tables.put("lab_recording_patterns", labs.csv());
        tables.put("special_values", specialValues(data));
    }

    private static CsvTable specialValues(PreparedCohort data) {
        var table = new ProfileTable("column", "category", "patients", "cohort_size", "percent");
        var cohort = data.prepared();
        int size = cohort.rows().size();
        for (String lab : LABS) {
            var totals = new EnumMap<Recording, Integer>(Recording.class);
            counts(cohort.rows(), cohort.column(lab)).forEach((value, count) ->
                    totals.merge(recording(lab, value), count, Integer::sum));
            addCount(table, lab, "None", totals.getOrDefault(Recording.NO, 0), size);
            addCount(table, lab, "Recorded result", totals.getOrDefault(Recording.YES, 0), size);
            if (totals.containsKey(Recording.UNKNOWN)) {
                addCount(table, lab, "Unknown recording status", totals.get(Recording.UNKNOWN), size);
            }
        }
        for (String column : DIAGNOSES) {
            var counts = counts(cohort.rows(), cohort.column(column));
            for (String level : List.of("Missing", "Unmapped")) {
                addCount(table, column, level, counts.getOrDefault(level, 0), size);
            }
        }
        for (String column : ADMISSION) {
            var lookup = data.descriptions().get(column);
            var totals = new LinkedHashMap<String, Integer>();
            counts(cohort.rows(), cohort.column(column)).forEach((code, count) ->
                    totals.merge(lookupStatus(code, lookup), count, Integer::sum));
            for (String status : LOOKUP_STATUSES) {
                addCount(table, column, status, totals.getOrDefault(status, 0), size);
            }
        }
        return table.csv();
    }

    private static void addCount(ProfileTable table, String column, String category, int count, int size) {
        table.add(column, category, count, size, percent(count, size));
    }

    private static void addLabPair(ProfileTable table, LabPair pair, Map<LabPair, Integer> counts, int size) {
        int count = counts.getOrDefault(pair, 0);
        table.add(flag(pair.a1c()), flag(pair.glucose()), count, size, percent(count, size));
    }

    static Boolean flag(Recording status) {
        return status == Recording.UNKNOWN ? null : status == Recording.YES;
    }

    private record LabPair(Recording a1c, Recording glucose) {}
}
