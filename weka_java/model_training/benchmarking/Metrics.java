package benchmarking;

import java.util.function.UnaryOperator;
import weka.classifiers.Classifier;
import weka.classifiers.Evaluation;
import weka.classifiers.evaluation.NominalPrediction;
import weka.classifiers.evaluation.Prediction;
import weka.core.Instances;

/**
 * Metrics for the positive class. "Predicted positive" means p(positive) >= threshold, so
 * accuracy, precision, recall and F1 all use the threshold chosen on validation;
 * ROC-AUC, PR-AUC and Brier use the probabilities and need no threshold.
 */
public final class Metrics {

    private static final int FIRST_ACCURACY_STEP = 10;
    private static final int LAST_ACCURACY_STEP = 189;
    private static final double ACCURACY_STEPS_PER_UNIT = 200.0;

    /** Scores on one split. */
    public record Scores(double accuracy, double roc, double pr, double prec, double rec, double f1, double brier) {}

    private Metrics() {}

    /** Run the model over a split once; Weka keeps every prediction for the metrics below. */
    public static Evaluation predict(Classifier model, Instances data) throws Exception {
        requireKnownClasses(data);
        Evaluation ev = new Evaluation(data);
        ev.evaluateModel(model, data);
        return ev;
    }

    /** Reuse the recorded distributions with the training priors used by Explorer. */
    static Evaluation forExplorer(Instances train, Instances test, Evaluation predictions) throws Exception {
        Evaluation evaluation = new Evaluation(train);
        replay(evaluation, test, predictions, UnaryOperator.identity());
        return evaluation;
    }

    /** Replays recorded distributions in the original row order with the destination's priors. */
    static void replay(Evaluation evaluation, Instances data, Evaluation predictions,
                       UnaryOperator<double[]> distribution) throws Exception {
        var recorded = predictions.predictions();
        for (int i = 0; i < data.numInstances(); i++) {
            NominalPrediction prediction = (NominalPrediction) recorded.get(i);
            evaluation.evaluateModelOnceAndRecordPrediction(distribution.apply(prediction.distribution()), data.instance(i));
        }
    }

    /** The report uses threshold zero to keep Weka's default class decision for ZeroR. */
    static UnaryOperator<double[]> decisionAtThreshold(int pos, double threshold) {
        if (!(threshold > 0)) {
            return UnaryOperator.identity();
        }
        return probabilities -> {
            double[] decision = new double[probabilities.length];
            decision[predictsPositive(probabilities[pos], threshold) ? pos : 1 - pos] = 1;
            return decision;
        };
    }

    /**
     * All scores at one threshold. ROC-AUC and PR-AUC come from Weka (its PR area is close to,
     * but not computed exactly like, sklearn's average_precision).
     */
    public static Scores score(Evaluation ev, int pos, double threshold) {
        int[] c = confusion(ev, pos, threshold);
        int tp = c[0], fp = c[1], fn = c[2], tn = c[3];
        double prec = tp + fp == 0 ? 0 : (double) tp / (tp + fp);
        double rec = tp + fn == 0 ? 0 : (double) tp / (tp + fn);
        double accuracy = (double) (tp + tn) / (tp + fp + fn + tn);
        return new Scores(accuracy, ev.areaUnderROC(pos), ev.areaUnderPRC(pos), prec, rec, f1(c), brier(ev, pos));
    }

    /** Confusion counts {tp, fp, fn, tn} when predicting positive for p >= threshold. */
    public static int[] confusion(Evaluation ev, int pos, double threshold) {
        int tp = 0, fp = 0, fn = 0, tn = 0;
        for (Prediction p : ev.predictions()) {
            boolean predicted = predictsPositive(((NominalPrediction) p).distribution()[pos], threshold);
            boolean actual = actualClass(p) == pos;
            if (predicted && actual) tp++;
            else if (predicted) fp++;
            else if (actual) fn++;
            else tn++;
        }
        return new int[]{tp, fp, fn, tn};
    }

    private static boolean predictsPositive(double probability, double threshold) {
        return probability >= threshold;
    }

    /** F1 of the positive class from confusion counts; 0 when nothing is predicted or present. */
    public static double f1(int[] c) {
        int tp = c[0], fp = c[1], fn = c[2];
        return tp == 0 ? 0 : 2.0 * tp / (2.0 * tp + fp + fn);
    }

    /** Brier score: mean of (p(positive) - actual)^2, actual = 1 for positive rows. Lower is better. */
    public static double brier(Evaluation ev, int pos) {
        double sum = 0;
        for (Prediction p : ev.predictions()) {
            double y = actualClass(p) == pos ? 1 : 0;
            double d = ((NominalPrediction) p).distribution()[pos] - y;
            sum += d * d;
        }
        return sum / ev.predictions().size();
    }

    /** Whether this value is one of the thresholds searched on Validation. */
    public static boolean isAccuracyThreshold(double threshold) {
        long step = Math.round(threshold * ACCURACY_STEPS_PER_UNIT);
        return step >= FIRST_ACCURACY_STEP && step <= LAST_ACCURACY_STEP
                && threshold == step / ACCURACY_STEPS_PER_UNIT;
    }

    /** Threshold (0.05 to 0.945 in steps of 0.005) with the highest accuracy on the given predictions. */
    public static double bestAccuracyThreshold(Evaluation ev, int pos) {
        double bestT = 0.5;
        int bestCorrect = -1;
        for (int i = FIRST_ACCURACY_STEP; i <= LAST_ACCURACY_STEP; i++) {
            double t = i / ACCURACY_STEPS_PER_UNIT;
            int[] c = confusion(ev, pos, t);
            int correct = c[0] + c[3];
            if (correct > bestCorrect) { bestCorrect = correct; bestT = t; }
        }
        return bestT;
    }

    /** Share of positive rows in a split. */
    public static double baseRate(Instances data, int pos) {
        requireKnownClasses(data);
        int n = 0;
        for (var row : data) {
            if (row.classValue() == pos) {
                n++;
            }
        }
        return (double) n / data.numInstances();
    }

    private static void requireKnownClasses(Instances data) {
        for (int i = 0; i < data.numInstances(); i++) {
            if (data.instance(i).classIsMissing()) {
                throw new IllegalArgumentException("Missing actual class at row " + (i + 1) + ".");
            }
        }
    }

    private static double actualClass(Prediction prediction) {
        double actual = prediction.actual();
        if (Double.isNaN(actual)) {
            throw new IllegalArgumentException("Missing actual class in evaluation predictions.");
        }
        return actual;
    }
}
