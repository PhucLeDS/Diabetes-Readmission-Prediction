package eda;

import com.google.gson.JsonElement;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Predicate;
import shared.CsvTable;
import shared.PreparedCohort;
import shared.ProfileTable;
import shared.TableRows;

import static eda.EdaValues.percent;

final class EdaFindings {
    private EdaFindings() {}

    static void addTables(PreparedCohort data, Map<String, CsvTable> tables) throws IOException {
        var evidence = new Evidence(tables);
        int total = data.prepared().rows().size();
        int unclear = data.preparationManifest().getAsJsonObject("cohort").getAsJsonObject("unclear_discharge_retained")
                .asMap().values().stream().mapToInt(JsonElement::getAsInt).sum();
        var values = new LinkedHashMap<String, List<String>>();
        values.put("Cohort selection", List.of(integer(total), integer(unclear)));

        values.put("Discharge eligibility", List.of(
                integer(evidence.row("discharge_patient_overlap", "group", "eligible_and_excluded").count("patients")),
                integer(evidence.row("discharge_patient_overlap", "group", "excluded_only").count("patients")),
                ageBandShare(evidence.rows("discharge_eligibility_profile"), "excluded", "[80-90)"),
                ageBandShare(evidence.rows("discharge_eligibility_profile"), "eligible", "[80-90)")));

        int multiple = evidence.sum("eligible_encounters_per_patient", "patients", row -> row.count("eligible_encounters_per_patient") > 1);
        values.put("Multiple eligible encounters", List.of(share(multiple, total)));
        int emptyFields = evidence.sum("missing_summary", "empty_fields", row -> true);
        int emptyPatients = evidence.sum("missing_patterns", "patients", row -> row.count("empty_fields_per_patient") > 0);
        values.put("Empty fields", List.of(integer(emptyFields), integer(emptyPatients)));

        int neither = evidence.row("lab_recording_patterns", "a1c_result_recorded", "False", "glucose_result_recorded", "False").count("patients");
        values.put("Laboratory coverage", List.of(share(neither, total)));
        var noHistory = evidence.row("lab_recording_by_prior_history", "prior_history", "no_recorded_prior_visits",
                "lab_recording_pattern", "neither");
        var history = evidence.row("lab_recording_by_prior_history", "prior_history", "any_recorded_prior_visit",
                "lab_recording_pattern", "neither");
        values.put("Laboratory coverage by prior visits", List.of(
                share(noHistory, "patients", "group_patients"), share(history, "patients", "group_patients")));
        var bothAtSix = evidence.optionalRow("lab_recording_by_characteristic", "characteristic", "admission_type_id",
                "lab_recording_pattern", "both", "value", "6");
        int bothAtSixCount = bothAtSix == null ? 0 : bothAtSix.count("patients");
        int bothTotal = evidence.sum("lab_recording_by_characteristic", "patients", row ->
                row.matches("characteristic", "admission_type_id") && row.matches("lab_recording_pattern", "both"));
        values.put("Laboratory coverage by admission type", List.of(
                share(bothAtSixCount, bothTotal), share(bothAtSixCount, bothAtSix == null ? 0 : bothAtSix.count("group_patients"))));

        int emergency = evidence.sum("admission_type_source", "patients", row -> row.matches("admission_type_code", "1"));
        int emergencyRoom = evidence.sum("admission_type_source", "patients", row ->
                row.matches("admission_type_code", "1") && row.matches("admission_source_code", "7"));
        values.put("Admission type and source", List.of(share(emergencyRoom, emergency)));
        values.put("Prior service use", List.of(share(evidence.row("prior_visit_coverage", "service_types_with_prior_visits", "0")
                .count("patients"), total)));

        var stays = evidence.rows("stay_service_summary").stream()
                .filter(row -> row.matches("measure", "num_medications") && !row.text("time_in_hospital").isEmpty()).toList();
        var shortest = stays.getFirst();
        var longest = stays.getLast();
        values.put("Service use by stay length", List.of(
                compact(shortest.number("median")), compact(shortest.number("time_in_hospital")), integer(shortest.count("patients")),
                compact(longest.number("median")), compact(longest.number("time_in_hospital")), integer(longest.count("patients"))));

        values.put("Medication status", List.of(integer(evidence.row("medication_status", "column", "chlorpropamide")
                .count("down_patients")), integer(total)));
        int nine = evidence.sum("numeric_frequency", "patients",
                row -> row.matches("column", "number_diagnoses") && row.number("value") == 9);
        int aboveNine = evidence.sum("numeric_frequency", "patients",
                row -> row.matches("column", "number_diagnoses") && row.number("value") > 9);
        values.put("Diagnosis count distribution", List.of(share(nine, total), share(aboveNine, total)));
        values.put("Diagnosis groups", List.of(
                integer(evidence.row("diagnosis_summary", "group", "Circulatory").count("patients_at_any_position")),
                integer(evidence.row("diagnosis_source_code_summary", "group", "Circulatory").count("distinct_source_codes"))));
        var gain = evidence.row("diagnosis_group_gain", "group", "Diabetes");
        values.put("Diabetes diagnosis group coverage", List.of(integer(gain.count("patients_at_primary_position")),
                integer(gain.count("patients_at_any_position")), integer(gain.count("additional_patients")),
                fixed(gain.number("additional_percent_of_cohort"))));
        int allMapped = evidence.sum("diagnosis_position_depth", "patients", row -> row.count("mapped_positions") == 3);
        int repeated = evidence.sum("diagnosis_position_depth", "patients",
                row -> row.count("mapped_positions") == 3 && row.count("distinct_mapped_groups") < 3);
        int paired = evidence.sum("diagnosis_group_pairs", "patients",
                row -> row.matches("group_1", "Circulatory") && row.matches("group_2", "Diabetes"));
        values.put("Diagnosis depth and overlap", List.of(share(repeated, allMapped), share(paired, total)));

        int multipleDrugs = evidence.sum("medication_count_distribution", "patients",
                row -> row.matches("measure", "recorded_status") && row.count("medications") >= 2);
        var insulin = evidence.row("insulin_medication_pairs", "medication", "metformin");
        values.put("Insulin and metformin records", List.of(share(multipleDrugs, total),
                share(insulin, "pair_patients", "insulin_patients")));
        var medication = evidence.row("medication_flag_reconciliation", "source_flag", "diabetesMed",
                "excluded_status", "matching_status_recorded");
        var change = evidence.row("medication_flag_reconciliation", "source_flag", "change",
                "excluded_status", "matching_status_recorded");
        values.put("Medication flag reconciliation", List.of(share(medication, "patients", "comparison_patients"),
                share(change, "patients", "comparison_patients")));
        var readmitted = evidence.row("outcome_distribution", "representation", "Any Readmission", "label", "readmitted");
        values.put("Any Readmission", List.of(share(readmitted.count("patients"), total)));

        var narrative = EdaOverview.resource("eda_narrative.json");
        var findings = new ProfileTable("finding", "evidence", "interpretation", "limitation", "source_table");
        for (var element : narrative.getAsJsonArray("findings")) {
            var row = element.getAsJsonArray();
            String title = row.get(0).getAsString();
            String claim = row.get(1).getAsString();
            List<String> arguments = values.get(title);
            for (int index = 0; index < arguments.size(); index++) {
                claim = claim.replace("{{" + index + "}}", arguments.get(index));
            }
            if (claim.contains("{{")) {
                throw new IllegalStateException("Unfilled EDA evidence: " + title);
            }
            findings.add(title, claim, row.get(2).getAsString(), row.get(3).getAsString(), row.get(4).getAsString());
        }
        var directions = new ProfileTable("direction", "supporting_findings", "analysis_scope",
                "denominators_and_checks", "contribution_to_synthesis");
        for (var row : narrative.getAsJsonArray("directions")) {
            directions.add(row.getAsJsonArray().asList().stream().map(JsonElement::getAsString).toArray());
        }
        tables.put("eda_findings", findings.csv());
        tables.put("eda_analysis_directions", directions.csv());
    }

    static String ageBandShare(List<TableRows.Row> profile, String group, String band) {
        var ages = profile.stream().filter(row -> row.matches("group", group) && row.matches("attribute", "age")).toList();
        int encounters = ages.stream().filter(row -> row.matches("value", band)).mapToInt(row -> row.count("encounters")).sum();
        return share(encounters, ages.isEmpty() ? 0 : ages.getFirst().count("group_encounters"));
    }

    private static String share(TableRows.Row row, String numerator, String denominator) {
        return share(row.count(numerator), row.count(denominator));
    }

    private static String share(int numerator, int denominator) {
        String suffix = denominator == 0 ? "percentage unavailable" : fixed(percent(numerator, denominator)) + "%";
        return integer(numerator) + "/" + integer(denominator) + " (" + suffix + ")";
    }

    private static String fixed(double number) {
        return Double.isNaN(number) ? "nan" : String.format(Locale.US, "%.2f", number);
    }

    private static String compact(double number) {
        return Double.isFinite(number) ? BigDecimal.valueOf(number).stripTrailingZeros().toPlainString() : "nan";
    }

    private static String integer(int number) {
        return String.format(Locale.US, "%,d", number);
    }

    private record Evidence(Map<String, CsvTable> tables) {
        List<TableRows.Row> rows(String table) {
            return TableRows.of(tables.get(table));
        }

        TableRows.Row optionalRow(String table, String... criteria) {
            return rows(table).stream().filter(row -> matches(row, criteria)).findFirst().orElse(null);
        }

        TableRows.Row row(String table, String... criteria) {
            var result = optionalRow(table, criteria);
            if (result == null) {
                throw new IllegalArgumentException("Missing EDA evidence in " + table + ": " + Arrays.toString(criteria));
            }
            return result;
        }

        int sum(String table, String column, Predicate<TableRows.Row> filter) {
            return rows(table).stream().filter(filter).mapToInt(row -> row.count(column)).sum();
        }

        private static boolean matches(TableRows.Row row, String[] criteria) {
            for (int index = 0; index < criteria.length; index += 2) {
                if (!row.matches(criteria[index], criteria[index + 1])) {
                    return false;
                }
            }
            return true;
        }
    }
}
