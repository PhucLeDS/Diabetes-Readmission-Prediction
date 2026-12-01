package pattern_mining;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import pattern_mining.AssociationApriori.Condition;
import pattern_mining.AssociationExpansionEvaluation.Comparison;
import pattern_mining.AssociationExpansionEvaluation.Status;
import pattern_mining.AssociationRuleEvaluation.Metrics;
import shared.ReadmissionTarget;

public final class AssociationExpansionReport {
    private static final String DEFAULT_OUTPUT =
            "outputs/tables/data_mining/association_part2_comparisons.csv";

    private static final List<String> METRIC_COLUMNS = List.of(
            "rows", "antecedent_count", "joint_count", "coverage",
            "support", "confidence", "baseline", "lift",
            "leverage", "risk_difference_pp"
    );

    private AssociationExpansionReport() {}

    public static void main(String[] args) throws Exception {
        var options = new ArrayList<String>();
        options.add("--output=" + DEFAULT_OUTPUT);
        options.addAll(Arrays.asList(args));

        AssociationSettings settings = AssociationSettings.fromArgs(
                options.toArray(String[]::new));

        Path output = settings.outputCsv().toAbsolutePath().normalize();
        requireSeparateOutput(output, settings);

        AssociationDataset dataset = AssociationDataset.load(settings.inputDirectory());
        var candidates = AssociationRuleExpansion.generate(dataset, settings);
        List<Comparison> comparisons = AssociationExpansionEvaluation.evaluate(
                candidates, dataset.validation(), settings);

        Map<Condition, String> binLabels = loadBinLabels(settings.binMappingCsv());

        System.out.printf("%n[PART 2] Candidates=%d | Passed Train=%d%n",
                candidates.size(), comparisons.size());

        for (Status status : Status.values()) {
            long count = comparisons.stream().filter(c -> c.status() == status).count();
            System.out.printf("  %s = %d%n", status, count);
        }

        printTopRules(comparisons, settings.topRulesPerGroup(), binLabels);
        writeCsv(output, comparisons, binLabels);

        System.out.println("\n[CSV] " + output);
    }

    private static void printTopRules(
            List<Comparison> comparisons,
            int limit,
            Map<Condition, String> binLabels
    ) {
        for (String label : List.of(
                ReadmissionTarget.POSITIVE, ReadmissionTarget.NEGATIVE)) {
            System.out.printf("%n%s | Validation PASS%n", label);

            int printed = 0;
            for (Comparison comparison : comparisons) {
                var candidate = comparison.candidate();
                if (comparison.status() != Status.PASS
                        || !candidate.expandedRule().consequent().equals(label)) {
                    continue;
                }

                Condition a = candidate.baseRule().antecedent().get(0);
                Condition b = candidate.addedCondition();

                System.out.printf("%d. %s AND %s -> %s%n",
                        ++printed, display(a, binLabels), display(b, binLabels), label);
                printMetrics("Train A AND B", candidate.train());
                printMetrics("Validation A", comparison.baseValidation());
                printMetrics("Validation B", comparison.addedOnlyValidation());
                printMetrics("Validation A AND B", comparison.expandedValidation());
                System.out.printf(Locale.ROOT,
                        "   Best single condition=%s | gain=%+.2f pp%n",
                        bestParent(comparison), comparison.gainPp());

                if (printed >= limit) {
                    break;
                }
            }
            if (printed == 0) {
                System.out.println("  (no rules passed)");
            }
        }
    }

    private static void printMetrics(String label, Metrics metrics) {
        System.out.printf(Locale.ROOT,
                "   %-18s support=%6.2f%% (%d/%d) | confidence=%6.2f%% (%d/%d)%n",
                label,
                100 * metrics.support(), metrics.jointCount(), metrics.rows(),
                100 * metrics.confidence(), metrics.jointCount(), metrics.antecedentCount());
    }

    private static void writeCsv(
            Path output,
            List<Comparison> comparisons,
            Map<Condition, String> binLabels
    ) throws IOException {
        Files.createDirectories(output.getParent());

        try (BufferedWriter writer = Files.newBufferedWriter(output, StandardCharsets.UTF_8)) {
            writer.write('\uFEFF');

            var header = new ArrayList<>(List.of(
                    "rank", "a_feature", "a_value", "a_display",
                    "b_feature", "b_value", "b_display", "consequent",
                    "validation_best_parent", "validation_best_parent_confidence",
                    "gain_pp", "validation_status"));

            for (String prefix : List.of(
                    "train_ab", "validation_a", "validation_b", "validation_ab")) {
                for (String metric : METRIC_COLUMNS) {
                    header.add(prefix + "_" + metric);
                }
            }
            writeRow(writer, header);

            int rank = 0;
            for (Comparison comparison : comparisons) {
                var candidate = comparison.candidate();
                Condition a = candidate.baseRule().antecedent().get(0);
                Condition b = candidate.addedCondition();

                List<Object> row = new ArrayList<>(List.of(
                        ++rank, a.attribute(), a.value(), display(a, binLabels),
                        b.attribute(), b.value(), display(b, binLabels),
                        candidate.expandedRule().consequent(),
                        bestParent(comparison), comparison.bestParentConfidence(),
                        comparison.gainPp(), comparison.status().name()));

                appendMetrics(row, candidate.train());
                appendMetrics(row, comparison.baseValidation());
                appendMetrics(row, comparison.addedOnlyValidation());
                appendMetrics(row, comparison.expandedValidation());
                writeRow(writer, row);
            }
        }
    }

    private static void appendMetrics(List<Object> row, Metrics m) {
        row.addAll(List.of(
                m.rows(), m.antecedentCount(), m.jointCount(), m.coverage(),
                m.support(), m.confidence(), m.baseline(), m.lift(),
                m.leverage(), m.riskDifferencePp()));
    }

    private static String bestParent(Comparison comparison) {
        double a = comparison.baseValidation().confidence();
        double b = comparison.addedOnlyValidation().confidence();

        if (!Double.isFinite(a) || !Double.isFinite(b)) {
            return "";
        }
        return a == b ? "TIE" : a > b ? "A" : "B";
    }

    private static String display(Condition condition, Map<Condition, String> labels) {
        return condition.attribute() + "=" + labels.getOrDefault(condition, condition.value());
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

            List<String> header = parseCsvLine(first.replace("\uFEFF", ""));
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
                List<String> row = parseCsvLine(line);
                if (row.size() > last && !row.get(label).isBlank()) {
                    labels.put(new Condition(row.get(feature), row.get(bin)), row.get(label));
                }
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
        for (Path input : List.of(
                root.resolve("train.arff"), root.resolve("validation.arff"),
                root.resolve("test.arff"), settings.binMappingCsv())) {
            if (output.equals(input.toAbsolutePath().normalize())
                    || (Files.exists(output) && Files.exists(input)
                    && Files.isSameFile(output, input))) {
                throw new IOException("Output points to an input file: " + input);
            }
        }
    }
}