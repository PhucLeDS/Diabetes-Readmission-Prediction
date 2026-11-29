package readmission.eda;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import readmission.shared.ArtifactBundle;
import readmission.shared.CsvTable;

import static readmission.eda.EdaReportContent.DIRECTION_LEADS;
import static readmission.eda.EdaReportContent.SECTIONS;

final class EdaReport {
    private final ArtifactBundle bundle;
    private final Map<String, CsvTable> tables;
    private final Map<String, TableRows.Row> findings = new LinkedHashMap<>();
    private final Map<String, String> findingLinks = new LinkedHashMap<>();

    private EdaReport(ArtifactBundle bundle, Map<String, CsvTable> tables) {
        this.bundle = bundle;
        this.tables = tables;
        TableRows.of(tables.get("eda_findings")).forEach(row -> findings.put(row.text("finding"), row));
    }

    static void addTo(ArtifactBundle bundle, Map<String, CsvTable> tables, Map<String, EdaFigures.Figure> figures)
            throws IOException {
        var report = new EdaReport(bundle, tables);
        report.verifyCoverage(figures);
        for (int index = 0; index < SECTIONS.size() - 1; index++) {
            var section = SECTIONS.get(index);
            String content = report.section(section);
            bundle.addReportFile(file(section), document(section.title(), index + 1, content));
        }
        var findings = SECTIONS.getLast();
        bundle.addReportFile(file(findings), document(findings.title(), SECTIONS.size(), report.directions(findings)));
        bundle.addReportFile("index.html", document("Exploratory Data Analysis", 0, report.overview()));
        try (InputStream css = EdaReport.class.getResourceAsStream("eda_report.css")) {
            if (css == null) {
                throw new IOException("Missing EDA report stylesheet.");
            }
            bundle.addReportFile("report.css", new String(css.readAllBytes(), StandardCharsets.UTF_8));
        }
    }

    private void verifyCoverage(Map<String, EdaFigures.Figure> figures) {
        var tableNames = SECTIONS.stream().flatMap(section -> section.tables().stream()).toList();
        var figureNames = SECTIONS.stream().flatMap(section -> section.figures().stream())
                .map(EdaReportContent.Figure::name).toList();
        if (tableNames.size() != tables.size() || !new HashSet<>(tableNames).equals(tables.keySet())
                || figureNames.size() != figures.size() || !new HashSet<>(figureNames).equals(figures.keySet())) {
            throw new IllegalStateException("Every EDA table and figure must have one report section.");
        }
    }

    private String overview() {
        var outcome = TableRows.of(tables.get("outcome_distribution")).stream()
                .filter(row -> row.matches("representation", "Any Readmission") && row.matches("label", "readmitted"))
                .findFirst().orElseThrow();
        var html = new StringBuilder("""
                <header class="hero">
                  <h1>Exploratory Data Analysis</h1>
                  <p>Diabetes 130-US Hospitals · Full prepared cohort, including the Test split</p>
                  <dl class="metrics">
                    <div><dt>Patients</dt><dd>%s <small>One representative encounter each</small></dd></div>
                    <div><dt>Recorded readmission</dt><dd>%s%% <small>%s of %s patients</small></dd></div>
                  </dl>
                </header>
                <h2>Explore the results</h2>
                <ol class="contents">
                """.formatted(integer(outcome.count("cohort_size")),
                String.format(Locale.US, "%.2f", outcome.number("percent")),
                integer(outcome.count("patients")), integer(outcome.count("cohort_size"))));
        for (var section : SECTIONS) {
            html.append("""
                    <li><a href="%s"><strong>%s</strong><span>%s</span></a></li>
                    """.formatted(file(section), escape(section.title()), escape(section.introduction())));
        }
        return html.append("</ol><p class=\"note\">These descriptive results reflect the full cohort. "
                + "Any Readmission combines the original &lt;30 and &gt;30 categories. "
                + "The data do not establish the exact observation interval.</p>").toString();
    }

    private String section(EdaReportContent.Section section) {
        var html = new StringBuilder(sectionHeader(section));
        if ("cohort-quality".equals(section.id())) {
            appendCohortFlow(html);
        }
        if ("diagnosis".equals(section.id())) {
            html.append("<p>See the <a href=\"patient-encounter.html#encounter_numeric_distributions\">diagnosis count "
                    + "panel</a> for the full distribution before reviewing the three recorded positions.</p>");
        }
        section.observations().forEach(observation -> appendFinding(html, section, observation));
        section.figures().forEach(figure -> appendFigure(html, section, figure));
        return html.append(supportingTables(section)).toString();
    }

    private void appendCohortFlow(StringBuilder html) {
        html.append("""
                <section class="block">
                  <h2>How the cohort was selected</h2>
                  <p>Discharge eligibility is applied to encounters. The representative encounter is then selected
                  from eligible records for each patient using the smallest encounter ID.</p>
                  <div class="table-wrap"><table><caption>Encounters and patients at each selection stage</caption>
                  <thead><tr><th scope="col">Stage</th><th scope="col">Encounters</th>
                  <th scope="col">Unique patients</th><th scope="col">Encounters removed</th></tr></thead><tbody>
                """);
        for (var row : TableRows.of(tables.get("cohort_flow"))) {
            html.append("<tr><th scope=\"row\">%s</th><td>%s</td><td>%s</td><td>%s</td></tr>".formatted(
                    escape(row.text("stage")), integer(row.count("encounters")), integer(row.count("patients")),
                    integer(row.count("removed"))));
        }
        html.append("</tbody></table></div><p>Full table · ").append(csvLink("cohort_flow")).append("</p></section>");
        html.append("""
                <section class="block">
                  <h2>How to read the quality tables</h2>
                  <p>The missing summary counts empty cells. The special-values table tracks source categories
                  separately, including literal <code>None</code> in the laboratory fields and diagnosis categories
                  such as <code>Missing</code> and <code>Unmapped</code>. Admission lookup tables retain descriptions
                  such as <code>NULL</code>.</p>
                  <p>The nominal profile shows dominant and rare levels in the prepared cohort. The source feature
                  decisions table documents columns removed or replaced during data preparation.</p>
                </section>
                """);
    }

    private void appendFigure(StringBuilder html, EdaReportContent.Section section, EdaReportContent.Figure figure) {
        String id = figure.name();
        if (figure.supporting()) {
            html.append("<details class=\"block\" id=\"").append(id).append("\"><summary>")
                    .append(escape(figure.title())).append("</summary>");
        } else {
            html.append("<section class=\"block\" id=\"").append(id).append("\"><h2>")
                    .append(escape(figure.title())).append("</h2>");
        }
        String image = relative(bundle.figurePath(id));
        html.append("""
                <figure>
                  <a class="chart" href="%s" aria-label="%s"><img src="%s" alt="%s" loading="lazy"></a>
                  <figcaption>%s <a href="%s">View full-size PNG</a> · %s</figcaption>
                </figure>
                """.formatted(image, escape("Open full-size chart for " + figure.title()), image,
                escape(figure.title() + ". " + figure.description()), escape(figure.description()), image,
                csvLink(figure.table())));
        String note = figureNote(id);
        if (!note.isEmpty()) {
            html.append("<p>").append(escape(note)).append("</p>");
        }
        for (String observation : observationsFor(id)) {
            appendFinding(html, section, observation);
        }
        html.append(figure.supporting() ? "</details>" : "</section>");
    }

    private String figureNote(String figure) {
        return switch (figure) {
            case "demographic_distributions" -> {
                var row = largestGroup("nominal_frequency", "column", "age", "patients");
                yield "The largest age band is " + row.text("value") + ", with "
                        + integer(row.count("patients")) + " of " + integer(row.count("cohort_size")) + " patients.";
            }
            case "admission_distributions" -> {
                var row = largestGroup("admission_descriptions", "column", "admission_type_id", "patients");
                yield "The most common admission type is code " + row.text("code") + " ("
                        + row.text("description") + "), with " + integer(row.count("patients")) + " of "
                        + integer(row.count("cohort_size")) + " patients.";
            }
            case "age_prior_visit_distributions" -> {
                var row = largestGroup("age_prior_visits", "service", "number_inpatient", "positive");
                yield "The largest number of patients with a recorded prior inpatient visit is in the "
                        + row.text("age") + " age band, with " + integer(row.count("positive")) + " of "
                        + integer(row.count("patients")) + " patients in that band.";
            }
            case "encounter_numeric_distributions" -> {
                var stay = TableRows.of(tables.get("numeric_profile")).stream()
                        .filter(row -> row.matches("column", "time_in_hospital")).findFirst().orElseThrow();
                yield "Median stay length is %s days across %s encounters with a recorded stay length."
                        .formatted(stay.text("median"), integer(stay.count("valid")));
            }
            default -> "";
        };
    }

    private TableRows.Row largestGroup(String table, String column, String value, String count) {
        return TableRows.of(tables.get(table)).stream()
                .filter(row -> row.matches(column, value))
                .max(Comparator.comparingInt(row -> row.count(count))).orElseThrow();
    }

    private static List<String> observationsFor(String figure) {
        return switch (figure) {
            case "outcome_distributions" -> List.of("Any Readmission");
            case "admission_type_source" -> List.of("Admission type and source");
            case "prior_visit_distributions" -> List.of("Prior service use");
            case "stay_service_distributions" -> List.of("Service use by stay length");
            case "lab_recording_by_prior_history" -> List.of("Laboratory coverage by prior visits");
            case "lab_recording_by_admission_type" -> List.of("Laboratory coverage by admission type");
            case "laboratory_result_distributions" -> List.of("Laboratory coverage");
            case "medication_distributions" -> List.of("Medication status", "Insulin and metformin records",
                    "Medication flag reconciliation");
            case "diagnosis_group_distributions" -> List.of("Diagnosis groups");
            case "diagnosis_group_gain" -> List.of("Diabetes diagnosis group coverage");
            default -> List.of();
        };
    }

    private void appendFinding(StringBuilder html, EdaReportContent.Section section, String name) {
        var finding = findings.get(name);
        String anchor = "finding-" + name.toLowerCase(Locale.ROOT).replace(' ', '-');
        if (findingLinks.putIfAbsent(name, file(section) + "#" + anchor) != null) {
            throw new IllegalStateException("Duplicate EDA finding: " + name);
        }
        html.append("""
                <aside class="observation" id="%s">
                  <h3>%s</h3><p><strong>%s</strong></p><p>%s %s</p>
                  <p class="sources">%s</p>
                </aside>
                """.formatted(anchor, escape(name), escape(finding.text("evidence")),
                escape(finding.text("interpretation")), escape(finding.text("limitation")), sources(finding)));
    }

    private String sources(TableRows.Row finding) {
        var links = new ArrayList<String>();
        for (String name : finding.text("source_table").split(", ")) {
            if ("eda_manifest.json".equals(name)) {
                links.add("<a href=\"%s\">Export manifest</a>".formatted(relative(
                        bundle.tablePath("eda_findings").resolveSibling(name))));
            } else {
                links.add(csvLink(name.substring(0, name.length() - ".csv".length())));
            }
        }
        return String.join(" · ", links);
    }

    private String directions(EdaReportContent.Section section) {
        var directions = TableRows.of(tables.get("eda_analysis_directions"));
        if (directions.size() != DIRECTION_LEADS.size() || !findingLinks.keySet().equals(findings.keySet())) {
            throw new IllegalStateException("Every EDA finding must have one report location.");
        }
        var html = new StringBuilder(sectionHeader(section));
        for (int index = 0; index < directions.size(); index++) {
            var row = directions.get(index);
            String lead = findings.get(DIRECTION_LEADS.get(index)).text("evidence");
            html.append("""
                    <section class="block direction">
                      <h2>%s</h2><p><strong>%s</strong></p><p>%s</p>
                      <details><summary>Analysis scope and checks</summary><p>%s</p><p>%s</p></details>
                      <details><summary>Supporting findings</summary><ul>
                    """.formatted(escape(row.text("direction")), escape(lead),
                    escape(row.text("contribution_to_synthesis")), escape(row.text("analysis_scope")),
                    escape(row.text("denominators_and_checks"))));
            for (String name : row.text("supporting_findings").split(", ")) {
                String link = findingLinks.get(name);
                if (link == null) {
                    throw new IllegalStateException("Unknown EDA finding: " + name);
                }
                html.append("<li><a href=\"%s\">%s</a></li>".formatted(link, escape(name)));
            }
            html.append("</ul></details></section>");
        }
        return html.append(supportingTables(section)).toString();
    }

    private String supportingTables(EdaReportContent.Section section) {
        var html = new StringBuilder("<details class=\"block\"><summary>Supporting tables</summary><ul class=\"tables\">");
        for (String name : section.tables()) {
            int rows = tables.get(name).rows().size();
            html.append("<li>%s <span>%s %s</span></li>".formatted(csvLink(name), integer(rows),
                    rows == 1 ? "row" : "rows"));
        }
        return html.append("</ul></details>").toString();
    }

    private String csvLink(String name) {
        if (!tables.containsKey(name)) {
            throw new IllegalStateException("Unknown EDA table: " + name);
        }
        String label = name.replace('_', ' ');
        label = Character.toUpperCase(label.charAt(0)) + label.substring(1);
        return "<a href=\"%s\">%s (CSV)</a>".formatted(relative(bundle.tablePath(name)), escape(label));
    }

    private String relative(Path path) {
        return bundle.reportDirectory().relativize(path).toString().replace('\\', '/');
    }

    private static String document(String title, int position, String content) {
        boolean index = position == 0;
        String pageLabel = index ? "Overview" : "Section " + position + " of " + SECTIONS.size();
        return """
                <!doctype html>
                <html lang="en">
                <head>
                  <meta charset="utf-8">
                  <meta name="viewport" content="width=device-width, initial-scale=1">
                  <title>%s | Diabetes Readmission</title>
                  <link rel="stylesheet" href="report.css">
                </head>
                <body>
                  <header class="site-header"><div class="wrapper">
                    <a href="index.html">Diabetes Readmission</a><span>%s</span>
                  </div></header>
                  <main class="wrapper">%s</main>
                  %s
                </body>
                </html>
                """.formatted(escape(title), pageLabel, content, index ? "" : navigation(position));
    }

    private static String navigation(int position) {
        String previous = position == 1 ? "" : pageLink(SECTIONS.get(position - 2), "Previous");
        String next = position == SECTIONS.size() ? "" : pageLink(SECTIONS.get(position), "Next");
        return """
                <nav class="wrapper pagination" aria-label="Section navigation">
                  %s<a href="index.html">Overview</a>%s
                </nav>
                """.formatted(previous, next);
    }

    private static String pageLink(EdaReportContent.Section section, String direction) {
        return "<a href=\"%s\"><small>%s</small>%s</a>".formatted(file(section), direction, escape(section.title()));
    }

    private static String sectionHeader(EdaReportContent.Section section) {
        return "<header class=\"section-heading\"><h1>%s</h1><p>%s</p></header>"
                .formatted(escape(section.title()), escape(section.introduction()));
    }

    private static String file(EdaReportContent.Section section) {
        return section.id() + ".html";
    }

    private static String integer(int value) {
        return String.format(Locale.US, "%,d", value);
    }

    private static String escape(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }
}
