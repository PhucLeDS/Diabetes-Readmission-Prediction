package shared;

import analysis.AnalysisExport;
import benchmarking.EvaluationRelease;
import discretization.DiscretizationHandoff;
import data_mining.MiningEvidence;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import eda.EdaExport;
import pattern_mining.AssociationSettings;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static shared.StaticReport.escape;

/** Publishes the project report using the established phase exports. */
public final class ProjectReport {
    private static final List<String> FINAL_SPLITS =
            List.of("train", "validation", "test", "train_validation", "test_for_train_validation");
    private static final List<String> RULE_FLAGS = List.of("rule_01", "rule_02", "rule_03", "rule_04", "rule_05");

    private final Path root;
    private final Path output;

    private ProjectReport(Path root, Path output) {
        this.root = root;
        this.output = output;
    }

    public static void main(String[] args) throws IOException {
        Path root = Path.of("").toAbsolutePath().normalize();
        Path output = root.resolve("outputs");
        boolean overwrite = false;
        for (int index = 0; index < args.length; index++) {
            if ("--overwrite".equals(args[index])) {
                overwrite = true;
            } else if ("--output-dir".equals(args[index]) && index + 1 < args.length
                    && !args[index + 1].startsWith("--")) {
                output = Path.of(args[++index]).toAbsolutePath().normalize();
            } else {
                throw new IllegalArgumentException("Usage: ProjectReport [--output-dir <directory>] [--overwrite]");
            }
        }
        new ProjectReport(root, output).publish(overwrite);
        System.out.println("Open the project report: " + output.resolve("index.html"));
    }

    private void publish(boolean overwrite) throws IOException {
        if (!output.getRoot().equals(root.getRoot())) {
            throw new IOException("The offline report must be on the same filesystem root as the repository.");
        }
        var inputs = new InputFiles(root);
        Path discretized = root.resolve("data/weka/discretized");
        var discretization = DiscretizationHandoff.loadTables(discretized, source("data_mining"), inputs);
        String cutPointsPath = "data_mining/" + DiscretizationHandoff.CUT_POINTS;
        String ratesPath = "data_mining/" + DiscretizationHandoff.RATES;
        var cuts = CsvTable.parse(InputFiles.text(discretization.get(DiscretizationHandoff.CUT_POINTS)), cutPointsPath);
        var rates = CsvTable.parse(InputFiles.text(discretization.get(DiscretizationHandoff.RATES)), ratesPath);
        var mining = new LinkedHashMap<String, CsvTable>();
        for (var evidence : MiningEvidence.values()) {
            mining.putAll(evidence.read(source("data_mining"), inputs));
        }
        var evaluation = EvaluationRelease.verify(root);
        var cohort = CohortLoader.load(root);
        var navigation = new LinkedHashMap<String, String>();
        var sections = new LinkedHashMap<String, String>();
        JsonObject preparation = readJson("preparation/preparation_manifest.json");
        JsonObject model = evaluation.modelSelection();
        JsonObject datasets = evaluation.finalDataset();

        navigation.put("overview", "Overview");
        sections.put("overview", overview(preparation, model, evaluation.testResults()));

        navigation.put("preparation", "Preparation");
        sections.put("preparation", heading("Preparation", "Source encounters and the full prepared cohort")
                + preparation(preparation) + sources("preparation", "preparation_manifest.json", "cleaning_audit.csv",
                "cohort_audit.csv", "feature_audit.csv", "arff_export_audit.json", "split_manifest.csv"));

        navigation.put("eda", "EDA");
        navigation.put("analysis", "Analysis");

        navigation.put("discretization", "Discretization");
        sections.put("discretization", heading("Discretization", "Fit on Train · Applied to Train and Validation")
                + discretizationFinding(cuts, rates)
                + table("Cut points by feature", cutPointsPath, cuts)
                + "<p class=\"sources\">" + link(discretized.resolve(DiscretizationHandoff.MANIFEST),
                        "Verified split handoff") + "</p>"
                + sources("data_mining", "discretization_bin_summary.csv", "discretization_split_audit.csv",
                "readmission_rates_by_bin.csv"));

        navigation.put("pattern-mining", "Pattern Mining");
        sections.put("pattern-mining", heading("Pattern Mining", "Mined on Train · Confirmed on Validation")
                + patternFinding(mining)
                + table("Five selected rules", "data_mining/selected_rules.csv", mining.get("selected_rules.csv"), "rule_id", "antecedent_display",
                "consequent", "validation_status", "train_antecedent_count", "train_joint_count",
                "train_support", "train_confidence", "train_lift", "validation_antecedent_count",
                "validation_joint_count", "validation_support", "validation_confidence", "validation_lift")
                + sources("data_mining", "association_part1_rules.csv", "association_part2_comparisons.csv",
                "association_part3_subgroups.csv", "association_part3_subgroups_groups.csv", "rule_flag_counts.csv",
                MiningEvidence.RULES.manifestName(), MiningEvidence.EXTENSIONS.manifestName(),
                MiningEvidence.SUBGROUPS.manifestName()));

        navigation.put("clustering", "Clustering");
        sections.put("clustering", heading("Clustering", "Five clusters · Separate fits on Train and Train + Validation")
                + clusteringFinding(datasets, mining.get("cluster_profiles.csv"))
                + table("K-means initialization results by fit scope", "data_mining/clustering_fit.csv", mining.get("clustering_fit.csv"))
                + table("Cluster profiles by fit scope and scored split", "data_mining/cluster_profiles.csv", mining.get("cluster_profiles.csv"))
                + sources("data_mining", "final_dataset_manifest.json", MiningEvidence.CLUSTERING.manifestName()));

        navigation.put("feature-selection", "Feature Selection");
        sections.put("feature-selection", heading("Feature Selection", "Ranking fitted on Train")
                + featureSelectionFinding(mining.get("feature_selection_ranking.csv"))
                + table("Symmetrical uncertainty ranking", "data_mining/feature_selection_ranking.csv",
                        mining.get("feature_selection_ranking.csv"))
                + sources("data_mining", MiningEvidence.FEATURE_SELECTION.manifestName()));

        navigation.put("final-dataset", "Final Dataset");
        sections.put("final-dataset", heading("Final Dataset", "Any Readmission · 38 predictors and class")
                + "<p>The 32 prepared predictors are followed by five numeric rule flags and a nominal cluster ID. "
                + "Each flag is 1 when the row matches the rule conditions, and 0 otherwise. "
                + "Choose the evaluation file that matches the training file and its fitted transformations.</p>"
                + datasetLinks(datasets)
                + table("Rule flag counts by export", datasetFlagCounts(datasets))
                + sources("data_mining", "final_dataset_manifest.json", "readmission_development_manifest.json"));

        navigation.put("model-training", "Model Training");
        sections.put("model-training", heading("Model Training", "Validation for selection · Final Test after refit")
                + modelSelection(model) + modelFinding(evaluation)
                + table("Validation comparison", "model_training/validation_results.csv", evaluation.validationResults(), "model", "parameters",
                "rows", "threshold", "pr_auc", "roc_auc", "precision", "recall", "f1", "accuracy", "selected")
                + table("Final Test results", "model_training/test_results.csv", evaluation.testResults())
                + table("Final Test confusion matrix", "model_training/test_confusion_matrix.csv", evaluation.confusionMatrix())
                + sources("model_training", "model_selection.json", "model_evaluation_manifest.json"));

        sections.put("eda", EdaExport.exportSection(cohort, output, overwrite) + cohortLinks("eda"));
        sections.put("analysis", AnalysisExport.exportSection(root, cohort, output, overwrite) + cohortLinks("analysis"));
        inputs.verifyUnchanged();
        String html = StaticReport.document(navigation, sections);
        ArtifactBundle.write(output, Map.of(Path.of("index.html"), html.getBytes(StandardCharsets.UTF_8),
                Path.of("report.css"), StaticReport.stylesheet()), overwrite);
    }

    private String overview(JsonObject preparation, JsonObject model, CsvTable test) {
        var cohort = preparation.getAsJsonObject("cohort").getAsJsonArray("flow").get(2).getAsJsonObject();
        int patients = cohort.get("patients").getAsInt();
        int readmitted = cohort.get("<30").getAsInt() + cohort.get(">30").getAsInt();
        double testPrAuc = Double.parseDouble(test.rows().getFirst().get(test.column("pr_auc")));
        return String.format(Locale.US, """
                <header class="hero">
                  <h1>Any Readmission</h1>
                  <p>Diabetes 130-US Hospitals · One representative encounter per patient</p>
                  <dl class="metrics">
                    <div><dt>Prepared cohort</dt><dd>%s <small>Patients in the full cohort</small></dd></div>
                    <div><dt>Recorded readmission</dt><dd>%s <small>%s patients in the full cohort</small></dd></div>
                    <div><dt>Final predictors</dt><dd>38 <small>32 prepared predictors, five rules, one cluster</small></dd></div>
                    <div><dt>Final Test PR-AUC</dt><dd>%.4f <small>%s</small></dd></div>
                  </dl>
                </header>
                <p>Use the section menu to review source audits, descriptive evidence, fitted features and model evaluation.</p>
                """, number(patients), String.format(Locale.US, "%.2f%%", 100.0 * readmitted / patients),
                number(readmitted), testPrAuc, escape(model.get("model").getAsString()));
    }

    private String preparation(JsonObject manifest) {
        var rows = new StringBuilder();
        for (var element : manifest.getAsJsonObject("cohort").getAsJsonArray("flow")) {
            var stage = element.getAsJsonObject();
            rows.append("<tr><th scope=\"row\">%s</th><td>%s</td><td>%s</td><td>%s</td></tr>".formatted(
                    escape(stage.get("stage").getAsString()), number(stage.get("encounters").getAsInt()),
                    number(stage.get("patients").getAsInt()), number(stage.get("removed").getAsInt())));
        }
        return """
                <div class="table-wrap"><table><caption>Cohort flow</caption>
                <thead><tr><th scope="col">Stage</th><th scope="col">Encounters</th><th scope="col">Patients</th>
                <th scope="col">Encounters removed</th></tr></thead><tbody>%s</tbody></table></div>
                """.formatted(rows);
    }

    private String modelSelection(JsonObject model) {
        return """
                <p id="model-selection-summary">Validation PR-AUC selected <strong>%s</strong>. Validation accuracy selected threshold <strong>%s</strong>.
                The final classifier was refit on Train + Validation.</p>
                """.formatted(escape(model.get("model").getAsString()), escape(model.get("threshold").getAsString()));
    }

    private String datasetLinks(JsonObject manifest) throws IOException {
        var rows = new StringBuilder();
        var splits = manifest.getAsJsonObject("splits");
        for (String name : FINAL_SPLITS) {
            var split = splits.getAsJsonObject(name);
            String csv = split.getAsJsonObject("csv").get("path").getAsString();
            String arff = split.getAsJsonObject("arff").get("path").getAsString();
            rows.append("<tr><th scope=\"row\"><code>%s</code></th><td>%s</td><td><code>%s</code></td><td>%s · %s</td></tr>"
                    .formatted(name, number(split.get("rows").getAsInt()),
                            escape(split.get("fit_scope").getAsString()),
                            link(root.resolve(csv), "CSV"), link(root.resolve(arff), "ARFF")));
        }
        return """
                <div class="table-wrap"><table><caption>Matching training and evaluation files</caption>
                <thead><tr><th scope="col">File</th><th scope="col">Rows</th><th scope="col">Training file</th>
                <th scope="col">Formats</th></tr></thead><tbody>%s</tbody></table></div>
                """.formatted(rows);
    }

    private static CsvTable datasetFlagCounts(JsonObject manifest) {
        var splits = manifest.getAsJsonObject("splits");
        var headers = new ArrayList<>(List.of("file", "training_file"));
        headers.addAll(RULE_FLAGS);
        var rows = FINAL_SPLITS.stream().map(name -> {
            var split = splits.getAsJsonObject(name);
            var counts = split.getAsJsonObject("flag_1_counts");
            var row = new ArrayList<>(List.of(name, split.get("fit_scope").getAsString()));
            RULE_FLAGS.forEach(flag -> row.add(number(counts.get(flag).getAsInt())));
            return List.copyOf(row);
        }).toList();
        return new CsvTable(headers, rows);
    }

    private String cohortLinks(String phase) throws IOException {
        String name = phase + "_manifest.json";
        Path python = output.resolve(phase).resolve("python").resolve(name);
        return "<p class=\"sources\">" + link(output.resolve(phase).resolve("java").resolve(name), "Java export manifest")
                + (Files.isRegularFile(python) ? " · " + link(python, "Python export manifest") : "") + "</p>";
    }

    private static String discretizationFinding(CsvTable cuts, CsvTable rates) {
        var diagnoses = TableRows.of(cuts).stream().filter(row -> row.matches("feature", "number_diagnoses"))
                .findFirst().orElseThrow();
        var inpatient = TableRows.of(rates).stream().filter(row -> row.matches("feature", "number_inpatient")
                && row.matches("bin_id", "bin_3") && row.matches("split", "Validation")).findFirst().orElseThrow();
        return """
                <p>The greedy split for diagnosis counts produced %s bins with an upper limit of %s.
                It stops when no remaining split meets the Train frequency and gain criteria and uses only predictor counts.
                Bin intervals include the lower boundary and exclude the upper boundary.\n                The baseline rate uses rows with an observed bin and class in that split.</p>
                <p id="validation-bin-readmission">On Validation, %s of %s patients with at least three recorded prior inpatient visits had a recorded
                readmission (%s).</p>
                """.formatted(number(diagnoses.count("actual_bins")), number(diagnoses.count("requested_bins")),
                number(inpatient.count("positive_count")), number(inpatient.count("count")),
                String.format(Locale.US, "%.2f%%", inpatient.number("positive_rate_pct")));
    }

    private String patternFinding(Map<String, CsvTable> mining) {
        var defaults = AssociationSettings.fromArgs(new String[0]);
        var selected = TableRows.of(mining.get("selected_rules.csv"));
        var rule = selected.stream().filter(row -> row.matches("rule_id", "rule_04")).findFirst().orElseThrow();
        var expansions = TableRows.of(mining.get("association_part2_comparisons.csv"));
        long passed = expansions.stream().filter(row -> row.matches("validation_status", "PASS")).count();
        String bestGain = expansions.stream().mapToDouble(row -> row.number("gain_pp")).filter(Double::isFinite)
                .max().stream().mapToObj(gain -> String.format(Locale.US, "%.2f points", gain)).findFirst()
                .orElse("unavailable");
        var subgroups = TableRows.of(mining.get("association_part3_subgroups.csv"));
        long lowCount = subgroups.stream().filter(row -> row.matches("validation_status", "LOW_VALIDATION_COUNT")).count();
        return String.format(Locale.US, """
                <p>The default Train criteria require at least %s support and a confidence at least %.0f percentage
                points above the consequent's baseline. Validation requires at least %d antecedent matches
                and a confidence above the corresponding Validation baseline.\n                Support divides joint matches by all rows. Confidence divides joint matches by antecedent matches.\n                Lift divides confidence by the consequent's baseline rate in that split.</p>
                <p>On Validation, rule_04 matched %s patients, including %s with a recorded readmission.
                Its confidence was %.2f%%, %.2f percentage points above the Validation baseline.</p>
                <p>%s of %s expanded rules passed. The largest Validation gain over the stronger parent
                was %s against a 5-point requirement. In the diagnosis groups, %s of %s comparisons
                had too few Validation antecedent matches.</p>
                """, percent(defaults.minimumSupport()), defaults.minimumRiskDifferencePp(), defaults.minimumValidationCount(),
                number(rule.count("validation_antecedent_count")), number(rule.count("validation_joint_count")),
                100 * rule.number("validation_confidence"), rule.number("validation_risk_difference_pp"),
                number((int) passed), number(expansions.size()), bestGain, number((int) lowCount), number(subgroups.size()));
    }

    private String clusteringFinding(JsonObject datasets, CsvTable clusterProfiles) {
        var fits = datasets.getAsJsonObject("fits");
        var fit = fits.getAsJsonObject("train");
        var refit = fits.getAsJsonObject("train_validation");
        var profiles = TableRows.of(clusterProfiles).stream()
                .filter(row -> row.matches("fit_split", "train") && row.matches("split", "train")).toList();
        var outpatient = profiles.stream().max(Comparator.comparingDouble(
                row -> row.number("mean_number_outpatient"))).orElseThrow();
        var longStay = profiles.stream().max(Comparator.comparingDouble(
                row -> row.number("mean_time_in_hospital"))).orElseThrow();
        return String.format(Locale.US, """
                <p>The Train fit selected seed %d (SSE %,.2f). It assigned the Train and Validation groups shown below.
                The Train + Validation refit selected seed %d (SSE %,.2f) and assigned Final Test.
                The Final Dataset manifest records both fits and the cluster counts for each scored split.
                A cluster ID describes the centroids from its own fit.</p>
                <p>In Train, %s had the highest mean number of prior outpatient visits (%.2f, %s patients).
                Cluster %s had the longest mean stay (%.2f days) and averaged %.2f recorded medications
                across %s patients.</p>
                """, fit.get("cluster_seed_selected").getAsInt(), selectedSse(fit),
                refit.get("cluster_seed_selected").getAsInt(), selectedSse(refit),
                escape(outpatient.text("cluster")), outpatient.number("mean_number_outpatient"), number(outpatient.count("rows")),
                escape(longStay.text("cluster")), longStay.number("mean_time_in_hospital"),
                longStay.number("mean_num_medications"), number(longStay.count("rows")));
    }

    private static double selectedSse(JsonObject fit) {
        int seed = fit.get("cluster_seed_selected").getAsInt();
        for (var element : fit.getAsJsonArray("clustering_runs")) {
            var run = element.getAsJsonObject();
            if (run.get("seed").getAsInt() == seed) {
                return run.get("squaredError").getAsDouble();
            }
        }
        throw new IllegalArgumentException("Missing result for selected clustering seed " + seed);
    }

    private String featureSelectionFinding(CsvTable scores) {
        var ranking = TableRows.of(scores);
        var selected = ranking.stream().filter(row -> Boolean.parseBoolean(row.text("selected"))).toList();
        var cutoff = selected.getLast();
        var next = ranking.get(selected.size());
        double gap = cutoff.number("symmetrical_uncertainty") - next.number("symmetrical_uncertainty");
        return String.format(Locale.US, """
                <p>Symmetrical uncertainty ranks the original predictors on Train. Binning numeric values and imputing
                missing categorical values support the scoring step. Applying a selection would retain the original column
                values. The top %d show an exploratory ranking. Rank %d (%s) exceeds rank %d (%s) by %.6f.
                The final dataset uses all %d prepared predictors.</p>
                """, selected.size(), cutoff.count("rank"), escape(cutoff.text("predictor")),
                next.count("rank"), escape(next.text("predictor")), gap, ranking.size());
    }

    private static String modelFinding(EvaluationRelease.Verified evaluation) {
        var manifest = evaluation.manifest();
        var result = TableRows.of(evaluation.testResults()).getFirst();
        var matrix = TableRows.of(evaluation.confusionMatrix());
        int alerts = matrix.stream().filter(row -> row.matches("predicted_class", ReadmissionTarget.POSITIVE))
                .mapToInt(row -> row.count("rows")).sum();
        int falsePositives = matrix.stream().filter(row -> row.matches("actual_class", ReadmissionTarget.NEGATIVE)
                        && row.matches("predicted_class", ReadmissionTarget.POSITIVE)).findFirst().orElseThrow().count("rows");
        int rows = result.count("rows");
        int negatives = rows - result.count("positive_rows");
        return String.format(Locale.US, """
                <p id="final-test-summary">Final Test PR-AUC was %.4f, with a recorded readmission prevalence of %s.
                At the locked threshold, %s of %s patients (%s) were flagged, including %s false positives.
                Recall was %s and specificity was %s.</p>
                <p data-validation-confirmed-rules="%s" data-full-cohort-included-test="%s">Validation helped confirm the
                five pattern rules. Full-cohort EDA and Analysis included patients assigned to Test.</p>
                """, result.number("pr_auc"), percent(result.number("base_rate")), number(alerts), number(rows),
                percent((double) alerts / rows), number(falsePositives), percent(result.number("recall")),
                percent((double) (negatives - falsePositives) / negatives),
                manifest.get("validation_also_confirmed_rules").getAsBoolean(),
                manifest.get("full_cohort_eda_analysis_included_test").getAsBoolean());
    }

    private static String percent(double fraction) {
        return String.format(Locale.US, "%.2f%%", fraction * 100);
    }

    private String sources(String phase, String... names) throws IOException {
        var html = new StringBuilder("<details class=\"block\"><summary>Supporting files</summary><ul class=\"tables\">");
        for (String name : names) {
            html.append("<li>").append(link(source(phase + "/" + name), name)).append("</li>");
        }
        return html.append("</ul></details>").toString();
    }

    private String table(String caption, String path, CsvTable table, String... columns) throws IOException {
        return table(caption, table, columns) + "<p class=\"sources\">"
                + link(source(path), "Download source CSV") + "</p>";
    }

    private static String table(String caption, CsvTable table, String... columns) {
        var headers = columns.length == 0 ? table.columns() : List.of(columns);
        var indices = headers.stream().map(table::column).toList();
        var html = new StringBuilder("<div class=\"table-wrap\"><table><caption>")
                .append(escape(caption)).append("</caption><thead><tr>");
        headers.forEach(header -> html.append("<th scope=\"col\">").append(escape(header.replace('_', ' '))).append("</th>"));
        html.append("</tr></thead><tbody>");
        for (var row : table.rows()) {
            html.append("<tr>");
            for (int index : indices) {
                html.append("<td>").append(escape(row.get(index))).append("</td>");
            }
            html.append("</tr>");
        }
        return html.append("</tbody></table></div>").toString();
    }

    private JsonObject readJson(String path) throws IOException {
        return JsonParser.parseString(Files.readString(source(path))).getAsJsonObject();
    }

    private Path source(String path) {
        return root.resolve("outputs").resolve(path);
    }

    private String link(Path path, String label) throws IOException {
        if (!Files.isRegularFile(path)) {
            throw new IOException("Missing report input: " + path);
        }
        String relative = StaticReport.relative(output.relativize(path));
        return "<a href=\"%s\">%s</a>".formatted(escape(relative), escape(label));
    }

    private static String heading(String title, String scope) {
        return "<header class=\"section-heading\"><h1>%s</h1><p>%s</p></header>".formatted(escape(title), escape(scope));
    }

    private static String number(int value) {
        return String.format(Locale.US, "%,d", value);
    }
}
