package pattern_mining;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

import weka.core.Attribute;
import weka.core.Instances;

public final class AssociationRuleExpansion {
    private static final List<String> EXTRA_FEATURES = List.of(
            "diag_1_group", "insulin", "change", "A1Cresult"
    );

    private static final Set<String> MISSING_VALUES = Set.of(
            "?", "missing", "unknown", "unknown/invalid", "not known", "none"
    );

    public record Candidate(
            AssociationApriori.Rule baseRule,
            AssociationApriori.Condition addedCondition,
            AssociationApriori.Rule expandedRule,
            AssociationRuleEvaluation.Metrics train
    ) {}

    private AssociationRuleExpansion() {}

    public static List<Candidate> generate(
            AssociationDataset dataset,
            AssociationSettings settings
    ) throws Exception {
        // Start each expansion with exactly one service condition.
        AssociationSettings singles = new AssociationSettings(
                settings.inputDirectory(),
                settings.binMappingCsv(),
                settings.outputCsv(),
                settings.minimumSupport(),
                settings.minimumRiskDifferencePp(),
                settings.minimumValidationCount(),
                1,
                settings.topRulesPerGroup()
        );

        var baseCandidates = AssociationApriori.mine(dataset.train(), singles);
        var baseRules = AssociationRuleEvaluation.evaluate(baseCandidates, dataset, singles);

        // evaluate() returns all Train-qualified rules, with Validation status attached.
        // Only the Train qualification is used to form expansions.
        Instances train = dataset.train();
        List<Attribute> extraAttributes = new ArrayList<>();
        for (String name : EXTRA_FEATURES) {
            Attribute attribute = train.attribute(name);
            if (attribute == null || !attribute.isNominal()) {
                throw new IllegalArgumentException("Expected nominal Train feature: " + name);
            }
            extraAttributes.add(attribute);
        }

        List<Candidate> candidates = new ArrayList<>();
        for (var base : baseRules) {
            addExpansions(train, base, extraAttributes, settings.minimumSupport(), candidates);
        }

        candidates.sort(Comparator
                .comparingDouble((Candidate c) -> c.train().leverage())
                .reversed()
                .thenComparing(c -> c.expandedRule().consequent())
                .thenComparing(c -> c.expandedRule().antecedent().toString()));

        System.out.printf("[EXPANSION] Train-qualified base rules=%d | candidates=%d%n",
                baseRules.size(), candidates.size());
        return List.copyOf(candidates);
    }

    private static void addExpansions(
            Instances train,
            AssociationRuleEvaluation.EvaluatedRule base,
            List<Attribute> extraAttributes,
            double minimumSupport,
            List<Candidate> candidates
    ) {
        AssociationApriori.Rule baseRule = base.rule();
        AssociationApriori.Condition anchor = baseRule.antecedent().get(0);
        Attribute anchorAttribute = train.attribute(anchor.attribute());
        int anchorValue = anchorAttribute.indexOfValue(anchor.value());
        int targetValue = train.classAttribute().indexOfValue(baseRule.consequent());

        int[][] antecedentCounts = new int[extraAttributes.size()][];
        int[][] jointCounts = new int[extraAttributes.size()][];
        for (int i = 0; i < extraAttributes.size(); i++) {
            int values = extraAttributes.get(i).numValues();
            antecedentCounts[i] = new int[values];
            jointCounts[i] = new int[values];
        }

        for (int row = 0; row < train.numInstances(); row++) {
            var instance = train.instance(row);
            int anchorColumn = anchorAttribute.index();
            if (instance.isMissing(anchorColumn)
                    || instance.value(anchorColumn) != anchorValue) {
                continue;
            }

            boolean matchesTarget = instance.value(train.classIndex()) == targetValue;
            for (int i = 0; i < extraAttributes.size(); i++) {
                int column = extraAttributes.get(i).index();
                if (instance.isMissing(column)) {
                    continue;
                }

                int value = (int) instance.value(column);
                antecedentCounts[i][value]++;
                if (matchesTarget) {
                    jointCounts[i][value]++;
                }
            }
        }

        for (int i = 0; i < extraAttributes.size(); i++) {
            Attribute attribute = extraAttributes.get(i);
            for (int value = 0; value < attribute.numValues(); value++) {
                String label = attribute.value(value);
                if (!eligibleValue(attribute.name(), label)) {
                    continue;
                }

                var metrics = new AssociationRuleEvaluation.Metrics(
                        train.numInstances(),
                        antecedentCounts[i][value],
                        jointCounts[i][value],
                        base.train().targetCount()
                );
                if (metrics.support() < minimumSupport) {
                    continue;
                }

                var added = new AssociationApriori.Condition(attribute.name(), label);
                var expanded = new AssociationApriori.Rule(
                        List.of(anchor, added), baseRule.consequent());
                candidates.add(new Candidate(baseRule, added, expanded, metrics));
            }
        }
    }

    private static boolean eligibleValue(String feature, String value) {
        String normalized = value.strip().toLowerCase(Locale.ROOT);
        if (normalized.isEmpty() || MISSING_VALUES.contains(normalized)) {
            return false;
        }
        return !(feature.equals("insulin") && normalized.equals("no"));
    }

    public static void main(String[] args) throws Exception {
        AssociationSettings settings = AssociationSettings.fromArgs(args);
        AssociationDataset dataset = AssociationDataset.load(settings.inputDirectory());
        List<Candidate> candidates = generate(dataset, settings);

        System.out.println("\nCandidate preview — Train");
        for (Candidate candidate : candidates.stream().limit(settings.topRulesPerGroup()).toList()) {
            String antecedent = candidate.expandedRule().antecedent().stream()
                    .map(c -> c.attribute() + "=" + c.value())
                    .collect(Collectors.joining(" AND "));

            var m = candidate.train();
            System.out.printf(Locale.ROOT,
                    "%s -> %s | support=%.2f%% (%d/%d) | confidence=%.2f%% (%d/%d)%n",
                    antecedent, candidate.expandedRule().consequent(),
                    100 * m.support(), m.jointCount(), m.rows(),
                    100 * m.confidence(), m.jointCount(), m.antecedentCount());
        }
    }
}