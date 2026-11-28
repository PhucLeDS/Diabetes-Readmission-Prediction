package readmission.shared;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HexFormat;
import java.util.List;
import javax.imageio.ImageIO;

/** Adapts Java artifacts to Jupyter display data. */
public final class NotebookDisplay {
    private static final byte[] PNG_HEADER = HexFormat.of().parseHex("89504e470d0a1a0a");

    private NotebookDisplay() {}

    public static String table(Path csv) throws IOException {
        var table = CsvTable.parse(InputFiles.text(Files.readAllBytes(csv)), csv.toString());
        var html = new StringBuilder("<table><thead>");
        appendRow(html, table.columns(), "th");
        html.append("</thead><tbody>");
        for (var row : table.rows()) {
            appendRow(html, row, "td");
        }
        return html.append("</tbody></table>").toString();
    }

    /** Decodes a PNG for the Java kernel's image renderer. */
    public static BufferedImage png(Path path) throws IOException {
        try (var stream = new java.io.BufferedInputStream(Files.newInputStream(path))) {
            stream.mark(PNG_HEADER.length);
            if (!java.util.Arrays.equals(stream.readNBytes(PNG_HEADER.length), PNG_HEADER)) {
                throw new IOException("Expected a PNG image: " + path);
            }
            stream.reset();
            BufferedImage image = ImageIO.read(stream);
            if (image == null) {
                throw new IOException("Could not decode PNG image: " + path);
            }
            return image;
        }
    }

    private static void appendRow(StringBuilder html, List<String> row, String tag) {
        html.append("<tr>");
        for (String cell : row) {
            String escaped = cell.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
            html.append("<").append(tag).append(">").append(escaped).append("</").append(tag).append(">");
        }
        html.append("</tr>");
    }
}
