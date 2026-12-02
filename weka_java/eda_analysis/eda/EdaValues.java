package eda;

import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.IntStream;
import shared.CsvTable;

/** Shared domains and formatting for cohort profiles. */
public final class EdaValues {
    static final List<String> ADMISSION = List.of("admission_type_id", "admission_source_id");
    static final List<String> PRIOR_VISITS = List.of("number_outpatient", "number_emergency", "number_inpatient");
    static final List<String> COUNTS = List.of("time_in_hospital", "num_lab_procedures", "num_procedures",
            "num_medications", "number_outpatient", "number_emergency", "number_inpatient", "number_diagnoses");
    static final List<String> LABS = List.of("A1Cresult", "max_glu_serum");
    static final Map<String, List<String>> LAB_LEVELS = Map.of(
            "A1Cresult", List.of("Norm", ">7", ">8", "None"),
            "max_glu_serum", List.of("Norm", ">200", ">300", "None"));
    public static final List<String> DIAGNOSES = List.of("diag_1_group", "diag_2_group", "diag_3_group");
    public static final List<String> DIAGNOSIS_LEVELS = List.of("Diabetes", "Circulatory", "Respiratory", "Digestive",
            "Genitourinary", "Musculoskeletal", "Injury", "Neoplasms", "Other_numeric", "Other_V", "Other_E",
            "Missing", "Unmapped");
    public static final List<String> MEDICATIONS = List.of("metformin", "repaglinide", "nateglinide", "chlorpropamide",
            "glimepiride", "glipizide", "glyburide", "pioglitazone", "rosiglitazone", "acarbose", "insulin",
            "glyburide-metformin");
    public static final List<String> MEDICATION_LEVELS = List.of("No", "Steady", "Up", "Down");
    static final List<String> AGE_BANDS = IntStream.range(0, 10)
            .mapToObj(i -> "[" + i * 10 + "-" + (i + 1) * 10 + ")").toList();
    static final List<String> LOOKUP_STATUSES = List.of("Mapped", "Unclear description", "Unmapped code");
    private static final Set<String> UNCLEAR_DESCRIPTIONS = Set.of("NULL", "Not Available", "Not Mapped", "Unknown/Invalid");
    static final int MINIMUM_GROUP_SIZE = 30;
    static final double RARE_LEVEL_PERCENT = 1.0;
    static final Comparator<String> CODE_ORDER = Comparator.comparingInt(String::length).thenComparing(Comparator.naturalOrder());

    static boolean mappedDiagnosisGroup(String group, String column) {
        if (!DIAGNOSIS_LEVELS.contains(group)) {
            throw new IllegalArgumentException("Unexpected diagnosis group in " + column + ": " + group);
        }
        return !"Missing".equals(group) && !"Unmapped".equals(group);
    }

    private EdaValues() {}

    static double percent(long count, long denominator) {
        return denominator == 0 ? Double.NaN : 100.0 * count / denominator;
    }

    static boolean small(long count) {
        return count < MINIMUM_GROUP_SIZE;
    }

    static Map<String, Integer> counts(List<List<String>> rows, int column) {
        var result = new LinkedHashMap<String, Integer>();
        for (var row : rows) {
            result.merge(row.get(column), 1, Integer::sum);
        }
        return result;
    }

    static List<String> levels(Set<String> values, List<String> preferred, Comparator<String> fallback) {
        var remaining = new HashSet<>(values);
        boolean hasEmpty = remaining.remove("");
        var ordered = new java.util.ArrayList<String>();
        for (String level : preferred) {
            if (remaining.remove(level)) {
                ordered.add(level);
            }
        }
        remaining.stream().sorted(fallback).forEach(ordered::add);
        if (hasEmpty) {
            ordered.add("");
        }
        return ordered;
    }

    static List<String> sortedLevels(CsvTable table, String column) {
        var counts = counts(table.rows(), table.column(column));
        Comparator<String> order = COUNTS.contains(column) ? Comparator.comparingLong(Long::parseLong)
                : Comparator.naturalOrder();
        return levels(counts.keySet(), List.of(), order);
    }

    static String lookupStatus(String code, Map<String, String> lookup) {
        if (code.isEmpty()) {
            return "Empty CSV field";
        }
        String description = lookup.get(code);
        if (description == null) {
            return "Unmapped code";
        }
        return UNCLEAR_DESCRIPTIONS.contains(description) ? "Unclear description" : "Mapped";
    }

    enum Recording { YES, NO, UNKNOWN }

    static Recording recording(String column, String value) {
        if (!LAB_LEVELS.get(column).contains(value)) {
            return Recording.UNKNOWN;
        }
        return "None".equals(value) ? Recording.NO : Recording.YES;
    }
}
