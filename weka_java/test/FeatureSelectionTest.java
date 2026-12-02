package feature_selection;

import java.io.StringReader;
import org.junit.jupiter.api.Test;
import weka.core.Instances;

import static org.junit.jupiter.api.Assertions.*;

class FeatureSelectionTest {
    @Test
    void preservesOriginalValuesAndRejectsIncompatibleHeaders() throws Exception {
        var train = data("first {low,high}", "second {off,on}", """
                low,off,not_readmitted
                high,off,readmitted
                high,on,readmitted
                low,on,not_readmitted
                """);
        var selector = new SymmetricalUncertaintySelector(2);
        selector.fit(train);
        var matched = data("first {low,high}", "second {off,on}", "high,?,readmitted\n");
        var transformed = selector.transform(matched);
        assertEquals("high", transformed.instance(0).stringValue(0));
        assertTrue(transformed.instance(0).isMissing(1));
        assertEquals("readmitted", transformed.instance(0).stringValue(transformed.classIndex()));

        var reorderedColumns = data("second {off,on}", "first {low,high}", "on,high,readmitted\n");
        var reorderedLevels = data("first {high,low}", "second {off,on}", "high,on,readmitted\n");
        assertThrows(IllegalArgumentException.class, () -> selector.transform(reorderedColumns));
        assertThrows(IllegalArgumentException.class, () -> selector.transform(reorderedLevels));
    }

    private static Instances data(String first, String second, String rows) throws Exception {
        var data = new Instances(new StringReader("""
                @relation feature_selection
                @attribute %s
                @attribute %s
                @attribute class {not_readmitted,readmitted}
                @data
                %s
                """.formatted(first, second, rows)));
        data.setClassIndex(2);
        return data;
    }
}
