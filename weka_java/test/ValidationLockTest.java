package model;

import com.google.gson.JsonObject;
import data_mining.FinalDatasetExport;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import shared.InputFiles;

import static org.junit.jupiter.api.Assertions.*;

class ValidationLockTest {
    @Test
    void requiresTheComparisonAndRejectsARehashedWrongWinner(@TempDir Path root) throws IOException {
        Path development = root.resolve(FinalDatasetExport.DEVELOPMENT_MANIFEST);
        Path selection = root.resolve(FinalDatasetExport.MODEL_SELECTION);
        Path comparison = root.resolve(ValidationLock.VALIDATION_RESULTS);
        Files.createDirectories(development.getParent());
        Files.createDirectories(selection.getParent());
        Files.writeString(development, "{\"splits\":{\"validation\":{\"rows\":2}}}");

        var candidate = Trainer.models().get("RandomForest").getFirst();
        var lock = new JsonObject();
        lock.addProperty("model", candidate.model());
        lock.addProperty("parameters", candidate.params());
        lock.addProperty("threshold", 0.4);
        lock.addProperty("model_selection_metric", "validation_pr_auc");
        lock.addProperty("threshold_selection_metric", "validation_accuracy");
        lock.addProperty("validation_pr_auc", 0.7);
        lock.addProperty("validation_f1", 0.6);
        lock.addProperty("positive_class", "readmitted");
        lock.addProperty("validation_also_confirmed_rules", true);
        lock.addProperty("full_cohort_eda_analysis_included_test", true);
        lock.addProperty("development_manifest_sha256", InputFiles.sha256(Files.readAllBytes(development)));

        String header = "dataset,split,fit_scope,rows,positive_class,model,parameters,threshold,pr_auc,f1,selected\n";
        String selected = "readmission_final,validation,train,2,readmitted,%s,%s,0.4,0.7,0.6,True\n"
                .formatted(candidate.model(), candidate.params());
        var resultsBuilder = new StringBuilder(header).append(selected);
        Trainer.models().values().forEach(grid -> {
            var setting = grid.getFirst();
            if (!setting.model().equals(candidate.model())) {
                resultsBuilder.append("readmission_final,validation,train,2,readmitted,%s,%s,0.4,0.5,0.5,False\n"
                        .formatted(setting.model(), setting.params()));
            }
        });
        String results = resultsBuilder.toString();
        Files.writeString(comparison, results);
        lock.addProperty("validation_results_sha256", InputFiles.sha256(Files.readAllBytes(comparison)));
        Files.writeString(selection, lock.toString());
        assertEquals(candidate.params(), ValidationLock.verify(new InputFiles(root)).candidate().params());

        String wrongWinner = results.replaceFirst("0[.]4,0[.]5,0[.]5,False", "0.4,0.8,0.5,False");
        Files.writeString(comparison, wrongWinner);
        assertThrows(IOException.class, () -> ValidationLock.verify(new InputFiles(root)));
        lock.addProperty("validation_results_sha256", InputFiles.sha256(Files.readAllBytes(comparison)));
        Files.writeString(selection, lock.toString());
        var mismatch = assertThrows(IOException.class, () -> ValidationLock.verify(new InputFiles(root)));
        assertTrue(mismatch.getMessage().contains("Validation winner"));

        String duplicate = header + selected.replace("0.4,0.7,0.6,True", "0.1,0.7,0.6,False")
                + results.substring(header.length());
        assertInvalidComparison(root, comparison, selection, lock, duplicate, "duplicate Validation model family");
        assertInvalidComparison(root, comparison, selection, lock,
                results.replaceFirst("(?m)^.*Logistic.*\\n", ""), "each model family");
        assertInvalidComparison(root, comparison, selection, lock,
                results.replace("NaiveBayes,discretize=false", "NaiveBayes,invalid"), "Unknown Validation setting");
        for (String threshold : new String[]{"-1", "0.501", "0.950", "NaN"}) {
            assertInvalidComparison(root, comparison, selection, lock,
                    results.replaceFirst("0[.]4,0[.]5,0[.]5,False", threshold + ",0.5,0.5,False"),
                    "accuracy search grid");
        }

        Files.move(comparison, comparison.resolveSibling("saved_validation.csv"));
        assertThrows(NoSuchFileException.class, () -> ValidationLock.verify(new InputFiles(root)));
    }

    private static void assertInvalidComparison(Path root, Path comparison, Path selection, JsonObject lock,
                                                String contents, String message) throws IOException {
        Files.writeString(comparison, contents);
        lock.addProperty("validation_results_sha256", InputFiles.sha256(Files.readAllBytes(comparison)));
        Files.writeString(selection, lock.toString());
        var error = assertThrows(IOException.class, () -> ValidationLock.verify(new InputFiles(root)));
        assertTrue(error.getMessage().contains(message), error.getMessage());
    }
}
