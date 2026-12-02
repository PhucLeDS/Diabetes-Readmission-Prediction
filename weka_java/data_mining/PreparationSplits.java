package data_mining;

import com.google.gson.JsonObject;
import java.io.IOException;
import java.io.StringReader;
import java.math.BigInteger;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import shared.ArffFiles;
import shared.CsvTable;
import shared.InputFiles;
import shared.ReadmissionTarget;
import weka.core.Instances;

/** Resolves each original model row to its verified Preparation encounter. */
public final class PreparationSplits {
    public static final String ARFF_AUDIT_PATH = "outputs/preparation/arff_export_audit.json";
    private static final String PREPARED = "data/processed/full_prepared.csv";
    private static final String SPLIT_CONFIG = "config/split.json";
    public static final String MEMBERSHIP = "outputs/preparation/split_manifest.csv";
    private static final List<String> KEY_COLUMNS = List.of("encounter_id", "patient_nbr");
    private static final List<String> MEMBERSHIP_COLUMNS = List.of("encounter_id", "patient_nbr", "split");
    private static final List<String> PARTITIONS = List.of("train", "validation", "test");
    private final InputFiles files;
    private final List<String> columns;
    private final List<String> types;
    private final Map<String, List<Member>> members = new LinkedHashMap<>();
    private final JsonObject arffAudit;
    private final String arffAuditChecksum;
    private final ReadmissionTarget target;

    private record Member(List<String> source, List<String> key) {}
    record Split(Instances data, CsvTable membership, Map<String, Integer> sourceMissing,
            Map<String, Map<String, Integer>> unseenNominal) {}

    public record Development(Instances train, Instances validation, ReadmissionTarget target,
                              String preparationAuditSha256) {}

    public PreparationSplits(InputFiles files) throws IOException {
        this.files = files;
        var manifest = json("outputs/preparation/preparation_manifest.json");
        if (manifest.get("manifest_version").getAsInt() != 1
                || !"full_prepared".equals(manifest.get("dataset").getAsString())
                || !PREPARED.equals(manifest.get("dataset_path").getAsString())) {
            throw new IOException("Invalid Preparation manifest.");
        }

        byte[] configBytes = files.readPreparationConfig(manifest.getAsJsonObject("configuration"));
        var schema = manifest.getAsJsonArray("schema");
        var nameList = new ArrayList<String>();
        var typeList = new ArrayList<String>();
        for (var entry : schema) {
            var column = entry.getAsJsonObject();
            nameList.add(column.get("name").getAsString());
            typeList.add(column.get("logical_type").getAsString());
        }
        var predictors = nameList.subList(2, nameList.size() - 1);
        var configured = InputFiles.json(configBytes).getAsJsonObject("feature_selection")
                .getAsJsonArray("predictors").asList().stream().map(value -> value.getAsString()).toList();
        if (nameList.size() != 35 || !nameList.subList(0, 2).equals(KEY_COLUMNS)
                || !"readmitted".equals(nameList.getLast()) || !predictors.equals(configured)) {
            throw new IOException("Unexpected Preparation schema.");
        }
        var modelColumns = new ArrayList<>(predictors);
        modelColumns.add(ReadmissionTarget.COLUMN);
        columns = List.copyOf(modelColumns);
        types = List.copyOf(typeList.subList(2, typeList.size() - 1));
        target = ReadmissionTarget.parse(files.read(ReadmissionTarget.CONFIG_PATH));
        byte[] cohortBytes = files.read(PREPARED);
        String preparedChecksum = InputFiles.sha256(cohortBytes);
        if (!matchesChecksum(manifest.getAsJsonObject("artifact_sha256"), PREPARED, preparedChecksum)) {
            throw new IOException("Prepared cohort differs from its manifest.");
        }
        CsvTable cohort = CsvTable.parse(InputFiles.text(cohortBytes), PREPARED);
        if (!cohort.columns().equals(nameList)
                || cohort.rows().size() != manifest.getAsJsonObject("statistics").get("rows").getAsInt()) {
            throw new IOException("Prepared cohort dimensions differ from its manifest.");
        }
        byte[] auditBytes = files.read(ARFF_AUDIT_PATH);
        arffAuditChecksum = InputFiles.sha256(auditBytes);
        var audit = InputFiles.json(auditBytes);
        byte[] membership = readVerifiedMembership(audit, preparedChecksum);
        assignMembership(cohort, CsvTable.parse(InputFiles.text(membership), MEMBERSHIP));
        arffAudit = audit.getAsJsonObject("datasets");
    }

    private byte[] readVerifiedMembership(JsonObject audit, String preparedChecksum) throws IOException {
        var entry = audit.get("split");
        if (entry == null || !entry.isJsonObject()) {
            throw new IOException("Preparation split evidence is missing. Rerun Preparation in a clean output directory.");
        }
        var split = entry.getAsJsonObject();
        byte[] configuration = files.read(SPLIT_CONFIG);
        byte[] membership = files.read(MEMBERSHIP);
        if (!split.has("configuration_sha256")
                || !InputFiles.matchesInputChecksum(SPLIT_CONFIG, configuration,
                        split.get("configuration_sha256").getAsString())
                || !matchesChecksum(split, "membership_sha256", InputFiles.sha256(membership))
                || !matchesChecksum(split, "prepared_sha256", preparedChecksum)) {
            throw new IOException("Preparation split configuration, membership or cohort differs from the ARFF audit.");
        }
        return membership;
    }

    private static boolean matchesChecksum(JsonObject entry, String key, String actual) {
        return entry.has(key) && entry.get(key).isJsonPrimitive() && actual.equals(entry.get(key).getAsString());
    }

    private void assignMembership(CsvTable cohort, CsvTable splitManifest) throws IOException {
        var encounters = new HashMap<String, List<String>>();
        var patients = new HashSet<String>();
        for (var row : cohort.rows()) {
            String encounter = row.get(0);
            String patient = row.get(1);
            if (!encounter.matches("[0-9]+") || !patient.matches("[0-9]+")
                    || encounters.putIfAbsent(encounter, row) != null || !patients.add(patient)) {
                throw new IOException("Invalid or duplicate encounter/patient in the prepared cohort.");
            }
        }
        if (!splitManifest.columns().equals(MEMBERSHIP_COLUMNS)) {
            throw new IOException("Invalid split manifest columns.");
        }
        PARTITIONS.forEach(split -> members.put(split, new ArrayList<>()));
        BigInteger previous = null;
        String previousKey = "";
        for (var key : splitManifest.rows()) {
            String encounter = key.get(0);
            var source = encounters.remove(encounter);
            var partition = members.get(key.get(2));
            if (source == null || partition == null || !source.get(1).equals(key.get(1))) {
                throw new IOException("Split manifest encounter/patient/split mismatch: " + encounter);
            }
            var orderedId = new BigInteger(encounter);
            if (previous != null && (orderedId.compareTo(previous) < 0
                    || orderedId.equals(previous) && encounter.compareTo(previousKey) <= 0)) {
                throw new IOException("Split manifest encounters are out of Preparation order: " + encounter);
            }
            previous = orderedId;
            previousKey = encounter;
            partition.add(new Member(source, key));
        }
        if (!encounters.isEmpty() || members.values().stream().anyMatch(List::isEmpty)) {
            throw new IOException("Split manifest does not cover the prepared cohort.");
        }
        var combined = new ArrayList<>(members.get("train"));
        combined.addAll(members.get("validation"));
        members.put("train_validation", combined);
    }

    public CsvTable membership(String source) {
        return new CsvTable(MEMBERSHIP_COLUMNS, members.get(source).stream().map(Member::key).toList());
    }

    public List<String> predictors() {
        return columns.subList(0, columns.size() - 1);
    }

    public ReadmissionTarget target() {
        return target;
    }

    public Instances loadTraining(Path arffDirectory) throws IOException {
        return load("train", "train", "train", arffDirectory.resolve("train.arff").toString()).data();
    }

    public Instances loadTrainValidation(Path arffDirectory) throws IOException {
        return load("train_validation", "train_validation", "train_validation",
                arffDirectory.resolve("train_validation.arff").toString()).data();
    }

    public Development loadDevelopment(Path arffDirectory) throws IOException {
        var train = loadTraining(arffDirectory);
        var validation = load("validation", "validation", "train", arffDirectory.resolve("validation.arff").toString());
        ArffFiles.requireSameHeader(train, validation.data(), "Preparation Validation");
        return new Development(train, validation.data(), target, arffAuditChecksum);
    }

    Split load(String arffName, String sourceSplit, String fitScope) throws IOException {
        return load(arffName, sourceSplit, fitScope, "data/weka/" + arffName + ".arff");
    }

    private Split load(String arffName, String sourceSplit, String fitScope, String arffPath) throws IOException {
        String csvPath = "data/processed/" + sourceSplit + ".csv";
        CsvTable csv = csv(csvPath);
        byte[] arffBytes = files.read(arffPath);
        var audit = arffAudit.getAsJsonObject(arffName);
        if (!fitScope.equals(audit.get("schema_source").getAsString())
                || !InputFiles.sha256(arffBytes).equals(audit.get("sha256").getAsString())) {
            throw new IOException("Preparation ARFF checksum or fitting scope differs: " + arffPath);
        }
        Instances data = ArffFiles.readClassified(new StringReader(InputFiles.text(arffBytes)), arffPath);
        List<Member> membership = members.get(sourceSplit);
        if (!columns.equals(csv.columns()) || data.numAttributes() != columns.size()
                || data.numInstances() != membership.size() || csv.rows().size() != membership.size()
                || audit.get("rows").getAsInt() != membership.size()
                || audit.get("attributes").getAsInt() != columns.size()) {
            throw new IOException("Preparation split dimensions differ: " + arffName);
        }
        var missing = new LinkedHashMap<String, Integer>();
        var unseen = new LinkedHashMap<String, Map<String, Integer>>();
        validateAttributes(data);
        for (int row = 0; row < membership.size(); row++) {
            Member member = membership.get(row);
            for (int column = 0; column < data.numAttributes(); column++) {
                String value = csv.rows().get(row).get(column);
                var attr = data.attribute(column);
                boolean isClass = column == data.classIndex();
                String expected = isClass ? target.mapping().get(member.source().getLast()) : member.source().get(column + 2);
                if (!value.equals(expected)) {
                    throw new IOException("Preparation CSV row differs from encounter " + member.key().getFirst()
                            + " in " + csvPath + ": " + attr.name());
                }
                var actual = data.instance(row);
                boolean sourceMissing = !isClass && (value.isEmpty() || "?".equals(value));
                boolean unknown = !sourceMissing && !isClass && attr.isNominal() && attr.indexOfValue(value) < 0;
                if (sourceMissing) {
                    missing.merge(attr.name(), 1, Integer::sum);
                } else if (unknown) {
                    unseen.computeIfAbsent(attr.name(), key -> new LinkedHashMap<>()).merge(value, 1, Integer::sum);
                }
                if (actual.isMissing(column) != (sourceMissing || unknown)
                        || !actual.isMissing(column) && (attr.isNumeric()
                        ? actual.value(column) != parseCount(value) : !value.equals(actual.stringValue(column)))) {
                    throw new IOException("Preparation ARFF value differs: " + arffName + " row " + (row + 1) + ", " + attr.name());
                }
            }
        }
        return new Split(data, membership(sourceSplit), missing, unseen);
    }

    private void validateAttributes(Instances data) throws IOException {
        for (int i = 0; i < data.numAttributes(); i++) {
            var attribute = data.attribute(i);
            String name = columns.get(i);
            if (!name.equals(attribute.name())) {
                throw new IOException("Unexpected attribute order: expected " + name);
            }
            if (i == data.classIndex()) {
                if (!attribute.isNominal() || !java.util.Collections.list(attribute.enumerateValues()).equals(target.classValues())) {
                    throw new IOException("Invalid Any Readmission class domain.");
                }
            } else if (attribute.isNumeric() ? !"numeric".equals(types.get(i))
                    : !attribute.isNominal() || !"nominal".equals(types.get(i))) {
                throw new IOException("Invalid Preparation predictor type: " + name);
            }
        }
    }

    private static double parseCount(String value) throws IOException {
        if (!value.matches("[0-9]+")) {
            throw new IOException("Expected a nonnegative integer count: " + value);
        }
        double number = Double.parseDouble(value);
        if (!Double.isFinite(number) || number > (1L << 53)) {
            throw new IOException("Count exceeds the exact numeric range: " + value);
        }
        return number;
    }

    private CsvTable csv(String name) throws IOException {
        return CsvTable.parse(InputFiles.text(files.read(name)), name);
    }

    private JsonObject json(String name) throws IOException {
        return InputFiles.json(files.read(name));
    }
}

