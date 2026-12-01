package clustering;

import java.util.ArrayList;
import java.util.List;

import weka.clusterers.SimpleKMeans;
import shared.ArffFiles;
import weka.core.Attribute;
import weka.core.EuclideanDistance;
import weka.core.Instances;
import weka.core.SelectedTag;
import weka.filters.Filter;
import weka.filters.unsupervised.attribute.Remove;
import weka.filters.unsupervised.attribute.Standardize;

/**
 * K-Means with k = 5 on eight numeric utilization and encounter complexity features.
 *
 * <p>Self-contained: takes plain {@link Instances} only, so it does not depend on how the data
 * was loaded. Wire it to {@code model.DataLoader.Data} from the caller, for example:
 * <pre>{@code
 *     DataLoader.Data data = DataLoader.load(dir, "readmitted");
 *
 *     // Development: tune on Train, compare on Validation.
 *     UtilizationKMeansClusterer devClusterer = new UtilizationKMeansClusterer(42);
 *     int[] trainClusters = devClusterer.fitTransform(data.train());
 *     int[] valClusters = devClusterer.transform(data.val());
 *
 *     // Final: refit on Train+Validation, score once on the held-out Test.
 *     UtilizationKMeansClusterer finalClusterer = new UtilizationKMeansClusterer(42);
 *     int[] trainValClusters = finalClusterer.fitTransform(data.trainVal());
 *     int[] testClusters = finalClusterer.transform(data.test());
 * }</pre>
 * Preprocessing (Standardize) and the cluster centroids are learned only from the split passed to
 * {@link #fitTransform}; {@link #transform} reuses them without refitting.
 */
public final class UtilizationKMeansClusterer {

    public static final List<String> CLUSTER_FEATURES = List.of(
            "time_in_hospital", "num_lab_procedures", "num_procedures", "num_medications",
            "number_outpatient", "number_emergency", "number_inpatient", "number_diagnoses");

    public static final int N_CLUSTERS = 5;
    public static final int N_INIT = 10;
    public static final int MAX_ITERATIONS = 300;

    private final int randomState;
    private Instances selectedHeader;
    private List<Run> runs = List.of();
    private Standardize standardize;
    private SimpleKMeans model;

    public record Run(int seed, int clusters, double squaredError) {}
    private record Fit(SimpleKMeans model, List<Run> runs) {}

    public UtilizationKMeansClusterer(int randomState) {
        this.randomState = randomState;
    }

    /** Fits scaling and K-Means on {@code data} and returns its cluster index per row. */
    public int[] fitTransform(Instances data) throws Exception {
        Instances selected = selectFeatures(data);
        var scaler = new Standardize();
        scaler.setInputFormat(selected);
        Instances scaled = Filter.useFilter(selected, scaler);
        Fit fit = fitBestOfRuns(scaled);
        int[] labels = assign(fit.model(), scaled);

        selectedHeader = new Instances(selected, 0);
        standardize = scaler;
        model = fit.model();
        runs = fit.runs();
        return labels;
    }

    /** Assigns clusters using the scaler and centroids from the fitting split. */
    public int[] transform(Instances data) throws Exception {
        if (model == null) {
            throw new IllegalStateException("Call fitTransform() before transform().");
        }
        Instances selected = selectFeatures(data);
        ArffFiles.requireSameHeader(selectedHeader, selected, "Clustering input");
        return assign(model, Filter.useFilter(selected, standardize));
    }

    public List<Run> runs() {
        return runs;
    }

    public int selectedSeed() {
        if (model == null) {
            throw new IllegalStateException("Call fitTransform() before reading the selected seed.");
        }
        return model.getSeed();
    }

    private Fit fitBestOfRuns(Instances scaled) throws Exception {
        SimpleKMeans best = null;
        var results = new ArrayList<Run>();
        for (int run = 0; run < N_INIT; run++) {
            int seed = randomState + run;
            SimpleKMeans candidate = newKMeans(seed);
            candidate.buildClusterer(scaled);
            double error = candidate.getSquaredError();
            int clusters = candidate.numberOfClusters();
            results.add(new Run(seed, clusters, error));
            if (clusters == N_CLUSTERS && Double.isFinite(error)
                    && (best == null || error < best.getSquaredError())) {
                best = candidate;
            }
        }
        if (best == null) {
            throw new IllegalArgumentException("Could not fit " + N_CLUSTERS + " clusters.");
        }
        return new Fit(best, List.copyOf(results));
    }

    private static SimpleKMeans newKMeans(int seed) throws Exception {
        EuclideanDistance distance = new EuclideanDistance();
        distance.setDontNormalize(true); // distances on z-scores, not Weka's own min-max scaling

        SimpleKMeans kmeans = new SimpleKMeans();
        kmeans.setNumClusters(N_CLUSTERS);
        kmeans.setSeed(seed);
        kmeans.setMaxIterations(MAX_ITERATIONS);
        kmeans.setInitializationMethod(
                new SelectedTag(SimpleKMeans.KMEANS_PLUS_PLUS, SimpleKMeans.TAGS_SELECTION));
        kmeans.setDistanceFunction(distance);
        kmeans.setPreserveInstancesOrder(true);
        return kmeans;
    }

    private static int[] assign(SimpleKMeans model, Instances scaled) throws Exception {
        int[] labels = new int[scaled.numInstances()];
        for (int i = 0; i < labels.length; i++) {
            labels[i] = model.clusterInstance(scaled.instance(i));
        }
        return labels;
    }

    private static Instances selectFeatures(Instances data) throws Exception {
        int[] columns = new int[CLUSTER_FEATURES.size()];
        for (int i = 0; i < columns.length; i++) {
            String name = CLUSTER_FEATURES.get(i);
            Attribute attribute = data.attribute(name);
            if (attribute == null || !attribute.isNumeric() || attribute.index() == data.classIndex()) {
                throw new IllegalArgumentException("Expected numeric clustering predictor: " + name);
            }
            columns[i] = attribute.index();
            if (i > 0 && columns[i] <= columns[i - 1]) {
                throw new IllegalArgumentException("Clustering predictors are out of order: " + name);
            }
            for (int row = 0; row < data.numInstances(); row++) {
                if (!Double.isFinite(data.instance(row).value(attribute))) {
                    throw new IllegalArgumentException("Missing or non-finite clustering value for "
                            + name + " at row " + (row + 1));
                }
            }
        }
        var select = new Remove();
        select.setAttributeIndicesArray(columns);
        select.setInvertSelection(true);
        select.setInputFormat(data);
        return Filter.useFilter(data, select);
    }
}
