package shared;

import analysis.AnalysisExport;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import eda.EdaExport;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static shared.StaticReport.escape;

/** Publishes the project report using the established phase exports. */
public final class ProjectReport {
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
        var cohort = CohortLoader.load(root);
        var navigation = new LinkedHashMap<String, String>();
        var sections = new LinkedHashMap<String, String>();
        JsonObject preparation = readJson("preparation/preparation_manifest.json");
        JsonObject model = readJson("model_training/model_selection.json");
        JsonObject datasets = readJson("data_mining/final_dataset_manifest.json");

        navigation.put("overview", "Overview");
        sections.put("overview", overview(preparation, model));

        navigation.put("preparation", "Preparation");
        sections.put("preparation", heading("Preparation", "Source encounters and the full prepared cohort")
                + preparation(preparation) + sources("preparation", "preparation_manifest.json", "cleaning_audit.csv",
                "cohort_audit.csv", "feature_audit.csv", "arff_export_audit.json", "split_manifest.csv"));

        navigation.put("eda", "EDA");
        navigation.put("analysis", "Analysis");

        navigation.put("discretization", "Discretization");
        sections.put("discretization", heading("Discretization", "Fit on Train · Applied to Train and Validation")
                + table("Cut points by feature", "data_mining/discretization_cut_points.csv")
                + sources("data_mining", "discretization_bin_summary.csv", "discretization_split_audit.csv",
                "readmission_rates_by_bin.csv"));

        navigation.put("pattern-mining", "Pattern Mining");
        sections.put("pattern-mining", heading("Pattern Mining", "Mined on Train · Confirmed on Validation")
                + table("Five selected rules", "data_mining/selected_rules.csv", "rule_id", "antecedent_display",
                "consequent", "validation_status", "train_antecedent_count", "train_joint_count",
                "train_support", "train_confidence", "train_lift", "validation_antecedent_count",
                "validation_joint_count", "validation_support", "validation_confidence", "validation_lift")
                + sources("data_mining", "association_part1_rules.csv", "association_part2_comparisons.csv",
                "association_part3_subgroups.csv", "association_part3_subgroups_groups.csv"));

        navigation.put("clustering", "Clustering");
        sections.put("clustering", heading("Clustering", "Five clusters · Separate fits on Train and Train + Validation")
                + table("K-means initialization and fit results", "data_mining/clustering_fit.csv")
                + table("Cluster sizes and profiles in original units", "data_mining/cluster_profiles.csv"));

        navigation.put("feature-selection", "Feature Selection");
        sections.put("feature-selection", heading("Feature Selection", "Ranking fitted on Train")
                + "<p>Symmetrical uncertainty ranks the original predictors. The final dataset uses all 32.</p>"
                + table("Symmetrical uncertainty ranking", "data_mining/feature_selection_ranking.csv"));

        navigation.put("final-dataset", "Final Dataset");
        sections.put("final-dataset", heading("Final Dataset", "Any Readmission · 38 predictors and class")
                + "<p>The 32 prepared predictors are followed by five numeric rule flags and a nominal cluster ID. "
                + "Each flag is 1 when the row matches the rule conditions, and 0 otherwise. "
                + "Choose the evaluation file that matches the training file and its fitted transformations.</p>"
                + datasetLinks(datasets)
                + table("Rule flag counts by export", "data_mining/rule_flag_counts.csv")
                + sources("data_mining", "final_dataset_manifest.json", "readmission_development_manifest.json"));

        navigation.put("model-training", "Model Training");
        sections.put("model-training", heading("Model Training", "Validation for selection · Final Test after refit")
                + modelSelection(model)
                + table("Validation comparison", "model_training/validation_results.csv", "model", "parameters",
                "rows", "threshold", "pr_auc", "roc_auc", "precision", "recall", "f1", "selected")
                + table("Final Test results", "model_training/test_results.csv")
                + table("Final Test confusion matrix", "model_training/test_confusion_matrix.csv")
                + sources("model_training", "model_selection.json", "model_evaluation_manifest.json"));

        sections.put("eda", EdaExport.exportSection(cohort, output, overwrite) + cohortLinks("eda"));
        sections.put("analysis", AnalysisExport.exportSection(root, cohort, output, overwrite) + cohortLinks("analysis"));
        String html = StaticReport.document(navigation, sections);
        ArtifactBundle.write(output, Map.of(Path.of("index.html"), html.getBytes(StandardCharsets.UTF_8),
                Path.of("report.css"), StaticReport.stylesheet()), overwrite);
    }

    private String overview(JsonObject preparation, JsonObject model) throws IOException {
        var cohort = preparation.getAsJsonObject("cohort").getAsJsonArray("flow").get(2).getAsJsonObject();
        int patients = cohort.get("patients").getAsInt();
        int readmitted = cohort.get("<30").getAsInt() + cohort.get(">30").getAsInt();
        var test = readTable("model_training/test_results.csv");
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
                <p>Validation PR-AUC selected <strong>%s</strong>. Validation F1 selected threshold <strong>%s</strong>.
                The final classifier was refit on Train + Validation.</p>
                """.formatted(escape(model.get("model").getAsString()), escape(model.get("threshold").getAsString()));
    }

    private String datasetLinks(JsonObject manifest) throws IOException {
        var rows = new StringBuilder();
        var splits = manifest.getAsJsonObject("splits");
        for (String name : List.of("train", "validation", "test", "train_validation", "test_for_train_validation")) {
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

    private String cohortLinks(String phase) throws IOException {
        String name = phase + "_manifest.json";
        Path python = output.resolve(phase).resolve("python").resolve(name);
        return "<p class=\"sources\">" + link(output.resolve(phase).resolve("java").resolve(name), "Java export manifest")
                + (Files.isRegularFile(python) ? " · " + link(python, "Python export manifest") : "") + "</p>";
    }

    private String sources(String phase, String... names) throws IOException {
        var html = new StringBuilder("<details class=\"block\"><summary>Supporting files</summary><ul class=\"tables\">");
        for (String name : names) {
            html.append("<li>").append(link(source(phase + "/" + name), name)).append("</li>");
        }
        return html.append("</ul></details>").toString();
    }

    private String table(String caption, String path, String... columns) throws IOException {
        var table = readTable(path);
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
        return html.append("</tbody></table></div><p class=\"sources\">")
                .append(link(source(path), "Download source CSV")).append("</p>").toString();
    }

    private JsonObject readJson(String path) throws IOException {
        return JsonParser.parseString(Files.readString(source(path))).getAsJsonObject();
    }

    private CsvTable readTable(String path) throws IOException {
        return CsvTable.read(source(path));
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
