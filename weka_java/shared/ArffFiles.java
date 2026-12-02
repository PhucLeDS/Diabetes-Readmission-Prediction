package shared;

import java.io.IOException;
import java.io.Reader;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import weka.core.Instances;
import weka.core.converters.ArffSaver;

/** Reads classified ARFF files and checks that an exported copy preserves its data. */
public final class ArffFiles {
    private ArffFiles() {}

    public static Instances readClassified(Path path) throws IOException {
        try (var reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            return readClassified(reader, path.toString());
        }
    }

    public static Instances readClassified(Reader reader, String source) throws IOException {
        Instances data = new Instances(reader);
        if (data.numAttributes() == 0) {
            throw new IOException("ARFF has no attributes: " + source);
        }
        data.setClassIndex(data.numAttributes() - 1);
        return data;
    }

    public static byte[] encodeVerified(Instances data, Path destination) throws IOException {
        String text = data.toString() + "\n";
        verifyRoundTrip(data, readClassified(new StringReader(text), destination.toString()), destination);
        return text.getBytes(StandardCharsets.UTF_8);
    }

    public static void requireSameHeader(Instances fitting, Instances transformed, String name) {
        String mismatch = fitting.equalHeadersMsg(transformed);
        if (mismatch != null) {
            throw new IllegalArgumentException(name + " header differs from fitting data: " + mismatch);
        }
    }

    public static void writeVerified(Path path, Instances data) throws IOException {
        Path directory = path.toAbsolutePath().getParent();
        Files.createDirectories(directory);
        Path staged = Files.createTempFile(directory, ".verified-", ".arff");
        try {
            ArffSaver saver = new ArffSaver();
            saver.setInstances(data);
            saver.setFile(staged.toFile());
            saver.writeBatch();
            verifyRoundTrip(data, readClassified(staged), path);
            Files.move(staged, path, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(staged);
        }
    }

    private static void verifyRoundTrip(Instances data, Instances actual, Path path) throws IOException {
        if (!data.relationName().equals(actual.relationName())) {
            throw new IOException("ARFF round trip changed the relation: " + path);
        }
        requireSameHeader(data, actual, path.toString());
        if (data.numInstances() != actual.numInstances()) {
            throw new IOException("ARFF round trip changed the row count: " + path);
        }
        for (int row = 0; row < data.numInstances(); row++) {
            var expected = data.instance(row);
            var restored = actual.instance(row);
            if (expected.weight() != restored.weight()
                    || !Arrays.equals(expected.toDoubleArray(), restored.toDoubleArray())) {
                throw new IOException("ARFF round trip changed row " + (row + 1) + ": " + path);
            }
        }
    }
}
