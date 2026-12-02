package eda;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import java.util.*;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.axis.SymbolAxis;
import org.jfree.data.category.CategoryDataset;
import org.jfree.data.xy.*;
import shared.CohortLoader;
import shared.CsvTable;
import shared.TableRows;

class EdaFigureEvidenceTest {
    private Map<String, CsvTable> evidence;
    private Map<String, EdaFigures.Figure> figures;

    @Test
    void matchesPreparedCohortEvidence() throws Exception {
        Path root = Path.of(System.getProperty("basedir", ".")).toAbsolutePath().resolve("..").normalize();
        assumeTrue(Files.isRegularFile(root.resolve("data/processed/full_prepared.csv")),
                "Run Preparation to enable the full-cohort figure check.");
        var cohort = CohortLoader.load(root);
        evidence = EdaExport.buildTables(cohort);
        figures = EdaFigures.build(evidence, cohort.prepared().rows().size());

        List<String> encounter = List.of("time_in_hospital", "num_lab_procedures", "num_procedures", "num_medications", "number_diagnoses");
        for (int i = 0; i < encounter.size(); i++) {
            xy("encounter_numeric_distributions", i, select("numeric_frequency", "column", encounter.get(i)), "value", "patients");
        }
        for (int i = 0; i < EdaValues.PRIOR_VISITS.size(); i++) {
            String service = EdaValues.PRIOR_VISITS.get(i);
            var rows = select("numeric_frequency", "column", service);
            int zero = rows.stream().filter(row -> row.number("value") == 0).mapToInt(row -> row.count("patients")).sum();
            int positive = rows.stream().filter(row -> row.number("value") > 0).mapToInt(row -> row.count("patients")).sum();
            var panel = category("prior_visit_distributions", 2 * i);
            eq(panel.getValue("Patients", "0 visits").doubleValue(), zero);
            eq(panel.getValue("Patients", "1+ visits").doubleValue(), positive);
            xy("prior_visit_distributions", 2 * i + 1, rows.stream().filter(row -> row.number("value") > 0).toList(),
                    "value", "patients");
        }
        for (int i = 0; i < 3; i++) {
            String column = List.of("age", "race", "gender").get(i);
            checkByOrder(category("demographic_distributions", i), select("nominal_frequency", "column", column), "patients");
        }
        for (int i = 0; i < EdaValues.ADMISSION.size(); i++) {
            checkByOrder(category("admission_distributions", i),
                    select("admission_descriptions", "column", EdaValues.ADMISSION.get(i)), "patients");
        }
        for (int i = 0; i < EdaValues.LABS.size(); i++) {
            var rows = select("laboratory_results", "column", EdaValues.LABS.get(i));
            eq(category("laboratory_result_distributions", 0).getValue(0, i).doubleValue(),
                    rows.getFirst().number("recorded_percent_of_cohort"));
            checkByOrder(category("laboratory_result_distributions", i + 1),
                    rows.stream().filter(row -> row.matches("result_recorded", "True")).toList(), "patients");
        }

        var drugPlot = chart("medication_distributions", 0).getXYPlot();
        var drugs = drugPlot.getDataset();
        var drugNames = ((SymbolAxis) drugPlot.getRangeAxis()).getSymbols();
        for (int i = 0; i < drugs.getItemCount(0); i++) {
            String name = drugNames[(int) drugs.getYValue(0, i)];
            eq(drugs.getXValue(0, i), select("medication_status", "column", name).getFirst().number("any_non_no_patients"));
        }
        checkByOrder(category("medication_distributions", 1), rows("nominal_frequency").stream()
                .filter(row -> row.matches("column", "change") || row.matches("column", "diabetesMed")).toList(), "patients");

        var diagnoses = rows("diagnosis_summary");
        var position = category("diagnosis_group_distributions", 0);
        for (int i = 0; i < diagnoses.size(); i++) {
            for (int j = 0; j < 3; j++) {
                eq(position.getValue(j, i).doubleValue(), diagnoses.get(i).number("diag_" + (j + 1) + "_group_patients"));
            }
        }
        checkByOrder(category("diagnosis_group_distributions", 1), diagnoses, "patients_at_any_position");

        checkRecording("lab_recording_by_prior_history", rows("lab_recording_by_prior_history"), "prior_history");
        checkRecording("lab_recording_by_admission_type",
                select("lab_recording_by_characteristic", "characteristic", "admission_type_id"), "value");

        var gain = category("diagnosis_group_gain", 0);
        for (var row : rows("diagnosis_group_gain")) {
            String group = row.text("group");
            eq(gain.getValue("Primary position", group).doubleValue(), row.number("primary_percent_of_cohort"));
            eq(gain.getValue("Any position", group).doubleValue(), row.number("any_position_percent_of_cohort"));
        }
        checkByOrder(category("outcome_distributions", 0), select("outcome_distribution", "representation", "Original"), "patients");
        checkByOrder(category("outcome_distributions", 1), select("outcome_distribution", "representation", "Any Readmission"), "patients");

        var admissionPlot = chart("admission_type_source", 0).getXYPlot();
        var heat = (XYZDataset) admissionPlot.getDataset();
        var admissionRows = rows("admission_type_source");
        eq(heat.getItemCount(0), admissionRows.size());
        for (int i = 0; i < admissionRows.size(); i++) {
            var row = admissionRows.get(i);
            var x = ((SymbolAxis) admissionPlot.getDomainAxis()).getSymbols()[(int) heat.getXValue(0, i)];
            var y = ((SymbolAxis) admissionPlot.getRangeAxis()).getSymbols()[(int) heat.getYValue(0, i)];
            if (!x.startsWith(row.text("admission_source_code") + " |") || !y.startsWith(row.text("admission_type_code") + " |")) {
                throw new AssertionError("Admission heatmap code mismatch");
            }
            eq(heat.getZValue(0, i), row.number("percent_of_admission_type"));
        }

        for (int i = 0; i < RelationshipProfile.STAY_SERVICES.size(); i++) {
            var rows = select("stay_service_summary", "measure", RelationshipProfile.STAY_SERVICES.get(i)).stream()
                    .filter(row -> !row.text("time_in_hospital").isEmpty()).toList();
            xy("stay_service_distributions", i, rows, "time_in_hospital", "median");
            var intervals = (IntervalXYDataset) chart("stay_service_distributions", i).getXYPlot().getDataset();
            for (int j = 0; j < rows.size(); j++) {
                eq(intervals.getStartYValue(0, j), rows.get(j).number("q1"));
                eq(intervals.getEndYValue(0, j), rows.get(j).number("q3"));
            }
        }
        var ages = category("age_prior_visit_distributions", 0);
        for (var row : rows("age_prior_visits")) {
            eq(ages.getValue(EdaFigures.SERVICES.get(row.text("service")),
                            EdaFigures.blank(row.text("age")) + " (n = " + EdaFigures.integer(row.count("patients")) + ")").doubleValue(),
                    row.number("percent_of_age_group"));
        }
    }

    private JFreeChart chart(String name, int panel) { return figures.get(name).panels().get(panel); }

    private CategoryDataset category(String name, int panel) { return chart(name, panel).getCategoryPlot().getDataset(); }

    private List<TableRows.Row> rows(String name) { return TableRows.of(evidence.get(name)); }

    private List<TableRows.Row> select(String name, String key, String value) {
        return rows(name).stream().filter(row -> row.matches(key, value)).toList();
    }

    private void xy(String name, int panel, List<TableRows.Row> rows, String x, String y) {
        var data = chart(name, panel).getXYPlot().getDataset();
        eq(data.getItemCount(0), rows.size());
        for (int index = 0; index < rows.size(); index++) {
            eq(data.getXValue(0, index), rows.get(index).number(x));
            eq(data.getYValue(0, index), rows.get(index).number(y));
        }
    }

    private void checkByOrder(CategoryDataset dataset, List<TableRows.Row> rows, String field) {
        eq(dataset.getColumnCount(), rows.size());
        for (int index = 0; index < dataset.getColumnCount(); index++) {
            double amount = 0;
            for (int series = 0; series < dataset.getRowCount(); series++) {
                var value = dataset.getValue(series, index);
                if (value != null) amount += value.doubleValue();
            }
            eq(amount, rows.get(index).number(field));
        }
    }

    private void checkRecording(String chart, List<TableRows.Row> rows, String groupField) {
        var data = category(chart, 0);
        var names = Map.of("neither", "Neither result", "a1c_only", "HbA1c only", "glucose_only", "Glucose only",
                "both", "Both results", "unknown", "Unknown");
        var groups = rows.stream().filter(row -> row.count("group_patients") > 0)
                .map(row -> row.text(groupField)).distinct().toList();
        eq(data.getColumnCount(), groups.size());
        for (var row : rows) {
            if (row.count("group_patients") > 0) {
                int series = data.getRowIndex(names.get(row.text("lab_recording_pattern")));
                double actual = series < 0 ? 0 : data.getValue(series, groups.indexOf(row.text(groupField))).doubleValue();
                eq(actual, row.number("percent_of_group"));
            }
        }
    }

    private void eq(double first, double second) {
        if (Double.compare(first, second) != 0) {
            throw new AssertionError("Chart differs from evidence: " + first + " vs. " + second);
        }
    }
}
