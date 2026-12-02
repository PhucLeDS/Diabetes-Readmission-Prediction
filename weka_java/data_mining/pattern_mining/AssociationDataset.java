package pattern_mining;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Locale;

import discretization.DiscretizationHandoff;
import shared.InputFiles;
import shared.ReadmissionTarget;
import weka.core.Attribute;
import weka.core.Instances;

public record AssociationDataset(
        Instances train,
        Instances validation
) {
    public static final Path DEFAULT_DIRECTORY = Path.of("data", "weka", "discretized");

    public static AssociationDataset load(Path directory) throws IOException {
        var inputs = new InputFiles(Path.of("."));
        var split = DiscretizationHandoff.load(directory, AssociationSettings.DEFAULT_BIN_MAPPING.getParent(), inputs);
        var dataset = fromVerified(split, directory, inputs);
        inputs.verifyUnchanged();
        return dataset;
    }

    static AssociationDataset load(AssociationSettings settings) throws IOException {
        return AssociationReportFiles.load(settings).dataset();
    }

    static AssociationDataset fromVerified(DiscretizationHandoff.Development split, Path directory, InputFiles inputs)
            throws IOException {
        var target = ReadmissionTarget.parse(inputs.read(ReadmissionTarget.CONFIG_PATH));
        validateSplit(split.train(), directory.resolve("train.arff"), target);
        validateSplit(split.validation(), directory.resolve("validation.arff"), target);
        return new AssociationDataset(split.train(), split.validation());
    }

    private static void validateSplit(Instances data, Path file, ReadmissionTarget mapping) throws IOException {

        Attribute target = data.attribute(ReadmissionTarget.COLUMN);
        if (target == null || target.index() != data.numAttributes() - 1) {
            throw new IOException("Expected 'class' as the last column in " + file);
        }
        if (!target.isNominal() || target.numValues() != mapping.classValues().size()
                || mapping.classValues().stream().anyMatch(label -> target.indexOfValue(label) < 0)) {
            throw new IOException("Expected class values " + mapping.classValues() + " in " + file);
        }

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
                "[LOAD OK] Train=%d | Validation=%d | Predictors=%d | %.3f s%n",
                train.numInstances(), dataset.validation().numInstances(),
                train.numAttributes() - 1,
                (System.nanoTime() - start) / 1e9);

        System.out.printf(Locale.ROOT, "Train readmitted baseline: %d/%d = %.2f%%%n",
                positiveCount, train.numInstances(),
                100.0 * positiveCount / train.numInstances());
    }
}