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
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import model.DataLoader;
import model.DataLoader.Development;
import model.DataLoader.FinalPair;
import model.Trainer;
import model.Trainer.Candidate;
import model.ValidationLock;
import model.ValidationLock.Verified;
import shared.ArtifactBundle;
import shared.InputFiles;
import shared.ProfileTable;
import shared.ReadmissionTarget;
import weka.core.Instances;

/** Uses Validation to lock one classifier, then evaluates its refit on Final Test. */
public final class Benchmark {
    private static final Path VALIDATION = Path.of(ValidationLock.VALIDATION_RESULTS);
    private static final Path SELECTION = Path.of(FinalDatasetExport.MODEL_SELECTION);
    private static final Path TEST = Path.of("outputs/model_training/test_results.csv");
    private static final Path CONFUSION = Path.of("outputs/model_training/test_confusion_matrix.csv");
    private static final Path REPORT = Path.of("outputs/model_training/model_evaluation_manifest.json");
    private static final String[] SCORE_COLUMNS = {"dataset", "split", "fit_scope", "rows", "positive_rows",
            "positive_class", "base_rate", "model", "parameters", "threshold",
            "pr_auc", "roc_auc", "precision", "recall", "f1", "accuracy", "brier"};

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
            System.out.println("Validation lock verified: " + root.resolve(SELECTION));
        } else {
            System.out.println("Benchmark verified: " + run(root));
        }
    }

    /** Returns the completed report manifest. Retries reuse an existing verified model lock. */
    public static Path run(Path projectRoot) throws Exception {
        Path root = projectRoot.toAbsolutePath().normalize();
        Verified selected = lockValidation(root);
        System.out.printf(Locale.ROOT, "Locked from Validation: %s %s threshold=%.3f%n",
                selected.candidate().model(), selected.candidate().params(), selected.threshold());

        Path finalManifest = root.resolve(FinalDatasetExport.FINAL_MANIFEST);
        if (Files.notExists(finalManifest)) {
            FinalDatasetExport.exportFinal(root);
        }
        FinalPair finalData = DataLoader.loadFinal(root);
        if (Files.isRegularFile(root.resolve(REPORT))) {
            verifyCompleted(root, selected, selected.developmentSha256());
            return root.resolve(REPORT);
        }

        Result result = evaluate(selected.candidate(), selected.threshold(), finalData);
        publishTest(root, selected.developmentSha256(), selected, finalData, result);
        verifyCompleted(root, selected, selected.developmentSha256());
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
        var fitted = Trainer.train(candidate, data.trainVal());
        var predictions = Metrics.predict(fitted, data.test());
        return new Result(Metrics.score(predictions, data.pos(), threshold),
                Metrics.confusion(predictions, data.pos(), threshold));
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
        lock.addProperty("threshold_selection_metric", "validation_f1");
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
        scores.add(scoreRow("test", "train_validation", data.test(), data.pos(),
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
        report.addProperty("evaluation_file", "test_for_train_validation");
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

    private static void verifyCompleted(Path root, Verified selected, String developmentSha) throws IOException {
        var report = InputFiles.json(Files.readAllBytes(root.resolve(REPORT)));
        if (report.get("manifest_version").getAsInt() != 1
                || !check(selected.sha256(), report, "model_selection_sha256")
                || !check(developmentSha, report, "development_manifest_sha256")
                || !check(pathHash(root, Path.of(FinalDatasetExport.FINAL_MANIFEST)), report, "final_manifest_sha256")
                || !check(pathHash(root, TEST), report, "test_results_sha256")
                || !check(pathHash(root, CONFUSION), report, "test_confusion_matrix_sha256")) {
            throw new IOException("Existing Test report differs from the locked evaluation.");
        }
    }

    private static boolean check(String actual, JsonObject object, String key) {
        return actual.equals(object.get(key).getAsString());
    }

    private static String pathHash(Path root, Path relative) throws IOException {
        return InputFiles.sha256(Files.readAllBytes(root.resolve(relative)));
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
