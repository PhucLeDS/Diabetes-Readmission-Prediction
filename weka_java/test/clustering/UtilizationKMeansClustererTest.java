package clustering;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import weka.core.Attribute;
import weka.core.DenseInstance;
import weka.core.Instances;

import static org.junit.jupiter.api.Assertions.*;

class UtilizationKMeansClustererTest {
    @Test
    void clusterAssignmentsIgnoreClassAndOtherPredictors() throws Exception {
        var train = trainingData();
        var changed = new Instances(train);
        for (int row = 0; row < changed.numInstances(); row++) {
            changed.instance(row).setValue(0, row * 100.0);
            changed.instance(row).setClassMissing();
        }

        var clusterer = new UtilizationKMeansClusterer(42);
        int[] expected = clusterer.fitTransform(train);
        assertArrayEquals(expected, clusterer.transform(changed));
        var second = new UtilizationKMeansClusterer(42);
        assertArrayEquals(expected, second.fitTransform(changed));
        assertEquals(clusterer.selectedSeed(), second.selectedSeed());
        assertEquals(10, clusterer.runs().size());
        assertEquals(clusterer.runs().stream().mapToDouble(UtilizationKMeansClusterer.Run::squaredError).min().orElseThrow(),
                clusterer.runs().stream().filter(run -> run.seed() == clusterer.selectedSeed())
                        .findFirst().orElseThrow().squaredError());
    }

    @Test
    void rejectsMissingNonFiniteWrongTypeAndMisorderedClusteringPredictors() throws Exception {
        var data = trainingData();
        var clusterer = new UtilizationKMeansClusterer(42);
        clusterer.fitTransform(data);

        var missing = new Instances(data);
        missing.instance(0).setMissing(1);
        assertThrows(IllegalArgumentException.class, () -> clusterer.transform(missing));
        var infinite = new Instances(data);
        infinite.instance(0).setValue(1, Double.POSITIVE_INFINITY);
        assertThrows(IllegalArgumentException.class, () -> clusterer.transform(infinite));
        var outOfOrder = new Instances(data);
        String first = outOfOrder.attribute(1).name();
        String second = outOfOrder.attribute(2).name();
        outOfOrder.renameAttribute(1, "temporary");
        outOfOrder.renameAttribute(2, first);
        outOfOrder.renameAttribute(1, second);
        assertThrows(IllegalArgumentException.class, () -> clusterer.transform(outOfOrder));
        var nominal = new Instances(data);
        nominal.replaceAttributeAt(new Attribute(first, List.of("value")), 1);
        assertThrows(IllegalArgumentException.class, () -> clusterer.transform(nominal));
        var absent = new Instances(data);
        absent.deleteAttributeAt(1);
        assertThrows(IllegalArgumentException.class, () -> clusterer.transform(absent));
    }

    private static Instances trainingData() {
        var attributes = new ArrayList<Attribute>();
        attributes.add(new Attribute("unrelated"));
        UtilizationKMeansClusterer.CLUSTER_FEATURES.forEach(name -> attributes.add(new Attribute(name)));
        attributes.add(new Attribute("class", List.of("not_readmitted", "readmitted")));
        var instances = new Instances("clusters", attributes, 30);
        instances.setClassIndex(9);
        for (int row = 0; row < 30; row++) {
            double[] values = new double[10];
            for (int col = 1; col <= 8; col++) {
                values[col] = (row / 6) * 100 + (row % 6) * col;
            }
            values[9] = row % 2;
            instances.add(new DenseInstance(1, values));
        }
        return instances;
    }
}
