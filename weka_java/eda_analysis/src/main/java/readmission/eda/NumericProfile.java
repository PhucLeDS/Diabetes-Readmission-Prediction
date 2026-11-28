package readmission.eda;

import java.util.Arrays;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.DoubleStream;
import readmission.shared.CsvTable;
import weka.core.Instance;
import weka.core.Instances;

import static readmission.eda.EdaValues.COUNTS;
import static readmission.eda.EdaValues.PRIOR_VISITS;
import static readmission.eda.EdaValues.percent;

final class NumericProfile {
    private NumericProfile() {}

    static void addTables(Instances data, Map<String, CsvTable> tables) {
        var profile = new ProfileTable("column", "valid", "missing", "zero_count", "zero_percent_of_valid",
                "min", "q1", "median", "q3", "p95", "p99", "max");
        var frequency = new ProfileTable("column", "value", "patients", "valid");
        var positive = new ProfileTable("column", "positive_count", "min", "q1", "median", "q3", "p95", "p99", "max");
        for (String column : COUNTS) {
            var values = data.attributeToDoubleArray(data.attribute(column).index());
            var stats = Stats.of(Arrays.stream(values));
            profile.add(column, stats.valid(), data.size() - stats.valid(), stats.zeros(),
                    percent(stats.zeros(), stats.valid()), stats.minimum(), stats.quantile(0.25), stats.quantile(0.5),
                    stats.quantile(0.75), stats.quantile(0.95), stats.quantile(0.99), stats.maximum());

            var counts = new TreeMap<Double, Integer>();
            for (double value : stats.sorted()) {
                counts.merge(value, 1, Integer::sum);
            }
            counts.forEach((value, count) -> frequency.add(column, value, count, stats.valid()));

            if (PRIOR_VISITS.contains(column)) {
                var visits = Stats.of(Arrays.stream(stats.sorted()).filter(value -> value > 0));
                positive.add(column, visits.valid(), visits.minimum(), visits.quantile(0.25), visits.quantile(0.5),
                        visits.quantile(0.75), visits.quantile(0.95), visits.quantile(0.99), visits.maximum());
            }
        }
        tables.put("numeric_profile", profile.csv());
        tables.put("numeric_frequency", frequency.csv());
        tables.put("prior_visit_positive_profile", positive.csv());
        tables.put("prior_visit_coverage", visitCoverage(data));
    }

    private static CsvTable visitCoverage(Instances data) {
        var table = new ProfileTable("service_types_with_prior_visits", "patients", "cohort_size", "percent");
        int[] countByServiceTypes = new int[5];
        int[] visitColumns = priorVisitColumns(data);
        for (Instance row : data) {
            int count = priorServiceTypes(row, visitColumns);
            countByServiceTypes[count < 0 ? 4 : count]++;
        }
        for (int count = 0; count < countByServiceTypes.length; count++) {
            int patients = countByServiceTypes[count];
            table.add(count == 4 ? null : count, patients, data.size(), percent(patients, data.size()));
        }
        return table.csv();
    }

    static int[] priorVisitColumns(Instances data) {
        return PRIOR_VISITS.stream().mapToInt(name -> data.attribute(name).index()).toArray();
    }

    static int priorServiceTypes(Instance row, int[] columns) {
        int count = 0;
        for (int column : columns) {
            if (row.isMissing(column)) {
                return -1;
            }
            if (row.value(column) > 0) {
                count++;
            }
        }
        return count;
    }

    record Stats(double[] sorted) {
        static Stats of(DoubleStream values) {
            return new Stats(values.filter(value -> !Double.isNaN(value)).sorted().toArray());
        }

        int valid() {
            return sorted.length;
        }

        int zeros() {
            int count = 0;
            while (count < sorted.length && sorted[count] == 0) {
                count++;
            }
            return count;
        }

        double minimum() {
            return sorted.length == 0 ? Double.NaN : sorted[0];
        }

        double maximum() {
            return sorted.length == 0 ? Double.NaN : sorted[sorted.length - 1];
        }

        double quantile(double probability) {
            if (sorted.length == 0) {
                return Double.NaN;
            }
            double index = (sorted.length - 1) * probability;
            int lower = (int) Math.floor(index);
            int upper = (int) Math.ceil(index);
            double fraction = index - lower;
            double difference = sorted[upper] - sorted[lower];
            // Use the same linear interpolation as NumPy, including its upper-end calculation.
            return fraction < 0.5 ? sorted[lower] + difference * fraction
                    : sorted[upper] - difference * (1 - fraction);
        }
    }
}
