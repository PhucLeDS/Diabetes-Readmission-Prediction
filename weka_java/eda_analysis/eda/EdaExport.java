package eda;

import java.io.IOException;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import shared.ArtifactBundle;
import shared.CohortLoader;
import shared.CsvTable;
import shared.PreparedCohort;

/** Exports the complete cohort EDA as CSV and PNG with report content. */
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

    public static Path export(Path root, Path output, boolean overwrite) throws IOException {
        return export(CohortLoader.load(root), output, overwrite).manifest();
    }

    public static String exportSection(PreparedCohort cohort, Path output, boolean overwrite) throws IOException {
        return export(cohort, output, overwrite).section();
    }

    private record Export(Path manifest, String section) {}

    private static Export export(PreparedCohort cohort, Path output, boolean overwrite) throws IOException {
        var data = cohort;
        var tables = buildTables(data);
        var bundle = new ArtifactBundle(ArtifactBundle.Phase.EDA);
        for (var item : tables.entrySet()) {
            bundle.addTable(item.getKey(), item.getValue());
        }
        var figures = EdaFigures.build(tables, data.prepared().rows().size());
        for (var item : figures.entrySet()) {
            bundle.addFigure(item.getKey(), item.getValue().image());
        }
        String section = EdaReport.render(bundle, tables, figures);
        var scope = ArtifactBundle.Scope.fullCohort(cohort, null);
        Path manifest = bundle.publish(output, "eda_manifest", cohort, scope, overwrite);
        return new Export(manifest, section);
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
    }
}
