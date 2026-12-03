package discretization;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import data_mining.PreparationSplits;
import shared.ArffFiles;
import shared.ArtifactBundle;
import shared.InputFiles;
import shared.ProfileTable;
import shared.ReadmissionTarget;
import weka.core.Instance;
import weka.core.Instances;

/** Reads the canonical Train and Validation ARFF files, discretizes the predictors, and writes ARFF/CSV outputs. */
public final class DiscretizationRunner {
    private static final List<String> SPLITS = List.of("Train", "Validation");

    private record BinCounts(long[] counts, long[] positives, long total, long totalPositive) {}

    private DiscretizationRunner() {}

    /** Args: [input-dir] [arff-output-dir] [tables-output-dir] [positive-label] [--overwrite]. */
    public static void main(String[] args) throws Exception {
        boolean overwrite = Arrays.asList(args).contains("--overwrite");
        var positional = Arrays.stream(args).filter(arg -> !arg.equals("--overwrite")).toList();
        Path inputDir = positional.size() > 0 ? Path.of(positional.get(0)) : Path.of("data/weka");
        Path arffDir = positional.size() > 1 ? Path.of(positional.get(1)) : Path.of("data/weka/discretized");
        Path tablesDir = positional.size() > 2 ? Path.of(positional.get(2)) : Path.of("outputs/data_mining");
        if (positional.size() > 4 || (positional.size() > 3 && !ReadmissionTarget.POSITIVE.equals(positional.get(3)))) {
            throw new IllegalArgumentException(
                    "Usage: DiscretizationRunner [input-dir] [arff-output-dir] [tables-output-dir] ["
                            + ReadmissionTarget.POSITIVE + "] [--overwrite]");
        }

        var inputs = new InputFiles(Path.of("."));
        var development = new PreparationSplits(inputs).loadDevelopment(inputDir);
        String positiveLabel = development.target().positive();
        var raw = Map.of("Train", development.train(), "Validation", development.validation());
        MixedDiscretizer discretizer = new MixedDiscretizer().fit(development.train());
        var cuts = discretizer.cutPoints();
        var transformed = new LinkedHashMap<String, Instances>();
        for (String split : SPLITS) {
            Instances output = discretizer.transform(raw.get(split));
            validateTransformPreservation(raw.get(split), output, cuts, split);
            transformed.put(split, output);
        }
        ArffFiles.requireSameHeader(transformed.get("Train"), transformed.get("Validation"), "Discretized Validation");

        var artifacts = new LinkedHashMap<Path, byte[]>();
        var arff = new LinkedHashMap<String, byte[]>();
        for (String split : SPLITS) {
            String role = split.toLowerCase(Locale.ROOT);
            Path output = arffDir.resolve(role + ".arff");
            byte[] content = ArffFiles.encodeVerified(transformed.get(split), output);
            arff.put(role, content);
            artifacts.put(output, content);
        }
        var counts = countBins(transformed, cuts, positiveLabel);
        var tables = new LinkedHashMap<String, byte[]>();
        tables.put(DiscretizationHandoff.CUT_POINTS, csvBytes(cutPointRows(cuts)));
        tables.put(DiscretizationHandoff.BIN_SUMMARY, csvBytes(binSummaryRows(cuts, counts)));
        tables.put(DiscretizationHandoff.RATES, csvBytes(readmissionRateRows(cuts, counts)));
        tables.put(DiscretizationHandoff.SPLIT_AUDIT, csvBytes(splitAuditRows(transformed, positiveLabel)));
        tables.forEach((name, content) -> artifacts.put(tablesDir.resolve(name), content));
        artifacts.put(arffDir.resolve(DiscretizationHandoff.MANIFEST),
                DiscretizationHandoff.encode(development, arff, tables));
        inputs.requireSeparateOutputs(artifacts.keySet(), inputDir.resolve("test.arff"));
        inputs.verifyUnchanged();
        ArtifactBundle.writeFiles(artifacts, overwrite);

        System.out.println("Discretization completed.");
        System.out.println("ARFF output: " + arffDir.toAbsolutePath());
        System.out.println("Tables: " + tablesDir.toAbsolutePath());
        for (String split : SPLITS) {
            System.out.printf("%s: %d rows, %d attributes (32 predictors + class)%n", split, raw.get(split).numInstances(), raw.get(split).numAttributes());
        }
        for (Map.Entry<String, double[]> entry : cuts.entrySet()) {
            System.out.println(entry.getKey() + " (" + MixedDiscretizer.config().get(entry.getKey()).strategy() + "): " + formatCuts(entry.getValue()));
        }
        System.out.println("Any Readmission rates: written for Train and Validation.");
    }

    private static byte[] csvBytes(ProfileTable table) throws IOException {
        return table.csv().toCsv().getBytes(StandardCharsets.UTF_8);
    }

    private static void validateTransformPreservation(Instances input, Instances output,
            Map<String, double[]> cutPoints, String split) {
        if (input.numInstances() != output.numInstances() || input.numAttributes() != output.numAttributes()
                || input.classIndex() != output.classIndex()) {
            throw new IllegalStateException(split + " transform changed dimensions or class index");
        }
        for (int r = 0; r < input.numInstances(); r++) {
            Instance before = input.instance(r), after = output.instance(r);
            if (before.weight() != after.weight()) throw new IllegalStateException(split + " transform changed instance weight at row " + r);
            for (int a = 0; a < input.numAttributes(); a++) {
                String name = input.attribute(a).name();
                if (!name.equals(output.attribute(a).name())) throw new IllegalStateException(split + " transform changed attribute order at row " + r);
                double[] cuts = cutPoints.get(name);
                if (before.isMissing(a) != after.isMissing(a)) {
                    throw new IllegalStateException(split + " changed missingness for " + name + " at row " + (r + 1));
                }
                if (!before.isMissing(a)) {
                    double expected = cuts == null ? before.value(a) : MixedDiscretizer.binIndex(cuts, before.value(a));
                    if (after.value(a) != expected) {
                        throw new IllegalStateException(split + " changed value or bin for " + name + " at row " + (r + 1));
                    }
                }
            }
        }
    }

    private static ProfileTable cutPointRows(Map<String, double[]> cutPoints) {
        var rows = new ProfileTable("feature", "strategy", "requested_bins", "actual_bins", "cut_points");
        for (Map.Entry<String, MixedDiscretizer.FeatureSpec> entry : MixedDiscretizer.config().entrySet()) {
            double[] cuts = cutPoints.get(entry.getKey());
            rows.add(entry.getKey(), entry.getValue().strategy().name().toLowerCase(java.util.Locale.ROOT),
                    Integer.toString(entry.getValue().requestedBins()), Integer.toString(cuts.length + 1), formatCuts(cuts));
        }
        return rows;
    }

    private static ProfileTable binSummaryRows(Map<String, double[]> cutPoints,
                                               Map<String, Map<String, BinCounts>> counts) {
        var rows = new ProfileTable("feature", "strategy", "requested_bins", "actual_bins", "cut_points", "bin_id", "interval", "display_name",
                "count_train", "share_train_pct", "count_validation", "share_validation_pct");
        for (Map.Entry<String, MixedDiscretizer.FeatureSpec> entry : MixedDiscretizer.config().entrySet()) {
            String feature = entry.getKey();
            double[] cuts = cutPoints.get(feature);
            BinCounts train = counts.get(feature).get("Train");
            BinCounts validation = counts.get(feature).get("Validation");
            for (int bin = 0; bin <= cuts.length; bin++) {
                String binId = "bin_" + bin;
                long trainCount = train.counts()[bin];
                long valCount = validation.counts()[bin];
                rows.add(feature, entry.getValue().strategy().name().toLowerCase(java.util.Locale.ROOT),
                        Integer.toString(entry.getValue().requestedBins()), Integer.toString(cuts.length + 1), formatCuts(cuts), binId,
                        interval(cuts, bin), displayName(entry.getValue(), cuts, bin),
                        Long.toString(trainCount), pct(trainCount, train.total()),
                        Long.toString(valCount), pct(valCount, validation.total()));
            }
        }
        return rows;
    }

    private static Map<String, Map<String, BinCounts>> countBins(
            Map<String, Instances> data, Map<String, double[]> cutPoints, String positiveLabel) {
        var byFeature = new LinkedHashMap<String, Map<String, BinCounts>>();
        for (var feature : cutPoints.entrySet()) {
            var bySplit = new LinkedHashMap<String, BinCounts>();
            for (String split : SPLITS) {
                Instances instances = data.get(split);
                int column = instances.attribute(feature.getKey()).index();
                int positiveIndex = instances.classAttribute().indexOfValue(positiveLabel);
                long[] counts = new long[feature.getValue().length + 1];
                long[] positives = new long[counts.length];
                long total = 0, totalPositive = 0;
                for (Instance row : instances) {
                    if (row.isMissing(column)) {
                        continue;
                    }
                    int bin = (int) row.value(column);
                    counts[bin]++;
                    total++;
                    if (row.classValue() == positiveIndex) {
                        positives[bin]++;
                        totalPositive++;
                    }
                }
                bySplit.put(split, new BinCounts(counts, positives, total, totalPositive));
            }
            byFeature.put(feature.getKey(), bySplit);
        }
        return byFeature;
    }

    private static ProfileTable readmissionRateRows(Map<String, double[]> cutPoints,
                                                    Map<String, Map<String, BinCounts>> counts) {
        var rows = new ProfileTable("feature", "bin_id", "interval", "display_name", "split", "count", "positive_count",
                "positive_rate_pct", "share_pct", "baseline_rate_pct");
        for (var feature : cutPoints.entrySet()) {
            double[] cuts = feature.getValue();
            MixedDiscretizer.FeatureSpec spec = MixedDiscretizer.config().get(feature.getKey());
            for (String split : SPLITS) {
                BinCounts stats = counts.get(feature.getKey()).get(split);
                for (int bin = 0; bin < stats.counts().length; bin++) {
                    long count = stats.counts()[bin], positive = stats.positives()[bin];
                    rows.add(feature.getKey(), "bin_" + bin, interval(cuts, bin), displayName(spec, cuts, bin), split,
                            Long.toString(count), Long.toString(positive), pct(positive, count),
                            pct(count, stats.total()), pct(stats.totalPositive(), stats.total()));
                }
            }
        }
        return rows;
    }

    private static ProfileTable splitAuditRows(Map<String, Instances> data, String positiveLabel) {
        var rows = new ProfileTable("split", "rows", "attributes", "positive_label", "positive_count", "negative_count", "missing_class", "missing_discretization_values");
        for (Map.Entry<String, Instances> split : data.entrySet()) {
            Instances instances = split.getValue();
            int positiveIndex = instances.classAttribute().indexOfValue(positiveLabel);
            long positive = 0, negative = 0, missingClass = 0, missingDiscretization = 0;
            for (int r = 0; r < instances.numInstances(); r++) {
                Instance row = instances.instance(r);
                if (row.isMissing(instances.classIndex())) missingClass++;
                else if ((int) row.classValue() == positiveIndex) positive++;
                else negative++;
                for (String feature : MixedDiscretizer.config().keySet()) {
                    if (row.isMissing(instances.attribute(feature).index())) missingDiscretization++;
                }
            }
            rows.add(split.getKey(), Integer.toString(instances.numInstances()), Integer.toString(instances.numAttributes()), positiveLabel,
                    Long.toString(positive), Long.toString(negative), Long.toString(missingClass), Long.toString(missingDiscretization));
        }
        return rows;
    }

    private static String interval(double[] cuts, int bin) {
        String lower = bin == 0 ? "-inf" : number(cuts[bin - 1]);
        String upper = bin == cuts.length ? "+inf" : number(cuts[bin]);
        return "[" + lower + ", " + upper + ")";
    }

    private static String displayName(MixedDiscretizer.FeatureSpec spec, double[] cuts, int bin) {
        Integer low = bin == 0 ? null : (int) Math.ceil(cuts[bin - 1]);
        Integer high = bin == cuts.length ? null : (int) Math.ceil(cuts[bin]) - 1;
        if (low == null && high == null) return "All values";
        if (low == null) return "≤" + high + " " + spec.pluralUnit();
        if (high == null) return "≥" + low + " " + spec.pluralUnit();
        if (low.equals(high)) return low + " " + (low == 1 ? spec.unit() : spec.pluralUnit());
        return low + "–" + high + " " + spec.pluralUnit();
    }

    private static String formatCuts(double[] cuts) {
        if (cuts.length == 0) return "[]";
        StringBuilder result = new StringBuilder("[");
        for (int i = 0; i < cuts.length; i++) {
            if (i > 0) result.append(';');
            result.append(number(cuts[i]));
        }
        return result.append(']').toString();
    }

    private static String number(double value) { return Double.toString(value); }
    private static String pct(long numerator, long denominator) { return denominator == 0 ? "" : String.format(java.util.Locale.ROOT, "%.6f", numerator * 100.0 / denominator); }

}
