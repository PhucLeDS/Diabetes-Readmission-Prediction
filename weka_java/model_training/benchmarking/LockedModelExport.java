package benchmarking;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Locale;
import model.DataLoader;
import model.ModelPersistence;
import model.Trainer;
import shared.ArffFiles;
import shared.ArtifactBundle;
import shared.ProfileTable;
import shared.TableRows;
import weka.classifiers.Evaluation;
import weka.classifiers.evaluation.NominalPrediction;

/** Exports and verifies one fitted classifier per locked Validation family. */
public final class LockedModelExport {
    private static final Path MODELS = Path.of("outputs/model_training/models");
    private static final Path VERIFICATION = Path.of("outputs/model_training/model_export_verification.csv");
    private static final double PROBABILITY_TOLERANCE = 1e-12;

    private LockedModelExport() {}

    public static void main(String[] args) throws Exception {
        var arguments = Arrays.asList(args);
        var positional = arguments.stream().filter(arg -> !arg.equals("--overwrite")).toList();
        boolean overwrite = arguments.contains("--overwrite");
        if (positional.size() > 1 || positional.stream().anyMatch(arg -> arg.startsWith("--"))
                || args.length > positional.size() + (overwrite ? 1 : 0)) {
            throw new IllegalArgumentException("Usage: LockedModelExport [project-root] [--overwrite]");
        }
        Path root = positional.isEmpty() ? Path.of(".") : Path.of(positional.getFirst());
        export(root.toAbsolutePath().normalize(), overwrite);
    }

    private static void export(Path root, boolean overwrite) throws Exception {
        var release = DataLoader.loadFinalRelease(root);
        var data = release.data();
        var validation = release.validation();
        String trainDigest = release.trainSha256();
        var evidence = new ModelPersistence.ReleaseEvidence(validation.sha256(), data.manifestSha256());
        var artifacts = new LinkedHashMap<Path, byte[]>();
        var table = new ProfileTable("model", "parameters", "threshold", "binary", "test_rows",
                "max_probability_delta", "accuracy", "pr_auc", "roc_auc", "precision", "recall", "f1",
                "tp", "fp", "fn", "tn");

        for (var row : TableRows.of(validation.validationResults())) {
            var candidate = Trainer.find(row.text("model"), row.text("parameters")).orElseThrow();
            var settings = new ModelPersistence.Settings(candidate.model(), candidate.params(), row.number("threshold"));
            Path model = root.resolve(MODELS).resolve(ModelPersistence.modelFileName(candidate.model()));
            var fitted = Trainer.trainWithData(candidate, data.trainVal());
            var before = Metrics.predict(fitted.classifier(), data.test());
            var bundle = ModelPersistence.artifacts(model, fitted.classifier(), data.trainVal(), settings,
                    EvaluationRelease.FIT_SCOPE, trainDigest, evidence);
            var loaded = ModelPersistence.decode(model, bundle.get(model), bundle.get(ModelPersistence.metadataPath(model)));
            ArffFiles.requireSameHeader(data.test(), loaded.header(), model.toString());
            if (!settings.equals(loaded.settings())) {
                throw new IOException("Model settings differ after reload: " + model);
            }
            var after = Metrics.predict(loaded.classifier(), data.test());
            int pos = data.pos();
            double threshold = settings.threshold();
            double maxDelta = verifyPredictions(before, after, pos, threshold, model);
            int[] counts = Metrics.confusion(before, pos, threshold);
            var score = Metrics.score(before, pos, threshold);
            if (!Arrays.equals(counts, Metrics.confusion(after, pos, threshold))
                    || !score.equals(Metrics.score(after, pos, threshold))) {
                throw new IOException("Test metrics differ after reload: " + model);
            }
            artifacts.putAll(bundle);
            table.add(settings.algorithm(), settings.parameters(), threshold, model.getFileName(),
                    data.test().numInstances(), maxDelta, score.accuracy(), score.pr(), score.roc(), score.prec(),
                    score.rec(), score.f1(), counts[0], counts[1], counts[2], counts[3]);
            System.out.printf(Locale.ROOT, "Verified %s on %,d Test rows, maximum probability delta %g%n",
                    model.getFileName(), data.test().numInstances(), maxDelta);
        }
        Path summary = root.resolve(VERIFICATION);
        artifacts.put(summary, table.csv().toCsv().getBytes(StandardCharsets.UTF_8));
        release.verifyBeforePublishing(artifacts.keySet());
        ArtifactBundle.writeFiles(artifacts, overwrite);
        System.out.println("Export verification: " + summary);
    }

    private static double verifyPredictions(Evaluation before, Evaluation after, int pos, double threshold, Path model)
            throws IOException {
        var original = before.predictions();
        var reloaded = after.predictions();
        if (original.size() != reloaded.size()) {
            throw new IOException("Prediction count differs after reload: " + model);
        }
        double maxDelta = 0;
        for (int index = 0; index < original.size(); index++) {
            double[] probabilities = ((NominalPrediction) original.get(index)).distribution();
            double[] restored = ((NominalPrediction) reloaded.get(index)).distribution();
            for (int label = 0; label < probabilities.length; label++) {
                double delta = Math.abs(probabilities[label] - restored[label]);
                if (!Double.isFinite(delta) || delta > PROBABILITY_TOLERANCE) {
                    throw new IOException("Probability differs after reload at row " + (index + 1) + ": " + model);
                }
                maxDelta = Math.max(maxDelta, delta);
            }
            if (Metrics.predictsPositive(probabilities[pos], threshold)
                    != Metrics.predictsPositive(restored[pos], threshold)) {
                throw new IOException("Decision differs after reload at row " + (index + 1) + ": " + model);
            }
        }
        return maxDelta;
    }
}
