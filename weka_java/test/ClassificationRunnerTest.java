package benchmarking;

import com.google.gson.JsonObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import model.ModelPersistence;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import shared.CsvTable;
import shared.InputFiles;
import weka.classifiers.meta.FilteredClassifier;

import static org.junit.jupiter.api.Assertions.*;

class ClassificationRunnerTest {
    private static final String HEADER = """
            @relation supplied_readmission
            @attribute count numeric
            @attribute ward {a,b}
            @attribute class {not_readmitted,readmitted}
            @data
            """;

    @TempDir Path root;

    @Test
    void readsAllPathCombinationsFromSeparateFoldersWithSpaces() throws Exception {
        Path train = training();
        Path test = testing("0,a,not_readmitted\n10,b,readmitted\n");
        Path relativeTrain = root.relativize(train);
        Path relativeTest = root.relativize(test);
        Path[][] pairs = {{train, test}, {relativeTrain, relativeTest},
                {train, relativeTest}, {relativeTrain, test}};
        Path reference = null;
        for (int i = 0; i < pairs.length; i++) {
            Path output = root.resolve("export " + i);
            String console = cli("train-evaluate", "--train", pairs[i][0].toString(), "--test", pairs[i][1].toString(),
                    "--algorithm", "J48", "--setting", "minNumObj=50;laplace", "--threshold", "0.5",
                    "--out-dir", root.relativize(output).toString());
            assertTrue(console.contains("Evaluation at readmitted threshold 0.500000"));
            assertTrue(Files.isRegularFile(output.resolve("DECISIONTREE.model")));
            assertTrue(Files.isRegularFile(output.resolve("DECISIONTREE.json")));
            Path predictions = output.resolve("DECISIONTREE-predictions.csv");
            if (reference != null) {
                assertEquals(-1, Files.mismatch(reference, predictions));
            }
            reference = predictions;
        }
    }

    @Test
    void savesFittedLogisticFiltersAndPredictsTheSameRowsWithoutClasses() throws Exception {
        Path output = root.resolve("model files");
        String labeled = "?,a,not_readmitted\n10,?,readmitted\n";
        fit(training(), testing(labeled), output, "Logistic", "ridge=1.0E-8", "0.515");
        Path model = output.resolve("LOGISTIC.model");
        var loaded = ModelPersistence.load(model, new InputFiles(root));
        assertInstanceOf(FilteredClassifier.class, loaded.classifier());
        assertEquals(0, loaded.header().numInstances());
        Path unlabeled = write("unlabeled.arff", HEADER + "?,a,?\n10,?,?\n");
        Path predictions = output.resolve("reloaded.csv");
        predict(model, unlabeled, predictions);
        assertEquals(-1, Files.mismatch(output.resolve("LOGISTIC-predictions.csv"), predictions));
    }

    @Test
    void assignsPositiveAtAnExactThresholdBeforeAndAfterReload() throws Exception {
        Path output = root.resolve("models");
        Path test = testing("5,a,not_readmitted\n5,b,readmitted\n");
        String console = fit(training(), test, output, "J48", "minNumObj=50;laplace", "0.5");
        assertTrue(console.contains("TP 1, FP 1, FN 0, TN 0"));
        Path reloaded = output.resolve("reloaded.csv");
        predict(output.resolve("DECISIONTREE.model"), test, reloaded);
        var rows = CsvTable.parse(Files.readString(reloaded), reloaded.toString()).rows();
        assertEquals(List.of("1", "0.5", "readmitted"), rows.getFirst());
        assertEquals(-1, Files.mismatch(output.resolve("DECISIONTREE-predictions.csv"), reloaded));
    }

    @Test
    void rejectsMissingFilesAndIncompatibleOrUnlabeledTestBeforePublishing() throws Exception {
        Path train = training();
        Path output = root.resolve("models");
        var absent = assertThrows(IOException.class,
                () -> fit(train, root.resolve("missing.arff"), output, "J48", "minNumObj=50;laplace", "0.5"));
        assertTrue(absent.getMessage().contains("missing.arff"));
        Path wrongHeader = write("different.arff", HEADER.replace("{a,b}", "{b,a}") + "0,a,not_readmitted\n");
        var schema = assertThrows(IllegalArgumentException.class,
                () -> fit(train, wrongHeader, output, "J48", "minNumObj=50;laplace", "0.5"));
        assertTrue(schema.getMessage().contains("header differs"));
        Path noClass = testing("0,a,?\n");
        var label = assertThrows(IllegalArgumentException.class,
                () -> fit(train, noClass, output, "J48", "minNumObj=50;laplace", "0.5"));
        assertTrue(label.getMessage().contains("Missing class at row 1"));
        assertFalse(Files.exists(output));
    }

    @Test
    void rejectsAlteredBinaryAndRefusesToOverwriteInputs() throws Exception {
        Path output = root.resolve("models");
        Path test = testing("0,a,not_readmitted\n10,b,readmitted\n");
        fit(training(), test, output, "J48", "minNumObj=50;laplace", "0.5");
        Path model = output.resolve("DECISIONTREE.model");
        var overlap = assertThrows(IOException.class, () -> predict(model, test, model, "--overwrite"));
        assertTrue(overlap.getMessage().contains("Output overlaps"));
        Path existing = write("existing.csv", "keep me\n");
        var conflict = assertThrows(IOException.class, () -> predict(model, test, existing));
        assertTrue(conflict.getMessage().contains("Existing output differs"));
        assertEquals("keep me\n", Files.readString(existing));
        Files.writeString(model, "modified", StandardOpenOption.APPEND);
        Path destination = output.resolve("reloaded.csv");
        var checksum = assertThrows(IOException.class, () -> predict(model, test, destination));
        assertTrue(checksum.getMessage().contains("Model binary checksum mismatch"));
        assertFalse(Files.exists(destination));
    }

    @Test
    void rejectsRelativeAndAbsolutePathsToTheSameFile() throws Exception {
        Path train = training();
        Path output = root.resolve("same file");
        var result = cliProcess("train-evaluate", "--train", root.relativize(train).toString(),
                "--test", train.toString(), "--algorithm", "J48", "--setting", "minNumObj=50;laplace",
                "--threshold", "0.5", "--out-dir", output.toString());
        assertEquals(1, result.exitCode(), result.output());
        assertTrue(result.output().contains("Train and Test must be different files"), result.output());
        assertFalse(Files.exists(output));
    }

    @Test
    void rejectsWeightedTestAndAcceptsWeightedTraining() throws Exception {
        Path train = write("weighted train.arff", HEADER
                + "0,a,not_readmitted,{9}\n1,a,not_readmitted\n9,b,readmitted\n10,b,readmitted\n");
        Path weightedTest = testing("0,a,not_readmitted,{9}\n10,b,readmitted\n");
        Path output = root.resolve("models");
        var error = assertThrows(IllegalArgumentException.class,
                () -> fit(train, weightedTest, output, "J48", "minNumObj=50;laplace", "0.5"));
        assertTrue(error.getMessage().contains("Test rows must have weight 1"));
        assertTrue(error.getMessage().contains("at row 1"));
        assertFalse(Files.exists(output));
        Path test = testing("0,a,not_readmitted\n10,b,readmitted\n");
        fit(train, test, output, "J48", "minNumObj=50;laplace", "0.5");
        assertTrue(Files.exists(output.resolve("DECISIONTREE.model")));
    }

    @Test
    void rejectsDecisionSettingsEditedInTheSidecar() throws Exception {
        Path output = root.resolve("models");
        Path test = testing("0,a,not_readmitted\n10,b,readmitted\n");
        fit(training(), test, output, "J48", "minNumObj=50;laplace", "0.5");
        Path model = output.resolve("DECISIONTREE.model");
        Path metadata = ModelPersistence.metadataPath(model);
        JsonObject original = InputFiles.json(Files.readAllBytes(metadata));
        Path predictions = output.resolve("predictions.csv");

        for (String field : List.of("algorithm", "parameters", "threshold")) {
            JsonObject modified = original.deepCopy();
            JsonObject settings = modified.getAsJsonObject("settings");
            switch (field) {
                case "algorithm" -> settings.addProperty(field, "RandomForest");
                case "parameters" -> settings.addProperty(field, "minNumObj=200;laplace");
                case "threshold" -> settings.addProperty(field, 0.0);
                default -> throw new AssertionError(field);
            }
            Files.writeString(metadata, modified.toString());
            var error = assertThrows(IOException.class, () -> predict(model, test, predictions), field);
            assertTrue(error.getMessage().contains("Decision settings differ"), error.getMessage());
            assertFalse(Files.exists(predictions));
        }
    }

    private Path training() throws IOException {
        return write("training data/train.arff", HEADER
                + "0,a,not_readmitted\n1,a,not_readmitted\n?,b,not_readmitted\n"
                + "9,b,readmitted\n10,b,readmitted\n11,?,readmitted\n");
    }

    private Path testing(String rows) throws IOException {
        return write("testing data/test.arff", HEADER + rows);
    }

    private Path write(String name, String contents) throws IOException {
        Path path = root.resolve(name);
        Files.createDirectories(path.getParent());
        Files.writeString(path, contents);
        return path;
    }

    private static String fit(Path train, Path test, Path output, String model, String setting, String threshold)
            throws Exception {
        return run("train-evaluate", "--train", train.toString(), "--test", test.toString(),
                "--algorithm", model, "--setting", setting, "--threshold", threshold, "--out-dir", output.toString());
    }

    private static void predict(Path model, Path test, Path destination, String... flags) throws Exception {
        var args = new ArrayList<>(List.of("predict", "--model", model.toString(),
                "--input", test.toString(), "--output", destination.toString()));
        args.addAll(List.of(flags));
        run(args.toArray(String[]::new));
    }

    private record CliResult(int exitCode, String output) {}

    private String cli(String... args) throws Exception {
        var result = cliProcess(args);
        assertEquals(0, result.exitCode(), result.output());
        return result.output();
    }

    private CliResult cliProcess(String... args) throws Exception {
        Path java = Path.of(System.getProperty("java.home"), "bin", "java");
        if (!Files.isRegularFile(java)) {
            java = java.resolveSibling("java.exe");
        }
        String classPath = System.getProperty("surefire.test.class.path", System.getProperty("java.class.path"));
        var command = new ArrayList<>(List.of(java.toString(), "-cp", classPath,
                ClassificationRunner.class.getName()));
        command.addAll(List.of(args));
        Process process = new ProcessBuilder(command).directory(root.toFile()).redirectErrorStream(true).start();
        String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        return new CliResult(process.waitFor(), output);
    }

    private static String run(String... args) throws Exception {
        var bytes = new ByteArrayOutputStream();
        try (var console = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
            ClassificationRunner.run(args, console);
        }
        return bytes.toString(StandardCharsets.UTF_8);
    }
}
