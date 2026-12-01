package pattern_mining;

import java.io.StringReader;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import pattern_mining.AssociationRuleEvaluation.EvaluatedRule;
import pattern_mining.AssociationRuleEvaluation.Metrics;
import pattern_mining.AssociationRuleEvaluation.ValidationStatus;
import weka.core.Instances;

import static org.junit.jupiter.api.Assertions.*;

class RuleFlagsTest {
    private List<SelectedRules.Entry> configuredRules() throws Exception {
        Path root = Path.of(System.getProperty("basedir", ".")).toAbsolutePath().resolve("..");
        return SelectedRules.load(root.resolve(SelectedRules.CONFIG_PATH));
    }

    @Test
    void flagsUseOnlyAntecedentsAndCountMissingConditionsOnce() throws Exception {
        Instances data = new Instances(new StringReader("""
                @relation test
                @attribute number_inpatient {bin_0,bin_1,bin_2,bin_3}
                @attribute number_emergency {bin_0,bin_1,bin_2,bin_3}
                @attribute time_in_hospital {bin_0,bin_1,bin_2,bin_3}
                @attribute class {not_readmitted,readmitted}
                @data
                bin_1,bin_1,bin_3,not_readmitted
                bin_2,bin_0,bin_0,readmitted
                bin_0,bin_0,bin_0,readmitted
                ?,bin_1,?,not_readmitted
                """));
        data.setClassIndex(3);
        var rules = configuredRules();
        var result = RuleFlags.transform(data, rules);
        var expected = new int[][]{{1, 0, 1, 1, 0}, {0, 1, 0, 0, 0}, {0, 0, 0, 0, 1}, {0, 0, 1, 0, 0}};
        assertArrayEquals(expected, result.values());
        assertArrayEquals(new int[]{1, 1, 0, 1, 1}, result.missingConditionCounts());

        data.instance(0).setClassValue("readmitted");
        data.instance(2).setClassMissing();
        assertArrayEquals(expected, RuleFlags.transform(data, rules).values());
        data.setClassIndex(-1);
        data.deleteAttributeAt(3);
        assertArrayEquals(expected, RuleFlags.transform(data, rules).values());
        data.deleteAttributeAt(0);
        assertThrows(IllegalArgumentException.class, () -> RuleFlags.transform(data, rules));
    }

    @Test
    void selectedRulesRequireAValidationPassForEveryConfiguredEntry() throws Exception {
        var rules = configuredRules();
        var metrics = new Metrics(100, 20, 15, 50);
        var missing = assertThrows(IllegalStateException.class,
                () -> SelectedRules.confirm(rules, List.of()));
        assertTrue(missing.getMessage().contains("rule_01"));
        var failed = new EvaluatedRule(rules.getFirst().rule(), metrics, metrics,
                ValidationStatus.LOW_VALIDATION_COUNT);
        var insufficient = assertThrows(IllegalStateException.class,
                () -> SelectedRules.confirm(rules, List.of(failed)));
        assertTrue(insufficient.getMessage().contains("LOW_VALIDATION_COUNT"));
        var passed = rules.stream()
                .map(rule -> new EvaluatedRule(rule.rule(), metrics, metrics, ValidationStatus.PASS))
                .toList();
        assertEquals(rules, SelectedRules.confirm(rules, passed).stream()
                .map(SelectedRules.Confirmed::entry).toList());
    }
}
