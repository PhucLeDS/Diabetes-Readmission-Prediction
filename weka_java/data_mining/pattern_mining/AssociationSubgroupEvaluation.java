package pattern_mining;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

import pattern_mining.AssociationApriori.Rule;
import pattern_mining.AssociationRuleEvaluation.EvaluatedRule;
import pattern_mining.AssociationRuleEvaluation.Metrics;

import weka.core.Attribute;
import weka.core.Instances;
import shared.ReadmissionTarget;

public final class AssociationSubgroupEvaluation {
    private static final String GROUP_ATTRIBUTE = "diag_1_group";

    private static final Set<String> MISSING_GROUPS = Set.of(
            "", "?", "missing", "unknown", "unknown/invalid", "not known", "none"
    );

    public enum GroupStatus {
        ELIGIBLE,
        LOW_TRAIN_ROWS,
        LOW_TRAIN_CLASS_COUNT
    }

    public enum RuleStatus {
        LOW_VALIDATION_COUNT,
        ABOVE_BASELINE,
        BELOW_BASELINE,
        AT_BASELINE
    }

    public record Options(
            AssociationSettings settings,
            int minimumGroupTrainRows,
            int minimumGroupTrainEachClass
    ) {
        public Options {
            if (minimumGroupTrainRows < 1 || minimumGroupTrainEachClass < 1) {
                throw new IllegalArgumentException("Group count thresholds must be positive.");
            }
        }
    }

    public record Group(
            String diagnosis,
            int trainRows,
            int trainReadmitted,
            int validationRows,
            int validationReadmitted,
            GroupStatus status
    ) {}

    public record Comparison(
            EvaluatedRule globalRule,
            Group group,
            Metrics train,
            Metrics validation,
            RuleStatus status
    ) {}

    public record Result(
            List<EvaluatedRule> referenceRules,
            List<Group> groups,
            List<Comparison> comparisons
    ) {}

    private record GroupIndex(int[] groupByRow, int[] rows, int[] readmitted) {}

    private record BoundCondition(int column, int value) {}

    private AssociationSubgroupEvaluation() {}

    public static Options fromArgs(String[] args) {
        int minRows = 1_000;
        int minEachClass = 100;
        List<String> associationArgs = new ArrayList<>();

        for (String arg : args) {
            if (arg.startsWith("--minimum-group-train-rows=")) {
                minRows = Integer.parseInt(arg.substring(arg.indexOf('=') + 1));
            } else if (arg.startsWith("--minimum-group-train-each-class=")) {
                minEachClass = Integer.parseInt(arg.substring(arg.indexOf('=') + 1));
            } else {
                associationArgs.add(arg);
            }
        }

        return new Options(
                AssociationSettings.fromArgs(associationArgs.toArray(String[]::new)),
                minRows,
                minEachClass);
    }

    public static Result run(Options options) throws Exception {
        AssociationSettings settings = options.settings();
        AssociationDataset dataset = AssociationDataset.load(settings.inputDirectory());
        var candidates = AssociationApriori.mine(dataset.train(), settings);
        var globalRules = AssociationRuleEvaluation.evaluate(candidates, dataset, settings);

        return evaluate(dataset, globalRules, options);
    }

    public static Result evaluate(
            AssociationDataset dataset,
            List<EvaluatedRule> globalRules,
            Options options
    ) {
        List<EvaluatedRule> references = globalRules.stream()
                .filter(r -> r.status() == AssociationRuleEvaluation.ValidationStatus.PASS)
                .toList();

        Instances train = dataset.train();
        Instances validation = dataset.validation();
        Attribute diagnosis = requireGroupAttribute(train);

        GroupIndex trainIndex = indexGroups(train);
        GroupIndex validationIndex = indexGroups(validation);

        Group[] groupsByValue = new Group[diagnosis.numValues()];
        List<Group> groups = new ArrayList<>();

        for (int g = 0; g < diagnosis.numValues(); g++) {
            if (isMissingGroup(diagnosis.value(g))) {
                continue;
            }

            int trainRows = trainIndex.rows()[g];
            int trainReadmitted = trainIndex.readmitted()[g];

            GroupStatus status;
            if (trainRows < options.minimumGroupTrainRows()) {
                status = GroupStatus.LOW_TRAIN_ROWS;
            } else if (trainReadmitted < options.minimumGroupTrainEachClass()
                    || trainRows - trainReadmitted < options.minimumGroupTrainEachClass()) {
                status = GroupStatus.LOW_TRAIN_CLASS_COUNT;
            } else {
                status = GroupStatus.ELIGIBLE;
            }

            Group group = new Group(
                    diagnosis.value(g), trainRows, trainReadmitted,
                    validationIndex.rows()[g], validationIndex.readmitted()[g], status);
            groupsByValue[g] = group;
            groups.add(group);
        }

        List<Comparison> comparisons = new ArrayList<>();
        for (EvaluatedRule reference : references) {
            Metrics[] trainMetrics = countByGroup(train, trainIndex, reference.rule());
            Metrics[] validationMetrics =
                    countByGroup(validation, validationIndex, reference.rule());

            for (int g = 0; g < groupsByValue.length; g++) {
                Group group = groupsByValue[g];
                if (group == null || group.status() != GroupStatus.ELIGIBLE) {
                    continue;
                }

                Metrics v = validationMetrics[g];
                RuleStatus status;
                if (v.antecedentCount() < options.settings().minimumValidationCount()) {
                    status = RuleStatus.LOW_VALIDATION_COUNT;
                } else if (v.riskDifferencePp() > 0.0) {
                    status = RuleStatus.ABOVE_BASELINE;
                } else if (v.riskDifferencePp() < 0.0) {
                    status = RuleStatus.BELOW_BASELINE;
                } else {
                    status = RuleStatus.AT_BASELINE;
                }

                comparisons.add(new Comparison(reference, group, trainMetrics[g], v, status));
            }
        }

        return new Result(references, List.copyOf(groups), List.copyOf(comparisons));
    }

    private static GroupIndex indexGroups(Instances data) {
        Attribute diagnosis = requireGroupAttribute(data);
        int[] groupByRow = new int[data.numInstances()];
        Arrays.fill(groupByRow, -1);

        int[] rows = new int[diagnosis.numValues()];
        int[] readmitted = new int[diagnosis.numValues()];

        boolean[] usableGroup = new boolean[diagnosis.numValues()];
        for (int g = 0; g < usableGroup.length; g++) {
            usableGroup[g] = !isMissingGroup(diagnosis.value(g));
        }

        int column = diagnosis.index();
        int classColumn = data.classIndex();
        int readmittedValue =
                data.classAttribute().indexOfValue(ReadmissionTarget.POSITIVE);

        for (int row = 0; row < data.numInstances(); row++) {
            var instance = data.instance(row);
            if (instance.isMissing(column)) {
                continue;
            }

            int group = (int) instance.value(column);
            if (!usableGroup[group]) {
                continue;
            }

            groupByRow[row] = group;
            rows[group]++;
            if (instance.value(classColumn) == readmittedValue) {
                readmitted[group]++;
            }
        }

        return new GroupIndex(groupByRow, rows, readmitted);
    }

    private static Metrics[] countByGroup(Instances data, GroupIndex index, Rule rule) {
        List<BoundCondition> conditions = new ArrayList<>();
        for (var condition : rule.antecedent()) {
            Attribute attribute = data.attribute(condition.attribute());
            int value = attribute == null ? -1 : attribute.indexOfValue(condition.value());
            if (value < 0) {
                throw new IllegalArgumentException("Unknown rule condition: " + condition);
            }
            conditions.add(new BoundCondition(attribute.index(), value));
        }

        int target = data.classAttribute().indexOfValue(rule.consequent());
        if (target < 0) {
            throw new IllegalArgumentException("Unknown target: " + rule.consequent());
        }

        int classColumn = data.classIndex();
        int[] matches = new int[index.rows().length];
        int[] joint = new int[index.rows().length];

        for (int row = 0; row < data.numInstances(); row++) {
            int group = index.groupByRow()[row];
            if (group < 0) {
                continue;
            }

            var instance = data.instance(row);
            boolean matched = true;
            for (BoundCondition condition : conditions) {
                if (instance.value(condition.column()) != condition.value()) {
                    matched = false;
                    break;
                }
            }
            if (!matched) {
                continue;
            }

            matches[group]++;
            if (instance.value(classColumn) == target) {
                joint[group]++;
            }
        }

        boolean predictsReadmitted = ReadmissionTarget.POSITIVE.equals(rule.consequent());
        Metrics[] result = new Metrics[index.rows().length];
        for (int g = 0; g < result.length; g++) {
            int rows = index.rows()[g];
            int targetCount = predictsReadmitted
                    ? index.readmitted()[g] : rows - index.readmitted()[g];
            result[g] = new Metrics(rows, matches[g], joint[g], targetCount);
        }

        return result;
    }

    private static Attribute requireGroupAttribute(Instances data) {
        Attribute attribute = data.attribute(GROUP_ATTRIBUTE);
        if (attribute == null || !attribute.isNominal()) {
            throw new IllegalArgumentException("Expected nominal feature: " + GROUP_ATTRIBUTE);
        }
        return attribute;
    }

    private static boolean isMissingGroup(String value) {
        return MISSING_GROUPS.contains(value.strip().toLowerCase(Locale.ROOT));
    }

    public static void main(String[] args) throws Exception {
        Options options = fromArgs(args);
        Result result = run(options);

        System.out.printf("%n[PART 3] Global PASS rules=%d | Rule-group comparisons=%d%n",
                result.referenceRules().size(), result.comparisons().size());

        System.out.println("\nDiagnosis group eligibility");
        for (Group group : result.groups()) {
            System.out.printf("  %-22s Train=%d (readmitted=%d, not_readmitted=%d)"
                            + " | Validation=%d | %s%n",
                    group.diagnosis(), group.trainRows(), group.trainReadmitted(),
                    group.trainRows() - group.trainReadmitted(),
                    group.validationRows(), group.status());
        }

        for (String target : List.of(
                ReadmissionTarget.POSITIVE, ReadmissionTarget.NEGATIVE)) {
            var preview = result.referenceRules().stream()
                    .filter(r -> r.rule().consequent().equals(target))
                    .limit(options.settings().topRulesPerGroup())
                    .toList();

            for (EvaluatedRule reference : preview) {
                String antecedent = reference.rule().antecedent().stream()
                        .map(c -> c.attribute() + "=" + c.value())
                        .collect(Collectors.joining(" AND "));

                System.out.printf(Locale.ROOT, "%n%s -> %s | Global Validation gap=%+.2f pp%n",
                        antecedent, target, reference.validation().riskDifferencePp());

                for (Comparison comparison : result.comparisons()) {
                    if (!comparison.globalRule().rule().equals(reference.rule())) {
                        continue;
                    }

                    Metrics v = comparison.validation();
                    System.out.printf(Locale.ROOT,
                            "  %-22s Validation n=%d/%d | support=%s | confidence=%s"
                                    + " | baseline=%s | gap=%s | %s%n",
                            comparison.group().diagnosis(),
                            v.antecedentCount(), v.rows(), percent(v.support()),
                            percent(v.confidence()), percent(v.baseline()),
                            gap(v.riskDifferencePp()), comparison.status());
                }
            }
        }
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