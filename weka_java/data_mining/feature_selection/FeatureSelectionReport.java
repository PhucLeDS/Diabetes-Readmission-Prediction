package feature_selection;

import data_mining.PreparationSplits;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Map;
import shared.ArtifactBundle;
import shared.InputFiles;
import shared.ProfileTable;

/** Exports the Symmetrical Uncertainty ranking fitted on the original Train predictors. */
public final class FeatureSelectionReport {
    private FeatureSelectionReport() {}

    public static void main(String[] args) throws Exception {
        boolean overwrite = Arrays.asList(args).contains("--overwrite");
        var positional = Arrays.stream(args).filter(arg -> !arg.equals("--overwrite")).toList();
        if (positional.size() > 2 || positional.stream().anyMatch(arg -> arg.startsWith("--"))) {
            throw new IllegalArgumentException("Usage: FeatureSelectionReport [input-dir] [output-dir] [--overwrite]");
        }
        Path input = positional.size() > 0 ? Path.of(positional.get(0)) : Path.of("data", "weka");
        Path output = positional.size() > 1 ? Path.of(positional.get(1)) : Path.of("outputs", "data_mining");
        var inputs = new InputFiles(Path.of("."));
        var train = new PreparationSplits(inputs).loadTraining(input);
        var selector = new SymmetricalUncertaintySelector();
        selector.fit(train);

        var ranking = new ProfileTable("fit_split", "rank", "predictor", "symmetrical_uncertainty", "selected");
        for (var score : selector.ranking()) {
            ranking.add("train", score.rank, score.feature, score.score, score.selected);
        }
        Path report = output.resolve("feature_selection_ranking.csv");
        inputs.requireSeparateOutputs(java.util.List.of(report));
        inputs.verifyUnchanged();
        ArtifactBundle.writeFiles(Map.of(report, ranking.csv().toCsv().getBytes(StandardCharsets.UTF_8)), overwrite);
        System.out.println("Feature Selection ranking: " + report.toAbsolutePath());
    }
}
