package pattern_mining;

import java.io.IOException;
import discretization.DiscretizationHandoff;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import pattern_mining.AssociationApriori.Condition;
import data_mining.MiningEvidence;
import shared.CsvTable;
import shared.InputFiles;
import pattern_mining.AssociationRuleEvaluation.Metrics;
import shared.ProfileTable;

final class AssociationReportFiles {
    private AssociationReportFiles() {}

    static final List<String> METRIC_COLUMNS = List.of(
            "rows", "antecedent_count", "joint_count", "target_count", "coverage",
            "support", "confidence", "baseline", "lift", "leverage", "risk_difference_pp");

    record Source(AssociationDataset dataset, Map<Condition, String> binLabels, InputFiles inputs) {}

    static Source load(AssociationSettings settings) throws IOException {
        var files = new InputFiles(Path.of("."));
        Path path = settings.binMappingCsv().toAbsolutePath().normalize();
        var split = DiscretizationHandoff.load(settings.inputDirectory(), path.getParent(), files);
        Path canonical = path.resolveSibling(AssociationSettings.DEFAULT_BIN_MAPPING.getFileName());
        if (!path.equals(canonical) && !Arrays.equals(split.binSummary(), files.read(path.toString()))) {
            throw new IOException("Bin summary differs from the verified Discretization handoff: " + path);
        }
        var dataset = AssociationDataset.fromVerified(split, settings.inputDirectory(), files);
        files.verifyUnchanged();
        return new Source(dataset, loadBinLabels(split.binSummary(), path), files);
    }

    private static Map<Condition, String> loadBinLabels(byte[] bytes, Path path) throws IOException {
        CsvTable table = CsvTable.parse(InputFiles.text(bytes), path.toString());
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

    static byte[] csvBytes(List<String> header, List<List<Object>> rows) throws IOException {
        var table = new ProfileTable(header.toArray(String[]::new));
        for (var row : rows) {
            table.add(row.toArray());
        }
        return table.csv().toCsv().getBytes(StandardCharsets.UTF_8);
    }

    static void publish(MiningEvidence report, AssociationSettings settings, Source source,
                        Map<Path, byte[]> artifacts) throws IOException {
        Path manifest = settings.inputDirectory().resolve(DiscretizationHandoff.MANIFEST);
        report.publish(settings.outputCsv().toAbsolutePath().normalize().getParent(), source.inputs(),
                artifacts, manifest, false, settings.overwrite(),
                settings.inputDirectory().resolve("test.arff"), SelectedRules.CONFIG_PATH);
    }

    static void appendMetrics(List<Object> row, Metrics metrics, boolean includeTargetCount) {
        row.addAll(List.of(metrics.rows(), metrics.antecedentCount(), metrics.jointCount()));
        if (includeTargetCount) {
            row.add(metrics.targetCount());
        }
        row.addAll(List.of(metrics.coverage(), metrics.support(), metrics.confidence(), metrics.baseline(),
                metrics.lift(), metrics.leverage(), metrics.riskDifferencePp()));
    }
}
