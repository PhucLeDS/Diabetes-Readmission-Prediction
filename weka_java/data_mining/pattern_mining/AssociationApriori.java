package pattern_mining;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import weka.associations.Apriori;
import weka.associations.ItemSet;
import weka.core.Attribute;
import weka.core.Instances;
import weka.filters.Filter;
import weka.filters.unsupervised.attribute.Remove;

public final class AssociationApriori {
    private static final Set<String> MISSING_VALUES = Set.of(
            "?", "missing", "unknown", "unknown/invalid", "not known", "none"
    );

    public record Condition(String attribute, String value) {}

    public record Rule(List<Condition> antecedent, String consequent) {
        public Rule {
            // Standardize condition order so duplicates compare equal.
            antecedent = antecedent.stream()
                    .sorted(Comparator.comparing(Condition::attribute))
                    .toList();
        }
    }

    private AssociationApriori() {}

    public static List<Rule> mine(Instances train, AssociationSettings settings)
            throws Exception {
        if (train.classIndex() < 0 || train.classIndex() != train.numAttributes() - 1) {
            throw new IllegalArgumentException(
                    "Train must have its class assigned to the last column.");
        }

        List<String> features = AssociationSettings.FEATURES;
        int[] columns = new int[features.size()];
        for (int i = 0; i < features.size(); i++) {
            Attribute attribute = train.attribute(features.get(i));
            if (attribute == null || !attribute.isNominal()) {
                throw new IllegalArgumentException(
                        "Expected nominal Train feature: " + features.get(i));
            }
            columns[i] = attribute.index();
        }

        Set<Rule> candidates = new LinkedHashSet<>();
        double support = settings.minimumSupport();

        for (int i = 0; i < columns.length; i++) {
            if (settings.maximumAntecedentSize() == 1) {
                mineProjection(train, new int[]{columns[i]}, support, candidates);
            } else {
                for (int j = i + 1; j < columns.length; j++) {
                    // A pair returns its singleton rules as well as its pair rules.
                    mineProjection(train, new int[]{columns[i], columns[j]},
                            support, candidates);
                }
            }
        }

        return List.copyOf(candidates);
    }

    private static void mineProjection(
            Instances train, int[] columns, double support, Set<Rule> candidates
    ) throws Exception {
        List<String> featureNames = Arrays.stream(columns)
                .mapToObj(index -> train.attribute(index).name())
                .toList();

        System.out.printf(Locale.ROOT, "[CAR START] %s | min support = %.2f%%%n",
                featureNames, support * 100);
        long start = System.nanoTime();

        int[] keep = Arrays.copyOf(columns, columns.length + 1);
        keep[columns.length] = train.classIndex();
        Arrays.sort(keep);

        Remove filter = new Remove();
        filter.setAttributeIndicesArray(keep);
        filter.setInvertSelection(true);
        filter.setInputFormat(train);

        Instances projected = Filter.useFilter(train, filter);
        projected.setClassIndex(projected.numAttributes() - 1);

        Apriori apriori = new Apriori();
        apriori.setOptions(new String[]{
                "-A",
                "-c", "last",
                "-T", "0",
                "-C", "0.0",
                "-M", Double.toString(support),
                "-U", "1.0",
                "-D", "1.0",
                "-N", Integer.toString(Integer.MAX_VALUE)
        });

        ArrayList<Object>[] result = apriori.mineCARs(projected);
        Instances predictors = apriori.getInstancesNoClass();
        Attribute target = apriori.getInstancesOnlyClass().attribute(0);

        int before = candidates.size();
        for (int i = 0; i < result[0].size(); i++) {
            ItemSet left = (ItemSet) result[0].get(i);
            ItemSet right = (ItemSet) result[1].get(i);
            List<Condition> conditions = readAntecedent(left, predictors);
            if (conditions.isEmpty()) {
                continue;
            }

            String consequent = target.value(right.itemAt(0));
            candidates.add(new Rule(conditions, consequent));
        }

        System.out.printf(Locale.ROOT,
                "[CAR DONE] %s | Weka rules = %d | new unique = %d | %.3f s%n",
                featureNames, result[0].size(), candidates.size() - before,
                (System.nanoTime() - start) / 1e9);
    }

    private static List<Condition> readAntecedent(ItemSet itemSet, Instances predictors) {
        List<Condition> conditions = new ArrayList<>();

        for (int i = 0; i < predictors.numAttributes(); i++) {
            int valueIndex = itemSet.itemAt(i);
            if (valueIndex < 0) {
                continue;
            }

            Attribute attribute = predictors.attribute(i);
            String value = attribute.value(valueIndex);
            String normalized = value.strip().toLowerCase(Locale.ROOT);
            if (normalized.isEmpty() || MISSING_VALUES.contains(normalized)) {
                return List.of();
            }

            conditions.add(new Condition(attribute.name(), value));
        }
        return conditions;
    }

    public static void main(String[] args) throws Exception {
        AssociationSettings settings = AssociationSettings.fromArgs(args);
        AssociationDataset dataset = AssociationDataset.load(settings.inputDirectory());

        long start = System.nanoTime();
        List<Rule> candidates = mine(dataset.train(), settings);

        long singles = candidates.stream().filter(r -> r.antecedent().size() == 1).count();
        long pairs = candidates.stream().filter(r -> r.antecedent().size() == 2).count();

        System.out.printf(Locale.ROOT,
                "[MINE OK] Train = %d | candidates = %d | one condition = %d"
                        + " | two conditions = %d | %.3f s%n",
                dataset.train().numInstances(), candidates.size(), singles, pairs,
                (System.nanoTime() - start) / 1e9);
    }
}