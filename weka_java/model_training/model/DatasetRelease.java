package model;

import clustering.UtilizationKMeansClusterer;
import com.google.gson.JsonObject;
import data_mining.FinalDatasetExport;
import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import shared.ArffFiles;
import shared.CsvTable;
import shared.InputFiles;
import shared.ReadmissionTarget;
import weka.core.Instances;

/** Verifies the fitting scope, data membership and schema before admitting model input. */
final class DatasetRelease {
    private static final String MEMBERSHIP = "outputs/preparation/split_manifest.csv";
    private static final String PREPARATION = "config/preparation.json";
    private static final String SCHEMAS = "data/processed/readmission_final/";
    private static final String ARFFS = "data/weka/readmission_final/";
    private static final List<String> PARTITIONS = List.of("train", "validation", "test");
    private static final List<String> FLAGS = List.of("rule_01", "rule_02", "rule_03", "rule_04", "rule_05");
    private static final List<String> CLUSTERS = List.of("c0", "c1", "c2", "c3", "c4");

    private final InputFiles files;
    private final JsonObject manifest;
    private final String digest;
    private final String developmentDigest;
    private final List<String> expectedNames;
    private final Map<String, List<List<String>>> members = new LinkedHashMap<>();
    private final ReadmissionTarget target;

    DatasetRelease(Path root, String manifestPath, String stage) throws IOException {
        files = new InputFiles(root);
        byte[] bytes = files.read(manifestPath);
        digest = InputFiles.sha256(bytes);
        manifest = InputFiles.json(bytes);
        boolean finalStage = stage.equals("final");
        var expectedSplits = new HashSet<>(List.of("train", "validation"));
        if (finalStage) {
            expectedSplits.addAll(List.of("train_validation", "test", "test_for_train_validation"));
        }
        if (manifest.get("manifest_version").getAsInt() != 1
                || !"readmission_final".equals(manifest.get("dataset").getAsString())
                || !stage.equals(manifest.get("stage").getAsString())
                || !"any_readmission".equals(manifest.get("task_definition").getAsString())
                || !ReadmissionTarget.POSITIVE.equals(manifest.get("positive_class").getAsString())
                || !ReadmissionTarget.COLUMN.equals(manifest.get("class_column").getAsString())
                || !MEMBERSHIP.equals(manifest.get("preparation_membership").getAsString())
                || !strings(manifest, "train_validation_order").equals(List.of("train", "validation"))
                || !expectedSplits.equals(manifest.getAsJsonObject("splits").keySet())) {
            throw new IOException("Unexpected readmission dataset manifest: " + manifestPath);
        }
        developmentDigest = finalStage ? checkModelSelection() : digest;
        target = ReadmissionTarget.parse(readInput(ReadmissionTarget.CONFIG_PATH));
        var configuration = InputFiles.json(readInput(PREPARATION));
        var predictors = strings(configuration.getAsJsonObject("feature_selection"), "predictors");
        var columns = new ArrayList<>(predictors);
        columns.addAll(FLAGS);
        columns.add("cluster_k5");
        columns.add(ReadmissionTarget.COLUMN);
        if (predictors.size() != 32 || new HashSet<>(columns).size() != 39) {
            throw new IOException("Expected 32 original predictors and six added features.");
        }
        expectedNames = List.copyOf(columns);
        loadMembership();
    }

    private String checkModelSelection() throws IOException {
        byte[] development = files.read(FinalDatasetExport.DEVELOPMENT_MANIFEST);
        var dev = InputFiles.json(development);
        byte[] lock = checkedArtifact(manifest.getAsJsonObject("model_selection"), FinalDatasetExport.MODEL_SELECTION);
        String sha = InputFiles.sha256(development);
        if (!sha.equals(manifest.getAsJsonObject("model_selection").get("development_manifest_sha256").getAsString())
                || !sha.equals(InputFiles.json(lock).get("development_manifest_sha256").getAsString())
                || !split("train").equals(dev.getAsJsonObject("splits").getAsJsonObject("train"))
                || !split("validation").equals(dev.getAsJsonObject("splits").getAsJsonObject("validation"))
                || !manifest.getAsJsonObject("schemas").getAsJsonObject("train")
                        .equals(dev.getAsJsonObject("schemas").getAsJsonObject("train"))) {
            throw new IOException("Final release does not match the locked Development release.");
        }
        return sha;
    }

    private byte[] readInput(String path) throws IOException {
        byte[] bytes = files.read(path);
        if (!InputFiles.matchesInputChecksum(path, bytes, manifest.getAsJsonObject("input_sha256").get(path).getAsString())) {
            throw new IOException("Preparation input differs from the release manifest: " + path);
        }
        return bytes;
    }

    private void loadMembership() throws IOException {
        CsvTable membership = CsvTable.parse(InputFiles.text(readInput(MEMBERSHIP)), MEMBERSHIP);
        if (!membership.columns().equals(List.of("encounter_id", "patient_nbr", "split"))) {
            throw new IOException("Unexpected Preparation membership columns.");
        }
        PARTITIONS.forEach(name -> members.put(name, new ArrayList<>()));
        var encountered = new HashSet<String>();
        var patients = new HashSet<String>();
        for (var row : membership.rows()) {
            var split = members.get(row.get(2));
            if (split == null || !encountered.add(row.get(0)) || !patients.add(row.get(1))) {
                throw new IOException("Invalid or duplicated Preparation membership: " + row.getFirst());
            }
            split.add(row);
        }
        var training = new ArrayList<>(members.get("train"));
        training.addAll(members.get("validation"));
        members.put("train_validation", training);
    }

    Instances load(String name, String source, String fitScope) throws IOException {
        JsonObject entry = split(name);
        var membership = new CsvTable(List.of("encounter_id", "patient_nbr", "split"), members.get(source));
        String digest = InputFiles.sha256(membership.toCsv().getBytes(StandardCharsets.UTF_8));
        int rows = membership.rows().size();
        if (rows == 0 || rows != entry.get("rows").getAsInt()
                || !digest.equals(entry.get("membership_sha256").getAsString())
                || !source.equals(entry.get("source_split").getAsString())
                || !fitScope.equals(entry.get("fit_scope").getAsString())) {
            throw new IOException("Split membership or fitting scope differs: " + name);
        }

        String arffPath = ARFFS + name + ".arff";
        byte[] content = checkedArtifact(entry.getAsJsonObject("arff"), arffPath);
        Instances data = ArffFiles.readClassified(new StringReader(InputFiles.text(content)), arffPath);
        var schema = InputFiles.json(checkedArtifact(manifest.getAsJsonObject("schemas").getAsJsonObject(fitScope),
                SCHEMAS + fitScope + "_schema.json"));
        validateSchema(data, schema, fitScope);
        if (data.numInstances() != rows || data.attributeStats(data.classIndex()).missingCount != 0) {
            throw new IOException("Wrong row count or missing class values: " + name);
        }
        validateFlags(data);
        return data;
    }

    private void validateSchema(Instances data, JsonObject schema, String fitScope) throws IOException {
        var fields = schema.getAsJsonArray("columns");
        if (schema.get("schema_version").getAsInt() != 1 || !fitScope.equals(schema.get("fit_scope").getAsString())
                || !ReadmissionTarget.COLUMN.equals(schema.get("class_column").getAsString())
                || data.numAttributes() != expectedNames.size() || fields.size() != expectedNames.size()) {
            throw new IOException("Unexpected model schema for fitting scope " + fitScope);
        }
        for (int i = 0; i < fields.size(); i++) {
            var column = fields.get(i).getAsJsonObject();
            var attribute = data.attribute(i);
            String name = expectedNames.get(i);
            boolean numeric = UtilizationKMeansClusterer.CLUSTER_FEATURES.contains(name) || FLAGS.contains(name);
            if (!name.equals(column.get("name").getAsString()) || !name.equals(attribute.name())
                    || !(numeric ? "numeric" : "nominal").equals(column.get("type").getAsString())
                    || (numeric ? !attribute.isNumeric() : !attribute.isNominal()
                            || !strings(column, "values").equals(Collections.list(attribute.enumerateValues())))) {
                throw new IOException("Model schema mismatch in " + name + " for " + fitScope);
            }
        }
        if (!CLUSTERS.equals(Collections.list(data.attribute("cluster_k5").enumerateValues()))
                || !target.classValues().equals(Collections.list(data.classAttribute().enumerateValues()))) {
            throw new IOException("Unexpected cluster or class domain.");
        }
    }

    private static void validateFlags(Instances data) throws IOException {
        var cluster = data.attribute("cluster_k5");
        var flags = FLAGS.stream().map(data::attribute).toList();
        for (var row : data) {
            if (row.isMissing(cluster)) {
                throw new IOException("Missing cluster assignment.");
            }
            for (var flag : flags) {
                double value = row.value(flag);
                if (value != 0 && value != 1) {
                    throw new IOException("Expected a binary value in " + flag.name());
                }
            }
        }
    }

    private byte[] checkedArtifact(JsonObject entry, String path) throws IOException {
        if (!path.equals(entry.get("path").getAsString())) {
            throw new IOException("Unexpected artifact path in release manifest: " + path);
        }
        byte[] bytes = files.read(path);
        if (!InputFiles.sha256(bytes).equals(entry.get("sha256").getAsString())) {
            throw new IOException("Artifact checksum differs: " + path);
        }
        return bytes;
    }

    private JsonObject split(String name) {
        return manifest.getAsJsonObject("splits").getAsJsonObject(name);
    }

    private static List<String> strings(JsonObject object, String key) {
        return object.getAsJsonArray(key).asList().stream().map(value -> value.getAsString()).toList();
    }

    String manifestSha256() { return digest; }
    String developmentSha256() { return developmentDigest; }
    void verifyUnchanged() throws IOException { files.verifyUnchanged(); }
}
