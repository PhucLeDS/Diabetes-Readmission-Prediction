package readmission.shared;

import java.awt.Color;
import java.awt.Font;
import java.awt.RenderingHints;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.List;
import java.util.Locale;
import org.jfree.chart.ChartFactory;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.axis.LogAxis;
import org.jfree.chart.axis.NumberAxis;
import org.jfree.chart.axis.NumberTickUnit;
import org.jfree.chart.labels.StandardCategoryItemLabelGenerator;
import org.jfree.chart.plot.PlotOrientation;
import org.jfree.chart.plot.XYPlot;
import org.jfree.chart.renderer.category.BarRenderer;
import org.jfree.chart.renderer.category.StandardBarPainter;
import org.jfree.chart.renderer.xy.StandardXYBarPainter;
import org.jfree.chart.renderer.xy.XYBarRenderer;
import org.jfree.data.category.DefaultCategoryDataset;
import org.jfree.data.xy.XYBarDataset;
import org.jfree.data.xy.XYSeries;
import org.jfree.data.xy.XYSeriesCollection;

public final class ChartPanels {
    public static final Color BLUE = new Color(0x286b8f);
    public static final Color INK = new Color(0x1c3345);
    public static final Color GRAY = new Color(0x8295a0);
    public static final Color ORANGE = new Color(0xad703b);
    public static final Color GREEN = new Color(0x459787);
    public static final List<Color> SERIES = List.of(BLUE, ORANGE, GREEN);
    private static final Color GRID = new Color(0xdde6eb);

    private ChartPanels() {}

    public static BufferedImage compose(String title, List<JFreeChart> charts, int columns, int panelWidth, int panelHeight) {
        int titleHeight = 48;
        int rows = (charts.size() + columns - 1) / columns;
        var image = new BufferedImage(columns * panelWidth, titleHeight + rows * panelHeight, BufferedImage.TYPE_INT_RGB);
        var canvas = image.createGraphics();
        try {
            canvas.setColor(Color.WHITE);
            canvas.fillRect(0, 0, image.getWidth(), image.getHeight());
            canvas.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            canvas.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            canvas.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 20));
            canvas.setColor(INK);
            int width = canvas.getFontMetrics().stringWidth(title);
            canvas.drawString(title, Math.max(12, (image.getWidth() - width) / 2), 31);
            for (int index = 0; index < charts.size(); index++) {
                JFreeChart chart = charts.get(index);
                chart.setBackgroundPaint(Color.WHITE);
                chart.setAntiAlias(true);
                chart.setTextAntiAlias(true);
                chart.getTitle().setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
                chart.getTitle().setPaint(INK);
                chart.draw(canvas, new Rectangle2D.Double((index % columns) * panelWidth + 8,
                        titleHeight + (index / columns) * panelHeight + 4, panelWidth - 16, panelHeight - 8));
            }
        } finally {
            canvas.dispose();
        }
        return image;
    }

    public static JFreeChart bar(String title, String unit, DefaultCategoryDataset data, boolean legend,
                          boolean labels, NumberAxis axis) {
        var chart = ChartFactory.createBarChart(title, "", unit, data, PlotOrientation.HORIZONTAL, legend, false, false);
        var plot = chart.getCategoryPlot();
        plot.setBackgroundPaint(Color.WHITE);
        plot.setRangeGridlinePaint(GRID);
        plot.setOutlineVisible(false);
        plot.setRangeAxis(axis);
        var renderer = (BarRenderer) plot.getRenderer();
        renderer.setBarPainter(new StandardBarPainter());
        renderer.setShadowVisible(false);
        renderer.setMaximumBarWidth(0.10);
        renderer.setItemMargin(0.10);
        for (int series = 0; series < data.getRowCount(); series++) {
            renderer.setSeriesPaint(series, SERIES.get(series % SERIES.size()));
        }
        if (labels) {
            renderer.setDefaultItemLabelGenerator(new StandardCategoryItemLabelGenerator("{2}",
                    decimal(unit.contains("%") ? "0.0'%'" : "#,##0")));
            renderer.setDefaultItemLabelsVisible(true);
        }
        return chart;
    }

    public static JFreeChart histogram(String title, String unit, XYSeries bins, boolean logarithmic) {
        var x = integerAxis(unit);
        x.setAutoRangeIncludesZero(false);
        org.jfree.chart.axis.ValueAxis y = integerAxis("Patients");
        if (logarithmic) {
            var log = new LogAxis("Patients (log scale)");
            log.setSmallestValue(0.7);
            log.setRange(0.7, Math.max(1.5, bins.getMaxY() * 1.25));
            log.setTickUnit(new NumberTickUnit(1));
            log.setNumberFormatOverride(decimal("#,##0"));
            y = log;
        }
        var renderer = new XYBarRenderer(0.06);
        renderer.setBarPainter(new StandardXYBarPainter());
        renderer.setShadowVisible(false);
        renderer.setSeriesPaint(0, BLUE);
        // Keep a visible bar when a positive count occurs only once.
        renderer.setBase(logarithmic ? 0.7 : 0);
        var plot = new XYPlot(new XYBarDataset(new XYSeriesCollection(bins), 0.9), x, y, renderer);
        style(plot);
        return new JFreeChart(title, plot);
    }

    public static NumberAxis integerAxis(String title) {
        var axis = new NumberAxis(title);
        axis.setStandardTickUnits(NumberAxis.createIntegerTickUnits());
        axis.setUpperMargin(0.20);
        return axis;
    }

    public static void style(XYPlot plot) {
        plot.setBackgroundPaint(Color.WHITE);
        plot.setDomainGridlinePaint(GRID);
        plot.setRangeGridlinePaint(GRID);
        plot.setOutlineVisible(false);
    }

    public static DecimalFormat decimal(String pattern) {
        return new DecimalFormat(pattern, DecimalFormatSymbols.getInstance(Locale.US));
    }
}
