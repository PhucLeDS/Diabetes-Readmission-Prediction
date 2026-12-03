package shared;

import benchmarking.ValidationGroupOutcomes;
import clustering.ClusteringReport;
import data_mining.PreparationSplits;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.LinkedHashMap;

/** Reproduces the extra aggregate tables included in the Markdown reports. */
public final class ReportSupplement {
    private ReportSupplement() {}

    public static void main(String[] args) throws Exception {
        if (args.length > 1 || args.length == 1 && !args[0].equals("--overwrite")) {
            throw new IllegalArgumentException("Usage: ReportSupplement [--overwrite]");
        }
        var root = Path.of(".");
        var inputs = new InputFiles(root);
        var output = root.resolve("outputs/report_supplement");
        var artifacts = new LinkedHashMap<Path, byte[]>();

        var groups = ValidationGroupOutcomes.build(root, inputs);
        artifacts.put(output.resolve("model_training/validation-group-outcomes.csv"),
                groups.toCsv().getBytes(StandardCharsets.UTF_8));

        var clustering = ClusteringReport.buildTables(new PreparationSplits(inputs),
                root.resolve("data/weka"), true);
        for (var entry : clustering.entrySet()) {
            String name = entry.getKey().replace(".csv", "_including_refit.csv");
            artifacts.put(output.resolve("data_mining").resolve(name),
                    entry.getValue().toCsv().getBytes(StandardCharsets.UTF_8));
        }
        inputs.requireSeparateOutputs(artifacts.keySet());
        inputs.verifyUnchanged();
        ArtifactBundle.writeFiles(artifacts, args.length == 1);
        System.out.println("Supplemental aggregate tables: " + output.toAbsolutePath().normalize());
    }
}
