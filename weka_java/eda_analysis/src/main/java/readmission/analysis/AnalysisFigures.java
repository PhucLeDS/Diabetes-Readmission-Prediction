package readmission.analysis;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.jfree.chart.ChartFactory;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.axis.NumberAxis;
import org.jfree.chart.axis.NumberTickUnit;
import org.jfree.chart.axis.SymbolAxis;
import org.jfree.chart.labels.StandardCategoryItemLabelGenerator;
import org.jfree.chart.plot.PlotOrientation;
import org.jfree.chart.plot.ValueMarker;
import org.jfree.chart.plot.XYPlot;
import org.jfree.chart.renderer.category.BarRenderer;
import org.jfree.chart.renderer.category.StandardBarPainter;
import org.jfree.chart.renderer.xy.XYLineAndShapeRenderer;
import org.jfree.data.category.DefaultCategoryDataset;
import org.jfree.data.xy.XYSeries;
import org.jfree.data.xy.XYSeriesCollection;
import readmission.shared.ChartPanels;
import readmission.shared.CsvTable;
import readmission.shared.TableRows.Row;

import static readmission.analysis.EvaluationMap.integer;
import static readmission.analysis.EvaluationMap.rows;

final class AnalysisFigures {
    private static final String RATE = "readmission_rate_percent";
    private static final Map<String, String> HISTORY_LABELS = Map.of(
            "no_recorded_prior_visits", "No recorded prior visits",
            "any_recorded_prior_visit", "Any recorded prior visit", "unknown", "Unknown history");
    private static final Map<String, String> LAB_LABELS = Map.of(
            "neither", "Neither result recorded", "a1c_only", "HbA1c only", "glucose_only", "Glucose only",
            "both", "Both results recorded", "unknown", "Unknown recording status");
    private static final Map<String, String> POSITION_LABELS = Map.of(
            "primary", "Primary position", "secondary_only", "Secondary positions only",
            "not_observed", "No Diabetes code observed");

    private AnalysisFigures() {}

    record Figure(String title, List<JFreeChart> panels, int panelWidth, int panelHeight) {
        BufferedImage image() {
            return ChartPanels.compose(title, panels, panels.size(), panelWidth, panelHeight);
        }
    }

    static Map<String, Figure> build(Map<String, CsvTable> tables, AnalysisData data) {
        var figures = new LinkedHashMap<String, Figure>();
        var history = rows(tables, "prior_visit_summary");
        var rate = bar("Readmission rate within each group", "Patients within group (%)", history,
                "history_group", HISTORY_LABELS, RATE, false, true);
        var count = bar("Readmission count by group", "Recorded readmissions", history,
                "history_group", HISTORY_LABELS, "readmissions", false, false);
        figures.put("prior_visit_summary", new Figure("Prior Service Use and Any Readmission | "
                + integer(data.totalPositive) + " of " + integer(data.patients.size()) + " patients",
                List.of(rate, count), 550, 320));
        figures.put("stay_by_history", stays(rows(tables, "stay_by_history"), data.patients.size()));
        figures.put("prior_history_by_admission_type", admission(rows(tables, "prior_history_by_admission_type"),
                data.patients.size()));
        figures.put("lab_recording_by_outcome", coverage("Laboratory Result Recording and Any Readmission",
                rows(tables, "lab_recording_by_outcome"), "recording_pattern", LAB_LABELS, data.patients.size()));
        figures.put("diabetes_diagnosis_position_outcomes", coverage("Diabetes Codes in the Three Supplied Positions",
                rows(tables, "diabetes_diagnosis_position_outcomes").stream()
                        .filter(row -> row.matches("scope", "full_cohort")).toList(),
                "diabetes_position", POSITION_LABELS, data.patients.size()));
        return figures;
    }

    private static Figure coverage(String title, List<Row> rows, String key, Map<String, String> labels, int total) {
        return new Figure(title + " | Full cohort (N = " + integer(total) + ")", List.of(
                bar("Coverage in the full cohort", "All patients (%)", rows, key, labels, "coverage_percent", true, true),
                bar("Readmission rate within each group", "Patients within group (%)", rows, key, labels, RATE, false, true)),
                610, 330);
    }

    private static JFreeChart bar(String title, String axisLabel, List<Row> rows, String key, Map<String, String> labels,
                                  String measure, boolean showCount, boolean percent) {
        var dataset = new DefaultCategoryDataset();
        for (var row : rows) {
            String kind = row.text(key);
            String label = labels.getOrDefault(kind, kind);
            if (Boolean.parseBoolean(row.text("small_group"))) {
                label += " (small group)";
            }
            double value = row.number(measure);
            dataset.addValue(Double.isNaN(value) ? 0 : value, measure, label);
        }
        var axis = percent ? percentAxis(axisLabel) : ChartPanels.integerAxis(axisLabel);
        var chart = ChartPanels.bar(title, axisLabel, dataset, false, true, axis);
        var renderer = (BarRenderer) chart.getCategoryPlot().getRenderer();
        if (showCount || measure.equals(RATE)) {
            renderer.setDefaultItemLabelGenerator(new StandardCategoryItemLabelGenerator() {
                @Override
                public String generateLabel(org.jfree.data.category.CategoryDataset data, int row, int column) {
                    Row evidence = rows.get(column);
                    return label(evidence.number(measure), evidence.count("patients"), showCount);
                }
            });
        }
        if (measure.equals(RATE)) {
            renderer.setSeriesPaint(0, ChartPanels.ORANGE);
        }
        return chart;
    }

    private static Figure stays(List<Row> rows, int total) {
        var included = rows.stream().filter(row -> !row.matches("stay_group", AnalysisData.MISSING)
                && !row.matches("stay_group", AnalysisData.OUTSIDE_STAY)).toList();
        var counts = new LinkedHashMap<List<String>, Row>();
        var dataset = new DefaultCategoryDataset();
        for (var row : included) {
            String history = row.text("history_group");
            String label = HISTORY_LABELS.getOrDefault(history, history);
            String stay = row.text("stay_group");
            counts.put(List.of(label, stay), row);
            double rate = row.number(RATE);
            dataset.addValue(Double.isNaN(rate) ? 0 : rate, label, stay);
        }
        var chart = ChartFactory.createBarChart("", "Days in hospital", "Readmissions within group (%)", dataset,
                PlotOrientation.VERTICAL, true, false, false);
        var plot = chart.getCategoryPlot();
        plot.setBackgroundPaint(Color.WHITE);
        plot.setRangeAxis(percentAxis("Readmissions within group (%)"));
        var renderer = (BarRenderer) plot.getRenderer();
        renderer.setBarPainter(new StandardBarPainter());
        renderer.setShadowVisible(false);
        renderer.setMaximumBarWidth(.15);
        for (int index = 0; index < dataset.getRowCount(); index++) {
            renderer.setSeriesPaint(index, ChartPanels.SERIES.get(index % ChartPanels.SERIES.size()));
        }
        renderer.setDefaultItemLabelsVisible(true);
        renderer.setDefaultItemLabelGenerator(new StandardCategoryItemLabelGenerator() {
            @Override
            public String generateLabel(org.jfree.data.category.CategoryDataset data, int row, int column) {
                Row evidence = counts.get(List.of(data.getRowKey(row).toString(), data.getColumnKey(column).toString()));
                return label(evidence.number(RATE), evidence.count("patients"), true);
            }
        });
        return new Figure("Length of Stay and Any Readmission by Prior Service Use | N = " + integer(total),
                List.of(chart), 1050, 435);
    }

    private static Figure admission(List<Row> rows, int total) {
        var shown = rows.stream().filter(row -> row.matches("selected_for_detail", "True")
                && !row.matches("history_group", row.text("reference_group")) && !row.matches("history_group", "unknown")
                && row.matches("small_group", "False") && row.matches("reference_small_group", "False")).toList();
        var points = new XYSeries("Within admission type");
        var labels = new String[shown.size()];
        for (int index = 0; index < shown.size(); index++) {
            var row = shown.get(index);
            String description = row.text("description");
            labels[index] = row.text("admission_type_id") + " · " + (description.isEmpty() ? "No description" : description);
            points.add(index, row.number("readmission_rate_difference_pp"));
        }
        var categories = new SymbolAxis("", labels);
        if (labels.length > 0) {
            categories.setRange(-.5, labels.length - .5);
        }
        categories.setInverted(true);
        categories.setGridBandsVisible(false);
        var axis = new NumberAxis("Any prior visit minus no recorded prior visits (percentage points)");
        var renderer = new XYLineAndShapeRenderer(false, true);
        renderer.setSeriesPaint(0, ChartPanels.BLUE);
        var plot = new XYPlot(new XYSeriesCollection(points), categories, axis, renderer);
        plot.setOrientation(PlotOrientation.HORIZONTAL);
        ChartPanels.style(plot);
        plot.addRangeMarker(new ValueMarker(0, Color.GRAY, new BasicStroke(1)));
        var codes = shown.stream().map(row -> row.text("admission_type_id")).toList();
        int patients = rows.stream().filter(row -> codes.contains(row.text("admission_type_id")))
                .mapToInt(row -> row.count("patients")).sum();
        if (!shown.isEmpty()) {
            double overall = shown.getFirst().number("overall_difference_pp");
            var marker = new ValueMarker(overall, ChartPanels.ORANGE,
                    new BasicStroke(1.6f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 1, new float[] {7, 5}, 0));
            marker.setLabel(String.format(Locale.US, "Full cohort (%+.1f pp)", overall));
            plot.addRangeMarker(marker);
        }
        return new Figure("Readmission Gap by Admission Type",
                List.of(new JFreeChart("Admission types shown cover " + integer(patients) + " of " + integer(total)
                        + " patients", plot)), 1050, 435);
    }

    private static NumberAxis percentAxis(String label) {
        var axis = new NumberAxis(label);
        axis.setRange(0, 115);
        axis.setTickUnit(new NumberTickUnit(20));
        axis.setNumberFormatOverride(ChartPanels.decimal("0'%'"));
        return axis;
    }

    private static String label(double value, int patients, boolean showCount) {
        String percent = Double.isNaN(value) ? "Undefined" : String.format(Locale.US, "%.1f%%", value);
        return showCount ? percent + " (n=" + integer(patients) + ")" : percent;
    }
}
