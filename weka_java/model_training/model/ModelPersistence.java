package model;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.Serializable;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import shared.InputFiles;
import shared.ReadmissionTarget;
import weka.classifiers.Classifier;
import weka.core.Instances;
import weka.core.SerializationHelper;
import weka.core.Version;

/** Encodes and loads Weka classifier bundles produced by this project. */
public final class ModelPersistence {
    private static final int FORMAT_VERSION = 2;
    private static final Gson JSON = new GsonBuilder().setPrettyPrinting().create();

    public record Settings(String algorithm, String parameters, double threshold) implements Serializable {
        private static final long serialVersionUID = 1L;

        public Settings {
            if (!Double.isFinite(threshold) || threshold < 0 || threshold > 1) {
                throw new IllegalArgumentException("Threshold must be a finite number from 0 to 1.");
            }
        }
    }

    public record Loaded(Classifier classifier, Instances header, Settings settings) {}

    public record ReleaseEvidence(String validationLockSha256, String finalManifestSha256) {}

    private record Metadata(int formatVersion, Settings settings, String positiveClass, String classAttribute,
                            String fitScope, String wekaVersion, String javaVersion,
                            String trainSha256, String modelSha256, ReleaseEvidence release) {}

    private ModelPersistence() {}

    public static String modelFileName(String algorithm) {
        return switch (algorithm) {
            case "J48" -> "DECISIONTREE.model";
            case "RandomForest" -> "RANDOMFOREST.model";
            case "NaiveBayes" -> "NAIVEBAYES.model";
            case "Logistic" -> "LOGISTIC.model";
            case "LogitBoost" -> "LOGITBOOST.model";
            default -> throw new IllegalArgumentException("Unknown model family: " + algorithm);
        };
    }

    public static Path metadataPath(Path model) {
        String name = model.getFileName().toString();
        if (!name.endsWith(".model") || name.equals(".model")) {
            throw new IllegalArgumentException("Expected a .model file: " + model);
        }
        return model.resolveSibling(name.substring(0, name.length() - ".model".length()) + ".json");
    }

    /** The metadata is ordered last so a partial publication can be detected at load time. */
    public static Map<Path, byte[]> artifacts(Path model, Classifier classifier, Instances training,
                                               Settings settings, String fitScope, String trainSha256)
            throws Exception {
        return artifacts(model, classifier, training, settings, fitScope, trainSha256, null);
    }

    public static Map<Path, byte[]> artifacts(Path model, Classifier classifier, Instances training,
                                               Settings settings, String fitScope, String trainSha256,
                                               ReleaseEvidence release) throws Exception {
        requireReadmissionClass(training);
        var output = new ByteArrayOutputStream();
        SerializationHelper.writeAll(output, new Object[]{classifier, new Instances(training, 0), settings});
        byte[] binary = output.toByteArray();
        var metadata = new Metadata(FORMAT_VERSION, settings, ReadmissionTarget.POSITIVE,
                ReadmissionTarget.COLUMN, fitScope, Version.VERSION, Runtime.version().toString(),
                trainSha256, InputFiles.sha256(binary), release);
        var artifacts = new LinkedHashMap<Path, byte[]>();
        artifacts.put(model, binary);
        artifacts.put(metadataPath(model), (JSON.toJson(metadata) + "\n").getBytes(StandardCharsets.UTF_8));
        return artifacts;
    }

    public static Loaded load(Path model, InputFiles inputs) throws Exception {
        return decode(model, inputs.read(model.toString()), inputs.read(metadataPath(model).toString()));
    }

    /** Reads the same binary and metadata format from disk or before publication. */
    public static Loaded decode(Path model, byte[] binary, byte[] metadataBytes) throws Exception {
        Path sidecar = metadataPath(model);
        Metadata metadata;
        try {
            var json = InputFiles.json(metadataBytes);
            var settings = json.getAsJsonObject("settings");
            if (settings == null || !settings.has("threshold") || settings.get("threshold").isJsonNull()) {
                throw new IOException("Missing decision threshold in model metadata: " + sidecar);
            }
            metadata = JSON.fromJson(json, Metadata.class);
        } catch (JsonParseException | IllegalStateException error) {
            throw new IOException("Invalid model metadata: " + sidecar, error);
        }
        if (metadata != null && metadata.formatVersion() == 1) {
            throw new IOException("Model bundle version 1 does not bind the decision settings to the binary. "
                    + "Re-export the locked model or rerun train-evaluate: " + sidecar);
        }
        if (metadata == null || metadata.formatVersion() != FORMAT_VERSION
                || !Version.VERSION.equals(metadata.wekaVersion())
                || !ReadmissionTarget.POSITIVE.equals(metadata.positiveClass())
                || !ReadmissionTarget.COLUMN.equals(metadata.classAttribute())
                || metadata.settings() == null) {
            throw new IOException("Unsupported model metadata: " + sidecar);
        }
        if (!InputFiles.sha256(binary).equals(metadata.modelSha256())) {
            throw new IOException("Model binary checksum mismatch: " + model);
        }
        // Weka models use Java serialization. Load bundles from a trusted source.
        Object[] payload = SerializationHelper.readAll(new ByteArrayInputStream(binary));
        if (payload.length != 3 || !(payload[0] instanceof Classifier classifier)
                || !(payload[1] instanceof Instances header) || header.numInstances() != 0
                || !(payload[2] instanceof Settings settings)) {
            throw new IOException("Expected a fitted classifier, an empty header and decision settings in: " + model);
        }
        if (!settings.equals(metadata.settings())) {
            throw new IOException("Decision settings differ between the model binary and metadata: " + sidecar);
        }
        if (settings.algorithm() == null || Trainer.find(settings.algorithm(), settings.parameters()).isEmpty()) {
            throw new IOException("Unsupported decision settings in: " + model);
        }
        requireReadmissionClass(header);
        return new Loaded(classifier, header, settings);
    }

    /** Validates the binary class contract and returns the index of readmitted. */
    public static int requireReadmissionClass(Instances data) {
        if (data.numAttributes() < 2 || data.classIndex() != data.numAttributes() - 1
                || !ReadmissionTarget.COLUMN.equals(data.classAttribute().name())
                || !data.classAttribute().isNominal() || data.classAttribute().numValues() != 2
                || data.classAttribute().indexOfValue(ReadmissionTarget.NEGATIVE) < 0
                || data.classAttribute().indexOfValue(ReadmissionTarget.POSITIVE) < 0) {
            throw new IllegalArgumentException("Expected a final nominal class with not_readmitted and readmitted: "
                    + data.relationName());
        }
        return data.classAttribute().indexOfValue(ReadmissionTarget.POSITIVE);
    }
}
