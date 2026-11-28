package readmission.shared;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import weka.core.Attribute;
import weka.core.DenseInstance;
import weka.core.Instances;
import weka.core.Utils;

/** Builds typed Weka instances without applying CSV type inference. */
final class WekaData {
    private static final Set<String> COUNT_COLUMNS = Set.of(
            "time_in_hospital", "num_lab_procedures", "num_procedures", "num_medications",
            "number_outpatient", "number_emergency", "number_inpatient", "number_diagnoses");

    private WekaData() {}

    static Instances create(CsvTable table, JsonArray schema, JsonObject configuration) {
        var predictors = CohortLoader.strings(configuration.getAsJsonObject("feature_selection")
                .getAsJsonArray("predictors"));
        var expected = new ArrayList<>(List.of(CohortLoader.ENCOUNTER, CohortLoader.PATIENT));
        expected.addAll(predictors);
        expected.add(CohortLoader.TARGET);
        if (predictors.size() != 32 || predictors.contains("class") || !predictors.containsAll(COUNT_COLUMNS)
                || !table.columns().equals(expected) || schema.size() != expected.size()) {
            throw new IllegalArgumentException("Unexpected prepared CSV schema or predictor list.");
        }

        var attributes = new ArrayList<Attribute>(expected.size());
        for (int index = 0; index < expected.size(); index++) {
            String name = expected.get(index);
            boolean identifier = index < 2;
            boolean target = index == expected.size() - 1;
            boolean numeric = COUNT_COLUMNS.contains(name);
            String role = identifier ? "identifier" : target ? "target" : "predictor";
            String type = identifier || target ? role : numeric ? "numeric" : "nominal";
            var column = schema.get(index).getAsJsonObject();
            if (!name.equals(column.get("name").getAsString()) || !role.equals(column.get("role").getAsString())
                    || !type.equals(column.get("logical_type").getAsString())) {
                throw new IllegalArgumentException("Unexpected Preparation role or type for " + name);
            }
            final int field = index;
            if (identifier) {
                attributes.add(new Attribute(name, (List<String>) null));
            } else if (numeric) {
                attributes.add(new Attribute(name));
            } else if (target) {
                attributes.add(new Attribute(name, CohortLoader.TARGET_LABELS));
            } else {
                var values = new TreeSet<String>();
                table.rows().forEach(row -> values.add(row.get(field)));
                values.remove("");
                attributes.add(new Attribute(name, new ArrayList<>(values)));
            }
        }

        var instances = new Instances("full_prepared", attributes, table.rows().size());
        instances.setClassIndex(attributes.size() - 1);
        for (var row : table.rows()) {
            var values = new double[attributes.size()];
            for (int column = 0; column < values.length; column++) {
                Attribute attribute = instances.attribute(column);
                String value = row.get(column);
                if (attribute.isString() && !CohortLoader.isIntegerText(value)) {
                    throw new IllegalArgumentException("Invalid " + attribute.name() + ": " + value);
                }
                if (value.isEmpty() && column != instances.classIndex()) {
                    values[column] = Utils.missingValue();
                } else if (attribute.isString()) {
                    values[column] = attribute.addStringValue(value);
                } else if (attribute.isNumeric()) {
                    values[column] = count(attribute.name(), value);
                } else {
                    values[column] = attribute.indexOfValue(value);
                    if (values[column] < 0) {
                        throw new IllegalArgumentException("Unexpected " + attribute.name() + " value: " + value);
                    }
                }
            }
            instances.add(new DenseInstance(1, values));
        }
        return instances;
    }

    private static double count(String name, String value) {
        if (!CohortLoader.isIntegerText(value)) {
            throw new IllegalArgumentException(name + " must contain nonnegative integers or empty fields: " + value);
        }
        long number = Long.parseLong(value);
        if (number > (1L << 53)) {
            throw new IllegalArgumentException(name + " exceeds the exact integer range of Weka: " + value);
        }
        return number;
    }
}
