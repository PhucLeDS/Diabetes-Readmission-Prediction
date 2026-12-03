package discretization;

import data_mining.PreparationSplits;
import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import shared.ArffFiles;
import shared.InputFiles;
import shared.ReadmissionTarget;
import weka.core.Attribute;
import weka.core.DenseInstance;
import weka.core.Instances;

import static org.junit.jupiter.api.Assertions.*;

class MixedDiscretizerTest {
    @Test
    void transformsFixedBinBoundariesAndKeepsMissingValuesAndOrder() {
        var attributes = new ArrayList<Attribute>();
        MixedDiscretizer.config().keySet().forEach(name -> attributes.add(new Attribute(name)));
        attributes.add(new Attribute("class", List.of("not_readmitted", "readmitted")));
        var train = new Instances("mining", attributes, 4);
        train.setClassIndex(train.numAttributes() - 1);
        int stay = train.attribute("time_in_hospital").index();
        double[] stays = {2.49, 2.5, 5.5, 9.5};
        for (int row = 0; row < stays.length; row++) {
            double[] values = new double[train.numAttributes()];
            values[stay] = stays[row];
            values[train.classIndex()] = row % 2;
            train.add(new DenseInstance(1, values));
        }
        var discretizer = new MixedDiscretizer().fit(train);
        var validation = new Instances(train);
        validation.instance(1).setMissing(stay);
        var result = discretizer.transform(validation);
        assertEquals("bin_0", result.instance(0).stringValue(stay));
        assertTrue(result.instance(1).isMissing(stay));
        assertEquals("bin_2", result.instance(2).stringValue(stay));
        assertEquals("bin_3", result.instance(3).stringValue(stay));
        assertEquals("bin_1", discretizer.transform(train).instance(1).stringValue(stay));
        for (int row = 0; row < stays.length; row++) {
            assertEquals(validation.instance(row).classValue(), result.instance(row).classValue());
        }
        for (double invalid : new double[] {Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY}) {
            validation.instance(1).setValue(stay, invalid);
            var error = assertThrows(IllegalArgumentException.class, () -> discretizer.transform(validation));
            assertTrue(error.getMessage().contains("time_in_hospital"));
            assertThrows(IllegalArgumentException.class, () -> new MixedDiscretizer().fit(validation));
        }
    }

    @Test
    void rejectsEachChangedHandoffTable(@TempDir Path root) throws IOException {
        Path audit = root.resolve(PreparationSplits.ARFF_AUDIT_PATH);
        Files.createDirectories(audit.getParent());
        byte[] auditBytes = """
                {"datasets":{
                    "train":{"rows":1,"attributes":2,"schema_source":"train"},
                    "validation":{"rows":1,"attributes":2,"schema_source":"train"}
                }}
                """.getBytes(StandardCharsets.UTF_8);
        Files.write(audit, auditBytes);

        Path arffDirectory = Files.createDirectory(root.resolve("arff"));
        Path tableDirectory = Files.createDirectory(root.resolve("tables"));
        String header = """
                @relation handoff
                @attribute stays {bin_0,bin_1}
                @attribute class {not_readmitted,readmitted}
                @data
                """;
        String trainArff = header + "bin_0,not_readmitted\n";
        String validationArff = header + "bin_1,readmitted\n";
        var train = ArffFiles.readClassified(new StringReader(trainArff), "train");
        var validation = ArffFiles.readClassified(new StringReader(validationArff), "validation");
        var arff = Map.of("train", trainArff.getBytes(StandardCharsets.UTF_8),
                "validation", validationArff.getBytes(StandardCharsets.UTF_8));
        for (var entry : arff.entrySet()) {
            Files.write(arffDirectory.resolve(entry.getKey() + ".arff"), entry.getValue());
        }

        var tables = new java.util.LinkedHashMap<String, byte[]>();
        for (String name : List.of("discretization_cut_points.csv", "discretization_bin_summary.csv",
                "readmission_rates_by_bin.csv", "discretization_split_audit.csv")) {
            byte[] data = ("file\n" + name + "\n").getBytes(StandardCharsets.UTF_8);
            tables.put(name, data);
            Files.write(tableDirectory.resolve(name), data);
        }
        var labels = List.of("not_readmitted", "readmitted");
        var target = new ReadmissionTarget(Map.of("NO", labels.get(0), "<30", labels.get(1), ">30", labels.get(1)),
                labels.get(1), labels);
        var splits = new PreparationSplits.Development(train, validation, target, InputFiles.sha256(auditBytes));
        Files.write(arffDirectory.resolve(DiscretizationHandoff.MANIFEST), DiscretizationHandoff.encode(splits, arff, tables));

        var valid = DiscretizationHandoff.load(arffDirectory, tableDirectory, new InputFiles(root));
        assertEquals(1, valid.validation().numInstances());
        assertArrayEquals(tables.get("discretization_bin_summary.csv"), valid.binSummary());

        for (var entry : tables.entrySet()) {
            Path table = tableDirectory.resolve(entry.getKey());
            Files.writeString(table, "file\nchanged\n");
            var failure = assertThrows(IOException.class,
                    () -> DiscretizationHandoff.load(arffDirectory, tableDirectory, new InputFiles(root)));
            assertTrue(failure.getMessage().contains(entry.getKey()));
            Files.write(table, entry.getValue());
        }
    }
}
