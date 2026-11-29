package readmission.eda;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.jfree.chart.ChartFactory;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.annotations.XYTextAnnotation;
import org.jfree.chart.axis.LogarithmicAxis;
import org.jfree.chart.axis.NumberAxis;
import org.jfree.chart.axis.SymbolAxis;
import org.jfree.chart.labels.StandardCategoryItemLabelGenerator;
import org.jfree.chart.plot.PlotOrientation;
import org.jfree.chart.plot.XYPlot;
import org.jfree.chart.renderer.category.StackedBarRenderer;
import org.jfree.chart.renderer.category.StandardBarPainter;
import org.jfree.chart.renderer.xy.XYLineAndShapeRenderer;
import org.jfree.chart.ui.TextAnchor;
import org.jfree.data.category.DefaultCategoryDataset;
import org.jfree.data.xy.XYSeries;
import org.jfree.data.xy.XYSeriesCollection;
import readmission.shared.ChartPanels;
import readmission.shared.CsvTable;
import readmission.shared.TableRows;

import static readmission.shared.ChartPanels.bar;
import static readmission.shared.ChartPanels.histogram;
import static readmission.shared.ChartPanels.integerAxis;

final class EdaFigures {
    static final List<String> ENCOUNTER = List.of("time_in_hospital", "num_lab_procedures", "num_procedures",
            "num_medications", "number_diagnoses");
    static final Map<String, Measure> MEASURES = Map.of(
            "time_in_hospital", new Measure("Time in hospital", "Days"),
            "num_lab_procedures", new Measure("Laboratory procedures", "Laboratory tests"),
            "num_procedures", new Measure("Other procedures", "Procedures"),
            "num_medications", new Measure("Medications", "Distinct medications"),
            "number_diagnoses", new Measure("Diagnoses", "Diagnoses entered"));
    static final Map<String, String> SERVICES = Map.of("number_outpatient", "Outpatient",
            "number_emergency", "Emergency", "number_inpatient", "Inpatient");
    private static final List<String> PATTERNS = List.of("neither", "a1c_only", "glucose_only", "both", "unknown");
    private static final List<String> PATTERN_LABELS = List.of("Neither result", "HbA1c only", "Glucose only",
            "Both results", "Unknown");
    private static final List<Color> PATTERN_COLORS = List.of(new Color(0xa5acb4), ChartPanels.BLUE,
            new Color(0xc88424), new Color(0x308475), new Color(0x815e8a));

    record Measure(String title, String unit) {}

    record Figure(String title, List<JFreeChart> panels, int columns, int width, int height) {
        BufferedImage image() {
            return ChartPanels.compose(title, panels, columns, width, height);
        }
    }

    private EdaFigures() {}

    static Map<String, Figure> build(Map<String, CsvTable> tables, int total) {
        var plots = new LinkedHashMap<String, Figure>();
        var numeric = rows(tables, "numeric_frequency");
        var nominal = rows(tables, "nominal_frequency");
        var admission = rows(tables, "admission_descriptions");
        plots.put("encounter_numeric_distributions", encounter(numeric, total));
        plots.put("prior_visit_distributions", prior(numeric, total));
        plots.put("demographic_distributions", demographics(nominal, total));
        plots.put("admission_distributions", admission(admission, total));
        plots.put("laboratory_result_distributions", laboratories(rows(tables, "laboratory_results"), total));
        plots.put("medication_distributions", medications(rows(tables, "medication_status"), nominal, total));
        plots.put("diagnosis_group_distributions", diagnoses(rows(tables, "diagnosis_summary"), total));

        var history = rows(tables, "lab_recording_by_prior_history");
        var admissionLab = select(rows(tables, "lab_recording_by_characteristic"), "characteristic", "admission_type_id");
        plots.put("lab_recording_by_prior_history", recording(history, "prior_history", Map.of(
                "no_recorded_prior_visits", "Zero recorded visits", "any_recorded_prior_visit", "At least one recorded visit",
                "unknown", "Unknown history"), "Laboratory Recording by Prior Service Use", total));
        var labels = new LinkedHashMap<String, String>();
        select(admission, "column", "admission_type_id").forEach(row ->
                labels.put(row.text("code"), admissionLabel(row, "code", "description", "lookup_status")));
        plots.put("lab_recording_by_admission_type", recording(admissionLab, "value", labels,
                "Laboratory Recording by Admission Type", total));
        plots.put("diagnosis_group_gain", gain(rows(tables, "diagnosis_group_gain"), total));

        var outcome = rows(tables, "outcome_distribution");
        plots.put("outcome_distributions", outcomes(outcome, total));
        EdaContextFigures.addPlots(tables, plots, total);
        return plots;
    }

    private static Figure encounter(List<TableRows.Row> numeric, int total) {
        var panels = new ArrayList<JFreeChart>();
        for (String column : ENCOUNTER) {
            Measure measure = MEASURES.get(column);
            panels.add(histogram(measure.title(), measure.unit(), bins(select(numeric, "column", column), false), false));
        }
        return figure("Representative Inpatient Encounter", total, panels, 3, 420, 295);
    }

    private static Figure prior(List<TableRows.Row> numeric, int total) {
        var panels = new ArrayList<JFreeChart>();
        for (String column : EdaValues.PRIOR_VISITS) {
            var rows = select(numeric, "column", column);
            int valid = rows.stream().mapToInt(row -> row.count("patients")).sum();
            int zero = rows.stream().filter(row -> row.number("value") == 0).mapToInt(row -> row.count("patients")).sum();
            var coverage = new DefaultCategoryDataset();
            coverage.addValue(zero, "Patients", "0 visits");
            coverage.addValue(valid - zero, "Patients", "1+ visits");
            panels.add(bar(SERVICES.get(column) + " | " + integer(valid) + " valid", "Patients", coverage,
                    false, true, integerAxis("Patients")));
            panels.add(histogram(SERVICES.get(column) + " | " + integer(valid - zero) + " with recorded visits",
                    "Number of visits", bins(rows, true), valid > zero));
        }
        return figure("Service Use in the Prior Year", total, panels, 2, 545, 280);
    }

    private static XYSeries bins(List<TableRows.Row> rows, boolean positiveOnly) {
        var series = new XYSeries("Patients");
        for (var row : rows) {
            double value = row.number("value");
            if (!positiveOnly || value > 0) {
                series.add(value, row.count("patients"));
            }
        }
        return series;
    }

    private static Figure demographics(List<TableRows.Row> nominal, int total) {
        var charts = List.of(countBars("Age", select(nominal, "column", "age"), "value"),
                countBars("Race", select(nominal, "column", "race"), "value"),
                countBars("Gender", select(nominal, "column", "gender"), "value"));
        return figure("Demographics", total, charts, 3, 425, 410);
    }

    private static Figure admission(List<TableRows.Row> rows, int total) {
        var charts = new ArrayList<JFreeChart>();
        for (String column : EdaValues.ADMISSION) {
            var data = new DefaultCategoryDataset();
            for (var row : select(rows, "column", column)) {
                data.addValue(row.count("patients"), row.matches("lookup_status", "Mapped") ? "Mapped" : "Unclear or unmapped",
                        admissionLabel(row, "code", "description", "lookup_status"));
            }
            var chart = bar(column.equals("admission_type_id") ? "Admission type" : "Admission source",
                    "Patients", data, true, true, integerAxis("Patients"));
            int mapped = data.getRowIndex("Mapped");
            if (mapped >= 0) {
                chart.getCategoryPlot().getRenderer().setSeriesPaint(mapped, ChartPanels.BLUE);
            }
            int unclear = data.getRowIndex("Unclear or unmapped");
            if (unclear >= 0) {
                chart.getCategoryPlot().getRenderer().setSeriesPaint(unclear, ChartPanels.ORANGE);
            }
            charts.add(chart);
        }
        return figure("Admission Codes", total, charts, 2, 700, 630);
    }

    private static Figure laboratories(List<TableRows.Row> rows, int total) {
        var coverage = new DefaultCategoryDataset();
        var results = new ArrayList<JFreeChart>();
        var names = Map.of("A1Cresult", "HbA1c", "max_glu_serum", "Serum glucose");
        for (String column : EdaValues.LABS) {
            var subset = select(rows, "column", column);
            if (!subset.isEmpty()) {
                coverage.addValue(subset.getFirst().number("recorded_percent_of_cohort"), "Recorded result", names.get(column));
            }
            var observed = select(subset, "result_recorded", "True");
            int valid = observed.stream().mapToInt(row -> row.count("patients")).sum();
            results.add(countBars(names.get(column) + " result levels (n = " + integer(valid) + ")", observed, "value"));
        }
        var axis = new NumberAxis("% of full cohort");
        axis.setRange(0, 100);
        var coverageChart = bar("Recorded result by test", "% of full cohort", coverage, false, true, axis);
        coverageChart.getCategoryPlot().getRenderer().setDefaultItemLabelGenerator(
                new StandardCategoryItemLabelGenerator("{2}", ChartPanels.decimal("0.00'%'")));
        results.addFirst(coverageChart);
        return figure("Laboratory Results", total, results, 3, 425, 350);
    }

    private static Figure medications(List<TableRows.Row> drugs, List<TableRows.Row> nominal, int total) {
        var ordered = drugs.stream().sorted(Comparator.comparingInt((TableRows.Row row) ->
                row.count("any_non_no_patients")).reversed()).toList();
        // Highest counts appear at the top of the symbol axis.
        var labels = ordered.reversed().stream().map(row -> row.text("column")).toArray(String[]::new);
        var points = new XYSeries("Patients");
        int maximum = 1;
        for (int index = 0; index < labels.length; index++) {
            int count = ordered.get(labels.length - 1 - index).count("any_non_no_patients");
            points.add(count, index);
            maximum = Math.max(maximum, count);
        }
        var x = new LogarithmicAxis("Patients (logarithmic above 1)");
        x.setAllowNegativesFlag(true);
        x.setRange(0, maximum * 3.0);
        var y = new SymbolAxis("", labels);
        y.setGridBandsVisible(false);
        y.setRange(-0.5, labels.length - 0.5);
        var renderer = new XYLineAndShapeRenderer(false, true);
        renderer.setSeriesPaint(0, ChartPanels.BLUE);
        var plot = new XYPlot(new XYSeriesCollection(points), x, y, renderer);
        ChartPanels.style(plot);
        for (int index = 0; index < points.getItemCount(); index++) {
            double count = points.getX(index).doubleValue();
            var text = new XYTextAnnotation(" " + integer((int) count), count, points.getY(index).doubleValue());
            text.setTextAnchor(TextAnchor.CENTER_LEFT);
            plot.addAnnotation(text);
        }
        var flagCounts = new DefaultCategoryDataset();
        for (var row : nominal) {
            if (row.matches("column", "change") || row.matches("column", "diabetesMed")) {
                String flag = row.matches("column", "change") ? "Change" : "Diabetes medication";
                flagCounts.addValue(row.count("patients"), "Patients", flag + " | " + blank(row.text("value")));
            }
        }
        return figure("Diabetes Medication Records", total, List.of(
                new JFreeChart("Patients with a recorded non-No status", plot),
                bar("Summary flags", "Patients", flagCounts, false, true, integerAxis("Patients"))), 2, 640, 520);
    }

    private static Figure diagnoses(List<TableRows.Row> rows, int total) {
        var positions = new DefaultCategoryDataset();
        var any = new DefaultCategoryDataset();
        for (var row : rows) {
            String group = blank(row.text("group"));
            positions.addValue(row.count("diag_1_group_patients"), "Primary", group);
            positions.addValue(row.count("diag_2_group_patients"), "Secondary", group);
            positions.addValue(row.count("diag_3_group_patients"), "Additional secondary", group);
            any.addValue(row.count("patients_at_any_position"), "Patients", group);
        }
        return figure("Diagnosis Groups", total, List.of(bar("By position", "Patients", positions, true, false, integerAxis("Patients")),
                bar("At any position (one count per patient and group)", "Patients", any, false, true, integerAxis("Patients"))),
                2, 650, 580);
    }

    private static Figure recording(List<TableRows.Row> rows, String group, Map<String, String> labels,
                                    String title, int total) {
        var data = new DefaultCategoryDataset();
        var active = PATTERNS.stream().filter(pattern -> rows.stream()
                .anyMatch(row -> row.matches("lab_recording_pattern", pattern) && row.count("patients") > 0)).toList();
        for (var row : rows) {
            int patients = row.count("group_patients");
            if (patients > 0 && active.contains(row.text("lab_recording_pattern"))) {
                String key = row.text(group);
                String label = labels.getOrDefault(key, blank(key)) + " (n = " + integer(patients) + ")";
                String name = PATTERN_LABELS.get(PATTERNS.indexOf(row.text("lab_recording_pattern")));
                data.addValue(row.number("percent_of_group"), name, label);
            }
        }
        var chart = ChartFactory.createStackedBarChart("", "", "Patients in group (%)", data,
                PlotOrientation.HORIZONTAL, true, false, false);
        var plot = chart.getCategoryPlot();
        plot.setBackgroundPaint(Color.WHITE);
        plot.setOutlineVisible(false);
        ((NumberAxis) plot.getRangeAxis()).setRange(0, 100);
        var renderer = (StackedBarRenderer) plot.getRenderer();
        renderer.setShadowVisible(false);
        renderer.setBarPainter(new StandardBarPainter());
        renderer.setMaximumBarWidth(0.22);
        for (int series = 0; series < data.getRowCount(); series++) {
            renderer.setSeriesPaint(series, PATTERN_COLORS.get(PATTERN_LABELS.indexOf(data.getRowKey(series))));
        }
        return figure(title, total, List.of(chart), 1, 1040, Math.max(310, 145 + 40 * data.getColumnCount()));
    }

    private static Figure gain(List<TableRows.Row> rows, int total) {
        var counts = new DefaultCategoryDataset();
        var ordered = rows.stream().sorted(Comparator.comparingDouble((TableRows.Row row) ->
                row.number("any_position_percent_of_cohort")).reversed()).toList();
        for (var row : ordered) {
            counts.addValue(row.number("primary_percent_of_cohort"), "Primary position", row.text("group"));
            counts.addValue(row.number("any_position_percent_of_cohort"), "Any position", row.text("group"));
        }
        var axis = new NumberAxis("Patients in the full cohort (%)");
        axis.setUpperMargin(0.20);
        var chart = bar("", "Patients in the full cohort (%)", counts, true, true, axis);
        chart.getCategoryPlot().getRenderer().setSeriesPaint(0, ChartPanels.GRAY);
        chart.getCategoryPlot().getRenderer().setSeriesPaint(1, ChartPanels.BLUE);
        return figure("Diagnosis Group Coverage", total, List.of(chart), 1, 1040, 510);
    }

    private static Figure outcomes(List<TableRows.Row> rows, int total) {
        var charts = List.of(countBars("Original", select(rows, "representation", "Original"), "label"),
                countBars("Any Readmission", select(rows, "representation", "Any Readmission"), "label"));
        charts.forEach(chart -> chart.getCategoryPlot().getRangeAxis().setRange(0, total));
        return figure("Recorded Readmission Labels", total, charts, 2, 530, 320);
    }

    private static JFreeChart countBars(String title, List<TableRows.Row> rows, String category) {
        var data = new DefaultCategoryDataset();
        for (var row : rows) {
            data.addValue(row.count("patients"), "Patients", blank(row.text(category)));
        }
        return bar(title, "Patients", data, false, true, integerAxis("Patients"));
    }

    static Figure figure(String title, int total, List<JFreeChart> charts, int columns, int width, int height) {
        return new Figure(title + " | Full prepared cohort (N = " + integer(total) + ")", charts, columns, width, height);
    }

    static String integer(int value) {
        return String.format(Locale.US, "%,d", value);
    }

    static List<TableRows.Row> rows(Map<String, CsvTable> tables, String name) {
        return TableRows.of(tables.get(name));
    }

    static List<TableRows.Row> select(List<TableRows.Row> rows, String column, String value) {
        return rows.stream().filter(row -> row.matches(column, value)).toList();
    }

    static String blank(String value) {
        return value.isEmpty() ? "(Empty field)" : value;
    }

    static String admissionLabel(TableRows.Row row, String code, String description, String status) {
        String label = row.text(description);
        return blank(row.text(code)) + " | " + (label.isEmpty() ? row.text(status) : label);
    }
}
