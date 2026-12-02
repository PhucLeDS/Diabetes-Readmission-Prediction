package feature_selection;

import java.nio.file.Path;
import shared.ArffFiles;
import shared.ProfileTable;
import shared.ReadmissionTarget;

/** Exports the Symmetrical Uncertainty ranking fitted on the original Train predictors. */
public final class FeatureSelectionReport {
    private FeatureSelectionReport() {}

    public static void main(String[] args) throws Exception {
        if (args.length > 2) {
            throw new IllegalArgumentException("Usage: FeatureSelectionReport [input-dir] [output-dir]");
        }
        Path input = args.length > 0 ? Path.of(args[0]) : Path.of("data", "weka");
        Path output = args.length > 1 ? Path.of(args[1]) : Path.of("outputs", "data_mining");
        var train = ArffFiles.readClassified(input.resolve("train.arff"));
        if (train.numAttributes() != 33 || !ReadmissionTarget.COLUMN.equals(train.classAttribute().name())) {
            throw new IllegalArgumentException("Expected 32 Preparation predictors followed by class.");
        }
        var selector = new SymmetricalUncertaintySelector();
        selector.fit(train);

        var ranking = new ProfileTable("fit_split", "rank", "predictor", "symmetrical_uncertainty", "selected");
        for (var score : selector.ranking()) {
            ranking.add("train", score.rank, score.feature, score.score, score.selected);
        }
        Path report = output.resolve("feature_selection_ranking.csv");
        ranking.csv().write(report);
        System.out.println("Feature Selection ranking: " + report.toAbsolutePath());
    }
}
