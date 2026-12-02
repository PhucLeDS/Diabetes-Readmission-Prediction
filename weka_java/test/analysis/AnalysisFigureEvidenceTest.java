package analysis;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.io.TempDir;
import java.util.List;
import java.util.Map;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.plot.ValueMarker;
import org.jfree.data.category.CategoryDataset;
import org.jfree.chart.ui.Layer;
import shared.CohortLoader;
import shared.CsvTable;
import shared.TableRows.Row;

class AnalysisFigureEvidenceTest {
    @Test
    void matchesPreparedCohortEvidence() throws Exception {
        Path root = preparedRoot();
        var data = new AnalysisData(root, CohortLoader.load(root));
        var tables = AnalysisExport.buildTables(data);
        var figures = AnalysisFigures.build(tables, data);
        var prior = EvaluationMap.rows(tables, "prior_visit_summary");
        comparePanels(figures.get("prior_visit_summary").panels(), prior, "readmission_rate_percent", "readmissions");
        var labs = EvaluationMap.rows(tables, "lab_recording_by_outcome");
        comparePanels(figures.get("lab_recording_by_outcome").panels(), labs, "coverage_percent", "readmission_rate_percent");
        var diagnoses = EvaluationMap.rows(tables, "diabetes_diagnosis_position_outcomes").stream()
                .filter(row -> row.matches("scope","full_cohort")).toList();
        comparePanels(figures.get("diabetes_diagnosis_position_outcomes").panels(), diagnoses,
                "coverage_percent", "readmission_rate_percent");

        var stay = figures.get("stay_by_history").panels().getFirst().getCategoryPlot();
        var stayDataset = stay.getDataset();
        var stayRows = EvaluationMap.rows(tables, "stay_by_history");
        eq(stayDataset.getRowCount() * stayDataset.getColumnCount(), stayRows.size());
        var histories = Map.of("No recorded prior visits", data.noVisits(), "Any recorded prior visit", data.anyVisit());
        for (int series = 0; series < stayDataset.getRowCount(); series++) {
            for (int column = 0; column < stayDataset.getColumnCount(); column++) {
                String band = stayDataset.getColumnKey(column).toString();
                String history = histories.get(stayDataset.getRowKey(series).toString());
                Row expected = stayRows.stream().filter(row -> row.matches("stay_group", band)
                        && row.matches("history_group", history)).findFirst().orElseThrow();
                eq(stayDataset.getValue(series, column).doubleValue(), expected.number("readmission_rate_percent"));
                String label = stay.getRenderer().getItemLabelGenerator(series, column).generateLabel(stayDataset, series, column);
                if (!label.endsWith("(n=" + EvaluationMap.integer(expected.count("patients")) + ")")) {
                    throw new AssertionError(label);
                }
            }
        }

        var admission = figures.get("prior_history_by_admission_type").panels().getFirst();
        var plot = admission.getXYPlot();
        var expected = EvaluationMap.rows(tables, "prior_history_by_admission_type").stream()
                .filter(row -> row.matches("selected_for_detail", "True") && row.matches("history_group", data.anyVisit())
                        && row.matches("small_group","False") && row.matches("reference_small_group","False")).toList();
        eq(plot.getDataset().getItemCount(0), expected.size());
        var captions = ((org.jfree.chart.axis.SymbolAxis) plot.getDomainAxis()).getSymbols();
        for (int index = 0; index < expected.size(); index++) {
            Row row = expected.get(index);
            eq(plot.getDataset().getYValue(0,index), row.number("readmission_rate_difference_pp"));
            if (!captions[index].startsWith(row.text("admission_type_id") + " ")) {
                throw new AssertionError(captions[index]);
            }
        }
        var markers = plot.getRangeMarkers(Layer.FOREGROUND).stream()
                .map(marker -> ((ValueMarker) marker).getValue()).toList();
        if (!markers.containsAll(List.of(0.0, expected.getFirst().number("overall_difference_pp")))
                || !admission.getTitle().getText().contains("62,070 of 69,990")) {
            throw new AssertionError(markers);
        }
    }

    @Test
    void publishesWithAbsentHistoryLabAndAdmissionGroups(@TempDir Path output) throws Exception {
        Path root = preparedRoot();
        var cohort = CohortLoader.load(root);
        var before = AnalysisExport.buildTables(new AnalysisData(root, cohort));
        var instances = cohort.instances();
        var visits = List.of("number_outpatient", "number_emergency", "number_inpatient").stream()
                .map(instances::attribute).toList();
        var glucose = instances.attribute("max_glu_serum");
        var admission = instances.attribute("admission_type_id");
        for (var patient : instances) {
            visits.forEach(attribute -> patient.setValue(attribute, 0));
            patient.setValue(glucose, "None");
            patient.setMissing(admission);
        }

        String section = AnalysisExport.exportSection(root, cohort, output, false);
        assertTrue(section.contains("No patient had both results recorded."));
        assertTrue(section.contains("No stay interval had both history groups."));
        assertFalse(section.contains("(0/0)"));
        Path artifacts = output.resolve("analysis/java");
        for (String name : List.of("stay_by_admission_type_and_history", "current_services_by_admission_type_and_history")) {
            var table = CsvTable.read(artifacts.resolve(name + ".csv"));
            assertEquals(before.get(name).columns(), table.columns());
            assertTrue(table.rows().isEmpty());
        }
        try (var files = Files.list(artifacts)) {
            assertEquals(35, files.count());
        }
    }

    private static Path preparedRoot() {
        Path root = Path.of(System.getProperty("basedir", ".")).toAbsolutePath().resolve("..").normalize();
        assumeTrue(Files.isRegularFile(root.resolve("data/processed/full_prepared.csv")),
                "Run Preparation to enable the full-cohort Analysis checks.");
        return root;
    }

    private static void comparePanels(List<JFreeChart> charts, List<Row> expected, String... measures) {
        eq(charts.size(), measures.length);
        for (int index = 0; index < measures.length; index++) {
            var chart = charts.get(index).getCategoryPlot();
            var dataset = chart.getDataset();
            eq(dataset.getColumnCount(), expected.size());
            for (int item = 0; item < expected.size(); item++) {
                eq(dataset.getValue(0,item).doubleValue(), expected.get(item).number(measures[index]));
                if (measures[index].equals("coverage_percent")) {
                    String label = chart.getRenderer().getItemLabelGenerator(0, item).generateLabel(dataset, 0, item);
                    if (!label.endsWith("(n=" + EvaluationMap.integer(expected.get(item).count("patients")) + ")")) {
                        throw new AssertionError(label);
                    }
                }
            }
        }
    }

    private static void eq(double actual, double expected) {
        if (actual != expected) throw new AssertionError(actual + " != " + expected);
    }
}
