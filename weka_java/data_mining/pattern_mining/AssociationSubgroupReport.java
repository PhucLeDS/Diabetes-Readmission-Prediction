package pattern_mining;

import java.io.IOException;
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
            "outputs/data_mining/association_part3_subgroups.csv";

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

        AssociationReportFiles.requireSeparateOutputs(options.settings(), comparisonOutput, groupOutput);

        Result result = AssociationSubgroupEvaluation.run(options);
        Map<Condition, String> labels = AssociationReportFiles.loadBinLabels(options.settings().binMappingCsv());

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
        AssociationReportFiles.writeCsv(output, header, rows);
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
        AssociationReportFiles.writeCsv(output, header, rows);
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

}
