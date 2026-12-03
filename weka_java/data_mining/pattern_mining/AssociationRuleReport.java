package pattern_mining;

import data_mining.MiningEvidence;

import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import pattern_mining.AssociationApriori.Condition;
import pattern_mining.AssociationApriori.Rule;
import shared.InputFiles;
import shared.ProfileTable;
import shared.ReadmissionTarget;
import weka.core.Instances;

public final class AssociationRuleReport {
    private AssociationRuleReport() {}

    public static void main(String[] args) throws Exception {
        AssociationSettings settings = AssociationSettings.fromArgs(args);
        Path output = settings.outputCsv().toAbsolutePath().normalize();
        Path selectedOutput = output.resolveSibling("selected_rules.csv");
        Path flagsOutput = output.resolveSibling("rule_flag_counts.csv");
        if (List.of(selectedOutput, flagsOutput).contains(output)) {
            throw new IllegalArgumentException("Use a different output file for the candidate rules: " + output);
        }

        var source = AssociationReportFiles.load(settings);
        AssociationDataset dataset = source.dataset();
        List<AssociationApriori.Rule> candidates =
                AssociationApriori.mine(dataset.train(), settings);

        List<AssociationRuleEvaluation.EvaluatedRule> results =
                AssociationRuleEvaluation.evaluate(candidates, dataset, settings);

        var binLabels = source.binLabels();
        String selectedPath = SelectedRules.CONFIG_PATH.toString();
        var definitions = SelectedRules.load(
                new StringReader(InputFiles.text(source.inputs().read(selectedPath))), selectedPath);
        var selected = SelectedRules.confirm(definitions, results);

        long confirmed = results.stream()
                .filter(r -> r.status() == AssociationRuleEvaluation.ValidationStatus.PASS)
                .count();

        System.out.printf(
                "%n[REPORT] Candidates=%d | Passed Train=%d | Validation PASS=%d%n",
                candidates.size(), results.size(), confirmed);

        printTopRules(results, settings, binLabels);
        var flagAudit = flagAudit(dataset, selected);
        var artifacts = new LinkedHashMap<Path, byte[]>();
        artifacts.put(output, encodeRules(results, binLabels, "rank",
                IntStream.rangeClosed(1, results.size()).boxed().toList()));
        artifacts.put(selectedOutput, encodeRules(selected.stream().map(SelectedRules.Confirmed::evaluation).toList(),
                binLabels, "rule_id", selected.stream().map(entry -> entry.entry().id()).toList()));
        artifacts.put(flagsOutput, flagAudit.csv().toCsv().getBytes(StandardCharsets.UTF_8));
        AssociationReportFiles.publish(MiningEvidence.RULES, settings, source, artifacts);
        System.out.println("\n[CSV] " + output);
    }

    private static ProfileTable flagAudit(AssociationDataset dataset, List<SelectedRules.Confirmed> selected) {
        var table = new ProfileTable(
                "split", "rule_id", "rows", "flag_1_count", "flag_0_count", "missing_condition_rows");
        var definitions = selected.stream().map(SelectedRules.Confirmed::entry).toList();
        addFlagAudit(table, "train", dataset.train(), definitions, selected, true);
        addFlagAudit(table, "validation", dataset.validation(), definitions, selected, false);
        return table;
    }

    private static void addFlagAudit(
            ProfileTable table, String split, Instances data,
            List<SelectedRules.Entry> definitions, List<SelectedRules.Confirmed> selected, boolean train
    ) {
        var flags = RuleFlags.transform(data, definitions);
        for (int column = 0; column < flags.columns().size(); column++) {
            int matches = 0;
            for (int[] row : flags.values()) {
                matches += row[column];
            }
            var evaluation = selected.get(column).evaluation();
            var metrics = train ? evaluation.train() : evaluation.validation();
            if (matches != metrics.antecedentCount()) {
                throw new IllegalStateException("Flag count differs from " + split + " rule coverage: " + flags.columns().get(column));
            }
            table.add(split, flags.columns().get(column), data.numInstances(), matches,
                    data.numInstances() - matches, flags.missingConditionCounts()[column]);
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

    private static byte[] encodeRules(
            List<AssociationRuleEvaluation.EvaluatedRule> results,
            Map<Condition, String> binLabels, String keyColumn, List<?> keys
    ) throws IOException {
        List<String> header = new ArrayList<>(List.of(keyColumn, "antecedent_size",
                "antecedent", "antecedent_display", "consequent", "validation_status"));
        for (String split : List.of("train", "validation")) {
            for (String metric : AssociationReportFiles.METRIC_COLUMNS) {
                header.add(split + "_" + metric);
            }
        }

        List<List<Object>> rows = new ArrayList<>();
        for (int index = 0; index < results.size(); index++) {
            var result = results.get(index);
            Rule rule = result.rule();
            List<Object> row = new ArrayList<>(List.of(keys.get(index), rule.antecedent().size(),
                    formatAntecedent(rule, Map.of()), formatAntecedent(rule, binLabels),
                    rule.consequent(), result.status().name()));
            AssociationReportFiles.appendMetrics(row, result.train(), true);
            AssociationReportFiles.appendMetrics(row, result.validation(), true);
            rows.add(row);
        }
        return AssociationReportFiles.csvBytes(header, rows);
    }

    private static String formatAntecedent(
            AssociationApriori.Rule rule,
            Map<AssociationApriori.Condition, String> binLabels
    ) {
        return rule.antecedent().stream()
                .map(c -> c.attribute() + "=" + binLabels.getOrDefault(c, c.value()))
                .collect(Collectors.joining(" AND "));
    }

}
