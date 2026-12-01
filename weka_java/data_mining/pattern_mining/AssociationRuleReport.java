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
import shared.ReadmissionTarget;

public final class AssociationRuleReport {
    private static final List<String> METRIC_COLUMNS = List.of(
            "rows", "antecedent_count", "joint_count", "target_count",
            "coverage", "support", "confidence", "baseline",
            "lift", "leverage", "risk_difference_pp"
    );
    private static final List<Rule> REPORT_RULES = List.of(
            new Rule(
                    List.of(new Condition("number_inpatient", "bin_1")),
                    ReadmissionTarget.POSITIVE
            ),
            new Rule(
                    List.of(new Condition("number_inpatient", "bin_2")),
                    ReadmissionTarget.POSITIVE
            ),
            new Rule(
                    List.of(new Condition("number_emergency", "bin_1")),
                    ReadmissionTarget.POSITIVE
            ),
            new Rule(
                    List.of(new Condition("time_in_hospital", "bin_3")),
                    ReadmissionTarget.POSITIVE
            ),
            new Rule(
                    List.of(
                            new Condition("number_inpatient", "bin_0"),
                            new Condition("time_in_hospital", "bin_0")
                    ),
                    ReadmissionTarget.NEGATIVE
            )
    );


    private AssociationRuleReport(

    ) {}

    public static void main(String[] args) throws Exception {
        AssociationSettings settings = AssociationSettings.fromArgs(args);
        Path output = settings.outputCsv().toAbsolutePath().normalize();
        requireSeparateOutput(output, settings);

        AssociationDataset dataset = AssociationDataset.load(settings.inputDirectory());
        List<AssociationApriori.Rule> candidates =
                AssociationApriori.mine(dataset.train(), settings);

        List<AssociationRuleEvaluation.EvaluatedRule> results =
                AssociationRuleEvaluation.evaluate(candidates, dataset, settings);

        Map<AssociationApriori.Condition, String> binLabels =
                loadBinLabels(settings.binMappingCsv());

        long confirmed = results.stream()
                .filter(r -> r.status() == AssociationRuleEvaluation.ValidationStatus.PASS)
                .count();

        System.out.printf(
                "%n[REPORT] Candidates=%d | Passed Train=%d | Validation PASS=%d%n",
                candidates.size(), results.size(), confirmed);

        printTopRules(results, settings, binLabels);
        printReportRules(results, dataset, binLabels);
        writeCsv(output, results, binLabels);
        System.out.println("\n[CSV] " + output);
    }

    private static void printReportRules(
            List<AssociationRuleEvaluation.EvaluatedRule> results,
            AssociationDataset dataset,
            Map<Condition, String> binLabels
    ) {
        Map<Rule, AssociationRuleEvaluation.EvaluatedRule> passed = new HashMap<>();

        for (var result : results) {
            if (result.status() == AssociationRuleEvaluation.ValidationStatus.PASS) {
                passed.put(result.rule(), result);
            }
        }

        List<Rule> rulesToMeasure = REPORT_RULES.stream()
                .filter(passed::containsKey)
                .toList();

        var testMetrics = AssociationRuleEvaluation.measureRules(
                dataset.test(), rulesToMeasure
        );

        System.out.println("\n[REPORT] Selected rules");

        int number = 0;
        for (Rule rule : REPORT_RULES) {
            System.out.printf("%d. %s -> %s%n",
                    ++number, formatAntecedent(rule, binLabels), rule.consequent());

            var result = passed.get(rule);
            if (result == null) {
                System.out.println("   [SKIPPED] Rule did not qualify in this run.");
                continue;
            }

            printMetrics("Train", result.train());
            printMetrics("Validation", result.validation());
            printMetrics("Test", testMetrics.get(rule));
        }
    }

    private static void printTopRules(
            List<AssociationRuleEvaluation.EvaluatedRule> results,
            AssociationSettings settings,
            Map<AssociationApriori.Condition, String> binLabels
    ) {
        for (String target : List.of(
                ReadmissionTarget.POSITIVE, ReadmissionTarget.NEGATIVE)) {
            for (int size = 1; size <= settings.maximumAntecedentSize(); size++) {
                System.out.printf("%n%s | %d condition(s) | Validation PASS%n", target, size);

                int printed = 0;
                for (var result : results) {
                    var rule = result.rule();
                    if (result.status() != AssociationRuleEvaluation.ValidationStatus.PASS
                            || !rule.consequent().equals(target)
                            || rule.antecedent().size() != size) {
                        continue;
                    }

                    System.out.printf("%d. %s -> %s%n",
                            ++printed, formatAntecedent(rule, binLabels), target);
                    printMetrics("Train", result.train());
                    printMetrics("Validation", result.validation());

                    if (printed == settings.topRulesPerGroup()) {
                        break;
                    }
                }
                if (printed == 0) {
                    System.out.println("  (no rules passed)");
                }
            }
        }
    }

    private static void printMetrics(String split, AssociationRuleEvaluation.Metrics m) {
        System.out.printf(Locale.ROOT,
                "   %-10s support=%6.2f%% (%d/%d) | confidence=%6.2f%% (%d/%d)"
                        + " | baseline=%6.2f%% | gap=%+.2f pp | lift=%.3f | leverage=%+.5f%n",
                split,
                100 * m.support(), m.jointCount(), m.rows(),
                100 * m.confidence(), m.jointCount(), m.antecedentCount(),
                100 * m.baseline(), m.riskDifferencePp(), m.lift(), m.leverage());
    }

    private static void writeCsv(
            Path output,
            List<AssociationRuleEvaluation.EvaluatedRule> results,
            Map<AssociationApriori.Condition, String> binLabels
    ) throws IOException {
        Files.createDirectories(output.getParent());

        try (BufferedWriter writer = Files.newBufferedWriter(output, StandardCharsets.UTF_8)) {
            writer.write('\uFEFF');

            List<String> header = new ArrayList<>(List.of(
                    "rank", "antecedent_size", "antecedent", "antecedent_display",
                    "consequent", "validation_status"));
            for (String split : List.of("train", "validation")) {
                for (String metric : METRIC_COLUMNS) {
                    header.add(split + "_" + metric);
                }
            }
            writeRow(writer, header);

            int rank = 0;
            for (var result : results) {
                var rule = result.rule();
                List<Object> row = new ArrayList<>(List.of(
                        ++rank,
                        rule.antecedent().size(),
                        formatAntecedent(rule, Map.of()),
                        formatAntecedent(rule, binLabels),
                        rule.consequent(),
                        result.status().name()));

                appendMetrics(row, result.train());
                appendMetrics(row, result.validation());
                writeRow(writer, row);
            }
        }
    }

    private static void appendMetrics(List<Object> row, AssociationRuleEvaluation.Metrics m) {
        row.addAll(List.of(
                m.rows(), m.antecedentCount(), m.jointCount(), m.targetCount(),
                m.coverage(), m.support(), m.confidence(), m.baseline(),
                m.lift(), m.leverage(), m.riskDifferencePp()));
    }

    private static void writeRow(BufferedWriter writer, List<?> cells) throws IOException {
        for (int i = 0; i < cells.size(); i++) {
            if (i > 0) {
                writer.write(',');
            }
            Object cell = cells.get(i);
            if (cell instanceof Double value && !Double.isFinite(value)) {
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

    private static String formatAntecedent(
            AssociationApriori.Rule rule,
            Map<AssociationApriori.Condition, String> binLabels
    ) {
        return rule.antecedent().stream()
                .map(c -> c.attribute() + "=" + binLabels.getOrDefault(c, c.value()))
                .collect(Collectors.joining(" AND "));
    }

    private static Map<AssociationApriori.Condition, String> loadBinLabels(Path path)
            throws IOException {
        if (!Files.isRegularFile(path)) {
            System.out.println("[BINS] Mapping file not found. Showing raw bin IDs.");
            return Map.of();
        }

        List<String> lines = Files.readAllLines(path, StandardCharsets.UTF_8);
        if (lines.isEmpty()) {
            return Map.of();
        }

        List<String> header = parseCsvLine(lines.get(0).replace("\uFEFF", ""));
        int featureColumn = header.indexOf("feature");
        int binColumn = header.indexOf("bin_id");
        int labelColumn = header.indexOf("display_name");
        if (featureColumn < 0 || binColumn < 0 || labelColumn < 0) {
            System.out.println("[BINS] Mapping columns not found. Showing raw bin IDs.");
            return Map.of();
        }

        Map<AssociationApriori.Condition, String> labels = new HashMap<>();
        int lastColumn = Math.max(featureColumn, Math.max(binColumn, labelColumn));
        for (int i = 1; i < lines.size(); i++) {
            List<String> row = parseCsvLine(lines.get(i));
            if (row.size() > lastColumn && !row.get(labelColumn).isBlank()) {
                labels.put(
                        new AssociationApriori.Condition(
                                row.get(featureColumn), row.get(binColumn)),
                        row.get(labelColumn));
            }
        }
        return labels;
    }

    private static List<String> parseCsvLine(String line) {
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

    private static void requireSeparateOutput(Path output, AssociationSettings settings)
            throws IOException {
        Path root = settings.inputDirectory();
        for (Path input : List.of(root.resolve("train.arff"), root.resolve("validation.arff"),
                root.resolve("test.arff"), settings.binMappingCsv())) {
            if (output.equals(input.toAbsolutePath().normalize())
                    || (Files.exists(output) && Files.exists(input)
                    && Files.isSameFile(output, input))) {
                throw new IOException("Output points to an input file: " + input);
            }
        }
    }
}