package eda;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.jfree.chart.ChartFactory;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.annotations.XYTextAnnotation;
import org.jfree.chart.axis.CategoryLabelPositions;
import org.jfree.chart.axis.NumberAxis;
import org.jfree.chart.axis.SymbolAxis;
import org.jfree.chart.plot.PlotOrientation;
import org.jfree.chart.plot.XYPlot;
import org.jfree.chart.renderer.LookupPaintScale;
import org.jfree.chart.renderer.category.LineAndShapeRenderer;
import org.jfree.chart.renderer.xy.DeviationRenderer;
import org.jfree.chart.renderer.xy.XYBlockRenderer;
import org.jfree.chart.title.PaintScaleLegend;
import org.jfree.chart.ui.RectangleEdge;
import org.jfree.data.category.DefaultCategoryDataset;
import org.jfree.data.xy.DefaultXYZDataset;
import org.jfree.data.xy.YIntervalSeries;
import org.jfree.data.xy.YIntervalSeriesCollection;
import shared.ChartPanels;
import shared.CsvTable;
import shared.TableRows;

import static eda.EdaFigures.*;

final class EdaContextFigures {
    private EdaContextFigures() {}

    static void addPlots(Map<String, CsvTable> tables, Map<String, Figure> figures, int total) {
        figures.put("admission_type_source", admissionHeatmap(rows(tables, "admission_type_source"), total));
        figures.put("stay_service_distributions", stayServices(rows(tables, "stay_service_summary"), total));
        figures.put("age_prior_visit_distributions", ageVisits(rows(tables, "age_prior_visits"), total));
    }

    private static Figure admissionHeatmap(List<TableRows.Row> rows, int total) {
        var types = new LinkedHashMap<String, String>();
        var sources = new LinkedHashMap<String, String>();
        for (var row : rows) {
            types.putIfAbsent(row.text("admission_type_code"),
                    admissionLabel(row, "admission_type_code", "admission_type_description", "admission_type_lookup_status")
                            + " (n = " + integer(row.count("type_patients")) + ")");
            sources.putIfAbsent(row.text("admission_source_code"),
                    admissionLabel(row, "admission_source_code", "admission_source_description", "admission_source_lookup_status"));
        }
        var typeCodes = List.copyOf(types.keySet());
        var sourceCodes = List.copyOf(sources.keySet());
        var points = new double[3][rows.size()];
        for (int index = 0; index < rows.size(); index++) {
            var row = rows.get(index);
            points[0][index] = sourceCodes.indexOf(row.text("admission_source_code"));
            points[1][index] = typeCodes.indexOf(row.text("admission_type_code"));
            points[2][index] = row.number("percent_of_admission_type");
        }
        var data = new DefaultXYZDataset();
        data.addSeries("Percent of admission type", points);
        var x = new SymbolAxis("Admission source", sources.values().toArray(String[]::new));
        x.setVerticalTickLabels(true);
        x.setGridBandsVisible(false);
        x.setRange(-0.5, sources.size() - 0.5);
        var y = new SymbolAxis("Admission type", types.values().toArray(String[]::new));
        y.setGridBandsVisible(false);
        y.setRange(-0.5, types.size() - 0.5);
        y.setInverted(true);

        var scale = new LookupPaintScale(0, 100, Color.WHITE);
        var dark = new Color(0x164c73);
        for (int value = 0; value <= 100; value++) {
            double mix = value / 100.0;
            scale.add(value, new Color((int) (255 - (255 - dark.getRed()) * mix),
                    (int) (255 - (255 - dark.getGreen()) * mix), (int) (255 - (255 - dark.getBlue()) * mix)));
        }
        var renderer = new XYBlockRenderer();
        renderer.setPaintScale(scale);
        var plot = new XYPlot(data, x, y, renderer);
        ChartPanels.style(plot);
        plot.setDomainGridlinesVisible(false);
        plot.setRangeGridlinesVisible(false);
        for (int index = 0; index < rows.size(); index++) {
            double share = points[2][index];
            if (share > 0) {
                String label = share < 0.1 ? "<0.1" : String.format(Locale.US, "%.1f", share);
                var annotation = new XYTextAnnotation(label, points[0][index], points[1][index]);
                annotation.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 10));
                annotation.setPaint(share >= 60 ? Color.WHITE : ChartPanels.INK);
                plot.addAnnotation(annotation);
            }
        }
        var chart = new JFreeChart("Blank cells indicate zero patients", JFreeChart.DEFAULT_TITLE_FONT, plot, false);
        var axis = new NumberAxis("Patients within admission type (%)");
        axis.setRange(0, 100);
        var legend = new PaintScaleLegend(scale, axis);
        legend.setPosition(RectangleEdge.RIGHT);
        chart.addSubtitle(legend);
        return figure("Admission Type and Source", total, List.of(chart), 1, 1460, 765);
    }

    private static Figure stayServices(List<TableRows.Row> rows, int total) {
        var panels = new ArrayList<JFreeChart>();
        for (String measure : RelationshipProfile.STAY_SERVICES) {
            var series = new YIntervalSeries("Median and Q1 to Q3");
            var observed = select(rows, "measure", measure).stream()
                    .filter(row -> !row.text("time_in_hospital").isEmpty()).toList();
            for (var row : observed) {
                series.add(row.number("time_in_hospital"), row.number("median"), row.number("q1"), row.number("q3"));
            }
            var dataset = new YIntervalSeriesCollection();
            dataset.addSeries(series);
            var renderer = new DeviationRenderer(true, true);
            renderer.setSeriesPaint(0, ChartPanels.BLUE);
            renderer.setSeriesFillPaint(0, ChartPanels.BLUE);
            renderer.setSeriesStroke(0, new BasicStroke(1.5f));
            renderer.setAlpha(0.17f);
            String xLabel = "Days in hospital";
            if (!observed.isEmpty()) {
                xLabel += " (" + staySize(observed.getFirst());
                if (observed.size() > 1) {
                    xLabel += " · " + staySize(observed.getLast());
                }
                xLabel += ")";
            }
            var x = ChartPanels.integerAxis(xLabel);
            x.setAutoRangeIncludesZero(false);
            var plot = new XYPlot(dataset, x, new NumberAxis(MEASURES.get(measure).unit()), renderer);
            ChartPanels.style(plot);
            panels.add(new JFreeChart(MEASURES.get(measure).title(), plot));
        }
        return figure("Services by Length of Stay", total, panels, 3, 425, 345);
    }

    private static String staySize(TableRows.Row row) {
        return row.text("time_in_hospital") + "d: n = " + integer(row.count("patients"));
    }

    private static Figure ageVisits(List<TableRows.Row> rows, int total) {
        var dataset = new DefaultCategoryDataset();
        for (var row : rows) {
            String label = blank(row.text("age")) + " (n = " + integer(row.count("patients")) + ")";
            dataset.addValue(row.number("percent_of_age_group"), SERVICES.get(row.text("service")), label);
        }
        var chart = ChartFactory.createLineChart("", "Age band (years)", "Patients with 1+ visits (% of age band)",
                dataset, PlotOrientation.VERTICAL, true, false, false);
        var plot = chart.getCategoryPlot();
        plot.setBackgroundPaint(Color.WHITE);
        plot.setOutlineVisible(false);
        plot.getDomainAxis().setCategoryLabelPositions(CategoryLabelPositions.UP_45);
        var renderer = (LineAndShapeRenderer) plot.getRenderer();
        renderer.setDefaultShapesVisible(true);
        for (int index = 0; index < dataset.getRowCount(); index++) {
            renderer.setSeriesPaint(index, ChartPanels.SERIES.get(index));
            renderer.setSeriesStroke(index, new BasicStroke(1.6f));
        }
        return figure("Recorded Prior Visits by Age Band", total, List.of(chart), 1, 1100, 520);
    }
}
