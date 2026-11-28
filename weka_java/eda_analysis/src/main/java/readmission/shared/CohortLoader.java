package readmission.shared;

import com.google.gson.JsonObject;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/** Loads the same Preparation release used by the Python EDA and Analysis. */
public final class CohortLoader {
    static final String ENCOUNTER = "encounter_id";
    static final String PATIENT = "patient_nbr";
    static final String TARGET = "readmitted";
    static final List<String> TARGET_LABELS = List.of("NO", "<30", ">30");
    private static final Map<String, String> ANY_READMISSION =
            Map.of("NO", "not_readmitted", "<30", "readmitted", ">30", "readmitted");
    private static final String DISCHARGE = "discharge_disposition_id";
    private static final List<String> LOOKUP_SECTIONS = List.of("admission_type_id", DISCHARGE, "admission_source_id");
    private static final Pattern INTEGER_TEXT = Pattern.compile("[0-9]+");

    private CohortLoader() {}

    public static PreparedCohort load(Path projectRoot) throws IOException {
        WekaRuntime.verify();
        var input = new InputFiles(projectRoot);
        var manifest = InputFiles.json(input.read("outputs/preparation/preparation_manifest.json"));
        if (manifest.get("manifest_version").getAsInt() != 1
                || !"full_prepared".equals(manifest.get("dataset").getAsString())
                || !"data/processed/full_prepared.csv".equals(manifest.get("dataset_path").getAsString())) {
            throw new IllegalArgumentException("Expected the full_prepared Preparation manifest (version 1).");
        }
        var artifacts = manifest.getAsJsonObject("artifact_sha256");
        var preparation = readPreparationConfig(input, manifest.getAsJsonObject("configuration"));
        var target = InputFiles.json(input.read("config/target_mapping.json"));
        validateTargetMapping(target);

        var prepared = verifiedCsv(input, artifacts, "data/processed/full_prepared.csv");
        var cleaned = verifiedCsv(input, artifacts, "data/interim/cleaned.csv");
        var source = verifiedCsv(input, artifacts, "data/interim/cohort.csv");
        var featureAudit = verifiedCsv(input, artifacts, "outputs/preparation/feature_audit.csv");
        var cohortAudit = verifiedCsv(input, artifacts, "outputs/preparation/cohort_audit.csv");
        if (cleaned.columns().size() != 50 || !source.columns().equals(cleaned.columns())) {
            throw new IllegalArgumentException("Source cohort and cleaned encounter schemas must match.");
        }
        for (String field : List.of("column", "action", "input_stage", "output_column", "reason")) {
            featureAudit.column(field);
        }
        var lookup = lookupSections(verifiedCsv(input, manifest.getAsJsonObject("raw_sha256"),
                "data/raw/IDS_mapping.csv"));
        var analysis = InputFiles.json(input.read("config/analysis.json"));
        AnalysisConfig.validate(analysis, prepared);

        var instances = WekaData.create(prepared, manifest.getAsJsonArray("schema"), preparation);
        verifyStatistics(prepared, manifest.getAsJsonObject("statistics"));
        Set<String> excluded = Set.copyOf(strings(preparation.getAsJsonObject("cohort")
                .getAsJsonArray("excluded_discharge_codes")));
        var discharge = cleaned.column(DISCHARGE);
        var eligible = new CsvTable(cleaned.columns(), cleaned.rows().stream()
                .filter(row -> !excluded.contains(row.get(discharge))).toList());
        source = alignSource(prepared, source);
        verifySourceValues(prepared, source, eligible);
        verifyStages(cleaned, eligible, source, cohortAudit, manifest.getAsJsonObject("cohort"));

        input.verifyUnchanged();
        return new PreparedCohort(instances, prepared, cleaned, eligible, source, featureAudit, cohortAudit,
                lookup, ANY_READMISSION, preparation, analysis, manifest, input);
    }

    private static CsvTable verifiedCsv(InputFiles input, JsonObject hashes, String path) throws IOException {
        byte[] content = input.read(path);
        if (!hashes.has(path) || !InputFiles.sha256(content).equals(hashes.get(path).getAsString())) {
            throw new IOException(path + " differs from the Preparation manifest.");
        }
        return CsvTable.parse(InputFiles.text(content), path);
    }

    private static JsonObject readPreparationConfig(InputFiles input, JsonObject configEntry) throws IOException {
        String path = "config/preparation.json";
        byte[] raw = input.read(path);
        var lf = new String(raw, StandardCharsets.UTF_8).replace("\r\n", "\n");
        String expected = configEntry.get("sha256").getAsString();
        if (!path.equals(configEntry.get("path").getAsString())
                || !Arrays.asList(InputFiles.sha256(raw), InputFiles.sha256(lf.getBytes(StandardCharsets.UTF_8)),
                InputFiles.sha256(lf.replace("\n", "\r\n").getBytes(StandardCharsets.UTF_8))).contains(expected)) {
            throw new IOException("Preparation configuration differs from the manifest.");
        }
        return InputFiles.json(raw);
    }

    static Map<String, Map<String, String>> lookupSections(CsvTable table) {
        if (!table.columns().equals(List.of(LOOKUP_SECTIONS.getFirst(), "description"))) {
            throw new IllegalArgumentException("Unexpected ID mapping header.");
        }
        var sections = new LinkedHashMap<String, Map<String, String>>();
        String section = LOOKUP_SECTIONS.getFirst();
        sections.put(section, new LinkedHashMap<>());
        for (var row : table.rows()) {
            String code = row.getFirst();
            String description = row.get(1).strip();
            if (LOOKUP_SECTIONS.contains(code) && description.equals("description")) {
                section = code;
                if (sections.putIfAbsent(section, new LinkedHashMap<>()) != null) {
                    throw new IllegalArgumentException("Duplicate ID mapping section: " + section);
                }
            } else if (!code.isEmpty() || !description.isEmpty()) {
                if (!isIntegerText(code) || description.isEmpty()
                        || sections.get(section).putIfAbsent(code, description) != null) {
                    throw new IllegalArgumentException("Invalid or duplicate code in " + section + ": " + code);
                }
            }
        }
        if (!sections.keySet().containsAll(LOOKUP_SECTIONS) || sections.values().stream().anyMatch(Map::isEmpty)) {
            throw new IllegalArgumentException("Missing ID mapping section or entries.");
        }
        sections.replaceAll((name, entries) -> java.util.Collections.unmodifiableMap(entries));
        return java.util.Collections.unmodifiableMap(sections);
    }

    private static void validateTargetMapping(JsonObject target) {
        var mapping = new HashMap<String, String>();
        target.getAsJsonObject("class_mapping").asMap().forEach((key, value) -> mapping.put(key, value.getAsString()));
        if (!"any_readmission".equals(target.get("task_definition").getAsString())
                || !TARGET.equals(target.get("target_source").getAsString())
                || !"class".equals(target.get("class_column").getAsString())
                || !"readmitted".equals(target.get("positive_class").getAsString())
                || !strings(target.getAsJsonArray("class_values")).equals(List.of("not_readmitted", "readmitted"))
                || !mapping.equals(ANY_READMISSION)) {
            throw new IllegalArgumentException("Target configuration must implement Any Readmission.");
        }
    }

    static CsvTable alignSource(CsvTable prepared, CsvTable source) {
        var sourceRows = byEncounter(source);
        int preparedEncounter = prepared.column(ENCOUNTER);
        int preparedPatient = prepared.column(PATIENT);
        int sourcePatient = source.column(PATIENT);
        var patients = new HashSet<String>();
        var aligned = new ArrayList<List<String>>(prepared.rows().size());
        for (var row : prepared.rows()) {
            String key = row.get(preparedEncounter);
            String patient = row.get(preparedPatient);
            var matched = sourceRows.remove(key);
            if (matched == null || !matched.get(sourcePatient).equals(patient)
                    || !isIntegerText(patient) || !patients.add(patient)) {
                throw new IllegalArgumentException("Source cohort encounter and patient do not align: " + key);
            }
            aligned.add(matched);
        }
        if (!sourceRows.isEmpty()) {
            throw new IllegalArgumentException("Source cohort contains encounters missing from the prepared cohort.");
        }
        return new CsvTable(source.columns(), aligned);
    }

    private static Map<String, List<String>> byEncounter(CsvTable table) {
        int encounter = table.column(ENCOUNTER);
        var index = new HashMap<String, List<String>>();
        for (var row : table.rows()) {
            String value = row.get(encounter);
            if (!isIntegerText(value) || index.putIfAbsent(value, row) != null) {
                throw new IllegalArgumentException("Invalid or duplicate encounter ID: " + value);
            }
        }
        return index;
    }

    private static void verifySourceValues(CsvTable prepared, CsvTable source, CsvTable eligible) {
        var eligibleById = byEncounter(eligible);
        int sourceId = source.column(ENCOUNTER);
        var shared = prepared.columns().stream().filter(source.columns()::contains).toList();
        int[] preparedIndexes = shared.stream().mapToInt(prepared::column).toArray();
        int[] sourceIndexes = shared.stream().mapToInt(source::column).toArray();
        for (int rowIndex = 0; rowIndex < source.rows().size(); rowIndex++) {
            var sourceRow = source.rows().get(rowIndex);
            if (!sourceRow.equals(eligibleById.get(sourceRow.get(sourceId)))) {
                throw new IllegalArgumentException("Source cohort does not match eligible encounter " + sourceRow.get(sourceId));
            }
            var preparedRow = prepared.rows().get(rowIndex);
            for (int index = 0; index < preparedIndexes.length; index++) {
                if (!preparedRow.get(preparedIndexes[index]).equals(sourceRow.get(sourceIndexes[index]))) {
                    throw new IllegalArgumentException("Prepared value differs from the source cohort: "
                            + shared.get(index) + " at encounter " + sourceRow.get(sourceId));
                }
            }
        }
    }

    private static void verifyStatistics(CsvTable table, JsonObject statistics) {
        if (table.rows().isEmpty() || table.rows().size() != statistics.get("rows").getAsInt()
                || table.columns().size() != statistics.get("columns").getAsInt()) {
            throw new IllegalArgumentException("Prepared CSV dimensions differ from the Preparation manifest.");
        }
        verifyCounts(targetCounts(table), statistics.getAsJsonObject("target_counts"));
    }

    private static void verifyStages(CsvTable cleaned, CsvTable eligible, CsvTable source, CsvTable audit,
                                     JsonObject manifest) {
        var flow = manifest.getAsJsonArray("flow");
        if (flow.size() != 3 || audit.rows().isEmpty()) {
            throw new IllegalArgumentException("Invalid cohort flow or empty cohort audit.");
        }
        var stages = List.of("Cleaned", "Eligible", "Cohort");
        var tables = List.of(cleaned, eligible, source);
        for (int index = 0; index < stages.size(); index++) {
            String stage = stages.get(index);
            CsvTable table = tables.get(index);
            JsonObject summary = flow.get(index).getAsJsonObject();
            int patient = table.column(PATIENT);
            long patients = table.rows().stream().map(row -> row.get(patient)).distinct().count();
            String rows = Integer.toString(table.rows().size());
            int auditColumn = audit.column(stage.toLowerCase(java.util.Locale.ROOT) + "_rows");
            if (!stage.equals(summary.get("stage").getAsString())
                    || !rows.equals(summary.get("encounters").getAsString())
                    || patients != summary.get("patients").getAsLong()
                    || audit.rows().stream().anyMatch(row -> !rows.equals(row.get(auditColumn)))) {
                throw new IllegalArgumentException("Selection counts differ from the Preparation cohort audit: " + stage);
            }
            verifyCounts(targetCounts(table), summary);
        }
    }

    private static Map<String, Integer> targetCounts(CsvTable table) {
        int target = table.column(TARGET);
        var counts = new LinkedHashMap<String, Integer>();
        TARGET_LABELS.forEach(label -> counts.put(label, 0));
        for (var row : table.rows()) {
            String value = row.get(target);
            if (counts.computeIfPresent(value, (label, count) -> count + 1) == null) {
                throw new IllegalArgumentException("Unexpected readmission label: " + value);
            }
        }
        return counts;
    }

    private static void verifyCounts(Map<String, Integer> counts, JsonObject expected) {
        for (var entry : counts.entrySet()) {
            if (!expected.has(entry.getKey()) || !entry.getValue().equals(expected.get(entry.getKey()).getAsInt())) {
                throw new IllegalArgumentException("Readmission label counts differ from Preparation: " + entry.getKey());
            }
        }
    }

    static List<String> strings(com.google.gson.JsonArray array) {
        var result = new ArrayList<String>(array.size());
        array.forEach(value -> result.add(value.getAsString()));
        return List.copyOf(result);
    }

    static boolean isIntegerText(String value) {
        return INTEGER_TEXT.matcher(value).matches();
    }
}
