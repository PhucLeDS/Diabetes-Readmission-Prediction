package readmission.eda;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import readmission.shared.CsvTable;
import readmission.shared.PreparedCohort;
import readmission.shared.ProfileTable;

import static readmission.eda.CompletenessProfile.flag;
import static readmission.eda.EdaValues.*;

final class NominalProfile {
    private NominalProfile() {}

    record AdmissionLevel(String code, String description, String status, int patients) {}

    static Map<String, List<AdmissionLevel>> addTables(PreparedCohort data, Map<String, CsvTable> tables) {
        var cohort = data.prepared();
        int size = cohort.rows().size();
        var profile = new ProfileTable("column", "observed_nonempty_levels", "dominant_level", "dominant_patients",
                "dominant_percent_of_cohort", "rare_nonempty_levels");
        var frequency = new ProfileTable("column", "value", "patients", "cohort_size", "percent",
                "is_empty_field", "is_rare_level");
        var lookup = new ProfileTable("column", "code", "description", "lookup_status", "observed");
        var admission = new ProfileTable("column", "code", "description", "lookup_status", "patients", "cohort_size",
                "percent", "is_rare_level");
        var labs = new ProfileTable("column", "value", "patients", "cohort_size", "percent", "result_recorded",
                "patients_with_result", "recorded_percent_of_cohort", "percent_of_recorded");
        var medicationCounts = new LinkedHashMap<String, Map<String, Integer>>();
        var admissionLevels = new LinkedHashMap<String, List<AdmissionLevel>>();

        var instances = data.instances();
        for (int field = 0; field < instances.numAttributes(); field++) {
            if (!instances.attribute(field).isNominal() || field == instances.classIndex()) {
                continue;
            }
            String column = cohort.columns().get(field);
            var counts = counts(cohort.rows(), field);
            var byFrequency = Comparator.comparingInt((String value) -> counts.get(value)).reversed()
                    .thenComparing(Comparator.naturalOrder());
            var nonempty = counts.keySet().stream().filter(value -> !value.isEmpty()).sorted(byFrequency).toList();
            String dominant = nonempty.isEmpty() ? "" : nonempty.getFirst();
            int dominantCount = dominant.isEmpty() ? 0 : counts.get(dominant);
            int rareLevels = (int) nonempty.stream().filter(value -> rare(counts.get(value), size)).count();
            profile.add(column, nonempty.size(), dominant, dominantCount, percent(dominantCount, size), rareLevels);

            List<String> preferred = preferredLevels(column, data.descriptions(), counts.keySet());
            var ordered = levels(counts.keySet(), preferred, byFrequency);
            for (String value : ordered) {
                int count = counts.get(value);
                frequency.add(column, value, count, size, percent(count, size), value.isEmpty(),
                        !value.isEmpty() && rare(count, size));
            }

            if (ADMISSION.contains(column)) {
                var descriptions = data.descriptions().get(column);
                for (String code : preferred) {
                    lookup.add(column, code, descriptions.getOrDefault(code, ""), lookupStatus(code, descriptions),
                            counts.containsKey(code));
                }
                var observed = ordered.stream().map(code -> new AdmissionLevel(code,
                        descriptions.getOrDefault(code, ""), lookupStatus(code, descriptions), counts.get(code))).toList();
                admissionLevels.put(column, observed);
                for (AdmissionLevel level : observed) {
                    admission.add(column, level.code(), level.description(), level.status(), level.patients(),
                            size, percent(level.patients(), size), !level.code().isEmpty() && rare(level.patients(), size));
                }
            } else if (LAB_LEVELS.containsKey(column)) {
                addLabRows(labs, column, ordered, counts, size);
            } else if (MEDICATIONS.contains(column)) {
                medicationCounts.put(column, counts);
            }
        }
        tables.put("nominal_profile", profile.csv());
        tables.put("nominal_frequency", frequency.csv());
        tables.put("admission_lookup", lookup.csv());
        tables.put("admission_descriptions", admission.csv());
        tables.put("laboratory_results", labs.csv());
        tables.put("medication_status", medicationStatus(medicationCounts, size));
        addDiagnosisTables(cohort, tables);
        return admissionLevels;
    }

    private static List<String> preferredLevels(String column, Map<String, Map<String, String>> descriptions, Set<String> observed) {
        if ("age".equals(column)) {
            return AGE_BANDS;
        }
        if (ADMISSION.contains(column)) {
            var codes = new TreeSet<>(CODE_ORDER);
            codes.addAll(descriptions.get(column).keySet());
            codes.addAll(observed);
            codes.remove("");
            return List.copyOf(codes);
        }
        if (LAB_LEVELS.containsKey(column)) {
            return LAB_LEVELS.get(column);
        }
        if (MEDICATIONS.contains(column)) {
            return MEDICATION_LEVELS;
        }
        return DIAGNOSES.contains(column) ? DIAGNOSIS_LEVELS : List.of();
    }

    private static boolean rare(int patients, int size) {
        return percent(patients, size) < RARE_LEVEL_PERCENT;
    }

    private static void addLabRows(ProfileTable labs, String column, List<String> levels, Map<String, Integer> counts, int size) {
        int recorded = levels.stream().filter(level -> recording(column, level) == Recording.YES)
                .mapToInt(counts::get).sum();
        for (String level : levels) {
            Recording status = recording(column, level);
            int patients = counts.get(level);
            labs.add(column, level, patients, size, percent(patients, size), flag(status), recorded,
                    percent(recorded, size), status == Recording.YES ? percent(patients, recorded) : null);
        }
    }

    private static CsvTable medicationStatus(Map<String, Map<String, Integer>> byColumn, int size) {
        var metrics = new ArrayList<>(MEDICATION_LEVELS.stream().map(level -> level.toLowerCase(Locale.ROOT)).toList());
        metrics.addAll(List.of("any_non_no", "empty", "other_status"));
        var headers = new ArrayList<>(List.of("column"));
        metrics.forEach(metric -> headers.add(metric + "_patients"));
        metrics.forEach(metric -> headers.add(metric + "_percent"));
        headers.add("cohort_size");
        var table = new ProfileTable(headers.toArray(String[]::new));

        for (String column : MEDICATIONS) {
            var counts = byColumn.get(column);
            int no = counts.getOrDefault("No", 0);
            int empty = counts.getOrDefault("", 0);
            int other = counts.entrySet().stream().filter(entry ->
                    !entry.getKey().isEmpty() && !MEDICATION_LEVELS.contains(entry.getKey()))
                    .mapToInt(Map.Entry::getValue).sum();
            var row = new ArrayList<Object>(List.of(column));
            int[] totals = {no, counts.getOrDefault("Steady", 0), counts.getOrDefault("Up", 0),
                    counts.getOrDefault("Down", 0), size - no - empty, empty, other};
            Arrays.stream(totals).forEach(value -> row.add(value));
            Arrays.stream(totals).forEach(value -> row.add(percent(value, size)));
            row.add(size);
            table.add(row.toArray());
        }
        return table.csv();
    }

    private static void addDiagnosisTables(CsvTable cohort, Map<String, CsvTable> tables) {
        var summary = new ProfileTable("group", "diag_1_group_patients", "diag_2_group_patients", "diag_3_group_patients",
                "patients_at_any_position", "cohort_size", "percent_at_any_position");
        var coverage = new ProfileTable("positions_with_mapped_codes", "patients", "cohort_size", "percent");
        int[] indexes = DIAGNOSES.stream().mapToInt(cohort::column).toArray();
        var totals = new LinkedHashMap<String, int[]>();
        for (String level : DIAGNOSIS_LEVELS) {
            totals.put(level, new int[4]);
        }
        int[] mappedCounts = new int[4];
        int size = cohort.rows().size();
        for (var row : cohort.rows()) {
            String first = row.get(indexes[0]);
            String second = row.get(indexes[1]);
            String third = row.get(indexes[2]);
            int[] primary = totals.computeIfAbsent(first, value -> new int[4]);
            int[] secondary = totals.computeIfAbsent(second, value -> new int[4]);
            int[] additional = totals.computeIfAbsent(third, value -> new int[4]);
            primary[0]++;
            secondary[1]++;
            additional[2]++;
            primary[3]++;
            if (!second.equals(first)) {
                secondary[3]++;
            }
            if (!third.equals(first) && !third.equals(second)) {
                additional[3]++;
            }
            int mapped = mapped(first) + mapped(second) + mapped(third);
            mappedCounts[mapped]++;
        }
        var ordered = new ArrayList<>(DIAGNOSIS_LEVELS);
        totals.keySet().stream().filter(level -> !DIAGNOSIS_LEVELS.contains(level)).sorted().forEach(ordered::add);
        for (String level : ordered) {
            int[] group = totals.get(level);
            summary.add(level, group[0], group[1], group[2], group[3], size, percent(group[3], size));
        }
        for (int count = 0; count < mappedCounts.length; count++) {
            coverage.add(count, mappedCounts[count], size, percent(mappedCounts[count], size));
        }
        tables.put("diagnosis_summary", summary.csv());
        tables.put("diagnosis_coverage", coverage.csv());
    }

    private static int mapped(String level) {
        return level.isEmpty() || "Missing".equals(level) || "Unmapped".equals(level) ? 0 : 1;
    }
}
