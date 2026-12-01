package pattern_mining;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

import weka.core.Attribute;
import weka.core.Instances;
import shared.ReadmissionTarget;

public final class AssociationExpansionEvaluation {
    public static final double MINIMUM_GAIN_PP = 5.0;
    private static final double EPSILON = 1e-9;

    public enum Status {
        PASS,
        LOW_VALIDATION_COUNT,
        DIRECTION_NOT_CONFIRMED,
        LOW_INCREMENTAL_GAIN
    }

    public record Comparison(
            AssociationRuleExpansion.Candidate candidate,
            AssociationRuleEvaluation.Metrics baseValidation,
            AssociationRuleEvaluation.Metrics addedOnlyValidation,
            AssociationRuleEvaluation.Metrics expandedValidation,
            double gainPp,
            Status status
    ) {
        public double bestParentConfidence() {
            return Math.max(baseValidation.confidence(), addedOnlyValidation.confidence());
        }
    }

    private record ValidationCounts(
            AssociationRuleEvaluation.Metrics base,
            AssociationRuleEvaluation.Metrics addedOnly,
            AssociationRuleEvaluation.Metrics expanded
    ) {}

    private AssociationExpansionEvaluation() {}

    public static List<Comparison> evaluate(
            List<AssociationRuleExpansion.Candidate> candidates,
            Instances validation,
            AssociationSettings settings
    ) {
        List<Comparison> comparisons = new ArrayList<>();

        for (var candidate : candidates) {
            var train = candidate.train();
            double trainGap = train.riskDifferencePp();
            if (train.support() < settings.minimumSupport()
                    || !(trainGap > 0.0)
                    || trainGap + EPSILON < settings.minimumRiskDifferencePp()) {
                continue;
            }

            ValidationCounts counts = countValidation(candidate, validation);
            double bestParent = Math.max(
                    counts.base().confidence(), counts.addedOnly().confidence());
            double gainPp = 100.0 * (counts.expanded().confidence() - bestParent);

            Status status;
            if (counts.expanded().antecedentCount() < settings.minimumValidationCount()) {
                status = Status.LOW_VALIDATION_COUNT;
            } else if (!(counts.expanded().riskDifferencePp() > 0.0)) {
                status = Status.DIRECTION_NOT_CONFIRMED;
            } else if (!(gainPp + EPSILON >= MINIMUM_GAIN_PP)) {
                status = Status.LOW_INCREMENTAL_GAIN;
            } else {
                status = Status.PASS;
            }

            comparisons.add(new Comparison(
                    candidate, counts.base(), counts.addedOnly(),
                    counts.expanded(), gainPp, status));
        }

        comparisons.sort(Comparator
                .comparingDouble((Comparison c) -> c.candidate().train().leverage())
                .reversed());

        return List.copyOf(comparisons);
    }

    private static ValidationCounts countValidation(
            AssociationRuleExpansion.Candidate candidate,
            Instances validation
    ) {
        var baseCondition = candidate.baseRule().antecedent().get(0);
        var addedCondition = candidate.addedCondition();

        Attribute baseAttribute = validation.attribute(baseCondition.attribute());
        Attribute addedAttribute = validation.attribute(addedCondition.attribute());
        if (baseAttribute == null || addedAttribute == null) {
            throw new IllegalArgumentException("Rule feature missing from Validation.");
        }

        int baseValue = baseAttribute.indexOfValue(baseCondition.value());
        int addedValue = addedAttribute.indexOfValue(addedCondition.value());
        int targetValue = validation.classAttribute()
                .indexOfValue(candidate.expandedRule().consequent());
        if (baseValue < 0 || addedValue < 0 || targetValue < 0) {
            throw new IllegalArgumentException("Rule value missing from Validation schema.");
        }

        int baseColumn = baseAttribute.index();
        int addedColumn = addedAttribute.index();
        int classColumn = validation.classIndex();
        int rows = validation.numInstances();

        int targetCount = 0;
        int baseCount = 0;
        int addedCount = 0;
        int expandedCount = 0;
        int baseJoint = 0;
        int addedJoint = 0;
        int expandedJoint = 0;

        for (int row = 0; row < rows; row++) {
            var instance = validation.instance(row);
            boolean matchesTarget = instance.value(classColumn) == targetValue;
            boolean matchesBase = !instance.isMissing(baseColumn)
                    && instance.value(baseColumn) == baseValue;
            boolean matchesAdded = !instance.isMissing(addedColumn)
                    && instance.value(addedColumn) == addedValue;

            if (matchesTarget) targetCount++;
            if (matchesBase) {
                baseCount++;
                if (matchesTarget) baseJoint++;
            }
            if (matchesAdded) {
                addedCount++;
                if (matchesTarget) addedJoint++;
            }
            if (matchesBase && matchesAdded) {
                expandedCount++;
                if (matchesTarget) expandedJoint++;
            }
        }

        return new ValidationCounts(
                new AssociationRuleEvaluation.Metrics(rows, baseCount, baseJoint, targetCount),
                new AssociationRuleEvaluation.Metrics(rows, addedCount, addedJoint, targetCount),
                new AssociationRuleEvaluation.Metrics(
                        rows, expandedCount, expandedJoint, targetCount));
    }

    public static void main(String[] args) throws Exception {
        AssociationSettings settings = AssociationSettings.fromArgs(args);
        AssociationDataset dataset = AssociationDataset.load(settings.inputDirectory());
        var candidates = AssociationRuleExpansion.generate(dataset, settings);
        var results = evaluate(candidates, dataset.validation(), settings);

        System.out.printf(Locale.ROOT,
                "%n[EXPANSION EVAL] Candidates=%d | Passed Train=%d | Minimum gain=%.1f pp%n",
                candidates.size(), results.size(), MINIMUM_GAIN_PP);

        for (Status status : Status.values()) {
            long count = results.stream().filter(r -> r.status() == status).count();
            System.out.printf("%s = %d%n", status, count);
        }

        for (String target : List.of(
                ReadmissionTarget.POSITIVE, ReadmissionTarget.NEGATIVE)) {
            System.out.printf("%n%s | Validation PASS%n", target);
            int printed = 0;

            for (Comparison result : results) {
                var rule = result.candidate().expandedRule();
                if (result.status() != Status.PASS || !rule.consequent().equals(target)) {
                    continue;
                }

                String antecedent = rule.antecedent().stream()
                        .map(c -> c.attribute() + "=" + c.value())
                        .collect(Collectors.joining(" AND "));

                System.out.printf("%d. %s -> %s%n", ++printed, antecedent, target);
                printMetrics("Train A AND B", result.candidate().train());
                printMetrics("Validation A only", result.baseValidation());
                printMetrics("Validation B only", result.addedOnlyValidation());
                printMetrics("Validation A AND B", result.expandedValidation());
                System.out.printf(Locale.ROOT,
                        "   Gain over best single condition: %+.2f pp%n", result.gainPp());

                if (printed == settings.topRulesPerGroup()) {
                    break;
                }
            }

            if (printed == 0) {
                System.out.println("  (no rules passed)");
            }
        }
    }

    private static void printMetrics(
            String label, AssociationRuleEvaluation.Metrics metrics
    ) {
        System.out.printf(Locale.ROOT,
                "   %-19s support=%6.2f%% | confidence=%6.2f%% (%d/%d) | baseline=%6.2f%%%n",
                label,
                100 * metrics.support(),
                100 * metrics.confidence(),
                metrics.jointCount(),
                metrics.antecedentCount(),
                100 * metrics.baseline());
    }
}