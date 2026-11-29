package readmission.eda;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import readmission.shared.CsvTable;
import readmission.shared.PreparedCohort;
import readmission.shared.ProfileTable;

import static readmission.eda.EdaValues.counts;
import static readmission.eda.EdaValues.percent;
import static readmission.eda.EdaValues.small;

final class CohortProfile {
    private static final List<String> ATTRIBUTES = List.of("age", "admission_type_id", "time_in_hospital");

    private CohortProfile() {}

    static void addTables(PreparedCohort data, Map<String, CsvTable> tables) {
        var cleaned = data.cleaned();
        var eligible = data.eligible();
        int patient = cleaned.column("patient_nbr");
        int encounter = cleaned.column("encounter_id");
        Set<String> selected = counts(data.source().rows(), encounter).keySet();
        Set<String> eligibleIds = counts(eligible.rows(), encounter).keySet();
        var excluded = cleaned.rows().stream().filter(row -> !eligibleIds.contains(row.get(encounter))).toList();

        var eligibility = encounterProfile();
        addEncounterGroup(eligibility, "eligible", eligible.rows(), cleaned);
        addEncounterGroup(eligibility, "excluded", excluded, cleaned);
        tables.put("discharge_eligibility_profile", eligibility.csv());

        var patientVisits = counts(eligible.rows(), patient);
        var distribution = new TreeMap<Integer, Integer>();
        patientVisits.values().forEach(visits -> distribution.merge(visits, 1, Integer::sum));
        var frequency = new ProfileTable("eligible_encounters_per_patient", "patients", "eligible_encounters",
                "eligible_patients", "percent_of_eligible_patients", "small_cell");
        distribution.forEach((visits, patients) -> frequency.add(visits, patients, (long) visits * patients,
                patientVisits.size(), percent(patients, patientVisits.size()), small(patients)));
        tables.put("eligible_encounters_per_patient", frequency.csv());

        Set<String> excludedPatients = counts(excluded, patient).keySet();
        var both = new HashSet<>(patientVisits.keySet());
        both.retainAll(excludedPatients);
        int total = patientVisits.size() + excludedPatients.size() - both.size();
        var overlap = new ProfileTable("group", "patients", "cleaned_patients", "percent_of_cleaned_patients", "small_cell");
        addOverlap(overlap, "eligible_only", patientVisits.size() - both.size(), total);
        addOverlap(overlap, "eligible_and_excluded", both.size(), total);
        addOverlap(overlap, "excluded_only", excludedPatients.size() - both.size(), total);
        tables.put("discharge_patient_overlap", overlap.csv());

        List<List<String>> multiple = eligible.rows().stream().filter(row -> patientVisits.get(row.get(patient)) > 1).toList();
        var representative = encounterProfile();
        addEncounterGroup(representative, "representative",
                multiple.stream().filter(row -> selected.contains(row.get(encounter))).toList(), cleaned);
        addEncounterGroup(representative, "other_eligible",
                multiple.stream().filter(row -> !selected.contains(row.get(encounter))).toList(), cleaned);
        tables.put("representative_encounter_profile", representative.csv());
    }

    private static ProfileTable encounterProfile() {
        return new ProfileTable("group", "attribute", "value", "encounters", "group_encounters", "percent_of_group", "small_cell");
    }

    private static void addEncounterGroup(ProfileTable profile, String group, List<List<String>> rows, CsvTable schema) {
        for (String attribute : ATTRIBUTES) {
            var counts = counts(rows, schema.column(attribute));
            java.util.Comparator<String> order = attribute.equals("time_in_hospital")
                    ? java.util.Comparator.comparingLong(Long::parseLong) : java.util.Comparator.naturalOrder();
            for (String value : EdaValues.levels(counts.keySet(), List.of(), order)) {
                int count = counts.get(value);
                String label = attribute.equals("time_in_hospital") && !value.isEmpty()
                        ? Long.toString(Long.parseLong(value)) : value;
                profile.add(group, attribute, label, count, rows.size(), percent(count, rows.size()), small(count));
            }
        }
    }

    private static void addOverlap(ProfileTable table, String group, int patients, int total) {
        table.add(group, patients, total, percent(patients, total), small(patients));
    }
}
