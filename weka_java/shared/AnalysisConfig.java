package shared;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Checks grouping rules before an Analysis can use them. */
public final class AnalysisConfig {
    private static final String NO_VISITS = "no_recorded_prior_visits";
    private static final String INPATIENT_ERROR = "inpatient_groups must cover every nonnegative integer exactly once.";
    private static final String RECORDING_ERROR =
            "recording_groups must define each of the four boolean combinations exactly once.";

    public static final String MISSING_STAY = "missing";
    public static final String OUTSIDE_STAY = "outside_configured_range";
    private static final String STAY_ERROR =
            "Configured stay intervals must have valid integer bounds and must not overlap.";
    private static final Map<Recording, String> RECORDING_LABELS = Map.of(
            new Recording(false, false), "neither",
            new Recording(true, false), "a1c_only",
            new Recording(false, true), "glucose_only",
            new Recording(true, true), "both");

    private AnalysisConfig() {}

    public static void validate(JsonObject configuration, CsvTable cohort) {
        if (!"full_prepared".equals(configuration.get("dataset").getAsString())
                || !"full_cohort_including_test".equals(configuration.get("scope").getAsString())) {
            throw new IllegalArgumentException("Analysis requires the full prepared cohort, including test patients.");
        }

        JsonObject directions = configuration.getAsJsonObject("directions");
        JsonObject service = directions.getAsJsonObject("prior_service_use");
        JsonObject clinical = directions.getAsJsonObject("clinical_documentation");
        JsonObject diagnoses = directions.getAsJsonObject("diagnosis_coding");
        validateHistoryReference(service);
        validateInpatientGroups(service.getAsJsonArray("inpatient_groups"));
        validateStayGroups(service.getAsJsonArray("stay_groups"));
        validateRecordingGroups(clinical);

        for (JsonElement column : service.getAsJsonArray("visit_columns")) {
            cohort.column(column.getAsString());
        }
        cohort.column(service.get("inpatient_column").getAsString());
        cohort.column(service.get("stay_column").getAsString());
        cohort.column(diagnoses.get("diagnoses_count_column").getAsString());
        cohort.column(diagnoses.get("primary_diagnosis_column").getAsString());
        clinical.getAsJsonObject("result_levels").keySet().forEach(cohort::column);
        clinical.getAsJsonObject("treatment_levels").keySet().forEach(cohort::column);
    }

    static void validateHistoryReference(JsonObject service) {
        JsonArray groups = service.getAsJsonArray("comparison_groups");
        if (groups == null || groups.isEmpty() || !matches(groups.get(0), NO_VISITS)
                || !matches(service.get("reference_group"), NO_VISITS)) {
            throw new IllegalArgumentException("prior_service_use.reference_group must be "
                    + NO_VISITS + ", the first comparison group.");
        }
    }

    static void validateInpatientGroups(JsonArray groups) {
        var intervals = new ArrayList<Interval>();
        var labels = new HashSet<String>();
        for (JsonElement entry : groups) {
            JsonObject group = entry.getAsJsonObject();
            BigInteger lower = integer(group.get("minimum"), INPATIENT_ERROR);
            JsonElement upperValue = group.get("maximum");
            BigInteger upper = upperValue != null && upperValue.isJsonNull() ? null : integer(upperValue, INPATIENT_ERROR);
            if (upper != null && upper.compareTo(lower) < 0) {
                throw new IllegalArgumentException(INPATIENT_ERROR);
            }
            validateLabel(group.get("label"), labels, "inpatient_groups");
            intervals.add(new Interval(lower, upper));
        }

        intervals.sort(Comparator.comparing(Interval::lower));
        BigInteger next = BigInteger.ZERO;
        for (Interval interval : intervals) {
            if (!interval.lower().equals(next)) {
                throw new IllegalArgumentException(INPATIENT_ERROR);
            }
            next = interval.upper() == null ? null : interval.upper().add(BigInteger.ONE);
        }
        if (next != null) {
            throw new IllegalArgumentException(INPATIENT_ERROR);
        }
    }

    static void validateRecordingGroups(JsonObject clinical) {
        var combinations = new HashSet<>(RECORDING_LABELS.keySet());
        for (JsonElement entry : clinical.getAsJsonArray("recording_groups")) {
            JsonObject group = entry.getAsJsonObject();
            var status = new Recording(booleanValue(group.get("a1c_recorded")),
                    booleanValue(group.get("glucose_recorded")));
            if (!combinations.remove(status)) {
                throw new IllegalArgumentException(RECORDING_ERROR);
            }
            String expected = RECORDING_LABELS.get(status);
            if (!matches(group.get("label"), expected)) {
                throw new IllegalArgumentException("recording_groups label for " + status + " must be " + expected + ".");
            }
        }
        if (!combinations.isEmpty()) {
            throw new IllegalArgumentException(RECORDING_ERROR);
        }
        if (!matches(clinical.get("recording_reference_group"), "neither")) {
            throw new IllegalArgumentException("recording_reference_group must be neither.");
        }
    }

    static void validateStayGroups(JsonArray groups) {
        if (groups.isEmpty()) {
            throw new IllegalArgumentException(STAY_ERROR);
        }
        var intervals = new ArrayList<Interval>();
        var labels = new HashSet<>(Set.of(MISSING_STAY, OUTSIDE_STAY));
        for (JsonElement entry : groups) {
            JsonObject group = entry.getAsJsonObject();
            BigInteger lower = integer(group.get("minimum"), STAY_ERROR);
            BigInteger upper = integer(group.get("maximum"), STAY_ERROR);
            if (lower.signum() < 0 || upper.compareTo(lower) < 0 || !Double.isFinite(upper.doubleValue())) {
                throw new IllegalArgumentException(STAY_ERROR);
            }
            intervals.add(new Interval(lower, upper));
            JsonElement label = group.get("label");
            if (!isString(label) || !labels.add(label.getAsString())) {
                throw new IllegalArgumentException(
                        "stay_groups must use distinct labels other than missing and outside_configured_range.");
            }
        }
        var ordered = intervals.stream().sorted(Comparator.comparing(Interval::lower)).toList();
        for (int index = 1; index < ordered.size(); index++) {
            if (ordered.get(index - 1).upper().compareTo(ordered.get(index).lower()) >= 0) {
                throw new IllegalArgumentException(STAY_ERROR);
            }
        }
        for (int index = 0; index < intervals.size(); index++) {
            var interval = intervals.get(index);
            String expected = interval.lower().equals(interval.upper()) ? interval.lower().toString()
                    : interval.lower() + "-" + interval.upper();
            if (!matches(groups.get(index).getAsJsonObject().get("label"), expected)) {
                throw new IllegalArgumentException("stay_groups label must match its bounds: " + expected + ".");
            }
        }
    }

    private static BigInteger integer(JsonElement value, String error) {
        if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber()
                || !value.getAsString().matches("-?(0|[1-9][0-9]*)")) {
            throw new IllegalArgumentException(error);
        }
        return value.getAsBigInteger();
    }

    private static boolean booleanValue(JsonElement value) {
        if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isBoolean()) {
            throw new IllegalArgumentException(RECORDING_ERROR);
        }
        return value.getAsBoolean();
    }

    private static boolean matches(JsonElement value, String expected) {
        return isString(value) && expected.equals(value.getAsString());
    }

    private static boolean isString(JsonElement value) {
        return value != null && value.isJsonPrimitive() && value.getAsJsonPrimitive().isString();
    }

    private static void validateLabel(JsonElement value, HashSet<String> labels, String groupName) {
        if (!isString(value) || value.getAsString().isBlank() || matches(value, "unknown")
                || !labels.add(value.getAsString())) {
            throw new IllegalArgumentException(groupName + " must use distinct labels other than unknown.");
        }
    }

    private record Interval(BigInteger lower, BigInteger upper) {}

    private record Recording(boolean a1c, boolean glucose) {}
}
