package pattern_mining;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import shared.ReadmissionTarget;
import pattern_mining.AssociationApriori.Condition;
import pattern_mining.AssociationApriori.Rule;
import pattern_mining.AssociationRuleEvaluation.EvaluatedRule;
import pattern_mining.AssociationRuleEvaluation.ValidationStatus;

/** The ordered rule definitions used in reports and feature generation. */
public final class SelectedRules {
    public static final Path CONFIG_PATH = Path.of("config", "selected_rules.json");

    public record Entry(String id, Rule rule) {}
    public record Confirmed(Entry entry, EvaluatedRule evaluation) {}

    private SelectedRules() {}

    public static List<Entry> load(Path path) throws IOException {
        try (var reader = Files.newBufferedReader(path)) {
            return load(reader, path.toString());
        }
    }

    public static List<Entry> load(Reader reader, String source) {
        var definitions = JsonParser.parseReader(reader).getAsJsonArray();
        if (definitions.size() != 5) {
            throw new IllegalArgumentException("Expected five selected rules in " + source);
        }
        var entries = new ArrayList<Entry>();
        var antecedents = new HashSet<List<Condition>>();
        for (var definition : definitions) {
            JsonObject object = definition.getAsJsonObject();
            String id = object.get("id").getAsString();
            String consequent = object.get("consequent").getAsString();
            String expected = String.format(Locale.ROOT, "rule_%02d", entries.size() + 1);
            if (!id.equals(expected)) {
                throw new IllegalArgumentException("Expected " + expected + " but got " + id);
            }
            if (!List.of(ReadmissionTarget.POSITIVE, ReadmissionTarget.NEGATIVE).contains(consequent)) {
                throw new IllegalArgumentException("Invalid consequent for " + id + ": " + consequent);
            }
            var conditions = new ArrayList<Condition>();
            var usedAttributes = new HashSet<String>();
            for (var condition : object.getAsJsonArray("antecedent")) {
                JsonObject fields = condition.getAsJsonObject();
                String attribute = fields.get("attribute").getAsString();
                String value = fields.get("bin_id").getAsString();
                if (!AssociationSettings.FEATURES.contains(attribute)
                        || !usedAttributes.add(attribute) || !value.matches("bin_[0-9]+")) {
                    throw new IllegalArgumentException("Invalid condition for " + id + ": " + fields);
                }
                conditions.add(new Condition(attribute, value));
            }
            Rule rule = new Rule(conditions, consequent);
            if (conditions.isEmpty() || conditions.size() > 2 || !antecedents.add(rule.antecedent())) {
                throw new IllegalArgumentException("Invalid or duplicate antecedent for " + id);
            }
            entries.add(new Entry(id, rule));
        }
        return List.copyOf(entries);
    }

    public static List<Confirmed> confirm(List<Entry> selected, List<EvaluatedRule> evaluated) {
        var byRule = new HashMap<Rule, EvaluatedRule>();
        for (var result : evaluated) {
            byRule.put(result.rule(), result);
        }
        var confirmed = new ArrayList<Confirmed>();
        for (Entry entry : selected) {
            EvaluatedRule result = byRule.get(entry.rule());
            if (result == null) {
                throw new IllegalStateException(entry.id() + " was not mined or did not pass Train criteria: " + entry.rule());
            }
            if (result.status() != ValidationStatus.PASS) {
                throw new IllegalStateException(entry.id() + " failed Validation: " + result.status());
            }
            confirmed.add(new Confirmed(entry, result));
        }
        return List.copyOf(confirmed);
    }
}
