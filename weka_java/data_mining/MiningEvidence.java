package data_mining;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import shared.ArtifactBundle;
import shared.CsvTable;
import shared.InputFiles;

/** Publishes each mining runner's CSVs with checksums for its inputs and outputs. */
public enum MiningEvidence {
    RULES("association_rules_manifest.json", "association_part1_rules.csv", "selected_rules.csv", "rule_flag_counts.csv"),
    EXTENSIONS("association_extensions_manifest.json", "association_part2_comparisons.csv"),
    SUBGROUPS("association_subgroups_manifest.json", "association_part3_subgroups.csv",
            "association_part3_subgroups_groups.csv"),
    CLUSTERING("clustering_manifest.json", "clustering_fit.csv", "cluster_profiles.csv"),
    FEATURE_SELECTION("feature_selection_manifest.json", "feature_selection_ranking.csv");

    private static final String DISCRETIZATION = "data/weka/discretized/discretization_manifest.json";
    private static final String TARGET = "config/target_mapping.json";
    private static final String SELECTED_RULES = "config/selected_rules.json";

    private final String manifestName;
    private final List<String> tables;

    MiningEvidence(String manifestName, String... tables) {
        this.manifestName = manifestName;
        this.tables = List.of(tables);
    }

    public String manifestName() {
        return manifestName;
    }

    private List<String> sourcePaths() {
        return switch (this) {
            case RULES -> List.of(DISCRETIZATION, TARGET, SELECTED_RULES);
            case EXTENSIONS, SUBGROUPS -> List.of(DISCRETIZATION, TARGET);
            case CLUSTERING, FEATURE_SELECTION -> List.of(PreparationSplits.ARFF_AUDIT_PATH);
        };
    }

    public void publish(Path directory, InputFiles inputs, Map<Path, byte[]> tables,
                        Path discretizationManifest, boolean includeRefit, boolean overwrite,
                        Path... reserved) throws IOException {
        String scope = includeRefit ? "train_and_train_validation" : "train";
        if (!validScope(scope) || tables.size() != this.tables.size()) {
            throw new IllegalArgumentException("Unexpected fitting scope or table count for " + manifestName);
        }
        var sourceDigests = new JsonObject();
        for (String source : sourcePaths()) {
            String path = source.equals(DISCRETIZATION) ? discretizationManifest.toString() : source;
            inputs.read(path);
            sourceDigests.addProperty(source, inputs.checksums().get(path));
        }
        var tableDigests = new JsonObject();
        for (var entry : tables.entrySet()) {
            if (!directory.toAbsolutePath().normalize().equals(entry.getKey().toAbsolutePath().normalize().getParent())) {
                throw new IllegalArgumentException("Mining tables must share one output directory.");
            }
            tableDigests.addProperty(entry.getKey().getFileName().toString(), InputFiles.sha256(entry.getValue()));
        }
        var manifest = new JsonObject();
        manifest.addProperty("manifest_version", 1);
        manifest.addProperty("fit_scope", scope);
        manifest.add("input_sha256", sourceDigests);
        manifest.add("table_sha256", tableDigests);
        var artifacts = new LinkedHashMap<>(tables);
        // A custom association CSV may be written next to the canonical export.
        String primary = tables.keySet().iterator().next().getFileName().toString();
        String filename = primary.equals(this.tables.getFirst()) ? manifestName : primary + ".manifest.json";
        artifacts.put(directory.resolve(filename),
                (new GsonBuilder().setPrettyPrinting().create().toJson(manifest) + "\n").getBytes(StandardCharsets.UTF_8));
        inputs.requireSeparateOutputs(artifacts.keySet(), reserved);
        inputs.verifyUnchanged();
        ArtifactBundle.writeFiles(artifacts, overwrite);
    }

    /** Reads the canonical report export for the current project inputs. */
    public Map<String, CsvTable> read(Path directory, InputFiles inputs) throws IOException {
        Path path = directory.resolve(manifestName);
        var manifest = InputFiles.json(inputs.read(path.toString()));
        var sources = manifest.getAsJsonObject("input_sha256");
        var digests = manifest.getAsJsonObject("table_sha256");
        if (!manifest.has("manifest_version") || manifest.get("manifest_version").getAsInt() != 1
                || !manifest.has("fit_scope") || !validScope(manifest.get("fit_scope").getAsString())
                || sources == null || !sources.keySet().equals(new HashSet<>(sourcePaths()))
                || digests == null || !digests.keySet().equals(new HashSet<>(tables))) {
            throw new IOException("Invalid Mining report manifest: " + path);
        }
        for (String source : sourcePaths()) {
            if (!InputFiles.matchesInputChecksum(source, inputs.read(source), sources.get(source).getAsString())) {
                throw new IOException("Mining report input checksum differs: " + source + " (" + path + ")");
            }
        }
        var verified = new LinkedHashMap<String, CsvTable>();
        for (String name : tables) {
            Path csv = directory.resolve(name);
            byte[] bytes = inputs.read(csv.toString());
            if (!InputFiles.sha256(bytes).equals(digests.get(name).getAsString())) {
                throw new IOException("Mining report table checksum differs: " + csv);
            }
            CsvTable table = CsvTable.parse(InputFiles.text(bytes), csv.toString());
            if (this == CLUSTERING) {
                var scopes = new HashSet<String>();
                int fitColumn = table.column("fit_split");
                table.rows().forEach(row -> scopes.add(row.get(fitColumn)));
                var expected = manifest.get("fit_scope").getAsString().equals("train")
                        ? List.of("train") : List.of("train", "train_validation");
                if (!scopes.equals(new HashSet<>(expected))) {
                    throw new IOException("Clustering fit scope differs: " + csv);
                }
            }
            verified.put(name, table);
        }
        return verified;
    }

    private boolean validScope(String scope) {
        return scope.equals("train") || this == CLUSTERING && scope.equals("train_and_train_validation");
    }
}
