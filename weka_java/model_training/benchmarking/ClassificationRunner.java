package benchmarking;

import java.io.IOException;
import java.io.PrintStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import model.ModelPersistence;
import model.ModelPersistence.Settings;
import model.Trainer;
import shared.ArffFiles;
import shared.ArtifactBundle;
import shared.InputFiles;
import shared.ProfileTable;
import shared.ReadmissionTarget;
import weka.classifiers.evaluation.NominalPrediction;
import weka.core.Instance;
import weka.core.Instances;

/** Trains a Weka model on supplied ARFF files or predicts with a saved model. */
public final class ClassificationRunner {
    private static final String USAGE = """
            Usage:
              ClassificationRunner train-evaluate --train <arff> --test <arff> --algorithm <name>
                  --setting <parameters> --threshold <number> --out-dir <directory> [--overwrite]
              ClassificationRunner predict --model <model> --input <arff> --output <csv> [--overwrite]
            """;

    private ClassificationRunner() {}

    public static void main(String[] args) {
        try {
            run(args, System.out);
        } catch (Exception error) {
            System.err.println("ClassificationRunner: " + error.getMessage());
            System.exit(1);
        }
    }

    static void run(String[] args, PrintStream out) throws Exception {
        if (args.length == 0) {
            throw new IllegalArgumentException(USAGE);
        }
        switch (args[0]) {
            case "--help", "-h" -> out.print(USAGE);
            case "train-evaluate" -> trainEvaluate(
                    options(args, "train", "test", "algorithm", "setting", "threshold", "out-dir"), out);
            case "predict" -> predict(options(args, "model", "input", "output"), out);
            default -> throw new IllegalArgumentException("Unknown command: " + args[0] + "\n" + USAGE);
        }
    }

    private static void trainEvaluate(Map<String, String> options, PrintStream out) throws Exception {
        Path trainPath = path(options, "train");
        Path testPath = path(options, "test");
        var settings = new Settings(options.get("algorithm"), options.get("setting"),
                parseThreshold(options.get("threshold")));
        var candidate = Trainer.find(settings.algorithm(), settings.parameters())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Unknown model or setting: " + settings.algorithm() + " " + settings.parameters()));
        Path directory = path(options, "out-dir");
        String name = ModelPersistence.modelFileName(settings.algorithm());
        Path model = directory.resolve(name);
        Path predictionsPath = directory.resolve(name.replace(".model", "-predictions.csv"));
        var inputs = new InputFiles(Path.of("."));
        requireArffFile(trainPath);
        requireArffFile(testPath);
        if (Files.isSameFile(trainPath, testPath)) {
            throw new IOException("Train and Test must be different files: " + trainPath + " and " + testPath);
        }
        Instances train = readArff(inputs, trainPath);
        Instances test = readArff(inputs, testPath);
        int positive = ModelPersistence.requireReadmissionClass(train);
        ArffFiles.requireSameHeader(train, test, testPath.toString());
        requireKnownClass(train, trainPath);
        requireKnownClass(test, testPath);
        for (int index = 0; index < test.numInstances(); index++) {
            if (test.instance(index).weight() != 1.0) {
                throw new IllegalArgumentException("Test rows must have weight 1 for patient-level evaluation. "
                        + "Found weight " + test.instance(index).weight() + " at row " + (index + 1) + " in " + testPath);
            }
        }
        inputs.requireSeparateOutputs(
                Set.of(model, ModelPersistence.metadataPath(model), predictionsPath));

        long start = System.nanoTime();
        var fitted = Trainer.trainWithData(candidate, train);
        long built = System.nanoTime();
        var predictions = Metrics.predict(fitted.classifier(), test);
        long tested = System.nanoTime();
        var table = predictionTable();
        for (int index = 0; index < test.numInstances(); index++) {
            var prediction = (NominalPrediction) predictions.predictions().get(index);
            addPrediction(table, index, prediction.distribution()[positive], settings.threshold());
        }
        var explorerEvaluation = Metrics.forExplorer(fitted.trainingData(), test, predictions);
        var score = Metrics.score(predictions, positive, settings.threshold());
        int[] matrix = Metrics.confusion(predictions, positive, settings.threshold());
        var artifacts = new LinkedHashMap<Path, byte[]>();
        artifacts.put(predictionsPath, csvBytes(table));
        artifacts.putAll(ModelPersistence.artifacts(model, fitted.classifier(), train, settings,
                "supplied_train", inputs.checksums().get(trainPath.toString())));
        inputs.verifyUnchanged();
        ArtifactBundle.writeFiles(artifacts, options.containsKey("overwrite"));

        ExplorerConsole.printEvaluation(out, fitted.classifier(), explorerEvaluation,
                Duration.ofNanos(built - start), Duration.ofNanos(tested - built));
        out.printf(Locale.ROOT, """
                Evaluation at readmitted threshold %.6f
                Accuracy %.6f, Precision %.6f, Recall %.6f, F1 %.6f
                ROC-AUC %.6f, PR-AUC %.6f, Brier %.6f
                TP %d, FP %d, FN %d, TN %d
                Saved model: %s
                Predictions: %s
                """, settings.threshold(), score.accuracy(), score.prec(), score.rec(), score.f1(),
                score.roc(), score.pr(), score.brier(), matrix[0], matrix[1], matrix[2], matrix[3],
                model, predictionsPath);
    }

    private static void predict(Map<String, String> options, PrintStream out) throws Exception {
        var inputs = new InputFiles(Path.of("."));
        Path destination = path(options, "output");
        Path model = path(options, "model");
        Path dataPath = path(options, "input");
        var fit = ModelPersistence.load(model, inputs);
        requireArffFile(dataPath);
        Instances data = readArff(inputs, dataPath);
        ArffFiles.requireSameHeader(fit.header(), data, dataPath.toString());
        inputs.requireSeparateOutputs(Set.of(destination));
        int positive = ModelPersistence.requireReadmissionClass(data);
        var table = predictionTable();
        for (int index = 0; index < data.numInstances(); index++) {
            Instance row = (Instance) data.instance(index).copy();
            row.setDataset(data);
            row.setClassMissing();
            double probability = fit.classifier().distributionForInstance(row)[positive];
            addPrediction(table, index, probability, fit.settings().threshold());
        }
        inputs.verifyUnchanged();
        ArtifactBundle.writeFiles(Map.of(destination, csvBytes(table)), options.containsKey("overwrite"));
        out.printf("Predicted %d rows: %s%n", data.numInstances(), destination);
    }

    private static void requireArffFile(Path path) throws IOException {
        if (!Files.isRegularFile(path)) {
            throw new IOException("ARFF file does not exist or is not a regular file: " + path);
        }
    }

    private static Instances readArff(InputFiles inputs, Path path) throws IOException {
        return ArffFiles.readClassified(new StringReader(InputFiles.text(inputs.read(path.toString()))), path.toString());
    }

    private static void requireKnownClass(Instances data, Path path) {
        if (data.numInstances() == 0) {
            throw new IllegalArgumentException("ARFF has no data rows: " + path);
        }
        for (int index = 0; index < data.numInstances(); index++) {
            if (data.instance(index).classIsMissing()) {
                throw new IllegalArgumentException("Missing class at row " + (index + 1) + " in " + path);
            }
        }
    }

    private static ProfileTable predictionTable() {
        return new ProfileTable("row", "readmitted_probability", "predicted_class");
    }

    private static void addPrediction(ProfileTable table, int index, double probability, double threshold) {
        if (!Double.isFinite(probability) || probability < 0 || probability > 1) {
            throw new IllegalArgumentException("Invalid readmitted probability at row " + (index + 1));
        }
        String label = Metrics.predictsPositive(probability, threshold)
                ? ReadmissionTarget.POSITIVE : ReadmissionTarget.NEGATIVE;
        table.add(index + 1, probability, label);
    }

    private static byte[] csvBytes(ProfileTable table) throws IOException {
        return table.csv().toCsv().getBytes(StandardCharsets.UTF_8);
    }

    private static Path path(Map<String, String> options, String name) {
        return Path.of(options.get(name)).toAbsolutePath().normalize();
    }

    private static double parseThreshold(String text) {
        try {
            return Double.parseDouble(text);
        } catch (NumberFormatException error) {
            throw new IllegalArgumentException("Invalid numeric threshold: " + text, error);
        }
    }

    private static Map<String, String> options(String[] args, String... required) {
        Set<String> allowed = Set.of(required);
        var options = new HashMap<String, String>();
        for (int index = 1; index < args.length; index++) {
            String argument = args[index];
            if (!argument.startsWith("--")) {
                throw new IllegalArgumentException("Expected an option, found: " + argument);
            }
            String key = argument.substring(2);
            String value;
            if ("overwrite".equals(key)) {
                value = "true";
            } else {
                if (!allowed.contains(key) || index + 1 == args.length || args[index + 1].startsWith("--")
                        || args[index + 1].isBlank()) {
                    throw new IllegalArgumentException("Unknown option or missing value: " + argument);
                }
                value = args[++index];
            }
            if (options.putIfAbsent(key, value) != null) {
                throw new IllegalArgumentException("Duplicate option: " + argument);
            }
        }
        for (String name : required) {
            if (!options.containsKey(name)) {
                throw new IllegalArgumentException("Missing required option: --" + name);
            }
        }
        return options;
    }
}
