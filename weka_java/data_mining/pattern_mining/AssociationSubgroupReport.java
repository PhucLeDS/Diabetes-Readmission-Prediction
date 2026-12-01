package pattern_mining;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

import pattern_mining.AssociationApriori.Condition;
import pattern_mining.AssociationApriori.Rule;
import pattern_mining.AssociationRuleEvaluation.Metrics;
import pattern_mining.AssociationSubgroupEvaluation.GroupStatus;
import pattern_mining.AssociationSubgroupEvaluation.Options;
import pattern_mining.AssociationSubgroupEvaluation.Result;
import shared.ReadmissionTarget;

public final class AssociationSubgroupReport {
    private static final String DEFAULT_OUTPUT =
            "outputs/tables/data_mining/association_part3_subgroups.csv";

    private static final List<String> METRIC_COLUMNS = List.of(
            "rows", "antecedent_count", "joint_count", "target_count",
            "coverage", "support", "confidence", "baseline",
            "lift", "leverage", "risk_difference_pp"
    );

    private AssociationSubgroupReport() {}

    public static void main(String[] args) throws Exception {
        List<String> arguments = new ArrayList<>();
        arguments.add("--output=" + DEFAULT_OUTPUT);
        arguments.addAll(List.of(args));

        Options options = AssociationSubgroupEvaluation.fromArgs(
                arguments.toArray(String[]::new));

        Path comparisonOutput = options.settings().outputCsv().toAbsolutePath().normalize();
        String filename = comparisonOutput.getFileName().toString();
        Path groupOutput = comparisonOutput.resolveSibling(
                filename.substring(0, filename.length() - 4) + "_groups.csv");

        requireSeparateOutputs(comparisonOutput, groupOutput, options.settings());

        Result result = AssociationSubgroupEvaluation.run(options);
        Map<Condition, String> labels = loadBinLabels(options.settings().binMappingCsv());

        writeComparisons(comparisonOutput, result, options, labels);
        writeGroups(groupOutput, result, options);
        printSummary(result, options, labels);

        System.out.println("\n[CSV comparisons] " + comparisonOutput);
        System.out.println("[CSV groups]      " + groupOutput);
    }

    private static void writeComparisons(
            Path output, Result result, Options options, Map<Condition, String> labels
    ) throws IOException {
        List<String> header = new ArrayList<>(List.of(
                "reference_rank", "antecedent_size",
                "condition_1_feature", "condition_1_value",
                "condition_2_feature", "condition_2_value",
                "antecedent_display", "consequent", "diag_1_group",
                "validation_status", "minimum_validation_antecedent_count"));

        for (String prefix : List.of(
                "global_train", "global_validation", "group_train", "group_validation")) {
            for (String metric : METRIC_COLUMNS) {
                header.add(prefix + "_" + metric);
            }
        }

        Map<Rule, Integer> rankByRule = new HashMap<>();
        for (int i = 0; i < result.referenceRules().size(); i++) {
            rankByRule.put(result.referenceRules().get(i).rule(), i + 1);
        }

        List<List<Object>> rows = new ArrayList<>();
        for (var comparison : result.comparisons()) {
            Rule rule = comparison.globalRule().rule();
            List<Condition> conditions = rule.antecedent();
            Condition first = conditions.get(0);
            Condition second = conditions.size() == 2 ? conditions.get(1) : null;

            List<Object> row = new ArrayList<>(List.of(
                    rankByRule.get(rule), conditions.size(),
                    first.attribute(), first.value(),
                    second == null ? "" : second.attribute(),
                    second == null ? "" : second.value(),
                    display(rule, labels), rule.consequent(),
                    comparison.group().diagnosis(), comparison.status().name(),
                    options.settings().minimumValidationCount()));

            appendMetrics(row, comparison.globalRule().train());
            appendMetrics(row, comparison.globalRule().validation());
            appendMetrics(row, comparison.train());
            appendMetrics(row, comparison.validation());
            rows.add(row);
        }
        writeCsv(output, header, rows);
    }

    private static void writeGroups(Path output, Result result, Options options)
            throws IOException {
        List<String> header = List.of(
                "diag_1_group", "group_status",
                "train_rows", "train_readmitted", "train_not_readmitted",
                "validation_rows", "validation_readmitted", "validation_not_readmitted",
                "minimum_group_train_rows", "minimum_group_train_each_class");

        List<List<Object>> rows = new ArrayList<>();
        for (var group : result.groups()) {
            rows.add(List.of(
                    group.diagnosis(), group.status().name(),
                    group.trainRows(), group.trainReadmitted(),
                    group.trainRows() - group.trainReadmitted(),
                    group.validationRows(), group.validationReadmitted(),
                    group.validationRows() - group.validationReadmitted(),
                    options.minimumGroupTrainRows(), options.minimumGroupTrainEachClass()));
        }
        writeCsv(output, header, rows);
    }

    private static void appendMetrics(List<Object> row, Metrics m) {
        row.addAll(List.of(
                m.rows(), m.antecedentCount(), m.jointCount(), m.targetCount(),
                m.coverage(), m.support(), m.confidence(), m.baseline(),
                m.lift(), m.leverage(), m.riskDifferencePp()));
    }

    private static void printSummary(
            Result result, Options options, Map<Condition, String> labels
    ) {
        long eligible = result.groups().stream()
                .filter(g -> g.status() == GroupStatus.ELIGIBLE)
                .count();

        System.out.printf("%n[PART 3] Global PASS rules=%d | Eligible groups=%d/%d"
                        + " | Comparisons=%d%n",
                result.referenceRules().size(), eligible,
                result.groups().size(), result.comparisons().size());

        for (String target : List.of(
                ReadmissionTarget.POSITIVE, ReadmissionTarget.NEGATIVE)) {
            var topRules = result.referenceRules().stream()
                    .filter(r -> r.rule().consequent().equals(target))
                    .limit(options.settings().topRulesPerGroup())
                    .toList();

            for (var reference : topRules) {
                Rule rule = reference.rule();
                System.out.printf(Locale.ROOT,
                        "%n%s -> %s | Global Validation gap=%+.2f pp%n",
                        display(rule, labels), target, reference.validation().riskDifferencePp());

                for (var comparison : result.comparisons()) {
                    if (!comparison.globalRule().rule().equals(rule)) {
                        continue;
                    }
                    Metrics v = comparison.validation();
                    System.out.printf(Locale.ROOT,
                            "  %-20s n=%d/%d | support=%s | confidence=%s"
                                    + " | baseline=%s | gap=%s | %s%n",
                            comparison.group().diagnosis(), v.antecedentCount(), v.rows(),
                            percent(v.support()), percent(v.confidence()), percent(v.baseline()),
                            gap(v.riskDifferencePp()), comparison.status());
                }
            }
        }
    }

    private static String display(Rule rule, Map<Condition, String> labels) {
        return rule.antecedent().stream()
                .map(c -> c.attribute() + "=" + labels.getOrDefault(c, c.value()))
                .collect(Collectors.joining(" AND "));
    }

    private static String percent(double ratio) {
        return Double.isFinite(ratio)
                ? String.format(Locale.ROOT, "%.2f%%", 100 * ratio) : "NA";
    }

    private static String gap(double pp) {
        return Double.isFinite(pp)
                ? String.format(Locale.ROOT, "%+.2f pp", pp) : "NA";
    }

    private static Map<Condition, String> loadBinLabels(Path path) throws IOException {
        if (!Files.isRegularFile(path)) {
            System.out.println("[BINS] Mapping file not found. Showing raw bin IDs.");
            return Map.of();
        }

        Map<Condition, String> labels = new HashMap<>();
        try (var reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            String first = reader.readLine();
            if (first == null) {
                return labels;
            }
            List<String> header = splitCsvLine(first.replace("\uFEFF", ""));
            int feature = header.indexOf("feature");
            int bin = header.indexOf("bin_id");
            int label = header.indexOf("display_name");
            if (feature < 0 || bin < 0 || label < 0) {
                System.out.println("[BINS] Mapping columns not found. Showing raw bin IDs.");
                return labels;
            }

            int last = Math.max(feature, Math.max(bin, label));
            String line;
            while ((line = reader.readLine()) != null) {
                List<String> row = splitCsvLine(line);
                if (row.size() > last && !row.get(label).isBlank()) {
                    labels.put(new Condition(row.get(feature), row.get(bin)), row.get(label));
                }
            }
        }
        return labels;
    }

    private static List<String> splitCsvLine(String line) {
        List<String> cells = new ArrayList<>();
        StringBuilder cell = new StringBuilder();
        boolean quoted = false;

        for (int i = 0; i < line.length(); i++) {
            char ch = line.charAt(i);
            if (ch == '"' && quoted && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                cell.append('"');
                i++;
            } else if (ch == '"') {
                quoted = !quoted;
            } else if (ch == ',' && !quoted) {
                cells.add(cell.toString());
                cell.setLength(0);
            } else {
                cell.append(ch);
            }
        }
        cells.add(cell.toString());
        return cells;
    }

    private static void writeCsv(Path output, List<String> header, List<List<Object>> rows)
            throws IOException {
        Files.createDirectories(output.getParent());
        try (var writer = Files.newBufferedWriter(output, StandardCharsets.UTF_8)) {
            writer.write('\uFEFF');
            writeRow(writer, header);
            for (List<Object> row : rows) {
                writeRow(writer, row);
            }
        }
    }

    private static void writeRow(BufferedWriter writer, List<?> cells) throws IOException {
        for (int i = 0; i < cells.size(); i++) {
            if (i > 0) {
                writer.write(',');
            }
            Object cell = cells.get(i);
            if (cell instanceof Double number && !Double.isFinite(number)) {
                continue;
            }
            if (cell instanceof Number) {
                writer.write(cell.toString());
            } else {
                writer.write("\"" + cell.toString().replace("\"", "\"\"") + "\"");
            }
        }
        writer.newLine();
    }

    private static void requireSeparateOutputs(
            Path comparisons, Path groups, AssociationSettings settings
    ) throws IOException {
        Path root = settings.inputDirectory();
        List<Path> inputs = List.of(
                root.resolve("train.arff"), root.resolve("validation.arff"),
                root.resolve("test.arff"), settings.binMappingCsv());

        for (Path output : List.of(comparisons, groups)) {
            for (Path input : inputs) {
                if (sameFile(output, input)) {
                    throw new IOException("Output points to an input file: " + input);
                }
            }
        }
        if (sameFile(comparisons, groups)) {
            throw new IOException("The two report outputs must be different files.");
        }
    }

    private static boolean sameFile(Path a, Path b) throws IOException {
        return a.toAbsolutePath().normalize().equals(b.toAbsolutePath().normalize())
                || (Files.exists(a) && Files.exists(b) && Files.isSameFile(a, b));
    }
}