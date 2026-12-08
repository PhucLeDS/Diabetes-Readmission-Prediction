package model;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import data_mining.FinalDatasetExport;
import shared.ArffFiles;
import shared.ReadmissionTarget;
import weka.core.Instances;

/** Loads the manifest-verified Development and Final ARFF pairs separately. */
public final class DataLoader {

    /** The four baseline ARFFs used by standalone examples and synthetic checks. */
    public record Data(String name, Instances train, Instances val, Instances trainVal, Instances test, int pos) {
        /** The positive class label, e.g. "readmitted". */
        public String positive() { return train.classAttribute().value(pos); }
    }

    public record Development(Instances train, Instances val, int pos, String manifestSha256) {}
    public record FinalPair(Instances trainVal, Instances test, int pos, String manifestSha256) {}

    /** Keeps the verified input checksums available until the exported models are published. */
    public static final class FinalRelease {
        private final DatasetRelease release;
        private final FinalPair data;

        private FinalRelease(DatasetRelease release, FinalPair data) {
            this.release = release;
            this.data = data;
        }

        public FinalPair data() { return data; }
        public ValidationLock.Verified validation() { return release.validation(); }
        public String trainSha256() { return release.arffSha256("train_validation"); }

        public void verifyBeforePublishing(Iterable<Path> destinations) throws IOException {
            release.verifyBeforePublishing(destinations);
        }
    }

    private DataLoader() {}

    public static Development loadDevelopment(Path projectRoot) throws IOException {
        var release = new DatasetRelease(projectRoot, FinalDatasetExport.DEVELOPMENT_MANIFEST, "development");
        Instances train = release.load("train", "train", "train");
        Instances validation = release.load("validation", "validation", "train");
        ArffFiles.requireSameHeader(train, validation, "Validation");
        release.verifyUnchanged();
        return new Development(train, validation, positiveIndex(train), release.manifestSha256());
    }

    public static FinalPair loadFinal(Path projectRoot) throws IOException {
        var verified = loadFinalRelease(projectRoot);
        verified.release.verifyUnchanged();
        return verified.data();
    }

    public static FinalRelease loadFinalRelease(Path projectRoot) throws IOException {
        var release = new DatasetRelease(projectRoot, FinalDatasetExport.FINAL_MANIFEST, "final");
        Instances trainVal = release.load("train_validation", "train_validation", "train_validation");
        Instances test = release.load("test_for_train_validation", "test", "train_validation");
        ArffFiles.requireSameHeader(trainVal, test, "Final Test");
        return new FinalRelease(release, new FinalPair(trainVal, test, positiveIndex(trainVal),
                release.manifestSha256()));
    }

    /** Loads Test prepared for the Train fit. Use it only with the Development header. */
    public static Instances loadTrainScopedTest(Path projectRoot, Development development) throws IOException {
        var release = new DatasetRelease(projectRoot, FinalDatasetExport.FINAL_MANIFEST, "final");
        if (!release.developmentSha256().equals(development.manifestSha256())) {
            throw new IOException("Train-scoped Test does not belong to this Development release.");
        }
        Instances test = release.load("test", "test", "train");
        ArffFiles.requireSameHeader(development.train(), test, "Train-scoped Test");
        release.verifyUnchanged();
        return test;
    }

    private static int positiveIndex(Instances data) {
        return data.classAttribute().indexOfValue(ReadmissionTarget.POSITIVE);
    }

    /**
     * Load the four ARFF files from `dir`, use the last column as the class, and fail early if a
     * pair does not share one header, train_validation is not train + validation, or the positive
     * label is missing.
     */
    public static Data load(Path dir, String positive) throws Exception {
        Instances train = read(dir, "train");
        Instances val = read(dir, "validation");
        Instances trainVal = read(dir, "train_validation");
        Instances test = read(dir, "test_for_train_validation");
        ArffFiles.requireSameHeader(train, val, "validation");
        ArffFiles.requireSameHeader(trainVal, test, "test_for_train_validation");
        if (trainVal.numInstances() != train.numInstances() + val.numInstances()) {
            throw new IllegalArgumentException("train_validation has " + trainVal.numInstances() + " rows, expected train + validation = "
                    + (train.numInstances() + val.numInstances()));
        }
        int pos = train.classAttribute().indexOfValue(positive);
        if (pos < 0) throw new IllegalArgumentException("class has no value '" + positive + "': " + train.classAttribute());
        if (trainVal.classAttribute().indexOfValue(positive) != pos) {
            throw new IllegalArgumentException("'" + positive + "' has a different class index in train_validation");
        }
        return new Data(dir.toAbsolutePath().normalize().getFileName().toString(), train, val, trainVal, test, pos);
    }

    /** Read one file, e.g. data/weka/train.arff, with the last column as the class. */
    private static Instances read(Path dir, String split) throws Exception {
        Path file = dir.resolve(split + ".arff");
        if (!Files.exists(file)) {
            throw new IOException("missing " + file + " (run notebooks/02_split_export.ipynb to create it)");
        }
        return ArffFiles.readClassified(file);
    }
}
