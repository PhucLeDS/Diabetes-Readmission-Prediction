package readmission.analysis;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import readmission.shared.CsvTable;

import static readmission.analysis.OutcomeTable.*;

final class CohortAnalysis {
    private static final String DISCHARGE = "discharge_disposition_id";
    private static final String STATUS = "discharge_status";
    private static final String CLEAR = "clear_description";

    private CohortAnalysis() {}

    static void addTables(AnalysisData data, Map<String, CsvTable> tables) {
        var cohort = data.cohort;
        var stages = List.of("cleaned", "eligible", "cohort");
        var stageTables = List.of(cohort.cleaned(), cohort.eligible(), cohort.source());
        var rows = new ArrayList<Map<String, Object>>();
        for (int index = 0; index < stages.size(); index++) {
            String stage = stages.get(index);
            var frame = stageTables.get(index);
            int ageIndex = frame.column("age");
            int dischargeIndex = frame.column(DISCHARGE);
            addComposition(rows, stage, frame, "age", row -> row.get(ageIndex), Map.of());
            addComposition(rows, stage, frame, DISCHARGE, row -> row.get(dischargeIndex),
                    cohort.descriptions().get(DISCHARGE));
            addComposition(rows, stage, frame, STATUS, row -> data.dischargeStatus(row.get(dischargeIndex)), Map.of());
        }
        tables.put("cohort_stage_composition", csv(rows));
        int dischargeIndex = cohort.source().column(DISCHARGE);
        var groups = group(data.patients, patient ->
                List.of(data.dischargeStatus(cohort.source().rows().get(patient.sourceIndex()).get(dischargeIndex))));
        groups.putAll(group(data.patients, ignored -> List.of("all_patients")));
        var reference = count(groups, List.of(CLEAR));
        var sensitivity = new ArrayList<Map<String, Object>>();
        for (String status : List.of("all_patients", CLEAR, "unclear_description")) {
            var observed = count(groups, List.of(status));
            var row = outcome(data, observed, STATUS, status);
            reference(data, row, CLEAR, observed, reference);
            sensitivity.add(row);
        }
        tables.put("discharge_status_sensitivity", csv(sensitivity));
    }

    private static void addComposition(List<Map<String, Object>> output, String stage, CsvTable frame, String attribute,
                                       Function<List<String>, String> getValue, Map<String, String> descriptions) {
        var counts = new TreeMap<String, Integer>();
        for (var row : frame.rows()) {
            counts.merge(AnalysisData.present(getValue.apply(row)), 1, Integer::sum);
        }
        counts.forEach((level, count) -> output.add(fields("stage", stage, "unit",
                stage.equals("cohort") ? "patients" : "encounters", "attribute", attribute, "level", level,
                "description", descriptions.get(level), "count", count, "stage_total", frame.rows().size(),
                "percent_of_stage", percent(count, frame.rows().size()))));
    }
}
