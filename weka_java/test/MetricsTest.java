package benchmarking;

import java.io.StringReader;
import org.junit.jupiter.api.Test;
import weka.classifiers.AbstractClassifier;
import weka.classifiers.Evaluation;
import weka.core.Instance;
import weka.core.Instances;

import static org.junit.jupiter.api.Assertions.*;

class MetricsTest {
    @Test
    void rejectsMissingActualClassForInputDataAndRecordedPredictions() throws Exception {
        Instances data = new Instances(new StringReader("""
                @relation metrics_test
                @attribute probability numeric
                @attribute class {not_readmitted,readmitted}
                @data
                0.2,not_readmitted
                0.9,readmitted
                0.8,?
                """));
        data.setClassIndex(1);
        var model = new AbstractClassifier() {
            public void buildClassifier(Instances ignored) {}

            public double[] distributionForInstance(Instance row) {
                return new double[]{1 - row.value(0), row.value(0)};
            }
        };

        var error = assertThrows(IllegalArgumentException.class, () -> Metrics.predict(model, data));
        assertTrue(error.getMessage().contains("Missing actual class at row 3"));
        assertThrows(IllegalArgumentException.class, () -> Metrics.baseRate(data, 1));

        var unchecked = new Evaluation(data);
        unchecked.evaluateModel(model, data);
        assertThrows(IllegalArgumentException.class, () -> Metrics.confusion(unchecked, 1, 0.5));
        assertThrows(IllegalArgumentException.class, () -> Metrics.score(unchecked, 1, 0.5));
        assertThrows(IllegalArgumentException.class, () -> Metrics.brier(unchecked, 1));
        assertThrows(IllegalArgumentException.class, () -> Metrics.bestAccuracyThreshold(unchecked, 1));

        data.deleteWithMissingClass();
        var verified = Metrics.predict(model, data);
        assertArrayEquals(new int[]{1, 0, 0, 1}, Metrics.confusion(verified, 1, 0.5));
        assertEquals(0.025, Metrics.brier(verified, 1), 1e-12);
        assertEquals(0.5, Metrics.baseRate(data, 1));
    }
}
