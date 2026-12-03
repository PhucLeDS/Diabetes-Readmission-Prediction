package pattern_mining;

import data_mining.MiningEvidence;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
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

        var source = AssociationReportFiles.load(options.settings());
        Result result = AssociationSubgroupEvaluation.run(options, source.dataset());
        var labels = source.binLabels();
        var artifacts = new LinkedHashMap<Path, byte[]>();
        artifacts.put(comparisonOutput, encodeComparisons(result, options, labels));
        artifacts.put(groupOutput, encodeGroups(result, options));
        AssociationReportFiles.publish(MiningEvidence.SUBGROUPS, options.settings(), source, artifacts);
        printSummary(result, options, labels);

        System.out.println("\n[CSV comparisons] " + comparisonOutput);
        System.out.println("[CSV groups]      " + groupOutput);
    }

    private static byte[] encodeComparisons(Result result, Options options, Map<Condition, String> labels)
            throws IOException {
        List<String> header = new ArrayList<>(List.of(
                "reference_rank", "antecedent_size",
                "condition_1_feature", "condition_1_value",
                "condition_2_feature", "condition_2_value",
                "antecedent_display", "consequent", "diag_1_group",
                "validation_status", "minimum_validation_antecedent_count"));

        for (String prefix : List.of(
                "global_train", "global_validation", "group_train", "group_validation")) {
            for (String metric : AssociationReportFiles.METRIC_COLUMNS) {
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

            AssociationReportFiles.appendMetrics(row, comparison.globalRule().train(), true);
            AssociationReportFiles.appendMetrics(row, comparison.globalRule().validation(), true);
            AssociationReportFiles.appendMetrics(row, comparison.train(), true);
            AssociationReportFiles.appendMetrics(row, comparison.validation(), true);
            rows.add(row);
        }
        return AssociationReportFiles.csvBytes(header, rows);
    }

    private static byte[] encodeGroups(Result result, Options options) throws IOException {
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
        return AssociationReportFiles.csvBytes(header, rows);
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
