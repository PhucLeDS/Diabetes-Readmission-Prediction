package analysis;

import java.io.IOException;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import shared.ArtifactBundle;
import shared.CohortLoader;
import shared.CsvTable;
import shared.PreparedCohort;

public final class AnalysisExport {
    private AnalysisExport() {}

    static Map<String, CsvTable> buildTables(AnalysisData data) {
        var tables = new LinkedHashMap<String, CsvTable>();
        CohortAnalysis.addTables(data, tables);
        ServiceAnalysis.addTables(data, tables);
        ClinicalAnalysis.addTables(data, tables);
        DiagnosisAnalysis.addTables(data, tables);
        tables.put("analysis_evaluation_map", EvaluationMap.build(data, tables));
        return tables;
    }

    public static Path export(Path root, Path output, boolean overwrite) throws IOException {
        return export(root, CohortLoader.load(root), output, overwrite).manifest();
    }

    public static String exportSection(Path root, PreparedCohort cohort, Path output, boolean overwrite)
            throws IOException {
        return export(root, cohort, output, overwrite).section();
    }

    private record Export(Path manifest, String section) {}

    private static Export export(Path root, PreparedCohort cohort, Path output, boolean overwrite) throws IOException {
        var data = new AnalysisData(root, cohort);
        var tables = buildTables(data);
        var bundle = new ArtifactBundle(ArtifactBundle.Phase.ANALYSIS);
        for (var entry : tables.entrySet()) {
            bundle.addTable(entry.getKey(), entry.getValue());
        }
        var figures = AnalysisFigures.build(tables, data);
        for (var entry : figures.entrySet()) {
            bundle.addFigure(entry.getKey(), entry.getValue().image());
        }
        String section = AnalysisReport.render(bundle, data, tables, figures);
        var scope = ArtifactBundle.Scope.fullCohort(cohort, data.configuration);
        Path manifest = bundle.publish(output, "analysis_manifest", cohort, scope, overwrite, data.inputs);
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
                throw new IllegalArgumentException("Usage: AnalysisExport [--output-dir <directory>] [--overwrite]");
            }
        }
        System.out.println("Analysis manifest: " + export(root, output, overwrite));
    }
}
