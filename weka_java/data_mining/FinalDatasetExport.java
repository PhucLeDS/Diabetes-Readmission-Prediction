package data_mining;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import pattern_mining.AssociationApriori;
import pattern_mining.AssociationDataset;
import pattern_mining.AssociationRuleEvaluation;
import pattern_mining.AssociationSettings;
import pattern_mining.SelectedRules;
import shared.ArffFiles;
import shared.ArtifactBundle;
import shared.CsvTable;
import shared.InputFiles;
import shared.ReadmissionTarget;
import weka.core.Instances;
import weka.core.Version;

/** Exports the single model feature set in the Development and Final fitting scopes. */
public final class FinalDatasetExport {
    private static final Gson JSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final String TABLES = "outputs/data_mining/";
    private static final String CSV_DIRECTORY = "data/processed/readmission_final/";
    private static final String ARFF_DIRECTORY = "data/weka/readmission_final/";
    private static final int CLUSTER_SEED = 42;

    public static final String DEVELOPMENT_MANIFEST = TABLES + "readmission_development_manifest.json";
    public static final String FINAL_MANIFEST = TABLES + "final_dataset_manifest.json";
    public static final String MODEL_SELECTION = "outputs/model_training/model_selection.json";

    private FinalDatasetExport() {}

    public static void main(String[] args) throws Exception {
        if (args.length < 1 || args.length > 2 || !List.of("development", "final").contains(args[0])) {
            throw new IllegalArgumentException("Usage: FinalDatasetExport <development|final> [project-root]");
        }
        Path root = args.length == 2 ? Path.of(args[1]) : Path.of(".");
        boolean finalStage = args[0].equals("final");
        Path manifest = export(root.toAbsolutePath().normalize(), finalStage);
        System.out.println("Verified dataset manifest: " + manifest);
    }

    public static Path exportFinal(Path root) throws Exception {
        return export(root.toAbsolutePath().normalize(), true);
    }

    static Path export(Path root, boolean finalStage) throws Exception {
        var control = new InputFiles(root);
        JsonObject lock = finalStage ? verifySelection(control) : null;

        var inputs = new InputFiles(root);
        var preparation = new PreparationSplits(inputs);
        String ruleFile = SelectedRules.CONFIG_PATH.toString().replace('\\', '/');
        byte[] ruleBytes = inputs.read(ruleFile);
        var rules = SelectedRules.load(new StringReader(InputFiles.text(ruleBytes)), ruleFile);
        var train = preparation.load("train", "train", "train");
        var validation = preparation.load("validation", "validation", "train");

        var development = new FinalDatasetBuilder(train.data(), rules, CLUSTER_SEED);
        var developmentTrain = development.build(train.data());
        var developmentValidation = development.build(validation.data());
        var source = new AssociationDataset(developmentTrain.discretized(), developmentValidation.discretized());
        var settings = AssociationSettings.fromArgs(new String[0]);
        var mined = AssociationApriori.mine(source.train(), settings);
        SelectedRules.confirm(rules, AssociationRuleEvaluation.evaluate(mined, source, settings));

        var output = new Release();
        output.addSchema("train", developmentTrain.instances(), development);
        output.addSplit("train", "train", "train", train, developmentTrain);
        output.addSplit("validation", "validation", "train", validation, developmentValidation);

        String manifest = DEVELOPMENT_MANIFEST;
        var metadata = object(
                "manifest_version", 1, "dataset", "readmission_final", "stage", "development",
                "task_definition", "any_readmission", "positive_class", ReadmissionTarget.POSITIVE,
                "class_column", ReadmissionTarget.COLUMN, "cluster_seed_start", CLUSTER_SEED,
                "rules", JSON.fromJson(InputFiles.text(ruleBytes), com.google.gson.JsonArray.class),
                "rule_selection_scope", List.of("train", "validation"),
                "runtime", object("java", System.getProperty("java.version"), "weka", Version.VERSION),
                "preparation_membership", "outputs/preparation/split_manifest.csv",
                "train_validation_order", List.of("train", "validation"),
                "input_sha256", new TreeMap<>(inputs.checksums()),
                "schemas", output.schemas, "fits", output.fits, "splits", output.splits);

        if (finalStage) {
            // Reproduce the exact Development manifest before opening either Test representation.
            var saved = InputFiles.json(control.read(DEVELOPMENT_MANIFEST));
            var reproduced = JSON.toJsonTree(metadata).getAsJsonObject();
            if (!saved.equals(reproduced)) {
                throw new IOException("Development data or fitted features differ from the locked manifest.");
            }
            output.verifyPublished(root);

            var test = preparation.load("test", "test", "train");
            var trainValidation = preparation.load("train_validation", "train_validation", "train_validation");
            var finalTest = preparation.load("test_for_train_validation", "test", "train_validation");
            if (!test.membership().equals(finalTest.membership())) {
                throw new IOException("The two Test representations must have identical membership and order.");
            }

            var refitted = new FinalDatasetBuilder(trainValidation.data(), rules, CLUSTER_SEED);
            var finalTrain = refitted.build(trainValidation.data());
            output.addSchema("train_validation", finalTrain.instances(), refitted);
            output.addSplit("test", "test", "train", test, development.build(test.data()));
            output.addSplit("train_validation", "train_validation", "train_validation", trainValidation, finalTrain);
            output.addSplit("test_for_train_validation", "test", "train_validation", finalTest, refitted.build(finalTest.data()));
            metadata.put("stage", "final");
            metadata.put("input_sha256", new TreeMap<>(inputs.checksums()));
            metadata.put("model_selection", object("path", MODEL_SELECTION,
                    "sha256", control.checksums().get(MODEL_SELECTION),
                    "development_manifest_sha256", lock.get("development_manifest_sha256").getAsString()));
            manifest = FINAL_MANIFEST;
        }

        inputs.verifyUnchanged();
        control.verifyUnchanged();
        output.artifacts.put(Path.of(manifest), jsonBytes(metadata));
        ArtifactBundle.write(root, output.artifacts, false);
        output.verifyPublished(root);
        return root.resolve(manifest);
    }

    private static JsonObject verifySelection(InputFiles files) throws IOException {
        JsonObject lock = InputFiles.json(files.read(MODEL_SELECTION));
        byte[] development = files.read(DEVELOPMENT_MANIFEST);
        if (!InputFiles.sha256(development).equals(lock.get("development_manifest_sha256").getAsString())) {
            throw new IOException("Model selection does not match the current Development manifest.");
        }
        double threshold = lock.get("threshold").getAsDouble();
        if (lock.get("model").getAsString().isBlank() || lock.get("parameters").getAsString().isBlank()
                || !Double.isFinite(threshold) || threshold < 0 || threshold > 1) {
            throw new IOException("Invalid locked model selection.");
        }
        return lock;
    }

    private static final class Release {
        private final Map<Path, byte[]> artifacts = new LinkedHashMap<>();
        private final Map<String, Object> schemas = new LinkedHashMap<>();
        private final Map<String, Object> fits = new LinkedHashMap<>();
        private final Map<String, Object> splits = new LinkedHashMap<>();

        void addSchema(String scope, Instances data, FinalDatasetBuilder builder) {
            var columns = new ArrayList<Map<String, Object>>();
            for (int i = 0; i < data.numAttributes(); i++) {
                var attribute = data.attribute(i);
                var field = object("name", attribute.name(), "type", attribute.isNumeric() ? "numeric" : "nominal");
                if (attribute.isNominal()) {
                    field.put("values", Collections.list(attribute.enumerateValues()));
                }
                columns.add(field);
            }
            String path = CSV_DIRECTORY + scope + "_schema.json";
            byte[] schema = jsonBytes(object("schema_version", 1, "fit_scope", scope,
                    "class_column", ReadmissionTarget.COLUMN, "csv_missing", "", "arff_missing", "?", "columns", columns));
            artifacts.put(Path.of(path), schema);
            schemas.put(scope, artifact(path, schema));
            fits.put(scope, object("cut_points", builder.cutPoints(), "cluster_seed_selected", builder.selectedSeed(),
                    "clustering_runs", builder.clusteringRuns()));
        }

        void addSplit(String name, String original, String scope, PreparationSplits.Split split,
                FinalDatasetBuilder.Dataset dataset) throws IOException {
            Instances instances = dataset.instances();
            if (instances.numAttributes() != 39 || instances.numInstances() != split.membership().rows().size()) {
                throw new IOException("Unexpected final dataset dimensions: " + name);
            }
            String csvPath = CSV_DIRECTORY + name + ".csv";
            String arffPath = ARFF_DIRECTORY + name + ".arff";
            var table = FinalDatasetBuilder.asCsv(instances);
            byte[] csv = table.toCsv().getBytes(StandardCharsets.UTF_8);
            if (!table.equals(CsvTable.parse(InputFiles.text(csv), csvPath))) {
                throw new IOException("Final CSV round trip changed values: " + csvPath);
            }
            byte[] arff = ArffFiles.encodeVerified(instances, Path.of(arffPath));
            artifacts.put(Path.of(csvPath), csv);
            artifacts.put(Path.of(arffPath), arff);

            var missing = new LinkedHashMap<String, Integer>();
            for (int column = 0; column < instances.numAttributes(); column++) {
                int count = instances.attributeStats(column).missingCount;
                if (count > 0) {
                    missing.put(instances.attribute(column).name(), count);
                }
            }
            var counts = new LinkedHashMap<String, Integer>();
            var missingConditions = new LinkedHashMap<String, Integer>();
            var clusters = new LinkedHashMap<String, Integer>();
            for (int i = 0; i < dataset.flagColumns().size(); i++) {
                counts.put(dataset.flagColumns().get(i), dataset.flagCounts()[i]);
                missingConditions.put(dataset.flagColumns().get(i), dataset.missingConditionCounts()[i]);
            }
            for (int i = 0; i < dataset.clusterCounts().length; i++) {
                clusters.put("c" + i, dataset.clusterCounts()[i]);
            }
            var labels = new LinkedHashMap<String, Integer>();
            for (int i = 0; i < instances.numClasses(); i++) {
                labels.put(instances.classAttribute().value(i), 0);
            }
            for (var row : instances) {
                labels.merge(row.stringValue(instances.classIndex()), 1, Integer::sum);
            }
            splits.put(name, object("source_split", original, "fit_scope", scope, "rows", instances.numInstances(),
                    "membership_sha256", InputFiles.sha256(split.membership().toCsv().getBytes(StandardCharsets.UTF_8)),
                    "csv", artifact(csvPath, csv), "arff", artifact(arffPath, arff), "class_counts", labels,
                    "source_missing_by_column", split.sourceMissing(), "unseen_nominal_values_by_column", split.unseenNominal(),
                    "missing_by_column", missing, "flag_1_counts", counts, "missing_rule_conditions", missingConditions,
                    "cluster_counts", clusters));
        }

        void verifyPublished(Path root) throws IOException {
            for (var entry : artifacts.entrySet()) {
                Path path = root.resolve(entry.getKey());
                if (!java.util.Arrays.equals(Files.readAllBytes(path), entry.getValue())) {
                    throw new IOException("Dataset artifact differs from the verified output: " + path);
                }
            }
        }
    }

    private static Map<String, Object> artifact(String path, byte[] bytes) {
        return object("path", path, "sha256", InputFiles.sha256(bytes));
    }

    private static byte[] jsonBytes(Object value) {
        return (JSON.toJson(value) + "\n").getBytes(StandardCharsets.UTF_8);
    }

    private static Map<String, Object> object(Object... entries) {
        var result = new LinkedHashMap<String, Object>();
        for (int i = 0; i < entries.length; i += 2) {
            result.put((String) entries[i], entries[i + 1]);
        }
        return result;
    }
}

