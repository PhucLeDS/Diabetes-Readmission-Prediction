package shared;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.NotDirectoryException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashMap;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FoundationTest {
    @TempDir
    Path directory;

    @Test
    void loadsTheVerifiedWekaDistributionOnJdk25() throws IOException {
        WekaRuntime.verify();
    }

    @Test
    void csvRoundTripPreservesEmptyAndLiteralValues() throws IOException {
        var csv = CsvTable.parse("id,result,description\n"
                + "001,None,\"two, words\"\n002,NULL,\"one \"\"quoted\"\" word\"\n"
                + "003,Missing,\n004,Unmapped,\"line one\nline two\"\n005,,?\n", "sample.csv");
        assertEquals(List.of(
                List.of("001", "None", "two, words"),
                List.of("002", "NULL", "one \"quoted\" word"),
                List.of("003", "Missing", ""),
                List.of("004", "Unmapped", "line one\nline two"),
                List.of("005", "", "?")), csv.rows());
        assertEquals(csv, CsvTable.parse(csv.toCsv(), "round-trip.csv"));
    }

    @Test
    void csvRejectsWrongWidthAndInvalidHeaders() {
        for (String text : List.of("a,b\nc\n", "a,b\nc,d,e\n", "a,a\nc,d\n", "a,\nc,d\n")) {
            assertThrows(IOException.class, () -> CsvTable.parse(text, "invalid.csv"));
        }
    }

    @Test
    void alignmentReordersByExactStringKeys() throws IOException {
        var prepared = keys("001,09\n002,08\n");
        var source = keys("002,08\n001,09\n");
        assertEquals(prepared, CohortLoader.alignSource(prepared, source));
    }

    @Test
    void alignmentRejectsMissingExtraDuplicateAndMismatchedKeys() throws IOException {
        var prepared = keys("001,09\n002,08\n");
        for (String rows : List.of("001,09\n", "001,09\n002,08\n003,07\n", "001,09\n001,09\n",
                "001,08\n002,09\n", "1,09\n002,08\n")) {
            var source = keys(rows);
            assertThrows(IllegalArgumentException.class, () -> CohortLoader.alignSource(prepared, source));
        }
        var duplicatePatient = keys("001,09\n002,09\n");
        assertThrows(IllegalArgumentException.class, () -> CohortLoader.alignSource(duplicatePatient, duplicatePatient));
    }

    @Test
    void rejectsAConflictingReferenceGroup() {
        var service = JsonParser.parseString("""
                {"comparison_groups":["no_recorded_prior_visits", "any_recorded_prior_visit"],
                 "reference_group":"any_recorded_prior_visit"}
                """).getAsJsonObject();
        assertThrows(IllegalArgumentException.class, () -> AnalysisConfig.validateHistoryReference(service));
        service.addProperty("reference_group", "no_recorded_prior_visits");
        AnalysisConfig.validateHistoryReference(service);
    }

    @Test
    void rejectsOverlappingAndIncompleteInpatientRanges() {
        var groups = JsonParser.parseString("""
                [{"label":"0-1","minimum":0,"maximum":1},{"label":"1+","minimum":1,"maximum":null}]
                """).getAsJsonArray();
        assertThrows(IllegalArgumentException.class, () -> AnalysisConfig.validateInpatientGroups(groups));
        groups.get(1).getAsJsonObject().addProperty("minimum", 3);
        assertThrows(IllegalArgumentException.class, () -> AnalysisConfig.validateInpatientGroups(groups));
        groups.get(1).getAsJsonObject().addProperty("minimum", 2);
        AnalysisConfig.validateInpatientGroups(groups);
    }

    @Test
    void rejectsMissingAndDuplicateLaboratoryCombinations() {
        var groups = JsonParser.parseString("""
                [{"label":"neither","a1c_recorded":false,"glucose_recorded":false},
                 {"label":"a1c_only","a1c_recorded":true,"glucose_recorded":false},
                 {"label":"glucose_only","a1c_recorded":false,"glucose_recorded":true}]
                """).getAsJsonArray();
        var clinical = new JsonObject();
        clinical.add("recording_groups", groups);
        clinical.addProperty("recording_reference_group", "neither");
        assertThrows(IllegalArgumentException.class, () -> AnalysisConfig.validateRecordingGroups(clinical));
        groups.add(JsonParser.parseString("""
                {"label":"both","a1c_recorded":true,"glucose_recorded":false}
                """));
        assertThrows(IllegalArgumentException.class, () -> AnalysisConfig.validateRecordingGroups(clinical));
        groups.get(3).getAsJsonObject().addProperty("glucose_recorded", true);
        AnalysisConfig.validateRecordingGroups(clinical);
        for (String wrong : List.of("unknown", "a1c_only", "unexpected")) {
            clinical.addProperty("recording_reference_group", wrong);
            var exception = assertThrows(IllegalArgumentException.class,
                    () -> AnalysisConfig.validateRecordingGroups(clinical));
            assertTrue(exception.getMessage().contains("recording_reference_group must be neither"));
        }
        clinical.addProperty("recording_reference_group", "neither");
        groups.get(1).getAsJsonObject().addProperty("label", "both");
        groups.get(3).getAsJsonObject().addProperty("label", "a1c_only");
        var exception = assertThrows(IllegalArgumentException.class, () -> AnalysisConfig.validateRecordingGroups(clinical));
        assertTrue(exception.getMessage().contains("recording_groups label"));
    }

    @Test
    void rejectsDuplicateReservedAndMisleadingStayLabels() {
        var groups = JsonParser.parseString("""
                [{"label":"1-3","minimum":1,"maximum":3},{"label":"8-14","minimum":8,"maximum":14}]
                """).getAsJsonArray();
        AnalysisConfig.validateStayGroups(groups);
        for (String wrong : List.of("8-14", "missing", "outside_configured_range", "2-3")) {
            groups.get(0).getAsJsonObject().addProperty("label", wrong);
            var exception = assertThrows(IllegalArgumentException.class, () -> AnalysisConfig.validateStayGroups(groups));
            assertTrue(exception.getMessage().contains("stay_groups"));
        }
    }

    @Test
    void preflightsExplicitDestinationsAcrossOutputDirectories() throws IOException {
        Path train = directory.resolve("arff/train.arff");
        Path summary = directory.resolve("tables/bin_summary.csv");
        Files.createDirectories(train.getParent());
        Files.writeString(train, "old");
        Files.createDirectories(summary);
        var artifacts = new LinkedHashMap<Path, byte[]>();
        artifacts.put(train, new byte[] {'n'});
        artifacts.put(summary, new byte[] {'b'});
        assertThrows(FileAlreadyExistsException.class, () -> ArtifactBundle.writeFiles(artifacts, true));
        assertEquals("old", Files.readString(train));
        Files.delete(summary);
        ArtifactBundle.writeFiles(artifacts, true);
        ArtifactBundle.writeFiles(artifacts, false);
        assertEquals("n", Files.readString(train));
        assertEquals("b", Files.readString(summary));
    }

    @Test
    void preflightsConflictsBeforeWritingAndRequiresExplicitOverwrite() throws IOException {
        var file = directory.resolve("existing.csv");
        Files.writeString(file, "old");
        var artifacts = new LinkedHashMap<Path, byte[]>();
        artifacts.put(Path.of("new.csv"), new byte[] {'n'});
        artifacts.put(Path.of("existing.csv"), new byte[] {'x'});
        assertThrows(FileAlreadyExistsException.class, () -> ArtifactBundle.write(directory, artifacts, false));
        assertEquals("old", Files.readString(file));
        assertFalse(Files.exists(directory.resolve("new.csv")));
        ArtifactBundle.write(directory, artifacts, true);
        assertEquals("x", Files.readString(file));
        var modified = Files.getLastModifiedTime(file);
        ArtifactBundle.write(directory, artifacts, false);
        assertEquals(modified, Files.getLastModifiedTime(file));
    }

    @Test
    void blockedParentDoesNotReplaceAnEarlierArtifact() throws IOException {
        Path table = directory.resolve("table.csv");
        Files.writeString(table, "old");
        Files.writeString(directory.resolve("blocked"), "regular file");
        var artifacts = new LinkedHashMap<Path, byte[]>();
        artifacts.put(Path.of("table.csv"), bytes("new"));
        artifacts.put(Path.of("blocked", "other.csv"), bytes("second"));
        assertThrows(NotDirectoryException.class, () -> ArtifactBundle.write(directory, artifacts, true));
        assertEquals("old", Files.readString(table));
    }

    @Test
    void interruptedPublishLeavesDetectableManifestMismatchAndCanBeRetried() throws IOException {
        Path table = directory.resolve("table.csv");
        Path manifest = directory.resolve("manifest.json");
        Files.writeString(table, "old");
        String previousManifest = manifestFor(bytes("old"));
        Files.writeString(manifest, previousManifest);

        var artifacts = new LinkedHashMap<Path, byte[]>();
        artifacts.put(Path.of("table.csv"), bytes("new"));
        artifacts.put(Path.of("manifest.json"), bytes(manifestFor(bytes("new"))));
        var error = assertThrows(IOException.class, () -> ArtifactBundle.write(
                directory, artifacts, true, (staged, destination, replace) -> {
                    if (destination.equals(manifest)) {
                        throw new IOException("Simulated publish failure");
                    }
                    try (var files = Files.list(directory)) {
                        assertEquals(2, files.filter(path -> path.toString().endsWith(".tmp")).count());
                    }
                    Files.move(staged, destination, StandardCopyOption.REPLACE_EXISTING);
                }));
        assertTrue(error.getMessage().contains("Retry the export"));
        assertEquals("new", Files.readString(table));
        assertEquals(previousManifest, Files.readString(manifest));
        assertNotEquals(manifestFor(Files.readAllBytes(table)), Files.readString(manifest));
        try (var files = Files.list(directory)) {
            assertEquals(List.of(manifest, table), files.sorted().toList());
        }

        ArtifactBundle.write(directory, artifacts, true);
        assertEquals(manifestFor(Files.readAllBytes(table)), Files.readString(manifest));
    }

    @Test
    void configurationNewlinesAreCompatibleButRawChangesAreRejected() throws IOException {
        Path config = Files.createDirectory(directory.resolve("config")).resolve("preparation.json");
        String lf = "{\n  \"seed\": 42\n}\n";
        String crlf = lf.replace("\n", "\r\n");
        Files.writeString(config, lf);
        var input = new InputFiles(directory);
        var entry = new JsonObject();
        String relative = "config/preparation.json";
        entry.addProperty("path", relative);
        entry.addProperty("sha256", InputFiles.sha256(bytes(lf)));
        input.readPreparationConfig(entry);
        Files.writeString(config, crlf);
        input.readPreparationConfig(entry);
        assertEquals(InputFiles.sha256(bytes(lf)), input.checksums().get(relative));
        input.verifyUnchanged();

        entry.addProperty("sha256", InputFiles.sha256(bytes(crlf)));
        Files.writeString(config, lf);
        input.readPreparationConfig(entry);
        Files.writeString(config, lf.replace("42", "43"));
        assertThrows(IOException.class, () -> new InputFiles(directory).readPreparationConfig(entry));
        assertThrows(IOException.class, input::verifyUnchanged);

        Path raw = Files.createDirectory(directory.resolve("raw")).resolve("data.csv");
        Files.writeString(raw, "id,value\n1,2\n");
        var rawInput = new InputFiles(directory);
        rawInput.read("raw/data.csv");
        Files.writeString(raw, "id,value\r\n1,2\r\n");
        assertThrows(IOException.class, rawInput::verifyUnchanged);
        assertFalse(InputFiles.matchesInputChecksum("raw/data.csv", Files.readAllBytes(raw),
                InputFiles.sha256(bytes("id,value\n1,2\n"))));
    }

    @Test
    void bothArffWritersVerifyHeaderValuesMissingnessAndWeights() throws IOException {
        String header = "@relation sample\n@attribute value numeric\n@attribute class {no,yes}\n@data\n";
        var instances = ArffFiles.readClassified(new StringReader(header + "123,yes,{2}\n?,no\n"), "sample");
        Path destination = directory.resolve("sample.arff");
        var encoded = ArffFiles.encodeVerified(instances, destination);
        ArffFiles.writeVerified(destination, instances);
        var written = ArffFiles.readClassified(destination);
        ArffFiles.requireSameHeader(instances, written, "sample");
        assertArrayEquals(instances.instance(0).toDoubleArray(), written.instance(0).toDoubleArray());
        assertTrue(written.instance(1).isMissing(0));
        assertEquals(2.0, written.instance(0).weight());

        var imprecise = ArffFiles.readClassified(new StringReader(header + "0.12345678912345,yes\n"), "precision");
        byte[] before = Files.readAllBytes(destination);
        assertThrows(IOException.class, () -> ArffFiles.encodeVerified(imprecise, destination));
        assertThrows(IOException.class, () -> ArffFiles.writeVerified(destination, imprecise));
        assertArrayEquals(before, Files.readAllBytes(destination));
        assertTrue(InputFiles.text(encoded).contains("123,yes,{2}"));
    }

    private static String manifestFor(byte[] data) {
        return "{\"artifact_sha256\":{\"table.csv\":\"" + InputFiles.sha256(data) + "\"}}";
    }

    private static byte[] bytes(String text) {
        return text.getBytes(StandardCharsets.UTF_8);
    }

    @Test
    void detectsAnInputChangedAfterReading() throws IOException {
        var file = directory.resolve("data.csv");
        Files.writeString(file, "a,b\n1,2\n");
        var input = new InputFiles(directory);
        input.read("data.csv");
        input.verifyUnchanged();
        Files.writeString(file, "a,b\n1,3\n");
        assertThrows(IOException.class, input::verifyUnchanged);
    }

    @Test
    void keepsGeneratedTablesAndFiguresInThePhaseDirectory() {
        var bundle = new ArtifactBundle(ArtifactBundle.Phase.EDA);
        assertEquals(Path.of("eda", "java", "cohort_flow.csv"), bundle.tablePath("cohort_flow"));
        assertEquals(Path.of("eda", "java", "outcome_distribution.png"), bundle.figurePath("outcome_distribution"));
        assertThrows(IllegalArgumentException.class, () -> bundle.tablePath("../index"));
    }

    private static CsvTable keys(String rows) throws IOException {
        return CsvTable.parse("encounter_id,patient_nbr\n" + rows, "keys.csv");
    }
}
