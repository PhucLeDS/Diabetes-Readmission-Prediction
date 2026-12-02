package data_mining;

import clustering.UtilizationKMeansClusterer;
import discretization.MixedDiscretizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import pattern_mining.RuleFlags;
import pattern_mining.SelectedRules;
import shared.CsvTable;
import weka.core.Attribute;
import weka.core.DenseInstance;
import weka.core.Instances;

/** Fits features on one training split and appends them in original row order. */
final class FinalDatasetBuilder {
    private static final String CLUSTER = "cluster_k5";
    private static final String RELATION = "diabetes_readmission_38_features";
    private static final List<String> CLUSTERS = List.of("c0", "c1", "c2", "c3", "c4");

    private final Instances fitting;
    private final List<SelectedRules.Entry> rules;
    private final MixedDiscretizer discretizer;
    private final UtilizationKMeansClusterer clusterer;
    private final int[] fittingClusters;

    record Dataset(Instances instances, Instances discretized, List<String> flagColumns,
            int[] flagCounts, int[] missingConditionCounts, int[] clusterCounts) {}

    FinalDatasetBuilder(Instances fitting, List<SelectedRules.Entry> rules, int seed) throws Exception {
        this.fitting = fitting;
        this.rules = List.copyOf(rules);
        discretizer = new MixedDiscretizer().fit(fitting);
        verifyFixedRuleBins();
        clusterer = new UtilizationKMeansClusterer(seed);
        fittingClusters = clusterer.fitTransform(fitting);
    }

    private void verifyFixedRuleBins() {
        Map<String, double[]> fitted = discretizer.cutPoints();
        for (var entry : rules) {
            for (var condition : entry.rule().antecedent()) {
                var feature = MixedDiscretizer.config().get(condition.attribute());
                double[] cuts = fitted.get(condition.attribute());
                if (feature == null || feature.strategy() != MixedDiscretizer.Strategy.DOMAIN_BASED
                        || !Arrays.equals(feature.domainCuts(), cuts)) {
                    throw new IllegalStateException("Selected rule must use fixed cut points: " + entry.id());
                }
            }
        }
    }

    Dataset build(Instances base) throws Exception {
        // Both feature branches derive from this exact split, keeping the same row positions.
        Instances binned = discretizer.transform(base);
        var flags = RuleFlags.transform(binned, rules);
        int[] clusters = base == fitting ? fittingClusters : clusterer.transform(base);
        var attributes = new ArrayList<Attribute>();
        for (int column = 0; column < base.classIndex(); column++) {
            attributes.add((Attribute) base.attribute(column).copy());
        }
        flags.columns().forEach(name -> attributes.add(new Attribute(name)));
        attributes.add(new Attribute(CLUSTER, CLUSTERS));
        attributes.add((Attribute) base.classAttribute().copy());
        var result = new Instances(RELATION, attributes, base.numInstances());
        result.setClassIndex(attributes.size() - 1);
        int[] flagCounts = new int[flags.columns().size()];
        int[] clusterCounts = new int[CLUSTERS.size()];

        for (int row = 0; row < base.numInstances(); row++) {
            var original = base.instance(row);
            double[] values = Arrays.copyOf(original.toDoubleArray(), result.numAttributes());
            int column = base.classIndex();
            for (int i = 0; i < flagCounts.length; i++) {
                int flag = flags.values()[row][i];
                values[column++] = flag;
                flagCounts[i] += flag;
            }
            values[column] = clusters[row];
            clusterCounts[clusters[row]]++;
            values[result.classIndex()] = original.classValue();
            result.add(new DenseInstance(original.weight(), values));
        }
        return new Dataset(result, binned, flags.columns(), flagCounts, flags.missingConditionCounts(), clusterCounts);
    }

    Map<String, double[]> cutPoints() {
        return discretizer.cutPoints();
    }

    int selectedSeed() {
        return clusterer.selectedSeed();
    }

    List<UtilizationKMeansClusterer.Run> clusteringRuns() {
        return clusterer.runs();
    }

    static CsvTable asCsv(Instances data) {
        var columns = new ArrayList<String>();
        for (int i = 0; i < data.numAttributes(); i++) {
            columns.add(data.attribute(i).name());
        }
        var rows = new ArrayList<List<String>>(data.numInstances());
        for (var instance : data) {
            var row = new ArrayList<String>(columns.size());
            for (int i = 0; i < columns.size(); i++) {
                if (instance.isMissing(i)) {
                    row.add("");
                } else if (data.attribute(i).isNominal()) {
                    row.add(instance.stringValue(i));
                } else {
                    double number = instance.value(i);
                    if (!Double.isFinite(number) || (long) number != number) {
                        throw new IllegalStateException("Unexpected nonintegral model value: " + columns.get(i));
                    }
                    row.add(Long.toString((long) number));
                }
            }
            rows.add(row);
        }
        return new CsvTable(columns, rows);
    }
}

