package pattern_mining;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

import shared.ReadmissionTarget;
import weka.core.Attribute;
import weka.core.Instances;

public record AssociationDataset(
        Instances train,
        Instances validation,
        Instances test
) {
    public static final Path DEFAULT_DIRECTORY = Path.of("data", "weka", "discretized");

    public static AssociationDataset load(Path directory) throws IOException {
        Path root = directory.toAbsolutePath().normalize();

        ReadmissionTarget target = ReadmissionTarget.load();
        Instances train = readSplit(root.resolve("train.arff"), target);
        Instances validation = readSplit(root.resolve("validation.arff"), target);
        Instances test = readSplit(root.resolve("test.arff"), target);

        requireSameHeader(train, validation, "Validation");
        requireSameHeader(train, test, "Test");

        return new AssociationDataset(train, validation, test);
    }

    private static Instances readSplit(Path file, ReadmissionTarget mapping) throws IOException {
        if (!Files.isRegularFile(file)) {
            throw new IOException("ARFF file not found: " + file);
        }

        Instances data;
        try (var reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            data = new Instances(reader);
        } catch (IOException ex) {
            throw new IOException("Could not read ARFF: " + file, ex);
        }

        if (data.numInstances() == 0) {
            throw new IOException("ARFF has no records: " + file);
        }

        Attribute target = data.attribute(ReadmissionTarget.COLUMN);
        if (target == null || target.index() != data.numAttributes() - 1) {
            throw new IOException("Expected 'class' as the last column in " + file);
        }
        if (!target.isNominal() || target.numValues() != mapping.classValues().size()
                || mapping.classValues().stream().anyMatch(label -> target.indexOfValue(label) < 0)) {
            throw new IOException("Expected class values " + mapping.classValues() + " in " + file);
        }

        data.setClassIndex(target.index());

        for (int column = 0; column < data.classIndex(); column++) {
            Attribute predictor = data.attribute(column);
            if (!predictor.isNominal()) {
                throw new IOException(
                        "Expected nominal discretized predictor '" + predictor.name() + "' in " + file);
            }
        }

        for (int row = 0; row < data.numInstances(); row++) {
            if (data.instance(row).isMissing(data.classIndex())) {
                throw new IOException(
                        "Missing class at record " + (row + 1) + " in " + file);
            }
        }

        return data;
    }

    private static void requireSameHeader(Instances train, Instances split, String name)
            throws IOException {
        String mismatch = train.equalHeadersMsg(split);
        if (mismatch != null) {
            throw new IOException(name + " schema differs from Train: " + mismatch);
        }
    }

    public static void main(String[] args) throws IOException {
        if (args.length > 1) {
            throw new IllegalArgumentException("Usage: AssociationDataset [arff-directory]");
        }

        Path directory = args.length == 0 ? DEFAULT_DIRECTORY : Path.of(args[0]);
        System.out.println("Reading discretized datasets from " + directory.toAbsolutePath().normalize());

        long start = System.nanoTime();
        AssociationDataset dataset = load(directory);
        Instances train = dataset.train();
        int positiveIndex = train.classAttribute().indexOfValue(ReadmissionTarget.POSITIVE);
        int positiveCount = 0;

        for (int row = 0; row < train.numInstances(); row++) {
            if (train.instance(row).value(train.classIndex()) == positiveIndex) {
                positiveCount++;
            }
        }

        System.out.printf(Locale.ROOT,
                "[LOAD OK] Train=%d | Validation=%d | Test=%d | Predictors=%d | %.3f s%n",
                train.numInstances(), dataset.validation().numInstances(),
                dataset.test().numInstances(), train.numAttributes() - 1,
                (System.nanoTime() - start) / 1e9);

        System.out.printf(Locale.ROOT, "Train readmitted baseline: %d/%d = %.2f%%%n",
                positiveCount, train.numInstances(),
                100.0 * positiveCount / train.numInstances());
    }
}