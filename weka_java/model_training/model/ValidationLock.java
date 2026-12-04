package model;

import benchmarking.Metrics;
import com.google.gson.JsonObject;
import data_mining.FinalDatasetExport;
import java.io.IOException;
import java.util.HashSet;
import java.util.List;
import shared.CsvTable;
import shared.InputFiles;
import shared.ReadmissionTarget;
import shared.TableRows;

/** Checks the Development manifest and the Validation evidence for a locked model. */
public final class ValidationLock {
    public static final String VALIDATION_RESULTS = "outputs/model_training/validation_results.csv";

    private static final List<String> SCOPE_FLAGS =
            List.of("validation_also_confirmed_rules", "full_cohort_eda_analysis_included_test");

    public record Verified(JsonObject development, String developmentSha256, Trainer.Candidate candidate,
                           double threshold, String sha256, JsonObject modelSelection, CsvTable validationResults) {}

    private ValidationLock() {}

    public static Verified verify(InputFiles files) throws IOException {
        byte[] developmentBytes = files.read(FinalDatasetExport.DEVELOPMENT_MANIFEST);
        byte[] lockBytes = files.read(FinalDatasetExport.MODEL_SELECTION);
        byte[] comparison = files.read(VALIDATION_RESULTS);
        var development = InputFiles.json(developmentBytes);
        var lock = InputFiles.json(lockBytes);
        String developmentSha = InputFiles.sha256(developmentBytes);
        double threshold = lock.get("threshold").getAsDouble();
        if (!developmentSha.equals(lock.get("development_manifest_sha256").getAsString())
                || !InputFiles.sha256(comparison).equals(lock.get("validation_results_sha256").getAsString())
                || !ReadmissionTarget.POSITIVE.equals(lock.get("positive_class").getAsString())
                || !hasExpectedScope(lock)
                || !"validation_pr_auc".equals(lock.get("model_selection_metric").getAsString())
                || !"validation_accuracy".equals(lock.get("threshold_selection_metric").getAsString())
                || !Double.isFinite(threshold) || threshold <= 0 || threshold >= 1) {
            throw new IOException("Model selection or Validation comparison differs from its lock.");
        }

        String model = lock.get("model").getAsString();
        String parameters = lock.get("parameters").getAsString();
        var table = CsvTable.parse(InputFiles.text(comparison), VALIDATION_RESULTS);
        verifyWinner(table, development, lock, model, parameters, threshold);
        var candidate = Trainer.find(model, parameters)
                .orElseThrow(() -> new IOException("Locked model setting is unavailable: " + model + " " + parameters));
        return new Verified(development, developmentSha, candidate, threshold, InputFiles.sha256(lockBytes), lock, table);
    }

    public static boolean hasExpectedScope(JsonObject object) {
        for (String key : SCOPE_FLAGS) {
            var value = object.get(key);
            if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isBoolean()
                    || !value.getAsBoolean()) {
                return false;
            }
        }
        return true;
    }

    private static void verifyWinner(CsvTable table, JsonObject development, JsonObject lock, String model,
                                     String parameters, double threshold) throws IOException {
        var validation = development.getAsJsonObject("splits").getAsJsonObject("validation");
        var rows = TableRows.of(table);
        var families = Trainer.models();
        var seen = new HashSet<String>();
        for (var row : rows) {
            String family = row.text("model");
            var settings = families.get(family);
            if (settings == null || !seen.add(family)) {
                throw new IOException("Unexpected or duplicate Validation model family: " + family);
            }
            if (settings.stream().noneMatch(candidate -> row.matches("parameters", candidate.params()))) {
                throw new IOException("Unknown Validation setting for " + family + ": " + row.text("parameters"));
            }
            if (!Metrics.isAccuracyThreshold(row.number("threshold"))) {
                throw new IOException("Validation threshold is outside the accuracy search grid for " + family + ".");
            }
        }
        if (!seen.equals(families.keySet())) {
            throw new IOException("Validation comparison must contain one result for each model family.");
        }
        var winners = rows.stream().filter(row -> row.matches("selected", "True")).toList();
        if (winners.size() != 1) {
            throw new IOException("Validation comparison must have one selected model.");
        }
        if (rows.stream().anyMatch(row -> !row.matches("dataset", "readmission_final")
                || !row.matches("split", "validation") || !row.matches("fit_scope", "train")
                || !row.matches("positive_class", ReadmissionTarget.POSITIVE)
                || row.count("rows") != validation.get("rows").getAsInt())) {
            throw new IOException("Validation comparison scope differs from Development.");
        }

        double bestPr = rows.stream().mapToDouble(row -> row.number("pr_auc")).max().orElseThrow();
        var winner = winners.getFirst();
        if (!winner.matches("model", model) || !winner.matches("parameters", parameters)
                || threshold != winner.number("threshold") || bestPr != winner.number("pr_auc")
                || bestPr != lock.get("validation_pr_auc").getAsDouble()
                || winner.number("f1") != lock.get("validation_f1").getAsDouble()) {
            throw new IOException("Locked model or threshold differs from the Validation winner.");
        }
    }
}
