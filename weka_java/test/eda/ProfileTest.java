package eda;

import java.util.List;
import java.util.stream.DoubleStream;
import org.jfree.chart.renderer.xy.XYBarRenderer;
import org.jfree.data.xy.XYSeries;
import org.junit.jupiter.api.Test;
import shared.ChartPanels;
import shared.CsvTable;
import shared.TableRows;
import shared.NumericSummary;
import shared.ProfileTable;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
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
    void rejectsUnknownDiagnosisGroupsAndKeepsSpecialLevelsUnmapped() {
        assertTrue(EdaValues.mappedDiagnosisGroup("Diabetes", "diag_1_group"));
        assertFalse(EdaValues.mappedDiagnosisGroup("Missing", "diag_1_group"));
        assertFalse(EdaValues.mappedDiagnosisGroup("Unmapped", "diag_1_group"));
        var error = assertThrows(IllegalArgumentException.class,
                () -> EdaValues.mappedDiagnosisGroup("Unexpected", "diag_1_group"));
        assertTrue(error.getMessage().contains("diag_1_group"));
    }

    @Test
    void distinguishesAbsentAgeBandFromAnEmptyEligibilityGroup() {
        var profile = new CsvTable(List.of("group", "attribute", "value", "encounters", "group_encounters"),
                List.of(List.of("excluded", "age", "[70-80)", "4", "4")));
        assertEquals("0/4 (0.00%)", EdaFindings.ageBandShare(TableRows.of(profile), "excluded", "[80-90)"));
        assertEquals("0/0 (percentage unavailable)", EdaFindings.ageBandShare(TableRows.of(profile), "eligible", "[80-90)"));
    }

    @Test
    void bindsDirectionLeadsByNameAndRequiresSupportingEvidence() {
        var directions = new CsvTable(List.of("direction", "supporting_findings"), List.of(
                List.of("Diagnosis burden and coding coverage", "Diagnosis groups, Diabetes diagnosis group coverage"),
                List.of("Cohort composition and outcome coverage", "Cohort selection, Empty fields"),
                List.of("Prior service use and admission context", "Admission type and source")));
        var rows = TableRows.of(directions);
        assertEquals("Diabetes diagnosis group coverage", EdaReport.directionLead(rows.get(0)));
        assertEquals("Cohort selection", EdaReport.directionLead(rows.get(1)));
        assertThrows(IllegalStateException.class, () -> EdaReport.directionLead(rows.get(2)));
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
