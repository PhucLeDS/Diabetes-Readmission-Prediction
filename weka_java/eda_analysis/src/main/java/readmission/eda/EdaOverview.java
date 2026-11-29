package readmission.eda;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import readmission.shared.ArtifactBundle;
import readmission.shared.CohortLoader;
import readmission.shared.CsvTable;
import readmission.shared.PreparedCohort;
import readmission.shared.ProfileTable;

/** Builds the descriptive EDA tables used before the detailed analyses. */
public final class EdaOverview {
    private static final List<String> FLOW = List.of("<30", ">30", "NO", "encounters", "patients", "removed", "stage");
    private static final List<String> DECISIONS = List.of("column", "action", "input_stage", "output_column", "reason");
    private static final Set<String> SOURCE_ACTIONS = Set.of("drop_source", "replaced_diagnosis", "not_created");

    private EdaOverview() {}

    public static Map<String, CsvTable> build(PreparedCohort data) throws IOException {
        var tables = new LinkedHashMap<String, CsvTable>();
        tables.put("cohort_flow", cohortFlow(data.preparationManifest()));
        tables.put("column_dictionary", columnDictionary(data.preparationManifest()));
        tables.put("source_feature_decisions", featureDecisions(data.featureAudit()));

        CohortProfile.addTables(data, tables);
        CompletenessProfile.addTables(data, tables);
        NumericProfile.addTables(data.instances(), tables);
        var admission = NominalProfile.addTables(data, tables);
        AdmissionProfile.addTables(data.prepared(), data.instances(), admission, tables);
        InformationCoverage.addTables(data, tables);
        return Collections.unmodifiableMap(tables);
    }

    private static CsvTable cohortFlow(JsonObject manifest) {
        var table = new ProfileTable(FLOW.toArray(String[]::new));
        for (var stage : manifest.getAsJsonObject("cohort").getAsJsonArray("flow")) {
            JsonObject summary = stage.getAsJsonObject();
            Object[] row = FLOW.stream().map(field -> summary.get(field).getAsString()).toArray();
            if ("Cleaned".equals(row[6])) {
                row[6] = "Cleaned (same rows as raw)";
            }
            table.add(row);
        }
        return table.csv();
    }

    private static CsvTable featureDecisions(CsvTable audit) {
        int[] columns = DECISIONS.stream().mapToInt(audit::column).toArray();
        var table = new ProfileTable(DECISIONS.toArray(String[]::new));
        for (var row : audit.rows()) {
            if (SOURCE_ACTIONS.contains(row.get(columns[1]))) {
                table.add(java.util.Arrays.stream(columns).mapToObj(row::get).toArray());
            }
        }
        return table.csv();
    }

    private static CsvTable columnDictionary(JsonObject manifest) throws IOException {
        JsonObject details = resource("column_details.json");
        var table = new ProfileTable("column", "role", "logical_type", "source_column",
                "meaning", "period", "unit_or_domain", "notes");
        var schema = manifest.getAsJsonArray("schema");
        if (schema.size() != details.size()) {
            throw new IllegalArgumentException("Prepared schema and EDA column definitions differ.");
        }
        for (var entry : schema) {
            var column = entry.getAsJsonObject();
            String name = column.get("name").getAsString();
            var definition = details.getAsJsonArray(name);
            if (definition == null) {
                throw new IllegalArgumentException("Missing EDA column definition: " + name);
            }
            String source = name.endsWith("_group") ? name.substring(0, name.length() - "_group".length()) : name;
            table.add(name, column.get("role").getAsString(), column.get("logical_type").getAsString(), source,
                    definition.get(0).getAsString(), definition.get(1).getAsString(), definition.get(2).getAsString(),
                    definition.get(3).getAsString());
        }
        return table.csv();
    }

    static JsonObject resource(String name) throws IOException {
        try (var stream = EdaOverview.class.getResourceAsStream(name)) {
            if (stream == null) {
                throw new IOException("Missing EDA resource: " + name);
            }
            return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    public static void main(String[] args) throws IOException {
        if (args.length != 2) {
            throw new IllegalArgumentException("Usage: EdaOverview <project-root> <verification-directory>");
        }
        var data = CohortLoader.load(Path.of(args[0]));
        var tables = build(data);
        var bundle = new ArtifactBundle(ArtifactBundle.Phase.EDA);
        for (var entry : tables.entrySet()) {
            bundle.addTable(entry.getKey(), entry.getValue());
        }
        var manifest = bundle.publish(Path.of(args[1]), "eda_overview_manifest", data, false);
        System.out.printf("Wrote %d EDA overview tables. Manifest: %s%n", tables.size(), manifest);
    }
}
