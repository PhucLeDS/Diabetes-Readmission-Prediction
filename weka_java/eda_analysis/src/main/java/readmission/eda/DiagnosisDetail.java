package readmission.eda;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;
import readmission.shared.CsvTable;
import readmission.shared.PreparedCohort;
import readmission.shared.ProfileTable;
import readmission.shared.TableRows;

import static readmission.eda.EdaValues.percent;
import static readmission.eda.EdaValues.small;

final class DiagnosisDetail {
    private static final Pattern NUMERIC = Pattern.compile("[0-9]{1,3}(?:\\.[0-9]{1,2})?");
    private static final Pattern SUPPLEMENTARY = Pattern.compile("[VE][0-9]{1,4}(?:\\.[0-9]{1,2})?");
    private static final Set<String> MAPPED = Set.copyOf(
            EdaValues.DIAGNOSIS_LEVELS.stream().filter(label -> !Set.of("Missing", "Unmapped").contains(label)).toList());
    private static final List<Range> RANGES = List.of(
            new Range("Diabetes", 250, 250, -1), new Range("Circulatory", 390, 459, 785),
            new Range("Respiratory", 460, 519, 786), new Range("Digestive", 520, 579, 787),
            new Range("Genitourinary", 580, 629, 788), new Range("Musculoskeletal", 710, 739, -1),
            new Range("Injury", 800, 999, -1), new Range("Neoplasms", 140, 239, -1));

    private DiagnosisDetail() {}

    static void addTables(PreparedCohort data, Map<String, CsvTable> tables) {
        var prepared = data.prepared();
        var source = data.source();
        int size = prepared.rows().size();
        int[] groups = EdaValues.DIAGNOSES.stream().mapToInt(prepared::column).toArray();
        int[] codes = List.of("diag_1", "diag_2", "diag_3").stream().mapToInt(source::column).toArray();
        var lookup = new HashMap<String, String>();
        var depths = new HashMap<Depth, Integer>();
        var pairs = new HashMap<Pair, Integer>();
        var codesByGroup = new HashMap<String, Map<String, Integer>>();
        var groupPatients = new HashMap<String, Integer>();

        for (int index = 0; index < size; index++) {
            var row = prepared.rows().get(index);
            var sourceRow = source.rows().get(index);
            var mapped = new TreeSet<String>();
            var codedGroups = new HashSet<String>();
            var codedPositions = new HashSet<SourceCode>();
            int mappedCount = 0;
            int missing = 0;
            int unmapped = 0;
            for (int position = 0; position < groups.length; position++) {
                String code = sourceRow.get(codes[position]);
                String group = row.get(groups[position]);
                if (!lookup.computeIfAbsent(code, DiagnosisDetail::group).equals(group)) {
                    throw new IllegalArgumentException("ICD-9 source code disagrees with its prepared diagnosis group: " + code);
                }
                if (MAPPED.contains(group)) {
                    mapped.add(group);
                    mappedCount++;
                } else if (group.equals("Missing")) {
                    missing++;
                } else {
                    unmapped++;
                }
                if (!code.isEmpty()) {
                    codedGroups.add(group);
                    codedPositions.add(new SourceCode(group, code));
                }
            }
            depths.merge(new Depth(mappedCount, mapped.size(), missing, unmapped), 1, Integer::sum);
            var ordered = List.copyOf(mapped);
            for (int first = 0; first < ordered.size(); first++) {
                for (int second = first + 1; second < ordered.size(); second++) {
                    pairs.merge(new Pair(ordered.get(first), ordered.get(second)), 1, Integer::sum);
                }
            }
            codedGroups.forEach(group -> groupPatients.merge(group, 1, Integer::sum));
            codedPositions.forEach(entry -> codesByGroup.computeIfAbsent(entry.group(), ignored -> new HashMap<>())
                    .merge(entry.code(), 1, Integer::sum));
        }

        var depth = new ProfileTable("mapped_positions", "distinct_mapped_groups", "missing_positions", "unmapped_positions",
                "patients", "cohort_size", "percent_of_cohort", "small_cell");
        depths.keySet().stream().sorted(Comparator.comparingInt(Depth::mapped).thenComparingInt(Depth::distinct)
                .thenComparingInt(Depth::missing).thenComparingInt(Depth::unmapped)).forEach(key -> {
                    int count = depths.get(key);
                    depth.add(key.mapped(), key.distinct(), key.missing(), key.unmapped(), count, size,
                            percent(count, size), small(count));
                });

        var pairTable = new ProfileTable("group_1", "group_2", "patients", "cohort_size", "percent_of_cohort", "small_cell");
        pairs.keySet().stream().sorted(Comparator.comparingInt((Pair key) -> pairs.get(key)).reversed()
                .thenComparing(Pair::first).thenComparing(Pair::second)).forEach(key -> {
                    int count = pairs.get(key);
                    pairTable.add(key.first(), key.second(), count, size, percent(count, size), small(count));
                });

        var summary = new ProfileTable("group", "group_patients", "distinct_source_codes", "most_common_source_code",
                "patients_with_most_common_code", "most_common_code_percent_of_group");
        var detail = new ProfileTable("group", "source_code", "patients", "group_patients", "percent_of_group", "small_cell");
        codesByGroup.keySet().stream().sorted().forEach(group -> {
            var counts = codesByGroup.get(group);
            var ordered = counts.keySet().stream().sorted(Comparator.comparingInt((String code) -> counts.get(code))
                    .reversed().thenComparing(Comparator.naturalOrder())).toList();
            int total = groupPatients.get(group);
            String common = ordered.getFirst();
            summary.add(group, total, counts.size(), common, counts.get(common), percent(counts.get(common), total));
            ordered.forEach(code -> {
                int count = counts.get(code);
                detail.add(group, code, count, total, percent(count, total), small(count));
            });
        });

        tables.put("diagnosis_position_depth", depth.csv());
        tables.put("diagnosis_group_gain", groupGain(tables.get("diagnosis_summary")));
        tables.put("diagnosis_group_pairs", pairTable.csv());
        tables.put("diagnosis_source_code_summary", summary.csv());
        tables.put("diagnosis_source_code_detail", detail.csv());
    }

    private static CsvTable groupGain(CsvTable summary) {
        var table = new ProfileTable("group", "patients_at_primary_position", "patients_at_any_position", "cohort_size",
                "additional_patients", "primary_percent_of_cohort", "any_position_percent_of_cohort",
                "additional_percent_of_cohort", "small_primary_cell", "small_any_position_cell");
        for (var row : TableRows.of(summary)) {
            if (MAPPED.contains(row.text("group"))) {
                int primary = row.count("diag_1_group_patients");
                int any = row.count("patients_at_any_position");
                int total = row.count("cohort_size");
                int additional = any - primary;
                table.add(row.text("group"), primary, any, total, additional, percent(primary, total),
                        percent(any, total), percent(additional, total), small(primary), small(any));
            }
        }
        return table.csv();
    }

    static String group(String source) {
        if (source.isEmpty()) {
            return "Missing";
        }
        String code = source.strip().toUpperCase(Locale.ROOT);
        if (SUPPLEMENTARY.matcher(code).matches()) {
            return "Other_" + code.charAt(0);
        }
        if (!NUMERIC.matcher(code).matches()) {
            return "Unmapped";
        }
        int period = code.indexOf('.');
        int value = Integer.parseInt(period < 0 ? code : code.substring(0, period));
        return RANGES.stream().filter(range -> (value >= range.first() && value <= range.last()) || value == range.extra())
                .map(Range::label).findFirst().orElse("Other_numeric");
    }

    private record Depth(int mapped, int distinct, int missing, int unmapped) {}
    private record Pair(String first, String second) {}
    private record SourceCode(String group, String code) {}
    private record Range(String label, int first, int last, int extra) {}
}
