package shared;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Map;

/** Builds an offline document and its in-page navigation. */
public final class StaticReport {
    private StaticReport() {}

    public static byte[] stylesheet() throws IOException {
        try (var css = StaticReport.class.getResourceAsStream("/shared/report.css")) {
            if (css == null) {
                throw new IOException("Missing report stylesheet.");
            }
            return css.readAllBytes();
        }
    }

    public static String relative(Path path) {
        return path.toString().replace('\\', '/');
    }

    public static String topic(String id, String title, String content) {
        return "<details class=\"block topic\" id=\"%s\"><summary>%s</summary>%s</details>"
                .formatted(escape(id), escape(title), content);
    }

    public static String document(Map<String, String> navigation, Map<String, String> sections) {
        if (!navigation.keySet().equals(sections.keySet())) {
            throw new IllegalArgumentException("Report navigation must cover every section.");
        }
        var links = new StringBuilder();
        var panels = new StringBuilder();
        navigation.forEach((id, title) -> {
            links.append("<a href=\"#%s\">%s</a>".formatted(escape(id), escape(title)));
            panels.append("<section id=\"%s\" class=\"report-panel\" aria-label=\"%s\">%s</section>"
                    .formatted(escape(id), escape(title), sections.get(id)));
        });
        return """
                <!doctype html>
                <html lang="en">
                <head>
                  <meta charset="utf-8">
                  <meta name="viewport" content="width=device-width, initial-scale=1">
                  <title>Diabetes Readmission Prediction</title>
                  <link rel="stylesheet" href="report.css">
                </head>
                <body>
                  <header class="site-header"><div class="wrapper">
                    <a href="#overview">Diabetes Readmission Prediction</a>
                  </div></header>
                  <div class="wrapper report-layout">
                    <nav class="report-nav" aria-label="Report sections">%s</nav>
                    <main>%s</main>
                  </div>
                  <script>
                    const panels = Array.from(document.querySelectorAll('.report-panel'));
                    const navigation = document.querySelectorAll('.report-nav a');

                    function openSection() {
                      const target = document.getElementById(location.hash.slice(1)) || panels[0];
                      const active = target.closest('.report-panel') || panels[0];
                      panels.forEach(panel => { panel.hidden = panel !== active; });
                      navigation.forEach(link => {
                        if (link.hash === '#' + active.id) link.setAttribute('aria-current', 'location');
                        else link.removeAttribute('aria-current');
                      });
                      for (let node = target; node && node !== active; node = node.parentElement) {
                        if (node.tagName === 'DETAILS') node.open = true;
                      }
                      if (location.hash) target.scrollIntoView();
                    }

                    window.addEventListener('hashchange', openSection);
                    openSection();
                  </script>
                </body>
                </html>
                """.formatted(links, panels);
    }

    public static String escape(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }
}
