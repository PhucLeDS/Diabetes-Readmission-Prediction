package benchmarking;

import java.io.IOException;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import model.DataLoader;
import model.Trainer;
import model.ValidationLock;
import shared.CsvTable;
import shared.InputFiles;
import shared.ProfileTable;
import weka.classifiers.evaluation.NominalPrediction;
import weka.core.Instance;

/** Summarizes the locked model's Development Validation predictions in aggregate. */
public final class ValidationGroupOutcomes {
    private static final List<String> GROUPS = List.of("model_all", "fixed_history_alert", "zero_prior",
            "lab_neither", "diag_secondary_only", "diag_not_observed", "prior_positive", "diag_primary",
            "lab_a1c_only", "lab_glucose_only", "lab_both", "lab_unknown");
    private static final List<String> DIAGNOSIS_COLUMNS = List.of("diag_1_group", "diag_2_group", "diag_3_group");
    private static final List<String> HISTORY_COLUMNS = List.of(
            "number_inpatient", "number_outpatient", "number_emergency");

    private ValidationGroupOutcomes() {}

    public static CsvTable build(Path root, InputFiles inputs) throws Exception {
        var lock = ValidationLock.verify(inputs);
        var data = DataLoader.loadDevelopment(root);
        if (!data.manifestSha256().equals(lock.developmentSha256())) {
            throw new IOException("Validation data changed since selection was verified.");
        }
        var evaluation = Metrics.predict(Trainer.train(lock.candidate(), data.train()), data.val());
        var scores = Metrics.score(evaluation, data.pos(), lock.threshold());
        if (scores.pr() != lock.modelSelection().get("validation_pr_auc").getAsDouble()
                || scores.f1() != lock.modelSelection().get("validation_f1").getAsDouble()) {
            throw new IOException("Refitted Validation scores differ from the model lock.");
        }

        var groups = new LinkedHashMap<String, Counts>();
        var predictions = evaluation.predictions();
        for (int i = 0; i < data.val().numInstances(); i++) {
            Instance row = data.val().instance(i);
            var prediction = (NominalPrediction) predictions.get(i);
            boolean positive = row.classValue() == data.pos();
            boolean alert = prediction.distribution()[data.pos()] >= lock.threshold();
            boolean prior = hasPriorVisit(row);
            add(groups, "model_all", positive, alert);
            add(groups, "fixed_history_alert", positive, prior);
            add(groups, prior ? "prior_positive" : "zero_prior", positive, alert);
            add(groups, laboratoryGroup(row), positive, alert);
            add(groups, diagnosisGroup(row), positive, alert);
        }

        var table = new ProfileTable("group", "patients", "recorded_readmissions", "alerts",
                "tp", "fp", "fn", "tn", "precision", "recall");
        for (String name : GROUPS) {
            var counts = groups.get(name);
            if (counts != null) {
                counts.addRow(table, name);
            }
        }
        return table.csv();
    }

    private static boolean hasPriorVisit(Instance row) throws IOException {
        boolean prior = false;
        for (String name : HISTORY_COLUMNS) {
            double value = row.value(row.dataset().attribute(name));
            if (!Double.isFinite(value) || value < 0 || value != Math.rint(value)) {
                throw new IOException("Invalid Validation history count: " + name);
            }
            prior |= value > 0;
        }
        return prior;
    }

    private static String laboratoryGroup(Instance row) {
        String a1c = nominal(row, "A1Cresult");
        String glucose = nominal(row, "max_glu_serum");
        boolean hasA1c = List.of("Norm", ">7", ">8").contains(a1c);
        boolean hasGlucose = List.of("Norm", ">200", ">300").contains(glucose);
        if ((!hasA1c && !a1c.equals("None")) || (!hasGlucose && !glucose.equals("None"))) {
            return "lab_unknown";
        }
        if (hasA1c) {
            return hasGlucose ? "lab_both" : "lab_a1c_only";
        }
        return hasGlucose ? "lab_glucose_only" : "lab_neither";
    }

    private static String diagnosisGroup(Instance row) {
        if (nominal(row, DIAGNOSIS_COLUMNS.getFirst()).equals("Diabetes")) {
            return "diag_primary";
        }
        boolean secondary = DIAGNOSIS_COLUMNS.subList(1, DIAGNOSIS_COLUMNS.size()).stream()
                .anyMatch(name -> nominal(row, name).equals("Diabetes"));
        return secondary ? "diag_secondary_only" : "diag_not_observed";
    }

    private static String nominal(Instance row, String name) {
        var attribute = row.dataset().attribute(name);
        return row.isMissing(attribute) ? "" : row.stringValue(attribute);
    }

    private static void add(Map<String, Counts> groups, String group, boolean positive, boolean alert) {
        var counts = groups.computeIfAbsent(group, key -> new Counts());
        if (positive && alert) counts.tp++;
        else if (alert) counts.fp++;
        else if (positive) counts.fn++;
        else counts.tn++;
    }

    private static final class Counts {
        int tp, fp, fn, tn;

        void addRow(ProfileTable table, String group) {
            int positives = tp + fn;
            int alerts = tp + fp;
            table.add(group, positives + fp + tn, positives, alerts, tp, fp, fn, tn,
                    ratio(tp, alerts), ratio(tp, positives));
        }

        private static Double ratio(int numerator, int denominator) {
            return denominator == 0 ? null : (double) numerator / denominator;
        }
    }
}
