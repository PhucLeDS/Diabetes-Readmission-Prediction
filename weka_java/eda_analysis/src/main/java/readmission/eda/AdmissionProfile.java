package readmission.eda;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import readmission.shared.CsvTable;
import readmission.shared.NumericSummary;
import readmission.shared.ProfileTable;
import weka.core.Instances;

import static readmission.eda.EdaValues.*;

final class AdmissionProfile {
    private AdmissionProfile() {}

    static void addTables(CsvTable cohort, Instances instances, Map<String, List<NominalProfile.AdmissionLevel>> admission,
                          Map<String, CsvTable> tables) {
        String typeColumn = ADMISSION.getFirst();
        String sourceColumn = ADMISSION.getLast();
        var ages = new ProfileTable("column", "code", "description", "lookup_status", "age", "patients",
                "group_patients", "percent_of_group", "small_cell");
        var numeric = new ProfileTable("column", "code", "description", "lookup_status", "measure",
                "group_patients", "valid", "missing", "q1", "median", "q3", "zero_count", "zero_percent_of_valid",
                "small_group");
        var typeSource = new ProfileTable("admission_type_code", "admission_type_description",
                "admission_type_lookup_status", "admission_source_code", "admission_source_description",
                "admission_source_lookup_status", "patients", "type_patients", "percent_of_admission_type",
                "small_cell");
        int ageIndex = cohort.column("age");
        int sourceIndex = cohort.column(sourceColumn);
        var ageLevels = levels(counts(cohort.rows(), ageIndex).keySet(), AGE_BANDS, Comparator.naturalOrder());

        for (String column : ADMISSION) {
            var grouped = groupRows(cohort, cohort.column(column));
            for (var level : admission.get(column)) {
                var indexes = grouped.get(level.code());
                var rows = indexes.stream().map(cohort.rows()::get).toList();
                var ageCounts = counts(rows, ageIndex);
                for (String age : ageLevels) {
                    int patients = ageCounts.getOrDefault(age, 0);
                    ages.add(column, level.code(), level.description(), level.status(), age, patients, level.patients(),
                            percent(patients, level.patients()), small(patients));
                }

                for (String measure : COUNTS) {
                    int measureIndex = instances.attribute(measure).index();
                    var stats = NumericSummary.of(indexes.stream()
                            .mapToDouble(index -> instances.get(index).value(measureIndex)));
                    int zeros = stats.zeros();
                    numeric.add(column, level.code(), level.description(), level.status(), measure, level.patients(),
                            stats.valid(), level.patients() - stats.valid(), stats.quantile(0.25), stats.quantile(0.5),
                            stats.quantile(0.75), zeros, percent(zeros, stats.valid()), small(stats.valid()));
                }

                if (column.equals(typeColumn)) {
                    var sourceCounts = counts(rows, sourceIndex);
                    for (var source : admission.get(sourceColumn)) {
                        int patients = sourceCounts.getOrDefault(source.code(), 0);
                        typeSource.add(level.code(), level.description(), level.status(), source.code(), source.description(),
                                source.status(), patients, level.patients(), percent(patients, level.patients()), small(patients));
                    }
                }
            }
        }
        tables.put("admission_type_source", typeSource.csv());
        tables.put("age_by_admission", ages.csv());
        tables.put("numeric_by_admission", numeric.csv());
    }

    private static Map<String, List<Integer>> groupRows(CsvTable cohort, int field) {
        var groups = new LinkedHashMap<String, List<Integer>>();
        for (int index = 0; index < cohort.rows().size(); index++) {
            String value = cohort.rows().get(index).get(field);
            groups.computeIfAbsent(value, ignored -> new ArrayList<>()).add(index);
        }
        return groups;
    }
}
