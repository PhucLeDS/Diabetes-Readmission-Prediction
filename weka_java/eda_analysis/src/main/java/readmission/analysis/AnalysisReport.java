package readmission.analysis;

import java.io.IOException;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import readmission.shared.ArtifactBundle;
import readmission.shared.CsvTable;
import readmission.shared.StaticReport;

import static readmission.analysis.EvaluationMap.*;
import static readmission.shared.StaticReport.document;
import static readmission.shared.StaticReport.escape;

final class AnalysisReport {
    private record Page(String file, String direction, String introduction, List<String> figures, List<String> tables) {}

    private static final List<Page> PAGES = List.of(
            new Page("cohort.html", "cohort_composition",
                    "Trace selection stages and check how unclear discharge descriptions affect the observed rate.",
                    List.of(), List.of("cohort_stage_composition", "discharge_status_sensitivity")),
            new Page("prior-service.html", "prior_service_use",
                    "Compare rates and case coverage, then see how the contrasts change within admission types.",
                    List.of("prior_visit_summary", "prior_history_by_admission_type", "stay_by_history"),
                    List.of("prior_visit_summary", "prior_inpatient_levels", "prior_visit_combinations",
                            "prior_service_count_outcomes", "prior_history_by_age", "prior_history_by_admission_source",
                            "prior_history_by_admission_type", "stay_by_history", "stay_by_admission_type_and_history",
                            "current_services_by_admission_type_and_history", "history_rule_confusion_matrix", "rule_comparisons")),
            new Page("clinical.html", "clinical_documentation",
                    "Read laboratory coverage by context before comparing result levels and medication documentation.",
                    List.of("lab_recording_by_outcome"), List.of("lab_recording_by_outcome", "lab_recording_by_context",
                            "lab_results_by_outcome", "treatment_by_outcome", "retained_medication_status_outcomes",
                            "medication_count_outcomes", "insulin_metformin_outcomes", "medication_flag_reconciliation")),
            new Page("diagnoses.html", "diagnosis_coding",
                    "Compare diagnosis counts, observed coding positions, and co-occurring groups.",
                    List.of("diabetes_diagnosis_position_outcomes"), List.of("diagnoses_count_by_history",
                            "primary_diagnosis_by_history", "diagnosis_count_outcomes", "diagnosis_position_coverage",
                            "diabetes_diagnosis_position_outcomes", "diagnosis_pair_outcomes")));
    private static final String EVALUATION = "analysis_evaluation_map";

    private final ArtifactBundle bundle;
    private final Map<String, CsvTable> tables;

    private AnalysisReport(ArtifactBundle bundle, Map<String, CsvTable> tables) {
        this.bundle = bundle;
        this.tables = tables;
    }

    static void addTo(ArtifactBundle bundle, AnalysisData data, Map<String, CsvTable> tables,
                      Map<String, AnalysisFigures.Figure> figures) throws IOException {
        var names = new HashSet<String>();
        names.add(EVALUATION);
        var chartNames = new HashSet<String>();
        for (Page page : PAGES) {
            for (String name : page.tables()) {
                if (!names.add(name)) {
                    throw new IllegalStateException("Duplicate Analysis table location: " + name);
                }
            }
            for (String name : page.figures()) {
                if (!chartNames.add(name)) {
                    throw new IllegalStateException("Duplicate Analysis figure location: " + name);
                }
            }
        }
        if (!names.equals(tables.keySet()) || !chartNames.equals(figures.keySet())) {
            throw new IllegalStateException("Every Analysis table and figure must appear in the report.");
        }
        var report = new AnalysisReport(bundle, tables);
        var narrative = new AnalysisNarrative(data, tables);
        var findings = List.of(narrative.cohort(), narrative.service(), narrative.clinical(), narrative.diagnoses());
        bundle.addReportFile("index.html", document("Readmission Analysis", "Overview", report.overview(data), ""));
        for (int index = 0; index < PAGES.size(); index++) {
            Page page = PAGES.get(index);
            String title = report.title(page);
            bundle.addReportFile(page.file(), document(title, "Section " + (index + 1) + " of " + PAGES.size(),
                    report.section(page, findings.get(index), figures), report.navigation(index)));
        }
        StaticReport.addStylesheet(bundle);
    }

    private String overview(AnalysisData data) {
        var baseline = find(rows(tables, "discharge_status_sensitivity"), "discharge_status", "all_patients");
        var html = new StringBuilder("""
                <header class="hero">
                  <h1>Readmission Analysis</h1>
                  <p>Diabetes 130-US Hospitals · Full prepared cohort, including the Test split</p>
                  <dl class="metrics">
                    <div><dt>Patients</dt><dd>%s <small>One representative encounter each</small></dd></div>
                    <div><dt>Recorded readmission</dt><dd>%s</dd></div>
                  </dl>
                </header>
                <h2>Explore the results</h2>
                <ol class="contents">
                """.formatted(integer(data.patients.size()), escape(rate(baseline))));
        for (Page page : PAGES) {
            html.append("<li><a href=\"%s\"><strong>%s</strong><span>%s</span></a></li>"
                    .formatted(page.file(), escape(title(page)), escape(page.introduction())));
        }
        html.append("""
                </ol>
                <section class="block">
                  <h2>How to read the comparisons</h2>
                  <p>Coverage uses all cohort patients. The within-group rate uses patients in the group. The share of recorded
                  readmissions uses all patients with a recorded readmission. Differences in rates use unrounded values within the
                  stated comparison scope. Rule confidence uses confirmed matches, and lift compares confidence with the cohort rate.</p>
                  <p>Outcome comparisons flag groups with fewer than %s patients or fewer than %s in either outcome class.
                  Rates with a zero denominator are undefined and appear as empty CSV fields.</p>
                </section>
                <section class="block">
                  <h2>Use the findings in Weka</h2>
                  <p>Case coverage, missed cases and shifts within subgroups connect the four directions. Develop approaches on Train
                  and recalculate the comparators on the same Validation patients. After locking the approach, refit on Train +
                  Validation and use the matching Test export. Document any influence of this full-cohort analysis on development.</p>
                  <p>The intended prediction point is %s. Field availability at that point remains unverified.
                  The positive class combines source labels &lt;30 and &gt;30. Exact follow-up durations are unavailable.</p>
                  <p>%s · <a href="%s">Export manifest</a></p>
                </section>
                """.formatted(data.minimumPatients, data.minimumPerClass,
                escape(data.configuration.get("prediction_point").getAsString()), csvLink(EVALUATION),
                relative(bundle.tablePath(EVALUATION).resolveSibling("analysis_manifest.json"))));
        return html.toString();
    }

    private String section(Page page, List<AnalysisNarrative.Finding> findings,
                           Map<String, AnalysisFigures.Figure> figures) {
        var html = new StringBuilder("<header class=\"section-heading\"><h1>%s</h1><p>%s</p></header>"
                .formatted(escape(title(page)), escape(page.introduction())));
        var inserted = new HashSet<String>();
        for (var finding : findings) {
            html.append("<section class=\"block\"><h2>%s</h2><p>%s</p><p class=\"sources\">%s</p>"
                    .formatted(escape(finding.title()), escape(finding.text()),
                            String.join(" · ", finding.sources().stream().map(this::csvLink).toList())));
            for (String figure : page.figures()) {
                if (finding.sources().contains(figure) && inserted.add(figure)) {
                    appendFigure(html, figure, figures.get(figure));
                }
            }
            html.append("</section>");
        }
        for (String figure : page.figures()) {
            if (inserted.add(figure)) {
                html.append("<section class=\"block\">");
                appendFigure(html, figure, figures.get(figure));
                html.append("</section>");
            }
        }
        var evaluation = find(rows(tables, EVALUATION), "direction_id", page.direction());
        html.append("""
                <details class="block"><summary>Compare in Weka</summary>
                  <p><strong>%s</strong></p><p>%s</p><p>%s</p><p>%s</p><p>%s</p>
                </details>
                <details class="block"><summary>Supporting tables</summary><ul class="tables">
                """.formatted(escape(evaluation.text("evaluation_dataset")), escape(evaluation.text("finding")),
                escape(evaluation.text("limitation")), escape(evaluation.text("weka_comparison")),
                escape(evaluation.text("metrics"))));
        for (String table : page.tables()) {
            int count = tables.get(table).rows().size();
            html.append("<li>%s <span>%s %s</span></li>".formatted(csvLink(table), integer(count), count == 1 ? "row" : "rows"));
        }
        return html.append("</ul></details>").toString();
    }

    private void appendFigure(StringBuilder html, String name, AnalysisFigures.Figure figure) {
        String image = relative(bundle.figurePath(name));
        html.append("""
                <figure>
                  <a class="chart" href="%s"><img src="%s" alt="%s" loading="lazy"></a>
                  <figcaption>%s · <a href="%s">View full-size PNG</a> · %s</figcaption>
                </figure>
                """.formatted(image, image, escape(figure.title()), escape(figure.title()), image, csvLink(name)));
    }

    private String title(Page page) { return find(rows(tables, EVALUATION), "direction_id", page.direction()).text("direction"); }

    private String navigation(int index) {
        String previous = index == 0 ? "" : pageLink(PAGES.get(index - 1), "Previous");
        String next = index == PAGES.size() - 1 ? "" : pageLink(PAGES.get(index + 1), "Next");
        return "<nav class=\"wrapper pagination\" aria-label=\"Section navigation\">%s<a href=\"index.html\">Overview</a>%s</nav>"
                .formatted(previous, next);
    }

    private String pageLink(Page page, String label) {
        return "<a href=\"%s\"><small>%s</small>%s</a>".formatted(page.file(), label, escape(title(page)));
    }

    private String csvLink(String name) {
        if (!tables.containsKey(name)) {
            throw new IllegalStateException("Unknown Analysis table: " + name);
        }
        String label = name.replace('_', ' ');
        return "<a href=\"%s\">%s (CSV)</a>".formatted(relative(bundle.tablePath(name)),
                escape(Character.toUpperCase(label.charAt(0)) + label.substring(1)));
    }

    private String relative(Path path) {
        return StaticReport.relative(bundle, path);
    }
}
