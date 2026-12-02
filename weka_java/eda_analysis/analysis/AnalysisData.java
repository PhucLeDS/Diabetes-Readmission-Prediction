package analysis;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import shared.AnalysisConfig;
import shared.InputFiles;
import shared.PreparedCohort;
import weka.core.Instance;

final class AnalysisData {
    static final String UNKNOWN = "unknown";
    static final String MISSING = "missing";
    static final String OUTSIDE_STAY = "outside_configured_range";
    static final Set<String> UNCLEAR = Set.of("NULL", "Not Available", "Not Mapped", "Unknown/Invalid");
    static final Comparator<String> NUMBER_ORDER = Comparator.comparingDouble(
            value -> value.isEmpty() || MISSING.equals(value) ? Double.POSITIVE_INFINITY : Double.parseDouble(value));

    record Interval(String label, double minimum, double maximum) {
        boolean contains(double value) {
            return value >= minimum && value <= maximum;
        }
    }

    record Patient(Instance row, boolean positive, String history, String stay, int sourceIndex) {
        String text(String column) {
            var attribute = row.dataset().attribute(column);
            return row.isMissing(attribute) ? "" : row.stringValue(attribute);
        }

        double number(String column) {
            return row.value(row.dataset().attribute(column));
        }

        String count(String column) {
            double count = number(column);
            return Double.isNaN(count) ? "" : Long.toString((long) count);
        }
    }

    final PreparedCohort cohort;
    final InputFiles inputs;
    final JsonObject configuration;
    final JsonObject directions;
    final JsonObject service;
    final JsonObject clinical;
    final JsonObject diagnosis;
    final List<String> visits;
    final String inpatient;
    final String diagnosisCount;
    final List<Interval> inpatientGroups;
    final List<Interval> stayGroups;
    final List<Patient> patients;
    final List<String> histories;
    final int totalPositive;
    final int minimumPatients;
    final int minimumPerClass;

    AnalysisData(Path root, PreparedCohort cohort) throws IOException {
        this.cohort = cohort;
        inputs = new InputFiles(root);
        configuration = InputFiles.json(inputs.read("config/analysis.json"));
        AnalysisConfig.validate(configuration, cohort.prepared());
        directions = configuration.getAsJsonObject("directions");
        service = direction("prior_service_use");
        clinical = direction("clinical_documentation");
        diagnosis = direction("diagnosis_coding");
        visits = strings(service.getAsJsonArray("visit_columns"));
        inpatient = service.get("inpatient_column").getAsString();
        diagnosisCount = diagnosis.get("diagnoses_count_column").getAsString();
        inpatientGroups = intervals(service.getAsJsonArray("inpatient_groups"));
        stayGroups = intervals(service.getAsJsonArray("stay_groups"));
        var sorted = stayGroups.stream().sorted(Comparator.comparingDouble(Interval::minimum)).toList();
        double previous = Double.NEGATIVE_INFINITY;
        for (var stay : sorted) {
            if (stay.minimum() > stay.maximum() || stay.minimum() <= previous || !Double.isFinite(stay.maximum())) {
                throw new IllegalArgumentException("Configured stay intervals must have valid bounds and must not overlap.");
            }
            previous = stay.maximum();
        }
        var comparison = strings(service.getAsJsonArray("comparison_groups"));
        if (comparison.size() != 2 || comparison.get(0).equals(comparison.get(1))) {
            throw new IllegalArgumentException("Expected two distinct history groups.");
        }
        var historyOrder = new ArrayList<>(comparison);
        var minimum = configuration.getAsJsonObject("small_groups");
        minimumPatients = minimum.get("minimum_patients").getAsInt();
        minimumPerClass = minimum.get("minimum_per_class").getAsInt();

        var instances = cohort.instances();
        var visitAttributes = visits.stream().map(instances::attribute).toList();
        var stayAttribute = instances.attribute(service.get("stay_column").getAsString());
        var target = instances.attribute("readmitted");
        var rows = new ArrayList<Patient>(instances.size());
        for (Instance row : instances) {
            boolean complete = visitAttributes.stream().noneMatch(row::isMissing);
            boolean anyVisit = visitAttributes.stream().anyMatch(attribute -> row.value(attribute) > 0);
            String history = complete ? comparison.get(anyVisit ? 1 : 0) : UNKNOWN;
            String outcome = cohort.targetMapping().get(row.stringValue(target));
            rows.add(new Patient(row, "readmitted".equals(outcome), history,
                    label(row.value(stayAttribute), stayGroups, MISSING, OUTSIDE_STAY), rows.size()));
        }
        patients = List.copyOf(rows);
        if (patients.stream().anyMatch(row -> UNKNOWN.equals(row.history()))) {
            historyOrder.add(UNKNOWN);
        }
        histories = List.copyOf(historyOrder);
        totalPositive = (int) patients.stream().filter(Patient::positive).count();
    }

    JsonObject direction(String name) { return directions.getAsJsonObject(name); }
    String noVisits() { return histories.getFirst(); }
    String anyVisit() { return histories.get(1); }

    List<String> stayOrder() {
        var order = new ArrayList<>(stayGroups.stream().map(Interval::label).toList());
        for (String label : List.of(MISSING, OUTSIDE_STAY)) {
            if (patients.stream().anyMatch(row -> label.equals(row.stay()))) {
                order.add(label);
            }
        }
        return order;
    }

    boolean small(int size, int positive) {
        return size < minimumPatients || Math.min(positive, size - positive) < minimumPerClass;
    }

    String dischargeStatus(String code) {
        String description = cohort.descriptions().get("discharge_disposition_id").get(code);
        return description == null || UNCLEAR.contains(description) ? "unclear_description" : "clear_description";
    }

    void addLookup(Map<String, Object> row, String column, String code) {
        String description = cohort.descriptions().get(column).get(code);
        row.put("description", description);
        row.put("lookup_status", MISSING.equals(code) ? MISSING : description == null ? "unmapped_code"
                : UNCLEAR.contains(description) ? "unclear_description" : "mapped");
    }

    static String present(String value) { return value.isEmpty() ? MISSING : value; }

    static List<String> strings(JsonArray values) {
        return values.asList().stream().map(JsonElement::getAsString).toList();
    }

    static String label(double count, List<Interval> groups, String missing, String outside) {
        if (Double.isNaN(count)) {
            return missing;
        }
        return groups.stream().filter(interval -> interval.contains(count)).map(Interval::label)
                .findFirst().orElse(outside);
    }

    private static List<Interval> intervals(JsonArray groups) {
        return groups.asList().stream().map(JsonElement::getAsJsonObject).map(group -> new Interval(
                group.get("label").getAsString(), group.get("minimum").getAsDouble(),
                group.get("maximum").isJsonNull() ? Double.POSITIVE_INFINITY : group.get("maximum").getAsDouble()))
                .toList();
    }
}
