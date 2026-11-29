package readmission.analysis;

import com.google.gson.JsonElement;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import readmission.analysis.AnalysisData.Patient;
import readmission.eda.MedicationDetail;
import readmission.shared.CsvTable;

import static readmission.analysis.AnalysisData.*;
import static readmission.analysis.OutcomeTable.*;
import static readmission.eda.EdaValues.MEDICATIONS;
import static readmission.eda.EdaValues.MEDICATION_LEVELS;

final class ClinicalAnalysis {
    private static final String TYPE = "admission_type_id";
    private static final String PATTERN = "recording_pattern";

    private ClinicalAnalysis() {}

    static void addTables(AnalysisData data, Map<String, CsvTable> tables) {
        var config = data.clinical;
        String noResult = config.get("no_recorded_result").getAsString();
        var labs = config.getAsJsonObject("result_levels");
        var treatment = config.getAsJsonObject("treatment_levels");
        var labLevels = new ArrayList<Map<String, Object>>();
        for (var entry : labs.entrySet()) {
            String column = entry.getKey();
            var levels = new ArrayList<>(strings(entry.getValue().getAsJsonArray()));
            levels.add(noResult);
            var rows = levelOutcomes(data, column, levels);
            for (var row : rows) {
                if (noResult.equals(row.get("value"))) {
                    row.put("value_status", "no_recorded_result");
                }
            }
            int recorded = rows.stream().filter(row -> "recorded".equals(row.get("value_status")))
                    .mapToInt(row -> (int) row.get("patients")).sum();
            for (var row : rows) {
                row.put("recorded_result_patients", recorded);
                row.put("percent_of_recorded_results", "recorded".equals(row.get("value_status"))
                        ? percent((int) row.get("patients"), recorded) : Double.NaN);
                labLevels.add(row);
            }
        }
        tables.put("lab_results_by_outcome", csv(labLevels));
        var statuses = new ArrayList<Map<String, Object>>();
        treatment.entrySet().forEach(entry -> statuses.addAll(levelOutcomes(
                data, entry.getKey(), strings(entry.getValue().getAsJsonArray()))));
        tables.put("treatment_by_outcome", csv(statuses));

        var a1cLevels = strings(labs.getAsJsonArray("A1Cresult"));
        var glucoseLevels = strings(labs.getAsJsonArray("max_glu_serum"));
        var combinations = new java.util.HashMap<List<Boolean>, String>();
        var patternOrder = new ArrayList<String>();
        for (JsonElement entry : config.getAsJsonArray("recording_groups")) {
            var group = entry.getAsJsonObject();
            String label = group.get("label").getAsString();
            patternOrder.add(label);
            combinations.put(List.of(group.get("a1c_recorded").getAsBoolean(),
                    group.get("glucose_recorded").getAsBoolean()), label);
        }
        var patternByPatient = data.patients.stream().map(patient -> {
            Boolean a1c = recorded(patient.text("A1Cresult"), a1cLevels, noResult);
            Boolean glucose = recorded(patient.text("max_glu_serum"), glucoseLevels, noResult);
            return a1c == null || glucose == null ? UNKNOWN : combinations.get(List.of(a1c, glucose));
        }).toList();
        var patterns = group(data.patients, p -> List.of(patternByPatient.get(p.sourceIndex())));
        var observedPatterns = new ArrayList<>(patternOrder);
        if (patterns.containsKey(List.of(UNKNOWN))) {
            observedPatterns.add(UNKNOWN);
        }
        tables.put("lab_recording_by_outcome", summarize(data, List.of(PATTERN), single(observedPatterns), patterns));

        patternOrder.add(UNKNOWN);
        var context = new ArrayList<Map<String, Object>>();
        String reference = config.get("recording_reference_group").getAsString();
        if (!patternOrder.contains(reference)) {
            throw new IllegalArgumentException("Unknown laboratory recording reference group: " + reference);
        }
        for (String column : List.of("history_group", TYPE)) {
            boolean admission = column.equals(TYPE);
            java.util.function.Function<Patient, String> stratum = p -> admission ? present(p.text(TYPE)) : p.history();
            var strata = group(data.patients, p -> List.of(stratum.apply(p)));
            var stratified = group(data.patients, p -> List.of(stratum.apply(p), patternByPatient.get(p.sourceIndex())));
            for (String level : levels(data.patients, stratum, Comparator.naturalOrder())) {
                int denominator = count(strata, List.of(level)).patients();
                var baseline = count(stratified, List.of(level, reference));
                for (String pattern : patternOrder) {
                    var observed = count(stratified, List.of(level, pattern));
                    int totalPattern = count(patterns, List.of(pattern)).patients();
                    var row = outcome(data, observed, "stratum", level, PATTERN, pattern);
                    reference(data, row, reference, observed, baseline);
                    row.put("stratum_patients", denominator);
                    row.put("pattern_patients", totalPattern);
                    row.put("percent_of_stratum", percent(observed.patients(), denominator));
                    row.put("percent_of_pattern", percent(observed.patients(), totalPattern));
                    row.put("stratification", column);
                    if (admission) {
                        data.addLookup(row, TYPE, level);
                    }
                    context.add(row);
                }
            }
        }
        tables.put("lab_recording_by_context", csv(context));
        addMedicationTables(data, tables);
    }

    private static Boolean recorded(String value, List<String> levels, String noResult) {
        if (noResult.equals(value)) {
            return false;
        }
        return levels.contains(value) ? Boolean.TRUE : null;
    }

    private static List<Map<String, Object>> levelOutcomes(AnalysisData data, String column, List<String> expected) {
        var groups = group(data.patients, p -> List.of(p.text(column)));
        var order = new ArrayList<>(expected);
        groups.keySet().stream().map(List::getFirst).filter(value -> !expected.contains(value)).sorted().forEach(order::add);
        var result = new ArrayList<Map<String, Object>>();
        for (String value : order) {
            String status = value.isEmpty() ? "blank_field" : expected.contains(value) ? "recorded" : "invalid_value";
            result.add(outcome(data, count(groups, List.of(value)), "column", column, "value", value, "value_status", status));
        }
        return result;
    }

    private static void addMedicationTables(AnalysisData data, Map<String, CsvTable> tables) {
        var status = new ArrayList<Map<String, Object>>();
        for (String column : MEDICATIONS) {
            var rows = levelOutcomes(data, column, MEDICATION_LEVELS);
            var groups = group(data.patients, p -> List.of(p.text(column)));
            for (var row : rows) {
                reference(data, row, "No", count(groups, List.of((String) row.get("value"))), count(groups, List.of("No")));
                status.add(row);
            }
        }
        tables.put("retained_medication_status_outcomes", csv(status));

        var counts = new ArrayList<Map<String, Object>>();
        for (String measure : List.of("recorded_status", "up_or_down")) {
            Set<String> statuses = measure.equals("recorded_status") ? MedicationDetail.RECORDED : MedicationDetail.ADJUSTED;
            var groups = group(data.patients, p -> List.of(medicationCount(p, statuses)));
            var levels = new ArrayList<>(java.util.stream.IntStream.rangeClosed(0, MEDICATIONS.size())
                    .mapToObj(Integer::toString).toList());
            levels.add(UNKNOWN);
            for (String level : levels) {
                var observed = count(groups, List.of(level));
                var row = outcome(data, observed, "medication_count", level);
                reference(data, row, "0", observed, count(groups, List.of("0")));
                row.put("measure", measure);
                counts.add(row);
            }
        }
        tables.put("medication_count_outcomes", csv(counts));

        var insulin = data.patients.stream().filter(p -> MedicationDetail.RECORDED.contains(p.text("insulin"))).toList();
        String none = "no_recorded_status";
        var metformin = group(insulin, p -> List.of(switch (p.text("metformin")) {
            case "No" -> none;
            case "Steady", "Up", "Down" -> "recorded";
            default -> UNKNOWN;
        }));
        var pairs = new ArrayList<Map<String, Object>>();
        for (String statusLevel : List.of(none, "recorded", UNKNOWN)) {
            var observed = count(metformin, List.of(statusLevel));
            var row = outcome(data, observed, "metformin_status", statusLevel);
            row.put("insulin_patients", insulin.size());
            row.put("percent_of_insulin_patients", percent(observed.patients(), insulin.size()));
            reference(data, row, none, observed, count(metformin, List.of(none)));
            pairs.add(row);
        }
        tables.put("insulin_metformin_outcomes", csv(pairs));
        tables.put("medication_flag_reconciliation", MedicationDetail.reconcileFlags(data.cohort));
    }

    private static String medicationCount(Patient patient, Set<String> statuses) {
        int count = 0;
        for (String column : MEDICATIONS) {
            String value = patient.text(column);
            if (!MEDICATION_LEVELS.contains(value)) {
                return UNKNOWN;
            }
            count += statuses.contains(value) ? 1 : 0;
        }
        return Integer.toString(count);
    }
}
