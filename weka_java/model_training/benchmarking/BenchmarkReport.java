package benchmarking;

import java.io.PrintStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Locale;
import java.util.Random;
import java.util.function.UnaryOperator;
import model.DataLoader.Development;
import model.DataLoader.FinalPair;
import model.Trainer;
import model.Trainer.Candidate;
import shared.CsvTable;
import shared.TableRows;
import weka.classifiers.Classifier;
import weka.classifiers.Evaluation;
import weka.classifiers.rules.ZeroR;
import weka.core.Instances;

/** Prints the supplementary Training, cross-validation, and Test comparisons. */
public final class BenchmarkReport {
    private static final String[] REPORT_ORDER = {
            "ZeroR", "J48", "RandomForest", "NaiveBayes", "Logistic", "LogitBoost"
    };

    /** One set of predictions seen as decisions at the threshold and as probabilities. */
    public record Views(Evaluation decided, Evaluation scored) {}

    record FinalPredictions(Candidate candidate, Evaluation predictions) {
        boolean matches(Candidate other) {
            return candidate.model().equals(other.model()) && candidate.params().equals(other.params());
        }
    }

    private BenchmarkReport() {}

    /** Prints a comparison when only the published Validation settings are available. */
    public static void print(PrintStream out, Development development, FinalPair finalData,
                             CsvTable validationResults, String selected) throws Exception {
        print(out, development, finalData, validationResults, selected, null);
    }

    /** CV scores use derived features already fitted or confirmed on the development data. */
    static void print(PrintStream out, Development development, FinalPair finalData,
                      CsvTable validationResults, String selected, FinalPredictions finalPredictions) throws Exception {
        var rowsByModel = new HashMap<String, TableRows.Row>();
        for (var row : TableRows.of(validationResults)) {
            rowsByModel.putIfAbsent(row.text("model"), row);
        }

        Instances train = development.train();
        int pos = development.pos();
        var summary = new ArrayList<String>();
        for (String name : REPORT_ORDER) {
            String params = "none";
            double threshold = 0;
            Candidate candidate;
            boolean usesWekaDefault = name.equals("ZeroR");
            if (usesWekaDefault) {
                candidate = new Candidate(name, params, ZeroR::new, false, false);
            } else {
                var row = rowsByModel.get(name);
                if (row == null) {
                    throw new IllegalArgumentException("Missing Validation result for " + name + ".");
                }
                params = row.text("parameters");
                threshold = row.number("threshold");
                candidate = Trainer.find(name, params).orElseThrow();
            }

            String thresholdLabel = usesWekaDefault ? "Weka default" : "threshold " + threshold;
            out.println("==================== " + name + " " + params + " (" + thresholdLabel + ") ====================");
            printStatistics(out, "Training data using " + name + "\nEvaluation results:",
                    evaluated(Trainer.train(candidate, train), train, train, threshold, pos), pos);
            printStatistics(out, "10-fold cross validation evaluation results:",
                    crossValidated(candidate, train, threshold, pos), pos);

            Evaluation predictions;
            if (finalPredictions != null && finalPredictions.matches(candidate)) {
                predictions = finalPredictions.predictions();
            } else {
                predictions = Metrics.predict(Trainer.train(candidate, finalData.trainVal()), finalData.test());
            }
            Views test = evaluated(predictions, finalData.trainVal(), finalData.test(), threshold, pos);
            printStatistics(out, "Test data evaluation results, fitted on Train + Validation:", test, pos);
            String thresholdCell = usesWekaDefault ? "default" : String.format(Locale.ROOT, "%.3f", threshold);
            summary.add(String.format(Locale.ROOT, "%-13s %-24s %9s %7.2f%% %6.3f %6.3f %6.3f %6.3f %s",
                    name, params, thresholdCell, test.decided().pctCorrect(), test.scored().areaUnderROC(pos),
                    test.scored().areaUnderPRC(pos), test.decided().precision(pos), test.decided().recall(pos),
                    name.equals(selected) ? "<-- selected" : ""));
        }
        out.println("==================== Summary (Test, fitted on Train + Validation) ====================");
        out.println(String.format("%-13s %-24s %9s %8s %6s %6s %6s %6s",
                "model", "setting", "threshold", "accuracy", "roc", "pr", "prec", "recall"));
        summary.forEach(out::println);
    }

    public static Views evaluated(Classifier fitted, Instances priors, Instances data, double threshold, int pos)
            throws Exception {
        return evaluated(Metrics.predict(fitted, data), priors, data, threshold, pos);
    }

    private static Views evaluated(Evaluation predictions, Instances priors, Instances data, double threshold, int pos)
            throws Exception {
        Views views = new Views(new Evaluation(priors), new Evaluation(priors));
        record(views, predictions, data, Metrics.decisionAtThreshold(pos, threshold));
        return views;
    }

    /** Uses Weka's stratified folds with seed 1 and fits each fold through Trainer. */
    public static Views crossValidated(Candidate candidate, Instances train, double threshold, int pos)
            throws Exception {
        var random = new Random(1);
        var data = new Instances(train);
        data.randomize(random);
        data.stratify(10);
        var views = new Views(new Evaluation(train), new Evaluation(train));
        var decision = Metrics.decisionAtThreshold(pos, threshold);
        for (int fold = 0; fold < 10; fold++) {
            Instances fit = data.trainCV(10, fold, random);
            Instances heldOut = data.testCV(10, fold);
            views.decided().setPriors(fit);
            views.scored().setPriors(fit);
            record(views, Metrics.predict(Trainer.train(candidate, fit), heldOut), heldOut, decision);
        }
        return views;
    }

    private static void record(Views views, Evaluation predictions, Instances data, UnaryOperator<double[]> decision)
            throws Exception {
        Metrics.replay(views.scored(), data, predictions, UnaryOperator.identity());
        Metrics.replay(views.decided(), data, predictions, decision);
    }

    private static void printStatistics(PrintStream out, String title, Views views, int pos) throws Exception {
        out.println(title + "\n");
        ExplorerConsole.printStatistics(out, views.decided(), false);
        out.printf(Locale.ROOT, "Positive class from probabilities: ROC area %.3f, PRC area %.3f%n"
                + "(the ROC/PRC columns above come from the decisions at the threshold; quote this line)%n%n",
                views.scored().areaUnderROC(pos), views.scored().areaUnderPRC(pos));
    }
}
