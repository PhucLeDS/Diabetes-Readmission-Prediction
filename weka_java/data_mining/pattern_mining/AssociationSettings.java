package pattern_mining;

import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

public record AssociationSettings(
        Path inputDirectory,
        Path binMappingCsv,
        Path outputCsv,
        double minimumSupport,
        double minimumRiskDifferencePp,
        int minimumValidationCount,
        int maximumAntecedentSize,
        int topRulesPerGroup,
        boolean overwrite
) {
    public static final List<String> FEATURES = List.of(
            "number_inpatient",
            "number_emergency",
            "number_outpatient",
            "time_in_hospital"
    );

    private static final Path TABLE_DIRECTORY =
            Path.of("outputs", "data_mining");
    static final Path DEFAULT_BIN_MAPPING = TABLE_DIRECTORY.resolve("discretization_bin_summary.csv");

    public AssociationSettings {
        Objects.requireNonNull(inputDirectory, "inputDirectory");
        Objects.requireNonNull(binMappingCsv, "binMappingCsv");
        Objects.requireNonNull(outputCsv, "outputCsv");

        if (!(minimumSupport > 0.0 && minimumSupport <= 1.0)) {
            throw new IllegalArgumentException(
                    "Minimum support must be between 0 (exclusive) and 1 (inclusive). "
                    + "Use 0.01 for 1%.");
        }
        if (!(minimumRiskDifferencePp > 0.0 && minimumRiskDifferencePp <= 100.0)) {
            throw new IllegalArgumentException(
                    "Minimum risk difference must be in (0, 100] percentage points.");
        }
        if (minimumValidationCount < 1) {
            throw new IllegalArgumentException(
                    "Minimum validation count must be at least 1.");
        }
        if (maximumAntecedentSize < 1 || maximumAntecedentSize > 2) {
            throw new IllegalArgumentException(
                    "Part 1 supports a maximum antecedent size of 1 or 2.");
        }
        if (topRulesPerGroup < 1) {
            throw new IllegalArgumentException(
                    "Top rules per group must be at least 1.");
        }
        if (!outputCsv.toString().toLowerCase(Locale.ROOT).endsWith(".csv")) {
            throw new IllegalArgumentException("Output path must end in .csv.");
        }
        if (outputCsv.toAbsolutePath().normalize()
                .equals(binMappingCsv.toAbsolutePath().normalize())) {
            throw new IllegalArgumentException(
                    "Output CSV and bin mapping CSV must be different files.");
        }
    }

    public AssociationSettings(Path inputDirectory, Path binMappingCsv, Path outputCsv, double minimumSupport,
                               double minimumRiskDifferencePp, int minimumValidationCount, int maximumAntecedentSize,
                               int topRulesPerGroup) {
        this(inputDirectory, binMappingCsv, outputCsv, minimumSupport, minimumRiskDifferencePp, minimumValidationCount,
                maximumAntecedentSize, topRulesPerGroup, false);
    }

    public static AssociationSettings fromArgs(String[] args) {
        Path inputDirectory = AssociationDataset.DEFAULT_DIRECTORY;
        Path binMappingCsv = DEFAULT_BIN_MAPPING;
        Path outputCsv = TABLE_DIRECTORY.resolve("association_part1_rules.csv");

        double minimumSupport = 0.01;
        double minimumRiskDifferencePp = 5.0;
        int minimumValidationCount = 50;
        int maximumAntecedentSize = 2;
        int topRulesPerGroup = 5;

        boolean overwrite = false;
        for (String arg : args) {
            if ("--overwrite".equals(arg)) {
                overwrite = true;
                continue;
            }
            int separator = arg.indexOf('=');
            if (!arg.startsWith("--") || separator <= 2) {
                throw new IllegalArgumentException("Expected --name=value: " + arg);
            }

            String option = arg.substring(0, separator);
            String value = arg.substring(separator + 1);
            if (value.isBlank()) {
                throw new IllegalArgumentException("Missing value for " + option);
            }

            try {
                switch (option) {
                    case "--input-dir" -> inputDirectory = Path.of(value);
                    case "--bin-mapping" -> binMappingCsv = Path.of(value);
                    case "--output" -> outputCsv = Path.of(value);
                    case "--minimum-support" -> minimumSupport = Double.parseDouble(value);
                    case "--minimum-risk-difference-pp" ->
                            minimumRiskDifferencePp = Double.parseDouble(value);
                    case "--minimum-validation-count" ->
                            minimumValidationCount = Integer.parseInt(value);
                    case "--maximum-antecedent-size" ->
                            maximumAntecedentSize = Integer.parseInt(value);
                    case "--top-rules" -> topRulesPerGroup = Integer.parseInt(value);
                    default -> throw new IllegalArgumentException("Unknown option: " + option);
                }
            } catch (NumberFormatException ex) {
                throw new IllegalArgumentException(
                        "Invalid numeric value for " + option + ": " + value, ex);
            }
        }

        return new AssociationSettings(
                inputDirectory,
                binMappingCsv,
                outputCsv,
                minimumSupport,
                minimumRiskDifferencePp,
                minimumValidationCount,
                maximumAntecedentSize,
                topRulesPerGroup,
                overwrite
        );
    }

    public static void main(String[] args) {
        AssociationSettings settings = fromArgs(args);
        System.out.println("Part 1 features: " + FEATURES);
        System.out.println(settings);
    }
}