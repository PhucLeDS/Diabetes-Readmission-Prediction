package benchmarking;

import benchmarking.Metrics.Scores;
import benchmarking.Tuner.Tuned;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import data_mining.FinalDatasetExport;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import model.DataLoader;
import model.DataLoader.Development;
import model.DataLoader.FinalPair;
import model.Trainer;
import model.Trainer.Candidate;
import model.ValidationLock;
import model.ValidationLock.Verified;
import shared.ArtifactBundle;
import shared.InputFiles;
import shared.CsvTable;
import shared.ProfileTable;
import shared.ReadmissionTarget;
import shared.TableRows;
import weka.classifiers.Classifier;
import weka.classifiers.Evaluation;
import weka.classifiers.rules.ZeroR;
import weka.core.Instance;
import weka.core.Instances;

/** Uses Validation to lock one classifier, then evaluates its refit on Final Test. */
public final class Benchmark {
    private static final Path VALIDATION = Path.of(ValidationLock.VALIDATION_RESULTS);
    private static final Path SELECTION = Path.of(FinalDatasetExport.MODEL_SELECTION);
    private static final Path TEST = Path.of(EvaluationRelease.TEST_RESULTS);
    private static final Path CONFUSION = Path.of(EvaluationRelease.TEST_CONFUSION);
    private static final Path REPORT = Path.of(EvaluationRelease.MANIFEST);
    private static final String[] SCORE_COLUMNS = {"dataset", "split", "fit_scope", "rows", "positive_rows",
            "positive_class", "base_rate", "model", "parameters", "threshold",
            "pr_auc", "roc_auc", "precision", "recall", "f1", "accuracy", "brier"};
    private static final String[] REPORT_ORDER = {"ZeroR", "J48", "RandomForest", "NaiveBayes", "Logistic", "LogitBoost"};

    public record Validation(List<Tuned> candidates, Tuned selected) {}
    public record Result(Scores scores, int[] confusion) {}

    private Benchmark() {}

    public static void main(String[] args) throws Exception {
        boolean validationOnly = Arrays.asList(args).contains("--validation-only");
        var positional = Arrays.stream(args).filter(arg -> !arg.equals("--validation-only")).toList();
        if (positional.size() > 1 || positional.stream().anyMatch(arg -> arg.startsWith("--"))) {
            throw new IllegalArgumentException("Usage: Benchmark [project-root] [--validation-only]");
        }
        Path root = positional.isEmpty() ? Path.of(".") : Path.of(positional.getFirst());
        if (validationOnly) {
            lockValidation(root);
            System.err.println("Validation lock verified: " + root.resolve(SELECTION));
        } else {
            System.err.println("Benchmark verified: " + run(root));
        }
    }

    /** Returns the completed report manifest. Retries reuse an existing verified model lock. */
    public static Path run(Path projectRoot) throws Exception {
        Path root = projectRoot.toAbsolutePath().normalize();
        if (Files.exists(root.resolve(REPORT))) {
            var published = EvaluationRelease.verify(root);
            report(DataLoader.loadDevelopment(root), DataLoader.loadFinal(root), published.validationResults(),
                    published.modelSelection().get("model").getAsString());
            return root.resolve(REPORT);
        }
        Verified selected = lockValidation(root);
        System.err.printf(Locale.ROOT, "Locked from Validation: %s %s threshold=%.3f%n",
                selected.candidate().model(), selected.candidate().params(), selected.threshold());

        Path finalManifest = root.resolve(FinalDatasetExport.FINAL_MANIFEST);
        if (Files.notExists(finalManifest)) {
            FinalDatasetExport.exportFinal(root);
        }
        FinalPair finalData = DataLoader.loadFinal(root);
        Result result = evaluate(selected.candidate(), selected.threshold(), finalData);
        publishTest(root, selected.developmentSha256(), selected, finalData, result);
        EvaluationRelease.verify(root);
        report(DataLoader.loadDevelopment(root), finalData, selected.validationResults(), selected.candidate().model());
        return root.resolve(REPORT);
    }

    public static Validation tune(Development data) throws Exception {
        var candidates = new ArrayList<Tuned>();
        Tuned selected = null;
        for (List<Candidate> grid : Trainer.models().values()) {
            Tuned candidate = Tuner.tune(data, grid);
            candidates.add(candidate);
            if (selected == null || candidate.val().pr() > selected.val().pr()) {
                selected = candidate;
            }
        }
        return new Validation(List.copyOf(candidates), selected);
    }

    public static Result evaluate(Candidate candidate, double threshold, FinalPair data) throws Exception {
        System.err.printf("[Final Test] %s %s%n", candidate.model(), candidate.params());
        long start = System.nanoTime();
        var fitted = Trainer.trainWithData(candidate, data.trainVal());
        long built = System.nanoTime();
        var predictions = Metrics.predict(fitted.classifier(), data.test());
        long tested = System.nanoTime();
        ExplorerConsole.printEvaluation(System.out, fitted.classifier(),
                Metrics.forExplorer(fitted.trainingData(), data.test(), predictions),
                Duration.ofNanos(built - start), Duration.ofNanos(tested - built));
        return new Result(Metrics.score(predictions, data.pos(), threshold),
                Metrics.confusion(predictions, data.pos(), threshold));
    }

    /**
     * Prints Weka blocks for ZeroR and every model family at its Validation setting and threshold:
     * Training and 10-fold CV on Development Train, Test fitted on Train + Validation. The derived
     * features were fitted or confirmed on these rows, so the CV figures are somewhat optimistic. Writes nothing.
     */
    public static void report(Development development, FinalPair finalData, CsvTable validationResults,
            String selected) throws Exception {
        Instances train = development.train();
        int pos = development.pos();
        var summary = new ArrayList<String>();
        for (String name : REPORT_ORDER) {
            String params = "none";
            double threshold = 0;
            Candidate candidate;
            if (name.equals("ZeroR")) {
                candidate = new Candidate(name, params, ZeroR::new, false, false);
            } else {
                var row = TableRows.of(validationResults).stream()
                        .filter(r -> r.matches("model", name)).findFirst().orElseThrow();
                params = row.text("parameters");
                threshold = row.number("threshold");
                candidate = Trainer.find(name, params).orElseThrow();
            }
            System.out.println("==================== " + name + " " + params + " (threshold " + threshold + ") ====================");
            print("Training data using " + name + "\nEvaluation results:",
                    evaluated(Trainer.train(candidate, train), train, train, threshold, pos), pos);
            print("10-fold cross validation evaluation results:", crossValidated(candidate, train, threshold, pos), pos);
            var test = evaluated(Trainer.train(candidate, finalData.trainVal()),
                    finalData.trainVal(), finalData.test(), threshold, pos);
            print("Test data evaluation results, fitted on Train + Validation:", test, pos);
            summary.add(String.format(Locale.ROOT, "%-13s %-24s %9.3f %7.2f%% %6.3f %6.3f %6.3f %6.3f %s",
                    name, params, threshold, test.decided().pctCorrect(), test.scored().areaUnderROC(pos),
                    test.scored().areaUnderPRC(pos), test.decided().precision(pos), test.decided().recall(pos),
                    name.equals(selected) ? "<-- selected" : ""));
        }
        System.out.println("==================== Summary (Test, fitted on Train + Validation) ====================");
        System.out.println(String.format("%-13s %-24s %9s %8s %6s %6s %6s %6s",
                "model", "setting", "threshold", "accuracy", "roc", "pr", "prec", "recall"));
        summary.forEach(System.out::println);
    }

    /** One set of predictions seen twice: as decisions at the threshold and as probabilities. */
    public record Views(Evaluation decided, Evaluation scored) {}

    /** Scores a fitted model once. A row is positive when p >= threshold; threshold 0 keeps the probabilities. */
    public static Views evaluated(Classifier fitted, Instances priors, Instances data, double threshold, int pos)
            throws Exception {
        var views = new Views(new Evaluation(priors), new Evaluation(priors));
        record(views, fitted, data, threshold, pos);
        return views;
    }

    /** The folds of Weka's crossValidateModel with seed 1, fitting each fold once through Trainer. */
    public static Views crossValidated(Candidate candidate, Instances train, double threshold, int pos)
            throws Exception {
        var random = new Random(1);
        var data = new Instances(train);
        data.randomize(random);
        data.stratify(10);
        var views = new Views(new Evaluation(train), new Evaluation(train));
        for (int fold = 0; fold < 10; fold++) {
            Instances fit = data.trainCV(10, fold, random);
            views.decided().setPriors(fit);
            views.scored().setPriors(fit);
            record(views, Trainer.train(candidate, fit), data.testCV(10, fold), threshold, pos);
        }
        return views;
    }

    private static void record(Views views, Classifier fitted, Instances data, double threshold, int pos)
            throws Exception {
        for (Instance row : data) {
            var unlabelled = (Instance) row.copy();
            unlabelled.setDataset(data);
            unlabelled.setClassMissing();
            double[] p = fitted.distributionForInstance(unlabelled);
            views.scored().evaluateModelOnceAndRecordPrediction(p.clone(), row);
            double[] decision = p.clone();
            if (threshold > 0) {
                decision = new double[p.length];
                decision[p[pos] >= threshold ? pos : 1 - pos] = 1;
            }
            views.decided().evaluateModelOnceAndRecordPrediction(decision, row);
        }
    }

    private static void print(String title, Views views, int pos) throws Exception {
        Evaluation decided = views.decided();
        System.out.println(title + "\n");
        System.out.println(decided.toSummaryString());
        System.out.println(decided.toClassDetailsString("=== Detailed Accuracy By Class ===\n"));
        System.out.println(decided.toMatrixString("=== Confusion Matrix ===\n"));
        System.out.printf(Locale.ROOT, "Positive class from probabilities: ROC area %.3f, PRC area %.3f%n"
                + "(the ROC/PRC columns above come from the decisions at the threshold; quote this line)%n%n",
                views.scored().areaUnderROC(pos), views.scored().areaUnderPRC(pos));
    }

    private static void lock(Path root, Development data, Validation validation) throws IOException {
        var columns = new ArrayList<>(List.of(SCORE_COLUMNS));
        columns.add("selected");
        var table = new ProfileTable(columns.toArray(String[]::new));
        for (Tuned candidate : validation.candidates()) {
            var row = scoreRow("validation", "train", data.val(), data.pos(),
                    candidate.cand(), candidate.threshold(), candidate.val());
            row.add(candidate.equals(validation.selected()));
            table.add(row.toArray());
        }
        byte[] comparison = bytes(table);
        Tuned winner = validation.selected();

        var lock = new JsonObject();
        lock.addProperty("model", winner.cand().model());
        lock.addProperty("parameters", winner.cand().params());
        lock.addProperty("threshold", winner.threshold());
        lock.addProperty("model_selection_metric", "validation_pr_auc");
        lock.addProperty("threshold_selection_metric", "validation_accuracy");
        lock.addProperty("validation_pr_auc", winner.val().pr());
        lock.addProperty("validation_f1", winner.val().f1());
        lock.addProperty("development_manifest_sha256", data.manifestSha256());
        lock.addProperty("validation_results_sha256", InputFiles.sha256(comparison));
        lock.addProperty("positive_class", ReadmissionTarget.POSITIVE);
        lock.addProperty("validation_also_confirmed_rules", true);
        lock.addProperty("full_cohort_eda_analysis_included_test", true);

        var artifacts = new LinkedHashMap<Path, byte[]>();
        artifacts.put(VALIDATION, comparison);
        artifacts.put(SELECTION, json(lock));
        ArtifactBundle.write(root, artifacts, false);
    }

    private static Verified lockValidation(Path root) throws Exception {
        Development data = DataLoader.loadDevelopment(root);
        if (Files.notExists(root.resolve(SELECTION))) {
            lock(root, data, tune(data));
        }
        var inputs = new InputFiles(root);
        Verified verified = ValidationLock.verify(inputs);
        if (!data.manifestSha256().equals(verified.developmentSha256())) {
            throw new IOException("Development changed during Validation selection.");
        }
        inputs.verifyUnchanged();
        return verified;
    }

    private static void publishTest(Path root, String developmentSha, Verified selection,
            FinalPair data, Result result) throws IOException {
        var scores = new ProfileTable(SCORE_COLUMNS);
        scores.add(scoreRow("test", EvaluationRelease.FIT_SCOPE, data.test(), data.pos(),
                selection.candidate(), selection.threshold(), result.scores()).toArray());
        var confusion = new ProfileTable("actual_class", "predicted_class", "rows");
        var counts = result.confusion();
        confusion.add(ReadmissionTarget.POSITIVE, ReadmissionTarget.POSITIVE, counts[0]);
        confusion.add(ReadmissionTarget.NEGATIVE, ReadmissionTarget.POSITIVE, counts[1]);
        confusion.add(ReadmissionTarget.POSITIVE, ReadmissionTarget.NEGATIVE, counts[2]);
        confusion.add(ReadmissionTarget.NEGATIVE, ReadmissionTarget.NEGATIVE, counts[3]);
        byte[] test = bytes(scores);
        byte[] matrix = bytes(confusion);
        var report = new JsonObject();
        report.addProperty("manifest_version", 1);
        report.addProperty("dataset", "readmission_final");
        report.addProperty("evaluation_file", EvaluationRelease.EVALUATION_SPLIT);
        report.addProperty("development_manifest_sha256", developmentSha);
        report.addProperty("final_manifest_sha256", data.manifestSha256());
        report.addProperty("model_selection_sha256", selection.sha256());
        report.addProperty("test_results_sha256", InputFiles.sha256(test));
        report.addProperty("test_confusion_matrix_sha256", InputFiles.sha256(matrix));
        report.addProperty("validation_also_confirmed_rules", true);
        report.addProperty("full_cohort_eda_analysis_included_test", true);

        var artifacts = new LinkedHashMap<Path, byte[]>();
        artifacts.put(TEST, test);
        artifacts.put(CONFUSION, matrix);
        artifacts.put(REPORT, json(report));
        ArtifactBundle.write(root, artifacts, false);
    }

    private static List<Object> scoreRow(String split, String fitScope, Instances data, int pos,
            Candidate model, double threshold, Scores scores) {
        return new ArrayList<>(List.of("readmission_final", split, fitScope, data.numInstances(),
                data.attributeStats(data.classIndex()).nominalCounts[pos], ReadmissionTarget.POSITIVE,
                Metrics.baseRate(data, pos), model.model(), model.params(), threshold,
                scores.pr(), scores.roc(), scores.prec(), scores.rec(), scores.f1(), scores.accuracy(), scores.brier()));
    }

    private static byte[] bytes(ProfileTable table) throws IOException {
        return table.csv().toCsv().getBytes(StandardCharsets.UTF_8);
    }

    private static byte[] json(JsonObject object) {
        return (new GsonBuilder().setPrettyPrinting().create().toJson(object) + "\n").getBytes(StandardCharsets.UTF_8);
    }
}
