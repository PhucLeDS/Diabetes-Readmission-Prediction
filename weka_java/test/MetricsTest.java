package benchmarking;

import java.io.StringReader;
import model.Trainer;
import org.junit.jupiter.api.Test;
import weka.classifiers.AbstractClassifier;
import weka.classifiers.Evaluation;
import weka.core.Instance;
import weka.core.Instances;

import static org.junit.jupiter.api.Assertions.*;

class MetricsTest {
    @Test
    void replaysThresholdTiesAndKeepsWekaDecisionsForZeroThreshold() throws Exception {
        Instances data = new Instances(new StringReader("""
                @relation threshold_boundary
                @attribute probability numeric
                @attribute class {not_readmitted,readmitted}
                @data
                0.5,readmitted
                0.5,not_readmitted
                0.49,not_readmitted
                0.9,readmitted
                """));
        data.setClassIndex(1);
        var model = new AbstractClassifier() {
            public void buildClassifier(Instances ignored) {}

            public double[] distributionForInstance(Instance row) {
                assertTrue(row.classIsMissing());
                return new double[]{1 - row.value(0), row.value(0)};
            }
        };
        var predictions = Metrics.predict(model, data);
        var atThreshold = new Evaluation(data);
        Metrics.replay(atThreshold, data, predictions, Metrics.decisionAtThreshold(1, 0.5));
        assertArrayEquals(new int[]{2, 1, 0, 1}, Metrics.confusion(predictions, 1, 0.5));
        assertArrayEquals(new double[]{2, 1, 0, 1}, new double[]{atThreshold.numTruePositives(1),
                atThreshold.numFalsePositives(1), atThreshold.numFalseNegatives(1), atThreshold.numTrueNegatives(1)});

        var defaultDecisions = new Evaluation(data);
        Metrics.replay(defaultDecisions, data, predictions, Metrics.decisionAtThreshold(1, 0));
        assertEquals(1, defaultDecisions.numTruePositives(1));
        assertEquals(1, defaultDecisions.numFalseNegatives(1));
        assertEquals(predictions.areaUnderPRC(1), defaultDecisions.areaUnderPRC(1));
    }

    @Test
    void explorerUsesBalancedTrainingPriorsAndReportUsesOriginalPriors() throws Exception {
        Instances train = new Instances(new StringReader("""
                @relation prior_weights
                @attribute probability numeric
                @attribute class {not_readmitted,readmitted}
                @data
                0.1,not_readmitted
                0.2,not_readmitted
                0.3,not_readmitted
                0.4,not_readmitted
                0.9,readmitted
                """));
        train.setClassIndex(1);
        var candidate = Trainer.models().get("J48").getFirst();
        var fitted = Trainer.trainWithData(candidate, train);
        var predictions = Metrics.predict(fitted.classifier(), train);
        var explorer = Metrics.forExplorer(fitted.trainingData(), train, predictions);
        var direct = new Evaluation(fitted.trainingData());
        direct.evaluateModel(fitted.classifier(), train);
        assertEquals(direct.toSummaryString(false), explorer.toSummaryString(false));

        var report = BenchmarkReport.evaluated(fitted.classifier(), train, train, 0, 1).scored();
        var original = new Evaluation(train);
        original.evaluateModel(fitted.classifier(), train);
        assertEquals(original.toSummaryString(false), report.toSummaryString(false));
        assertNotEquals(explorer.relativeAbsoluteError(), report.relativeAbsoluteError());
    }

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
