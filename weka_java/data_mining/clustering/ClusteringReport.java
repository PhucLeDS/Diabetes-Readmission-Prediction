package clustering;

import data_mining.PreparationSplits;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import data_mining.MiningEvidence;
import shared.CsvTable;
import shared.InputFiles;
import shared.ProfileTable;
import weka.core.Instances;

/** Reports the Train fit and, on request, the Train + Validation refit. */
public final class ClusteringReport {
    private ClusteringReport() {}

    public static void main(String[] args) throws Exception {
        var options = new ArrayList<String>();
        var positional = new ArrayList<String>();
        for (String arg : args) {
            (arg.startsWith("--") ? options : positional).add(arg);
        }
        if (positional.size() > 2 || options.stream().anyMatch(
                arg -> !arg.equals("--overwrite") && !arg.equals("--include-refit"))) {
            throw new IllegalArgumentException(
                    "Usage: ClusteringReport [input-dir] [output-dir] [--include-refit] [--overwrite]");
        }
        Path input = positional.size() > 0 ? Path.of(positional.get(0)) : Path.of("data", "weka");
        Path output = positional.size() > 1 ? Path.of(positional.get(1)) : Path.of("outputs", "data_mining");
        var inputs = new InputFiles(Path.of("."));
        boolean includeRefit = options.contains("--include-refit");
        var tables = buildTables(new PreparationSplits(inputs), input, includeRefit);
        var artifacts = new LinkedHashMap<Path, byte[]>();
        for (var entry : tables.entrySet()) {
            artifacts.put(output.resolve(entry.getKey()), entry.getValue().toCsv().getBytes(StandardCharsets.UTF_8));
        }
        MiningEvidence.CLUSTERING.publish(output, inputs, artifacts, null, includeRefit, options.contains("--overwrite"));
        System.out.println("Clustering reports: " + output.toAbsolutePath());
    }

    public static LinkedHashMap<String, CsvTable> buildTables(PreparationSplits preparation, Path input,
                                                               boolean includeRefit) throws Exception {
        var development = preparation.loadDevelopment(input);
        Instances trainValidation = includeRefit ? preparation.loadTrainValidation(input) : null;

        var fits = new ProfileTable("fit_split", "seed", "requested_k", "actual_clusters",
                "max_iterations", "squared_error", "selected");
        var header = new ArrayList<>(java.util.List.of("fit_split", "split", "cluster", "rows"));
        UtilizationKMeansClusterer.CLUSTER_FEATURES.forEach(feature -> header.add("mean_" + feature));
        var profiles = new ProfileTable(header.toArray(String[]::new));
        var clusterer = fitAndProfile(fits, profiles, "train", development.train());
        addProfiles(profiles, "train", "validation", development.validation(), clusterer.transform(development.validation()));
        if (includeRefit) {
            fitAndProfile(fits, profiles, "train_validation", trainValidation);
        }

        var tables = new LinkedHashMap<String, CsvTable>();
        tables.put("clustering_fit.csv", fits.csv());
        tables.put("cluster_profiles.csv", profiles.csv());
        return tables;
    }

    private static UtilizationKMeansClusterer fitAndProfile(ProfileTable fits, ProfileTable profiles,
                                                            String fitSplit, Instances data) throws Exception {
        var clusterer = new UtilizationKMeansClusterer(42);
        int[] labels = clusterer.fitTransform(data);
        for (var run : clusterer.runs()) {
            fits.add(fitSplit, run.seed(), UtilizationKMeansClusterer.N_CLUSTERS,
                    run.clusters(), UtilizationKMeansClusterer.MAX_ITERATIONS,
                    run.squaredError(), run.seed() == clusterer.selectedSeed());
        }
        addProfiles(profiles, fitSplit, fitSplit, data, labels);
        return clusterer;
    }

    private static void addProfiles(ProfileTable profiles, String fitSplit, String split, Instances data, int[] labels) {
        var features = UtilizationKMeansClusterer.CLUSTER_FEATURES;
        int[] columns = features.stream().mapToInt(name -> data.attribute(name).index()).toArray();
        int[] counts = new int[UtilizationKMeansClusterer.N_CLUSTERS];
        double[][] sums = new double[counts.length][columns.length];
        for (int row = 0; row < labels.length; row++) {
            int cluster = labels[row];
            counts[cluster]++;
            for (int column = 0; column < columns.length; column++) {
                sums[cluster][column] += data.instance(row).value(columns[column]);
            }
        }

        for (int cluster = 0; cluster < counts.length; cluster++) {
            var row = new ArrayList<Object>(java.util.List.of(fitSplit, split, "c" + cluster, counts[cluster]));
            for (double sum : sums[cluster]) {
                row.add(counts[cluster] == 0 ? null : sum / counts[cluster]);
            }
            profiles.add(row.toArray());
        }
    }
}
