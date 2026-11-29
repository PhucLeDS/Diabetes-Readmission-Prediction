package readmission.eda;

import java.io.IOException;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import readmission.shared.ArtifactBundle;
import readmission.shared.CohortLoader;
import readmission.shared.CsvTable;
import readmission.shared.PreparedCohort;

/** Exports the complete cohort EDA as CSV, PNG, and an offline HTML report. */
public final class EdaExport {
    private EdaExport() {}

    static Map<String, CsvTable> buildTables(PreparedCohort data) throws IOException {
        var tables = new LinkedHashMap<>(EdaOverview.build(data));
        DiagnosisDetail.addTables(data, tables);
        MedicationDetail.addTables(data, tables);
        RelationshipProfile.addTables(data, tables);
        EdaFindings.addTables(data, tables);
        return tables;
    }

    public static Path export(Path projectRoot, Path output, boolean overwrite) throws IOException {
        var data = CohortLoader.load(projectRoot);
        var tables = buildTables(data);
        var bundle = new ArtifactBundle(ArtifactBundle.Phase.EDA);
        for (var item : tables.entrySet()) {
            bundle.addTable(item.getKey(), item.getValue());
        }
        var figures = EdaFigures.build(tables, data.prepared().rows().size());
        for (var item : figures.entrySet()) {
            bundle.addFigure(item.getKey(), item.getValue().image());
        }
        EdaReport.addTo(bundle, tables, figures);
        return bundle.publish(output, "eda_manifest", data, overwrite);
    }

    public static void main(String[] args) throws IOException {
        Path root = Path.of("").toAbsolutePath();
        Path output = root.resolve("outputs");
        boolean overwrite = false;
        for (int index = 0; index < args.length; index++) {
            if ("--overwrite".equals(args[index])) {
                overwrite = true;
            } else if ("--output-dir".equals(args[index]) && index + 1 < args.length
                    && !args[index + 1].startsWith("--")) {
                output = Path.of(args[++index]);
            } else {
                throw new IllegalArgumentException("Usage: EdaExport [--output-dir <directory>] [--overwrite]");
            }
        }
        System.out.println("EDA manifest: " + export(root, output, overwrite));
        System.out.println("Open the EDA report: " + output.toAbsolutePath().normalize()
                .resolve(new ArtifactBundle(ArtifactBundle.Phase.EDA).reportDirectory()).resolve("index.html"));
    }
}
