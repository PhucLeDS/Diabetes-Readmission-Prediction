package clustering;

import java.nio.file.Path;
import java.util.ArrayList;
import shared.ArffFiles;
import shared.ProfileTable;
import weka.core.Instances;

/** Reports a Train fit and its assignments on Train and Validation. */
public final class ClusteringReport {
    private ClusteringReport() {}

    public static void main(String[] args) throws Exception {
        if (args.length > 2) {
            throw new IllegalArgumentException("Usage: ClusteringReport [input-dir] [output-dir]");
        }
        Path input = args.length > 0 ? Path.of(args[0]) : Path.of("data", "weka");
        Path output = args.length > 1 ? Path.of(args[1]) : Path.of("outputs", "data_mining");
        Instances train = ArffFiles.readClassified(input.resolve("train.arff"));
        Instances validation = ArffFiles.readClassified(input.resolve("validation.arff"));

        var clusterer = new UtilizationKMeansClusterer(42);
        int[] trainLabels = clusterer.fitTransform(train);
        int[] validationLabels = clusterer.transform(validation);

        var fits = new ProfileTable("fit_split", "seed", "requested_k", "actual_clusters",
                "max_iterations", "squared_error", "selected");
        for (var run : clusterer.runs()) {
            fits.add("train", run.seed(), UtilizationKMeansClusterer.N_CLUSTERS,
                    run.clusters(), UtilizationKMeansClusterer.MAX_ITERATIONS,
                    run.squaredError(), run.seed() == clusterer.selectedSeed());
        }

        var header = new ArrayList<>(java.util.List.of("fit_split", "split", "cluster", "rows"));
        UtilizationKMeansClusterer.CLUSTER_FEATURES.forEach(feature -> header.add("mean_" + feature));
        var profiles = new ProfileTable(header.toArray(String[]::new));
        addProfiles(profiles, "train", train, trainLabels);
        addProfiles(profiles, "validation", validation, validationLabels);

        fits.csv().write(output.resolve("clustering_fit.csv"));
        profiles.csv().write(output.resolve("cluster_profiles.csv"));
        System.out.println("Clustering reports: " + output.toAbsolutePath());
    }

    private static void addProfiles(ProfileTable profiles, String split, Instances data, int[] labels) {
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
            var row = new ArrayList<Object>(java.util.List.of("train", split, "c" + cluster, counts[cluster]));
            for (double sum : sums[cluster]) {
                row.add(counts[cluster] == 0 ? null : sum / counts[cluster]);
            }
            profiles.add(row.toArray());
        }
    }
}
