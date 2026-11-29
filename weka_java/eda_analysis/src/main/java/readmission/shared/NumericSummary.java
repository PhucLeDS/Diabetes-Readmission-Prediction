package readmission.shared;

import java.util.stream.DoubleStream;

public record NumericSummary(double[] sorted) {
    public static NumericSummary of(DoubleStream values) {
        return new NumericSummary(values.filter(value -> !Double.isNaN(value)).sorted().toArray());
    }

    public int valid() {
        return sorted.length;
    }

    public int zeros() {
        int count = 0;
        while (count < sorted.length && sorted[count] == 0) {
            count++;
        }
        return count;
    }

    public double minimum() {
        return sorted.length == 0 ? Double.NaN : sorted[0];
    }

    public double maximum() {
        return sorted.length == 0 ? Double.NaN : sorted[sorted.length - 1];
    }

    public double quantile(double probability) {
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
