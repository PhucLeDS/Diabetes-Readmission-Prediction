package pattern_mining;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import pattern_mining.AssociationApriori.Condition;
import shared.ReadmissionTarget;
import weka.core.Attribute;
import weka.core.Instances;

/** Creates row-aligned binary flags from antecedents in the discretized predictors. */
public final class RuleFlags {
    private RuleFlags() {}

    public record Result(List<String> columns, int[][] values, int[] missingConditionCounts) {}

    public static Result transform(Instances data, List<SelectedRules.Entry> rules) {
        var index = new Antecedents(data);
        var columns = new ArrayList<String>();
        int[][] flags = new int[data.numInstances()][rules.size()];
        int[] missing = new int[rules.size()];
        for (int column = 0; column < rules.size(); column++) {
            var entry = rules.get(column);
            columns.add(entry.id());
            var match = index.match(entry.rule().antecedent());
            var rows = match.rows();
            for (int row = rows.nextSetBit(0); row >= 0; row = rows.nextSetBit(row + 1)) {
                flags[row][column] = 1;
            }
            missing[column] = match.missingRows();
        }
        return new Result(List.copyOf(columns), flags, missing);
    }

    record Match(BitSet rows, int missingRows) {}
    private record Column(Attribute attribute, BitSet[] values, BitSet missing) {}

    static final class Antecedents {
        private final Instances data;
        private final Map<String, Column> columns = new HashMap<>();

        Antecedents(Instances data) {
            this.data = data;
        }

        Match match(List<Condition> conditions) {
            if (conditions.isEmpty()) {
                throw new IllegalArgumentException("A rule needs at least one condition");
            }
            var matched = new BitSet(data.numInstances());
            matched.set(0, data.numInstances());
            var missing = new BitSet(data.numInstances());
            for (Condition condition : conditions) {
                Column column = columns.computeIfAbsent(condition.attribute(), this::indexColumn);
                int value = column.attribute().indexOfValue(condition.value());
                if (value < 0) {
                    throw new IllegalArgumentException("Unknown rule condition: " + condition);
                }
                matched.and(column.values()[value]);
                missing.or(column.missing());
            }
            return new Match(matched, missing.cardinality());
        }

        private Column indexColumn(String name) {
            Attribute attribute = data.attribute(name);
            if (attribute == null || !attribute.isNominal() || attribute.index() == data.classIndex()
                    || ReadmissionTarget.COLUMN.equals(name)) {
                throw new IllegalArgumentException("Expected nominal predictor for rule condition: " + name);
            }
            BitSet[] values = indexValues(data, attribute);
            var missing = new BitSet(data.numInstances());
            missing.set(0, data.numInstances());
            for (BitSet matching : values) {
                missing.andNot(matching);
            }
            return new Column(attribute, values, missing);
        }
    }

    static BitSet[] indexValues(Instances data, Attribute attribute) {
        var values = new BitSet[attribute.numValues()];
        for (int i = 0; i < values.length; i++) {
            values[i] = new BitSet(data.numInstances());
        }
        for (int row = 0; row < data.numInstances(); row++) {
            var instance = data.instance(row);
            if (!instance.isMissing(attribute)) {
                values[(int) instance.value(attribute)].set(row);
            }
        }
        return values;
    }
}
