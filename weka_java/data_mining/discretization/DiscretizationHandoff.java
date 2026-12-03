package discretization;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import data_mining.PreparationSplits;
import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import shared.ArffFiles;
import shared.InputFiles;
import weka.core.Instances;

/** Binds the two discretized splits and their human-readable bins to one verified Preparation export. */
public final class DiscretizationHandoff {
    public static final String MANIFEST = "discretization_manifest.json";
    public static final String CUT_POINTS = "discretization_cut_points.csv";
    static final String BIN_SUMMARY = "discretization_bin_summary.csv";
    public static final String RATES = "readmission_rates_by_bin.csv";
    static final String SPLIT_AUDIT = "discretization_split_audit.csv";
    private static final List<String> TABLES = List.of(CUT_POINTS, BIN_SUMMARY, RATES, SPLIT_AUDIT);

    public record Development(Instances train, Instances validation, byte[] binSummary) {}

    private DiscretizationHandoff() {}

    static byte[] encode(PreparationSplits.Development source, Map<String, byte[]> arff,
                         Map<String, byte[]> tables) {
        var manifest = new JsonObject();
        manifest.addProperty("manifest_version", 1);
        manifest.addProperty("fit_split", "train");
        manifest.addProperty("preparation_arff_audit_sha256", source.preparationAuditSha256());
        var tableDigests = new JsonObject();
        for (String name : TABLES) {
            tableDigests.addProperty(name, InputFiles.sha256(tables.get(name)));
        }
        manifest.add("table_sha256", tableDigests);
        manifest.addProperty("bin_baseline_denominator", "rows with nonmissing feature and class in the split");
        var splits = new JsonObject();
        for (String role : List.of("train", "validation")) {
            var entry = new JsonObject();
            entry.addProperty("rows", role.equals("train") ? source.train().numInstances()
                    : source.validation().numInstances());
            entry.addProperty("sha256", InputFiles.sha256(arff.get(role)));
            splits.add(role, entry);
        }
        manifest.add("splits", splits);
        return (new GsonBuilder().setPrettyPrinting().create().toJson(manifest) + "\n")
                .getBytes(StandardCharsets.UTF_8);
    }

    /** Verifies the complete release before returning the data used for mining. */
    public static Development load(Path directory, Path tablesDirectory, InputFiles inputs) throws IOException {
        JsonObject manifest = readManifest(directory, inputs);
        var datasets = InputFiles.json(readPreparationAudit(inputs, manifest)).getAsJsonObject("datasets");
        Instances train = readSplit(directory, "train", inputs, manifest, datasets);
        Instances validation = readSplit(directory, "validation", inputs, manifest, datasets);
        ArffFiles.requireSameHeader(train, validation, "Discretized Validation");
        return new Development(train, validation, readTables(tablesDirectory, inputs, manifest).get(BIN_SUMMARY));
    }

    /** Reads report tables after verifying their origin and exact bytes, without loading model rows. */
    public static Map<String, byte[]> loadTables(Path directory, Path tablesDirectory, InputFiles inputs)
            throws IOException {
        JsonObject manifest = readManifest(directory, inputs);
        readPreparationAudit(inputs, manifest);
        return readTables(tablesDirectory, inputs, manifest);
    }

    private static byte[] readPreparationAudit(InputFiles inputs, JsonObject manifest) throws IOException {
        byte[] audit = inputs.read(PreparationSplits.ARFF_AUDIT_PATH);
        if (!InputFiles.sha256(audit).equals(manifest.get("preparation_arff_audit_sha256").getAsString())) {
            throw new IOException("Discretization belongs to a different Preparation ARFF audit.");
        }
        return audit;
    }

    private static Map<String, byte[]> readTables(Path tablesDirectory, InputFiles inputs, JsonObject manifest)
            throws IOException {
        var digests = manifest.getAsJsonObject("table_sha256");
        var tables = new LinkedHashMap<String, byte[]>();
        for (String name : TABLES) {
            Path path = tablesDirectory.resolve(name);
            byte[] bytes = inputs.read(path.toString());
            if (!InputFiles.sha256(bytes).equals(digests.get(name).getAsString())) {
                throw new IOException("Discretization table checksum differs: " + path);
            }
            tables.put(name, bytes);
        }
        return Map.copyOf(tables);
    }

    private static JsonObject readManifest(Path directory, InputFiles inputs) throws IOException {
        Path path = directory.resolve(MANIFEST);
        JsonObject manifest = InputFiles.json(inputs.read(path.toString()));
        if (manifest.get("manifest_version").getAsInt() != 1
                || !"train".equals(manifest.get("fit_split").getAsString())
                || !manifest.getAsJsonObject("splits").keySet().equals(Set.of("train", "validation"))
                || !manifest.has("table_sha256")
                || !manifest.getAsJsonObject("table_sha256").keySet().equals(Set.copyOf(TABLES))) {
            throw new IOException("Invalid Discretization manifest: " + path);
        }
        return manifest;
    }

    private static Instances readSplit(Path directory, String role, InputFiles inputs, JsonObject manifest,
                                       JsonObject datasets) throws IOException {
        Path path = directory.resolve(role + ".arff");
        byte[] bytes = inputs.read(path.toString());
        var entry = manifest.getAsJsonObject("splits").getAsJsonObject(role);
        var original = datasets.getAsJsonObject(role);
        int rows = original.get("rows").getAsInt();
        if (rows == 0 || entry.get("rows").getAsInt() != rows
                || !"train".equals(original.get("schema_source").getAsString())
                || !InputFiles.sha256(bytes).equals(entry.get("sha256").getAsString())) {
            throw new IOException("Discretized " + role + " checksum or split evidence differs: " + path);
        }
        var data = ArffFiles.readClassified(new StringReader(InputFiles.text(bytes)), path.toString());
        if (data.numInstances() != rows || data.numAttributes() != original.get("attributes").getAsInt()) {
            throw new IOException("Discretized " + role + " dimensions differ: " + path);
        }
        return data;
    }
}
