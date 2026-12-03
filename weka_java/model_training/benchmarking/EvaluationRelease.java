package benchmarking;

import com.google.gson.JsonObject;
import data_mining.FinalDatasetExport;
import java.io.IOException;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import model.ValidationLock;
import shared.CsvTable;
import shared.InputFiles;
import shared.ReadmissionTarget;
import shared.TableRows;

/** Reads and validates a completed evaluation without fitting models or writing files. */
public final class EvaluationRelease {
    static final String MANIFEST = "outputs/model_training/model_evaluation_manifest.json";
    static final String TEST_RESULTS = "outputs/model_training/test_results.csv";
    static final String TEST_CONFUSION = "outputs/model_training/test_confusion_matrix.csv";
    static final String FIT_SCOPE = "train_validation";
    static final String EVALUATION_SPLIT = "test_for_train_validation";
    private static final String DATASET = "readmission_final";

    public record Verified(JsonObject manifest, JsonObject modelSelection, JsonObject finalDataset, CsvTable validationResults,
                           CsvTable testResults, CsvTable confusionMatrix) {}

    private EvaluationRelease() {}

    public static Verified verify(Path root) throws IOException {
        var files = new InputFiles(root);
        var report = InputFiles.json(files.read(MANIFEST));
        if (!versionOne(report)
                || !textMatches(report, "dataset", DATASET)
                || !textMatches(report, "evaluation_file", EVALUATION_SPLIT)
                || !ValidationLock.hasExpectedScope(report)) {
            throw new IOException("Unexpected scope in the model evaluation manifest.");
        }

        var selection = ValidationLock.verify(files);
        if (!textMatches(report, "development_manifest_sha256", selection.developmentSha256())
                || !textMatches(report, "model_selection_sha256", selection.sha256())) {
            throw new IOException("Evaluation does not match the locked Validation selection.");
        }

        var finalRelease = InputFiles.json(readVerified(files, FinalDatasetExport.FINAL_MANIFEST,
                report, "final_manifest_sha256"));
        var scores = CsvTable.parse(InputFiles.text(readVerified(files, TEST_RESULTS,
                report, "test_results_sha256")), TEST_RESULTS);
        var matrix = CsvTable.parse(InputFiles.text(readVerified(files, TEST_CONFUSION,
                report, "test_confusion_matrix_sha256")), TEST_CONFUSION);
        var evaluated = verifyFinalScope(files, finalRelease, selection);
        verifyResults(scores, matrix, evaluated, selection);
        files.verifyUnchanged();
        return new Verified(report, selection.modelSelection(), finalRelease, selection.validationResults(), scores, matrix);
    }

    private static boolean versionOne(JsonObject object) {
        var version = object.get("manifest_version");
        return version != null && version.isJsonPrimitive() && version.getAsJsonPrimitive().isNumber()
                && "1".equals(version.getAsString());
    }

    private static JsonObject verifyFinalScope(InputFiles files, JsonObject release,
                                               ValidationLock.Verified selection) throws IOException {
        var lock = release.getAsJsonObject("model_selection");
        if (!versionOne(release)
                || !textMatches(release, "dataset", DATASET) || !textMatches(release, "stage", "final")
                || !textMatches(release, "task_definition", "any_readmission")
                || !textMatches(release, "class_column", ReadmissionTarget.COLUMN)
                || !textMatches(release, "positive_class", ReadmissionTarget.POSITIVE)
                || !textMatches(lock, "path", FinalDatasetExport.MODEL_SELECTION)
                || !textMatches(lock, "sha256", selection.sha256())
                || !textMatches(lock, "development_manifest_sha256", selection.developmentSha256())) {
            throw new IOException("Final dataset does not match the locked evaluation.");
        }

        var splits = release.getAsJsonObject("splits");
        verifySplit(files, splits, FIT_SCOPE, FIT_SCOPE);
        return verifySplit(files, splits, EVALUATION_SPLIT, "test");
    }

    private static JsonObject verifySplit(InputFiles files, JsonObject splits, String name, String source)
            throws IOException {
        var split = splits.getAsJsonObject(name);
        String path = "data/weka/readmission_final/" + name + ".arff";
        if (split == null || !textMatches(split, "source_split", source)
                || !textMatches(split, "fit_scope", FIT_SCOPE)
                || !textMatches(split.getAsJsonObject("arff"), "path", path)) {
            throw new IOException("Unexpected fitting scope or evaluation file: " + name);
        }
        readVerified(files, path, split.getAsJsonObject("arff"), "sha256");
        return split;
    }

    private static void verifyResults(CsvTable scores, CsvTable matrix, JsonObject evaluated,
                                      ValidationLock.Verified selection) throws IOException {
        var rows = TableRows.of(scores);
        if (rows.size() != 1) {
            throw new IOException("Expected one locked Test result.");
        }
        var score = rows.getFirst();
        int size = evaluated.get("rows").getAsInt();
        int positives = evaluated.getAsJsonObject("class_counts").get(ReadmissionTarget.POSITIVE).getAsInt();
        if (!score.matches("dataset", DATASET) || !score.matches("split", "test")
                || !score.matches("fit_scope", FIT_SCOPE) || !score.matches("positive_class", ReadmissionTarget.POSITIVE)
                || !score.matches("model", selection.candidate().model())
                || !score.matches("parameters", selection.candidate().params())
                || score.number("threshold") != selection.threshold()
                || score.count("rows") != size || score.count("positive_rows") != positives) {
            throw new IOException("Test result does not match the locked model or evaluation scope.");
        }
        verifyMatrix(matrix, size, positives);
    }

    private static void verifyMatrix(CsvTable matrix, int size, int positives) throws IOException {
        var classes = List.of(ReadmissionTarget.POSITIVE, ReadmissionTarget.NEGATIVE);
        var pairs = new HashSet<List<String>>();
        long total = 0;
        long positiveTotal = 0;
        for (var row : TableRows.of(matrix)) {
            String actual = row.text("actual_class");
            String predicted = row.text("predicted_class");
            int count = row.count("rows");
            if (!classes.contains(actual) || !classes.contains(predicted) || count < 0
                    || !pairs.add(List.of(actual, predicted))) {
                throw new IOException("Invalid Test confusion matrix.");
            }
            total += count;
            if (ReadmissionTarget.POSITIVE.equals(actual)) {
                positiveTotal += count;
            }
        }
        if (pairs.size() != 4 || total != size || positiveTotal != positives) {
            throw new IOException("Test confusion matrix does not match the evaluation counts.");
        }
    }

    private static boolean textMatches(JsonObject object, String key, String expected) {
        var value = object == null ? null : object.get(key);
        return value != null && value.isJsonPrimitive() && value.getAsJsonPrimitive().isString()
                && expected.equals(value.getAsString());
    }

    private static byte[] readVerified(InputFiles files, String path, JsonObject metadata, String key)
            throws IOException {
        byte[] bytes = files.read(path);
        if (!textMatches(metadata, key, InputFiles.sha256(bytes))) {
            throw new IOException("Evaluation artifact checksum differs: " + path);
        }
        return bytes;
    }
}
