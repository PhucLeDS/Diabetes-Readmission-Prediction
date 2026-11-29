package readmission.eda;

import java.util.stream.DoubleStream;
import org.jfree.chart.renderer.xy.XYBarRenderer;
import org.jfree.data.xy.XYSeries;
import org.junit.jupiter.api.Test;
import readmission.shared.ChartPanels;
import readmission.shared.NumericSummary;
import readmission.shared.ProfileTable;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProfileTest {
    @Test
    void usesLinearQuantilesAcrossValidMeasurements() {
        var stats = NumericSummary.of(DoubleStream.of(12, Double.NaN, 8, 0, 4));
        assertEquals(4, stats.valid());
        assertEquals(1, stats.zeros());
        assertEquals(3.0, stats.quantile(0.25));
        assertEquals(9.0, stats.quantile(0.75));
    }

    @Test
    void distinguishesUnknownFromAnExplicitlyUnrecordedLabResult() {
        assertEquals(EdaValues.Recording.YES, EdaValues.recording("A1Cresult", ">8"));
        assertEquals(EdaValues.Recording.NO, EdaValues.recording("A1Cresult", "None"));
        assertEquals(EdaValues.Recording.UNKNOWN, EdaValues.recording("A1Cresult", ""));
        assertEquals(EdaValues.Recording.UNKNOWN, EdaValues.recording("max_glu_serum", "unexpected"));
    }

    @Test
    void preservesIcd9BoundariesAndMissingCategories() {
        assertEquals("Missing", DiagnosisDetail.group(""));
        assertEquals("Unmapped", DiagnosisDetail.group("?"));
        assertEquals("Other_V", DiagnosisDetail.group("v42.1"));
        assertEquals("Other_E", DiagnosisDetail.group("E888.9"));
        assertEquals("Diabetes", DiagnosisDetail.group("250.01"));
        assertEquals("Circulatory", DiagnosisDetail.group("785"));
        assertEquals("Respiratory", DiagnosisDetail.group("460"));
    }

    @Test
    void logarithmicHistogramShowsOnePatientBins() {
        var bins = new XYSeries("Patients");
        bins.add(1, 12);
        bins.add(10, 1);
        var plot = ChartPanels.histogram("Prior service use", "Visits", bins, true).getXYPlot();
        assertEquals(1, plot.getDataset().getYValue(0, 1));
        assertTrue(plot.getRangeAxis().getLowerBound() < 1);
        assertTrue(((XYBarRenderer) plot.getRenderer()).getBase() < 1);
    }

    @Test
    void leavesUndefinedRatesBlankInCsv() {
        var table = new ProfileTable("patients", "group_patients", "percent_of_group", "small_cell");
        table.add(0, 0, EdaValues.percent(0, 0), true);
        assertEquals(java.util.List.of("0", "0", "", "True"), table.csv().rows().getFirst());
    }
}
