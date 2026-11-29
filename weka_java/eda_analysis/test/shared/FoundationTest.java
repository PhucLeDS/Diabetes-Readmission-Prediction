package shared;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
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
        assertThrows(IllegalArgumentException.class, () -> AnalysisConfig.validateRecordingGroups(groups));
        groups.add(JsonParser.parseString("""
                {"label":"both","a1c_recorded":true,"glucose_recorded":false}
                """));
        assertThrows(IllegalArgumentException.class, () -> AnalysisConfig.validateRecordingGroups(groups));
        groups.get(3).getAsJsonObject().addProperty("glucose_recorded", true);
        AnalysisConfig.validateRecordingGroups(groups);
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
    void keepsReportFilesUnderTheHtmlPhaseDirectory() {
        var bundle = new ArtifactBundle(ArtifactBundle.Phase.EDA);
        assertEquals(Path.of("html", "eda", "java"), bundle.reportDirectory());
        assertThrows(IllegalArgumentException.class, () -> bundle.addReportFile("../index.html", ""));
        assertThrows(IllegalArgumentException.class, () -> bundle.addReportFile("index.csv", ""));
        bundle.addReportFile("index.html", "<h1>EDA</h1>");
        assertThrows(IllegalArgumentException.class, () -> bundle.addReportFile("index.html", ""));
    }

    private static CsvTable keys(String rows) throws IOException {
        return CsvTable.parse("encounter_id,patient_nbr\n" + rows, "keys.csv");
    }
}
