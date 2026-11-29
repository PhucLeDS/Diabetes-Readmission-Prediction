package readmission.eda;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import readmission.shared.CsvTable;
import readmission.shared.PreparedCohort;
import readmission.shared.ProfileTable;

import static readmission.eda.EdaValues.MEDICATIONS;
import static readmission.eda.EdaValues.MEDICATION_LEVELS;
import static readmission.eda.EdaValues.percent;
import static readmission.eda.EdaValues.small;

public final class MedicationDetail {
    private static final List<String> EXCLUDED = List.of("acetohexamide", "tolbutamide", "miglitol", "troglitazone",
            "tolazamide", "examide", "citoglipton", "glipizide-metformin", "glimepiride-pioglitazone",
            "metformin-rosiglitazone", "metformin-pioglitazone");
    public static final Set<String> RECORDED = Set.of("Steady", "Up", "Down");
    public static final Set<String> ADJUSTED = Set.of("Up", "Down");
    private static final List<String> MEASURES = List.of("recorded_status", "up_or_down");
    private static final List<String> STATES = List.of("matching_status_recorded", "no_matching_status_recorded", "unknown");

    private MedicationDetail() {}

    public static CsvTable reconcileFlags(PreparedCohort data) {
        var tables = new LinkedHashMap<String, CsvTable>();
        addTables(data, tables);
        return tables.get("medication_flag_reconciliation");
    }

    static void addTables(PreparedCohort data, Map<String, CsvTable> tables) {
        var prepared = data.prepared();
        var source = data.source();
        int[] retained = MEDICATIONS.stream().mapToInt(prepared::column).toArray();
        int[] excluded = EXCLUDED.stream().mapToInt(source::column).toArray();
        var prescribed = new FlagSummary(prepared, "diabetesMed", "Yes", "no recorded non-No status",
                "Retained medications with a recorded non-No status", RECORDED);
        var changed = new FlagSummary(prepared, "change", "Ch", "no recorded Up or Down status",
                "Any retained medication with Up or Down (0 = no, 1 = yes)", ADJUSTED);
        int columns = MEDICATIONS.size();
        int insulin = MEDICATIONS.indexOf("insulin");
        int[][] counts = new int[2][columns + 1];
        int[][] uncertain = new int[2][columns + 1];
        int[] drugCounts = new int[columns];
        int[] pairs = new int[columns];
        int[] unknownPairs = new int[columns];
        int insulinPatients = 0;

        for (int index = 0; index < prepared.rows().size(); index++) {
            var row = prepared.rows().get(index);
            var original = source.rows().get(index);
            boolean insulinRecorded = RECORDED.contains(row.get(retained[insulin]));
            if (insulinRecorded) {
                insulinPatients++;
            }
            int recorded = 0;
            int adjusted = 0;
            int nonNo = 0;
            boolean anyUnknown = false;
            for (int field = 0; field < columns; field++) {
                String value = row.get(retained[field]);
                boolean unknown = !MEDICATION_LEVELS.contains(value);
                anyUnknown |= unknown;
                if (!value.isEmpty() && !value.equals("No")) {
                    nonNo++;
                }
                if (RECORDED.contains(value)) {
                    recorded++;
                    drugCounts[field]++;
                    if (insulinRecorded) {
                        pairs[field]++;
                    }
                }
                if (ADJUSTED.contains(value)) {
                    adjusted++;
                }
                if (insulinRecorded && unknown) {
                    unknownPairs[field]++;
                }
            }
            counts[0][recorded]++;
            counts[1][adjusted]++;
            if (anyUnknown) {
                uncertain[0][recorded]++;
                uncertain[1][adjusted]++;
            }
            prescribed.add(row, original, excluded, nonNo, recorded > 0, anyUnknown);
            changed.add(row, original, excluded, adjusted > 0 ? 1 : 0, adjusted > 0, anyUnknown);
        }

        int size = prepared.rows().size();
        var distribution = new ProfileTable("measure", "medications", "patients", "cohort_size",
                "percent_of_cohort", "patients_with_unknown_retained_status", "small_cell");
        for (int measure = 0; measure < MEASURES.size(); measure++) {
            for (int drugs = 0; drugs <= columns; drugs++) {
                int count = counts[measure][drugs];
                distribution.add(MEASURES.get(measure), drugs, count, size, percent(count, size),
                        uncertain[measure][drugs], small(count));
            }
        }

        var pairTable = new ProfileTable("medication", "patients_with_medication", "pair_patients",
                "insulin_patients", "cohort_size", "percent_of_insulin_patients", "percent_of_cohort",
                "insulin_patients_with_unknown_medication_status", "small_cell");
        var order = new ArrayList<Integer>();
        for (int field = 0; field < columns; field++) {
            if (field != insulin) {
                order.add(field);
            }
        }
        order.sort(Comparator.comparingInt((Integer field) -> pairs[field]).reversed());
        for (int field : order) {
            pairTable.add(MEDICATIONS.get(field), drugCounts[field], pairs[field], insulinPatients, size,
                    percent(pairs[field], insulinPatients), percent(pairs[field], size), unknownPairs[field], small(pairs[field]));
        }

        var reconciliation = new ProfileTable("source_flag", "flag_value", "retained_criterion", "flag_group_patients",
                "comparison_patients", "excluded_status", "patients", "percent_of_comparison_group",
                "matching_excluded_columns", "patients_with_unknown_retained_status",
                "patients_with_unknown_excluded_status", "small_cell");
        var flags = new ProfileTable("source_flag", "measure", "flag_value", "retained_status", "patients",
                "flag_group_size", "cohort_size", "percent_of_flag_group", "percent_of_cohort");
        for (var flag : List.of(prescribed, changed)) {
            flag.report(reconciliation, flags, size);
        }

        tables.put("medication_count_distribution", distribution.csv());
        tables.put("insulin_medication_pairs", pairTable.csv());
        tables.put("medication_flag_reconciliation", reconciliation.csv());
        tables.put("medication_flags", flags.csv());
    }

    private static final class FlagSummary {
        private final int field;
        private final String column;
        private final String level;
        private final String criterion;
        private final String measure;
        private final Set<String> valid;
        private final Map<String, Map<Integer, Integer>> byLevel = new TreeMap<>();
        private final int[] counts = new int[STATES.size()];
        private final int[] unknownRetained = new int[STATES.size()];
        private final int[] unknownExcluded = new int[STATES.size()];
        private final boolean[] matched = new boolean[EXCLUDED.size()];

        private FlagSummary(CsvTable cohort, String column, String level, String criterion, String measure, Set<String> valid) {
            this.field = cohort.column(column);
            this.column = column;
            this.level = level;
            this.criterion = criterion;
            this.measure = measure;
            this.valid = valid;
        }

        private void add(List<String> row, List<String> source, int[] excluded, int amount, boolean hasEvidence,
                         boolean retainedUnknown) {
            String value = row.get(field);
            byLevel.computeIfAbsent(value, ignored -> new TreeMap<>()).merge(amount, 1, Integer::sum);
            if (!value.equals(level) || hasEvidence) {
                return;
            }
            boolean anyMatch = false;
            boolean anyUnknown = false;
            for (int index = 0; index < excluded.length; index++) {
                String status = source.get(excluded[index]);
                if (valid.contains(status)) {
                    anyMatch = true;
                    matched[index] = true;
                }
                anyUnknown |= !MEDICATION_LEVELS.contains(status);
            }
            int state = anyMatch ? 0 : anyUnknown ? 2 : 1;
            counts[state]++;
            unknownRetained[state] += retainedUnknown ? 1 : 0;
            unknownExcluded[state] += anyUnknown ? 1 : 0;
        }

        private void report(ProfileTable reconciliation, ProfileTable flags, int cohortSize) {
            int flagSize = sum(byLevel.getOrDefault(level, Map.of()));
            int comparisons = java.util.Arrays.stream(counts).sum();
            var names = new ArrayList<String>();
            for (int index = 0; index < matched.length; index++) {
                if (matched[index]) {
                    names.add(EXCLUDED.get(index));
                }
            }
            for (int state = 0; state < STATES.size(); state++) {
                int patients = counts[state];
                reconciliation.add(column, level, criterion, flagSize, comparisons, STATES.get(state), patients,
                        percent(patients, comparisons), state == 0 ? String.join(", ", names) : "",
                        unknownRetained[state], unknownExcluded[state], small(patients));
            }
            byLevel.forEach((value, group) -> {
                int total = sum(group);
                group.forEach((status, patients) -> flags.add(column, measure, value, status, patients, total,
                        cohortSize, percent(patients, total), percent(patients, cohortSize)));
            });
        }

        private static int sum(Map<Integer, Integer> counts) {
            return counts.values().stream().mapToInt(Integer::intValue).sum();
        }
    }
}
