package readmission.shared;

import com.google.gson.JsonObject;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import weka.core.Instances;

/** Verified inputs for descriptive work on the full prepared cohort. */
public final class PreparedCohort {
    private final Instances instances;
    private final CsvTable prepared;
    private final CsvTable cleaned;
    private final CsvTable eligible;
    private final CsvTable source;
    private final CsvTable featureAudit;
    private final CsvTable cohortAudit;
    private final Map<String, Map<String, String>> descriptions;
    private final Map<String, String> targetMapping;
    private final JsonObject preparationConfig;
    private final JsonObject analysisConfig;
    private final JsonObject preparationManifest;
    private final InputFiles inputs;

    PreparedCohort(Instances instances, CsvTable prepared, CsvTable cleaned, CsvTable eligible, CsvTable source,
                   CsvTable featureAudit, CsvTable cohortAudit, Map<String, Map<String, String>> descriptions,
                   Map<String, String> targetMapping, JsonObject preparationConfig, JsonObject analysisConfig,
                   JsonObject preparationManifest, InputFiles inputs) {
        this.instances = instances;
        this.prepared = prepared;
        this.cleaned = cleaned;
        this.eligible = eligible;
        this.source = source;
        this.featureAudit = featureAudit;
        this.cohortAudit = cohortAudit;
        this.descriptions = descriptions;
        this.targetMapping = targetMapping;
        this.preparationConfig = preparationConfig;
        this.analysisConfig = analysisConfig;
        this.preparationManifest = preparationManifest;
        this.inputs = inputs;
    }

    public Instances instances() { return instances; }

    public CsvTable prepared() { return prepared; }

    public CsvTable cleaned() { return cleaned; }

    public CsvTable eligible() { return eligible; }

    public CsvTable source() { return source; }

    public CsvTable featureAudit() { return featureAudit; }

    public CsvTable cohortAudit() { return cohortAudit; }

    public Map<String, Map<String, String>> descriptions() { return descriptions; }

    public Map<String, String> targetMapping() { return targetMapping; }

    public JsonObject preparationConfig() { return preparationConfig.deepCopy(); }

    public JsonObject analysisConfig() { return analysisConfig.deepCopy(); }

    public JsonObject preparationManifest() { return preparationManifest.deepCopy(); }

    public Map<String, String> inputChecksums() { return inputs.checksums(); }

    public void verifyInputsUnchanged() throws IOException {
        inputs.verifyUnchanged();
    }
}
