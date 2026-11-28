package readmission.eda;

import java.util.stream.DoubleStream;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ProfileTest {
    @Test
    void usesLinearQuantilesAcrossValidMeasurements() {
        var stats = NumericProfile.Stats.of(DoubleStream.of(12, Double.NaN, 8, 0, 4));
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
    void leavesUndefinedRatesBlankInCsv() {
        var table = new ProfileTable("patients", "group_patients", "percent_of_group", "small_cell");
        table.add(0, 0, EdaValues.percent(0, 0), true);
        assertEquals(java.util.List.of("0", "0", "", "True"), table.csv().rows().getFirst());
    }
}
