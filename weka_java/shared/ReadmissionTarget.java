package shared;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The binary Any Readmission target defined in the Preparation configuration. */
public record ReadmissionTarget(Map<String, String> mapping, String positive, List<String> classValues) {
    public static final String CONFIG_PATH = "config/target_mapping.json";
    public static final String POSITIVE = "readmitted";
    public static final String NEGATIVE = "not_readmitted";
    public static final String COLUMN = "class";
    private static final Map<String, String> SOURCE_MAPPING =
            Map.of("NO", NEGATIVE, "<30", POSITIVE, ">30", POSITIVE);

    public ReadmissionTarget {
        mapping = Map.copyOf(mapping);
        classValues = List.copyOf(classValues);
        if (!mapping.equals(SOURCE_MAPPING) || !POSITIVE.equals(positive)
                || !classValues.equals(List.of(NEGATIVE, POSITIVE))) {
            throw new IllegalArgumentException("Target configuration must implement Any Readmission.");
        }
    }

    public static ReadmissionTarget load() throws IOException {
        return parse(Files.readAllBytes(Path.of(CONFIG_PATH)));
    }

    public static ReadmissionTarget parse(byte[] content) throws IOException {
        var config = InputFiles.json(content);
        if (!"any_readmission".equals(config.get("task_definition").getAsString())
                || !POSITIVE.equals(config.get("target_source").getAsString())
                || !COLUMN.equals(config.get("class_column").getAsString())) {
            throw new IllegalArgumentException("Target configuration must implement Any Readmission.");
        }
        var mapping = new HashMap<String, String>();
        config.getAsJsonObject("class_mapping").asMap()
                .forEach((source, value) -> mapping.put(source, value.getAsString()));
        var classes = config.getAsJsonArray("class_values").asList().stream()
                .map(value -> value.getAsString()).toList();
        return new ReadmissionTarget(mapping, config.get("positive_class").getAsString(), classes);
    }
}
