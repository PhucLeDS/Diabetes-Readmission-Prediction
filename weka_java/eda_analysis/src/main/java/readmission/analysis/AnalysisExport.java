package readmission.analysis;

import java.io.IOException;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import readmission.shared.ArtifactBundle;
import readmission.shared.CohortLoader;
import readmission.shared.CsvTable;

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
        var data = new AnalysisData(CohortLoader.load(root));
        var tables = buildTables(data);
        var bundle = new ArtifactBundle(ArtifactBundle.Phase.ANALYSIS);
        for (var entry : tables.entrySet()) {
            bundle.addTable(entry.getKey(), entry.getValue());
        }
        var figures = AnalysisFigures.build(tables, data);
        for (var entry : figures.entrySet()) {
            bundle.addFigure(entry.getKey(), entry.getValue().image());
        }
        AnalysisReport.addTo(bundle, data, tables, figures);
        return bundle.publish(output, "analysis_manifest", data.cohort, overwrite);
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
        System.out.println("Open the Analysis report: " + output.toAbsolutePath().normalize()
                .resolve(new ArtifactBundle(ArtifactBundle.Phase.ANALYSIS).reportDirectory()).resolve("index.html"));
    }
}
