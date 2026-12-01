package discretization;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import shared.ArffFiles;
import shared.ProfileTable;
import shared.ReadmissionTarget;
import weka.core.Attribute;
import weka.core.Instance;
import weka.core.Instances;

/** Reads the canonical Train and Validation ARFF files, discretizes the predictors, and writes ARFF/CSV outputs. */
public final class DiscretizationRunner {
    private static final Map<String, Integer> EXPECTED_ROWS = Map.of(
            "Train", 44_794, "Validation", 11_198);

    private DiscretizationRunner() {}

    /** Args: [input-dir] [arff-output-dir] [tables-output-dir] [positive-label]. */
    public static void main(String[] args) throws Exception {
        Path inputDir = args.length > 0 ? Path.of(args[0]) : Path.of("data/weka");
        Path arffDir = args.length > 1 ? Path.of(args[1]) : Path.of("data/weka/discretized");
        Path tablesDir = args.length > 2 ? Path.of(args[2]) : Path.of("outputs/data_mining");
        ReadmissionTarget target = ReadmissionTarget.load();
        String positiveLabel = target.positive();
        if (args.length > 4 || (args.length > 3 && !positiveLabel.equals(args[3]))) {
            throw new IllegalArgumentException(
                    "Usage: DiscretizationRunner [input-dir] [arff-output-dir] [tables-output-dir] [" + positiveLabel + "]");
        }

        Map<String, Instances> raw = new LinkedHashMap<>();
        for (String split : List.of("Train", "Validation")) {
            String fileName = split.toLowerCase(java.util.Locale.ROOT) + ".arff";
            Path file = inputDir.resolve(fileName);
            Instances data = ArffFiles.readClassified(file);
            validateCanonicalSchema(data, split, target);
            int expected = EXPECTED_ROWS.get(split);
            if (data.numInstances() != expected) {
                throw new IllegalArgumentException(split + " has " + data.numInstances() + " rows; expected " + expected);
            }
            raw.put(split, data);
        }
        Instances train = raw.get("Train");
        ArffFiles.requireSameHeader(train, raw.get("Validation"), "Validation");
        Files.createDirectories(arffDir);
        if (Files.isSameFile(inputDir, arffDir)) {
            throw new IOException("Discretization output directory must differ from its input: " + inputDir);
        }
        for (String split : List.of("train.arff", "validation.arff")) {
            Path output = arffDir.resolve(split);
            Path source = inputDir.resolve(split);
            if (Files.exists(output) && Files.exists(source) && Files.isSameFile(output, source)) {
                throw new IOException("Discretization output points to its input: " + output);
            }
        }

        MixedDiscretizer discretizer = new MixedDiscretizer().fit(train);
        Map<String, Instances> transformed = new LinkedHashMap<>();
        for (Map.Entry<String, Instances> entry : raw.entrySet()) {
            Instances output = discretizer.transform(entry.getValue());
            if (output.numInstances() != entry.getValue().numInstances()) throw new IllegalStateException(entry.getKey() + " row count changed during transform");
            validateTransformPreservation(entry.getValue(), output, discretizer, entry.getKey());
            transformed.put(entry.getKey(), output);
            ArffFiles.writeVerified(arffDir.resolve(entry.getKey().toLowerCase(java.util.Locale.ROOT) + ".arff"), output);
        }
        ArffFiles.requireSameHeader(transformed.get("Train"), transformed.get("Validation"), "Discretized Validation");

        cutPointRows(discretizer).csv().write(tablesDir.resolve("discretization_cut_points.csv"));
        binSummaryRows(discretizer, transformed).csv().write(tablesDir.resolve("discretization_bin_summary.csv"));
        readmissionRateRows(transformed, positiveLabel, discretizer).csv().write(tablesDir.resolve("readmission_rates_by_bin.csv"));
        splitAuditRows(raw, positiveLabel).csv().write(tablesDir.resolve("discretization_split_audit.csv"));

        System.out.println("Discretization completed.");
        System.out.println("ARFF output: " + arffDir.toAbsolutePath());
        System.out.println("Tables: " + tablesDir.toAbsolutePath());
        for (String split : raw.keySet()) {
            System.out.printf("%s: %d rows, %d attributes (32 predictors + class)%n", split, raw.get(split).numInstances(), raw.get(split).numAttributes());
        }
        for (Map.Entry<String, double[]> entry : discretizer.cutPoints().entrySet()) {
            System.out.println(entry.getKey() + " (" + MixedDiscretizer.config().get(entry.getKey()).strategy() + "): " + formatCuts(entry.getValue()));
        }
        System.out.println("Any Readmission rates: written for Train and Validation.");
    }

    private static void validateCanonicalSchema(Instances data, String split, ReadmissionTarget target) {
        if (data.numAttributes() != 33) {
            throw new IllegalArgumentException(split + " must contain 32 predictors and one final class column; found " + data.numAttributes() + " attributes");
        }
        Attribute classAttribute = data.classAttribute();
        if (!ReadmissionTarget.COLUMN.equals(classAttribute.name()) || !classAttribute.isNominal()
                || classAttribute.numValues() != target.classValues().size()
                || target.classValues().stream().anyMatch(label -> classAttribute.indexOfValue(label) < 0)) {
            throw new IllegalArgumentException(split + " final attribute must be 'class' with values " + target.classValues());
        }
        for (String feature : MixedDiscretizer.config().keySet()) {
            Attribute attribute = data.attribute(feature);
            if (attribute == null) throw new IllegalArgumentException(split + " is missing discretization feature '" + feature + "'");
            if (!attribute.isNumeric()) throw new IllegalArgumentException(split + " discretization feature '" + feature + "' must be numeric");
        }
        for (int i = 0; i < data.numAttributes(); i++) {
            Attribute attribute = data.attribute(i);
            if (!attribute.isNumeric() && !attribute.isNominal()) {
                throw new IllegalArgumentException(split + " attribute '" + attribute.name() + "' must be numeric or nominal");
            }
        }
    }

    private static void validateTransformPreservation(Instances input, Instances output,
            MixedDiscretizer discretizer, String split) {
        if (input.numAttributes() != output.numAttributes() || input.classIndex() != output.classIndex()) {
            throw new IllegalStateException(split + " transform changed attribute count or class index");
        }
        Map<String, double[]> cutPoints = discretizer.cutPoints();
        for (int r = 0; r < input.numInstances(); r++) {
            Instance before = input.instance(r), after = output.instance(r);
            if (before.weight() != after.weight()) throw new IllegalStateException(split + " transform changed instance weight at row " + r);
            for (int a = 0; a < input.numAttributes(); a++) {
                String name = input.attribute(a).name();
                if (!name.equals(output.attribute(a).name())) throw new IllegalStateException(split + " transform changed attribute order at row " + r);
                double[] cuts = cutPoints.get(name);
                if (cuts == null) {
                    if (before.isMissing(a) != after.isMissing(a)) throw new IllegalStateException(split + " changed missingness for " + name + " at row " + r);
                    if (!before.isMissing(a) && before.value(a) != after.value(a)) throw new IllegalStateException(split + " changed value for " + name + " at row " + r);
                } else {
                    if (before.isMissing(a)) {
                        if (!after.isMissing(a)) throw new IllegalStateException(split + " changed missingness for " + name + " at row " + r);
                        continue;
                    }
                    double value = before.value(a);
                    if (value == Double.POSITIVE_INFINITY) {
                        if (!after.isMissing(a)) throw new IllegalStateException(split + " did not map +Infinity to missing for " + name + " at row " + r);
                    } else {
                        if (after.isMissing(a)) throw new IllegalStateException(split + " changed missingness for " + name + " at row " + r);
                        int expectedBin = value == Double.NEGATIVE_INFINITY ? 0 : MixedDiscretizer.binIndex(cuts, value);
                        if ((int) after.value(a) != expectedBin) throw new IllegalStateException(split + " assigned an incorrect bin for " + name + " at row " + r);
                    }
                }
            }
        }
    }

    private static ProfileTable cutPointRows(MixedDiscretizer discretizer) {
        var rows = new ProfileTable("feature", "strategy", "requested_bins", "actual_bins", "cut_points");
        for (Map.Entry<String, MixedDiscretizer.FeatureSpec> entry : MixedDiscretizer.config().entrySet()) {
            double[] cuts = discretizer.cutPoints().get(entry.getKey());
            rows.add(entry.getKey(), entry.getValue().strategy().name().toLowerCase(java.util.Locale.ROOT),
                    Integer.toString(entry.getValue().requestedBins()), Integer.toString(cuts.length + 1), formatCuts(cuts));
        }
        return rows;
    }

    private static ProfileTable binSummaryRows(MixedDiscretizer discretizer, Map<String, Instances> data) {
        var rows = new ProfileTable("feature", "strategy", "requested_bins", "actual_bins", "cut_points", "bin_id", "interval", "display_name",
                "count_train", "share_train_pct", "count_validation", "share_validation_pct");
        for (Map.Entry<String, MixedDiscretizer.FeatureSpec> entry : MixedDiscretizer.config().entrySet()) {
            String feature = entry.getKey();
            double[] cuts = discretizer.cutPoints().get(feature);
            Map<String, long[]> counts = countBins(data, feature, cuts);
            for (int bin = 0; bin <= cuts.length; bin++) {
                String binId = "bin_" + bin;
                long trainCount = counts.get("Train")[bin];
                long valCount = counts.get("Validation")[bin];
                rows.add(feature, entry.getValue().strategy().name().toLowerCase(java.util.Locale.ROOT),
                        Integer.toString(entry.getValue().requestedBins()), Integer.toString(cuts.length + 1), formatCuts(cuts), binId,
                        interval(cuts, bin), displayName(entry.getValue().unit(), cuts, bin),
                        Long.toString(trainCount), pct(trainCount, sum(counts.get("Train"))),
                        Long.toString(valCount), pct(valCount, sum(counts.get("Validation"))));
            }
        }
        return rows;
    }

    private static Map<String, long[]> countBins(Map<String, Instances> data, String feature, double[] cuts) {
        Map<String, long[]> counts = new LinkedHashMap<>();
        for (Map.Entry<String, Instances> split : data.entrySet()) {
            long[] splitCounts = new long[cuts.length + 1];
            int index = split.getValue().attribute(feature).index();
            for (int r = 0; r < split.getValue().numInstances(); r++) {
                Instance instance = split.getValue().instance(r);
                if (!instance.isMissing(index)) splitCounts[(int) instance.value(index)]++;
            }
            counts.put(split.getKey(), splitCounts);
        }
        return counts;
    }

    private static long sum(long[] values) {
        long total = 0;
        for (long value : values) total += value;
        return total;
    }

    private static ProfileTable readmissionRateRows(Map<String, Instances> data, String positiveLabel, MixedDiscretizer discretizer) {
        var rows = new ProfileTable("feature", "bin_id", "interval", "display_name", "split", "count", "positive_count", "positive_rate_pct", "share_pct", "baseline_rate_pct");
        for (String feature : MixedDiscretizer.config().keySet()) {
            double[] cuts = discretizer.cutPoints().get(feature);
            for (String split : List.of("Train", "Validation")) {
                Instances instances = data.get(split);
                int featureIndex = instances.attribute(feature).index();
                int classIndex = instances.classIndex();
                int posIndex = instances.classAttribute().indexOfValue(positiveLabel);
                long[] counts = new long[cuts.length + 1];
                long[] positives = new long[cuts.length + 1];
                long total = 0, totalPositive = 0;
                for (int r = 0; r < instances.numInstances(); r++) {
                    Instance row = instances.instance(r);
                    if (row.isMissing(featureIndex) || row.isMissing(classIndex)) continue;
                    int bin = (int) row.value(featureIndex);
                    counts[bin]++;
                    total++;
                    if ((int) row.classValue() == posIndex) {
                        positives[bin]++;
                        totalPositive++;
                    }
                }
                MixedDiscretizer.FeatureSpec spec = MixedDiscretizer.config().get(feature);
                for (int bin = 0; bin < counts.length; bin++) {
                    rows.add(feature, "bin_" + bin, interval(cuts, bin), displayName(spec.unit(), cuts, bin), split,
                            Long.toString(counts[bin]), Long.toString(positives[bin]), pct(positives[bin], counts[bin]),
                            pct(counts[bin], total), pct(totalPositive, total));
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

    private static String displayName(String unit, double[] cuts, int bin) {
        Integer low = bin == 0 ? null : (int) Math.ceil(cuts[bin - 1]);
        Integer high = bin == cuts.length ? null : (int) Math.ceil(cuts[bin]) - 1;
        if (low == null && high == null) return "Tất cả giá trị";
        if (low == null) return "≤" + high + " " + unit;
        if (high == null) return "≥" + low + " " + unit;
        if (low.equals(high)) return low + " " + unit;
        return low + "–" + high + " " + unit;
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
