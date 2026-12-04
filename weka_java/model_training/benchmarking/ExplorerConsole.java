package benchmarking;

import java.io.PrintStream;
import java.time.Duration;
import weka.classifiers.Classifier;
import weka.classifiers.Evaluation;
import weka.core.Utils;

/** Prints a fitted model and its supplied-test evaluation in Weka Explorer format. */
final class ExplorerConsole {
    private ExplorerConsole() {}

    static void printEvaluation(PrintStream out, Classifier fittedModel, Evaluation evaluation,
            Duration buildTime, Duration testTime) throws Exception {
        out.print("=== Classifier model (full training set) ===\n\n");
        out.print(fittedModel.toString());
        out.printf("%n%nTime taken to build model: %s seconds%n%n",
                Utils.doubleToString(buildTime.toNanos() / 1_000_000_000.0, 2));
        out.print("=== Evaluation on test set ===\n");
        out.printf("%nTime taken to test model on supplied test set: %s seconds%n%n",
                Utils.doubleToString(testTime.toNanos() / 1_000_000_000.0, 2));
        printStatistics(out, evaluation, true);
    }

    static void printStatistics(PrintStream out, Evaluation evaluation, boolean summaryHeading) throws Exception {
        out.println(summaryHeading ? evaluation.toSummaryString(false) : evaluation.toSummaryString());
        out.println(evaluation.toClassDetailsString());
        out.println(evaluation.toMatrixString());
    }
}
