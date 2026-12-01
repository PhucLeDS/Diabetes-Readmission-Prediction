package pattern_mining;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import weka.core.Attribute;
import weka.core.Instances;

public final class AssociationRuleEvaluation {
    public enum ValidationStatus {
        PASS,
        LOW_VALIDATION_COUNT,
        DIRECTION_NOT_CONFIRMED
    }

    public record Metrics(
            int rows,
            int antecedentCount,
            int jointCount,
            int targetCount
    ) {
        public double coverage() {
            return antecedentCount / (double) rows;
        }

        public double support() {
            return jointCount / (double) rows;
        }

        public double confidence() {
            return antecedentCount == 0
                    ? Double.NaN : jointCount / (double) antecedentCount;
        }

        public double baseline() {
            return targetCount / (double) rows;
        }

        public double lift() {
            return targetCount == 0 ? Double.NaN : confidence() / baseline();
        }

        public double leverage() {
            return support() - coverage() * baseline();
        }

        public double riskDifferencePp() {
            return 100.0 * (confidence() - baseline());
        }
    }

    public record EvaluatedRule(
            AssociationApriori.Rule rule,
            Metrics train,
            Metrics validation,
            ValidationStatus status
    ) {}

    private AssociationRuleEvaluation() {}

    public static List<EvaluatedRule> evaluate(
            List<AssociationApriori.Rule> candidates,
            AssociationDataset dataset,
            AssociationSettings settings
    ) {
        SplitIndex train = new SplitIndex(dataset.train());
        SplitIndex validation = new SplitIndex(dataset.validation());
        List<EvaluatedRule> results = new ArrayList<>();

        for (AssociationApriori.Rule rule : candidates) {
            Metrics trainMetrics = train.measure(rule);
            double trainGap = trainMetrics.riskDifferencePp();

            if (trainMetrics.support() < settings.minimumSupport()
                    || !(trainGap > 0.0)
                    || trainGap + 1e-9 < settings.minimumRiskDifferencePp()) {
                continue;
            }

            Metrics validationMetrics = validation.measure(rule);
            ValidationStatus status;
            if (validationMetrics.antecedentCount() < settings.minimumValidationCount()) {
                status = ValidationStatus.LOW_VALIDATION_COUNT;
            } else if (validationMetrics.riskDifferencePp() > 0.0) {
                status = ValidationStatus.PASS;
            } else {
                status = ValidationStatus.DIRECTION_NOT_CONFIRMED;
            }

            results.add(new EvaluatedRule(rule, trainMetrics, validationMetrics, status));
        }

        results.sort(Comparator
                .comparingDouble((EvaluatedRule result) -> result.train().leverage())
                .reversed()
                .thenComparing(result -> result.rule().consequent())
                .thenComparing(result -> result.rule().antecedent().toString()));

        return List.copyOf(results);
    }

    static Map<AssociationApriori.Rule, Metrics> measureRules(
            Instances data,
            List<AssociationApriori.Rule> rules
    ) {
        SplitIndex index = new SplitIndex(data);
        Map<AssociationApriori.Rule, Metrics> metrics = new HashMap<>();

        for (var rule : rules) {
            metrics.put(rule, index.measure(rule));
        }

        return metrics;
    }

    private static final class SplitIndex {
        private final int rows;
        private final Map<AssociationApriori.Condition, BitSet> conditionRows =
                new HashMap<>();
        private final Map<String, BitSet> targetRows = new HashMap<>();

        private SplitIndex(Instances data) {
            rows = data.numInstances();

            for (String feature : AssociationSettings.FEATURES) {
                Attribute attribute = data.attribute(feature);
                if (attribute == null || !attribute.isNominal()) {
                    throw new IllegalArgumentException("Expected nominal feature: " + feature);
                }

                BitSet[] byValue = indexValues(data, attribute);
                for (int value = 0; value < byValue.length; value++) {
                    var condition = new AssociationApriori.Condition(
                            feature, attribute.value(value));
                    conditionRows.put(condition, byValue[value]);
                }
            }

            Attribute target = data.classAttribute();
            BitSet[] byTarget = indexValues(data, target);
            for (int value = 0; value < byTarget.length; value++) {
                targetRows.put(target.value(value), byTarget[value]);
            }
        }

        private Metrics measure(AssociationApriori.Rule rule) {
            BitSet matched = new BitSet(rows);
            matched.set(0, rows);

            for (AssociationApriori.Condition condition : rule.antecedent()) {
                BitSet matchingCondition = conditionRows.get(condition);
                if (matchingCondition == null) {
                    throw new IllegalArgumentException("Unknown rule condition: " + condition);
                }
                matched.and(matchingCondition);
            }

            BitSet target = targetRows.get(rule.consequent());
            if (target == null) {
                throw new IllegalArgumentException("Unknown target label: " + rule.consequent());
            }

            int antecedentCount = matched.cardinality();
            matched.and(target);
            return new Metrics(rows, antecedentCount, matched.cardinality(), target.cardinality());
        }

        private static BitSet[] indexValues(Instances data, Attribute attribute) {
            int column = attribute.index();
            BitSet[] byValue = new BitSet[attribute.numValues()];

            for (int value = 0; value < byValue.length; value++) {
                byValue[value] = new BitSet(data.numInstances());
            }
            for (int row = 0; row < data.numInstances(); row++) {
                var instance = data.instance(row);
                if (!instance.isMissing(column)) {
                    byValue[(int) instance.value(column)].set(row);
                }
            }

            return byValue;
        }
    }

    public static void main(String[] args) throws Exception {
        AssociationSettings settings = AssociationSettings.fromArgs(args);
        AssociationDataset dataset = AssociationDataset.load(settings.inputDirectory());
        List<AssociationApriori.Rule> candidates =
                AssociationApriori.mine(dataset.train(), settings);

        long start = System.nanoTime();
        List<EvaluatedRule> results = evaluate(candidates, dataset, settings);

        System.out.printf(Locale.ROOT,
                "[EVAL OK] Candidates=%d | Passed Train=%d | %.3f s%n",
                candidates.size(), results.size(), (System.nanoTime() - start) / 1e9);

        for (ValidationStatus status : ValidationStatus.values()) {
            long count = results.stream().filter(result -> result.status() == status).count();
            System.out.printf("%s = %d%n", status, count);
        }
    }
}