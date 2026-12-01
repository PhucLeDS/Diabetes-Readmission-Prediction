package discretization;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import weka.core.Attribute;
import weka.core.DenseInstance;
import weka.core.Instances;

import static org.junit.jupiter.api.Assertions.*;

class MixedDiscretizerTest {
    @Test
    void transformsFixedBinBoundariesAndKeepsMissingValuesAndOrder() {
        var attributes = new ArrayList<Attribute>();
        MixedDiscretizer.config().keySet().forEach(name -> attributes.add(new Attribute(name)));
        attributes.add(new Attribute("class", List.of("not_readmitted", "readmitted")));
        var train = new Instances("mining", attributes, 4);
        train.setClassIndex(train.numAttributes() - 1);
        int stay = train.attribute("time_in_hospital").index();
        double[] stays = {2.49, 2.5, 5.5, 9.5};
        for (int row = 0; row < stays.length; row++) {
            double[] values = new double[train.numAttributes()];
            values[stay] = stays[row];
            values[train.classIndex()] = row % 2;
            train.add(new DenseInstance(1, values));
        }
        var discretizer = new MixedDiscretizer().fit(train);
        var validation = new Instances(train);
        validation.instance(1).setMissing(stay);
        var result = discretizer.transform(validation);
        assertEquals("bin_0", result.instance(0).stringValue(stay));
        assertTrue(result.instance(1).isMissing(stay));
        assertEquals("bin_2", result.instance(2).stringValue(stay));
        assertEquals("bin_3", result.instance(3).stringValue(stay));
        assertEquals("bin_1", discretizer.transform(train).instance(1).stringValue(stay));
        for (int row = 0; row < stays.length; row++) {
            assertEquals(validation.instance(row).classValue(), result.instance(row).classValue());
        }
    }
}
