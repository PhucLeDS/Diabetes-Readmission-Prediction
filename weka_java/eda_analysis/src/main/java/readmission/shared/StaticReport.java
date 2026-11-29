package readmission.shared;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

/** Common page layout and local links for Java export reports. */
public final class StaticReport {
    private StaticReport() {}

    public static void addStylesheet(ArtifactBundle bundle) throws IOException {
        try (var css = StaticReport.class.getResourceAsStream("/readmission/shared/report.css")) {
            if (css == null) {
                throw new IOException("Missing report stylesheet.");
            }
            bundle.addReportFile("report.css", new String(css.readAllBytes(), StandardCharsets.UTF_8));
        }
    }

    public static String relative(ArtifactBundle bundle, Path path) {
        return bundle.reportDirectory().relativize(path).toString().replace('\\', '/');
    }

    public static String document(String title, String position, String content, String navigation) {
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
                """.formatted(escape(title), escape(position), content, navigation);
    }

    public static String escape(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }
}
