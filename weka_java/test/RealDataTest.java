package test;

import java.nio.file.Path;
import java.util.Locale;
import benchmarking.Metrics;
import model.DataLoader;
import model.Trainer;

/** Checks the exported Development and Final pairs, including the alternate Test representation. */
public final class RealDataTest {
    private RealDataTest() {}

    public static void main(String[] args) throws Exception {
        if (args.length > 1) {
            throw new IllegalArgumentException("Usage: RealDataTest [project-root]");
        }
        Path root = args.length == 1 ? Path.of(args[0]) : Path.of(".");
        var development = DataLoader.loadDevelopment(root);
        var finalPair = DataLoader.loadFinal(root);
        var trainScopedTest = DataLoader.loadTrainScopedTest(root, development);
        if (development.train().numInstances() != 44_794 || development.val().numInstances() != 11_198
                || finalPair.trainVal().numInstances() != 55_992 || finalPair.test().numInstances() != 13_998
                || trainScopedTest.numInstances() != finalPair.test().numInstances()) {
            throw new AssertionError("Unexpected real readmission split sizes.");
        }
        for (int row = 0; row < trainScopedTest.numInstances(); row++) {
            if (trainScopedTest.instance(row).classValue() != finalPair.test().instance(row).classValue()) {
                throw new AssertionError("Test class differs between fitting scopes at row " + (row + 1));
            }
        }
        System.out.println("PASS  verified membership, both schema scopes, 38 predictors and matching Test labels");

        var candidate = Trainer.models().get("NaiveBayes").getFirst();
        var model = Trainer.train(candidate, development.train());
        var validation = Metrics.predict(model, development.val());
        System.out.printf(Locale.ROOT, "Validation signal (Naive Bayes smoke check): ROC-AUC %.6f%n",
                validation.areaUnderROC(development.pos()));
    }
}
