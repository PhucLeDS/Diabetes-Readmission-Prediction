package Association;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

import weka.core.Attribute;
import weka.core.Instances;

public record AssociationDataset(
        Instances train,
        Instances validation,
        Instances test
) {
    public static final Path DEFAULT_DIRECTORY = Path.of("data", "weka", "d12");
    public static final String READMITTED = "readmitted";
    public static final String NOT_READMITTED = "not_readmitted";

    public static AssociationDataset load(Path directory) throws IOException {
        Path root = directory.toAbsolutePath().normalize();

        Instances train = readSplit(root.resolve("train.arff"));
        Instances validation = readSplit(root.resolve("validation.arff"));
        Instances test = readSplit(root.resolve("test.arff"));

        requireSameHeader(train, validation, "Validation");
        requireSameHeader(train, test, "Test");

        return new AssociationDataset(train, validation, test);
    }

    private static Instances readSplit(Path file) throws IOException {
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

        Attribute target = data.attribute("class");
        if (target == null || target.index() != data.numAttributes() - 1) {
            throw new IOException("Expected 'class' as the last column in " + file);
        }
        if (!target.isNominal() || target.numValues() != 2
                || target.indexOfValue(READMITTED) < 0
                || target.indexOfValue(NOT_READMITTED) < 0) {
            throw new IOException(
                    "Expected class labels readmitted and not_readmitted in " + file);
        }

        data.setClassIndex(target.index());

        for (int column = 0; column < data.classIndex(); column++) {
            Attribute predictor = data.attribute(column);
            if (!predictor.isNominal()) {
                throw new IOException(
                        "Expected nominal D12 predictor '" + predictor.name() + "' in " + file);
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
        System.out.println("Reading D12 from " + directory.toAbsolutePath().normalize());

        long start = System.nanoTime();
        AssociationDataset dataset = load(directory);
        Instances train = dataset.train();
        int positiveIndex = train.classAttribute().indexOfValue(READMITTED);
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