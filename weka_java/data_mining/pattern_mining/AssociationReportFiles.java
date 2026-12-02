package pattern_mining;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import pattern_mining.AssociationApriori.Condition;
import shared.CsvTable;
import shared.ProfileTable;

final class AssociationReportFiles {
    private AssociationReportFiles() {}

    static Map<Condition, String> loadBinLabels(Path path) throws IOException {
        if (Files.notExists(path)) {
            System.out.println("[BINS] Mapping file not found. Showing raw bin IDs.");
            return Map.of();
        }
        CsvTable table = CsvTable.read(path);
        int feature = table.column("feature");
        int bin = table.column("bin_id");
        int display = table.column("display_name");
        var labels = new HashMap<Condition, String>();
        for (var row : table.rows()) {
            if (!row.get(display).isBlank()) {
                var condition = new Condition(row.get(feature), row.get(bin));
                if (labels.putIfAbsent(condition, row.get(display)) != null) {
                    throw new IOException("Duplicate bin label in " + path + ": " + condition);
                }
            }
        }
        return labels;
    }

    static void writeCsv(Path output, List<String> header, List<List<Object>> rows) throws IOException {
        var table = new ProfileTable(header.toArray(String[]::new));
        for (var row : rows) {
            table.add(row.toArray());
        }
        table.csv().write(output);
    }

    static void requireSeparateOutputs(AssociationSettings settings, Path... outputs) throws IOException {
        Path root = settings.inputDirectory();
        var inputs = List.of(root.resolve("train.arff"), root.resolve("validation.arff"),
                root.resolve("test.arff"), settings.binMappingCsv(), SelectedRules.CONFIG_PATH);
        for (int i = 0; i < outputs.length; i++) {
            Path output = outputs[i];
            for (Path input : inputs) {
                if (sameFile(output, input)) {
                    throw new IOException("Output points to an input file: " + input);
                }
            }
            for (int j = 0; j < i; j++) {
                if (sameFile(output, outputs[j])) {
                    throw new IOException("Report outputs must be different files: " + output);
                }
            }
        }
    }

    private static boolean sameFile(Path a, Path b) throws IOException {
        return a.toAbsolutePath().normalize().equals(b.toAbsolutePath().normalize())
                || (Files.exists(a) && Files.exists(b) && Files.isSameFile(a, b));
    }
}
