package readmission.eda;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntFunction;
import readmission.shared.CsvTable;
import readmission.shared.PreparedCohort;
import readmission.shared.ProfileTable;

import static readmission.eda.EdaValues.Recording;
import static readmission.eda.EdaValues.percent;
import static readmission.eda.EdaValues.recording;
import static readmission.eda.EdaValues.small;

final class InformationCoverage {
    private static final List<String> HISTORY = List.of("no_recorded_prior_visits", "any_recorded_prior_visit", "unknown");
    private static final List<String> PATTERNS = List.of("neither", "a1c_only", "glucose_only", "both", "unknown");
    private static final List<String> CHARACTERISTICS = List.of("age", "admission_type_id", "admission_source_id",
            "time_in_hospital");

    private InformationCoverage() {}

    static void addTables(PreparedCohort data, Map<String, CsvTable> tables) {
        var cohort = data.prepared();
        var instances = data.instances();
        int a1c = cohort.column("A1Cresult");
        int glucose = cohort.column("max_glu_serum");
        int[] recorded = new int[cohort.rows().size()];
        for (int index = 0; index < recorded.length; index++) {
            var row = cohort.rows().get(index);
            recorded[index] = pattern(recording("A1Cresult", row.get(a1c)), recording("max_glu_serum", row.get(glucose)));
        }

        int[] visits = NumericProfile.priorVisitColumns(instances);
        var byHistory = countsByGroup(recorded, index -> {
            int types = NumericProfile.priorServiceTypes(instances.get(index), visits);
            return HISTORY.get(types < 0 ? 2 : (types > 0 ? 1 : 0));
        });
        var history = new ProfileTable("prior_history", "lab_recording_pattern", "patients", "group_patients",
                "percent_of_group", "small_cell");
        for (String group : HISTORY) {
            addRows(history, List.of(group), byHistory.getOrDefault(group, new int[PATTERNS.size()]));
        }

        var byCharacteristic = new ProfileTable("characteristic", "value", "lab_recording_pattern",
                "patients", "group_patients", "percent_of_group", "small_cell");
        for (String column : CHARACTERISTICS) {
            int field = cohort.column(column);
            var groups = countsByGroup(recorded, index -> cohort.rows().get(index).get(field));
            for (String value : EdaValues.sortedLevels(cohort, column)) {
                addRows(byCharacteristic, List.of(column, value), groups.get(value));
            }
        }

        tables.put("lab_recording_by_prior_history", history.csv());
        tables.put("lab_recording_by_characteristic", byCharacteristic.csv());
    }

    private static int pattern(Recording a1c, Recording glucose) {
        if (a1c == Recording.UNKNOWN || glucose == Recording.UNKNOWN) {
            return 4;
        }
        return (a1c == Recording.YES ? 1 : 0) + (glucose == Recording.YES ? 2 : 0);
    }

    private static Map<String, int[]> countsByGroup(int[] patterns, IntFunction<String> group) {
        var counts = new LinkedHashMap<String, int[]>();
        for (int index = 0; index < patterns.length; index++) {
            counts.computeIfAbsent(group.apply(index), ignored -> new int[PATTERNS.size()])[patterns[index]]++;
        }
        return counts;
    }

    private static void addRows(ProfileTable table, List<String> group, int[] counts) {
        int total = Arrays.stream(counts).sum();
        for (int index = 0; index < PATTERNS.size(); index++) {
            var row = new java.util.ArrayList<Object>(group);
            int patients = counts[index];
            row.addAll(List.of(PATTERNS.get(index), patients, total, percent(patients, total), small(patients)));
            table.add(row.toArray());
        }
    }
}
