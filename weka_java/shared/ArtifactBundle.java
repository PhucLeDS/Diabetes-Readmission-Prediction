package shared;

import com.google.gson.GsonBuilder;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import javax.imageio.ImageIO;
import org.jfree.chart.ChartUtils;
import org.jfree.chart.JFreeChart;

/** Collects Java artifacts and checks for conflicts before publishing. */
public final class ArtifactBundle {
    public enum Phase { EDA, ANALYSIS }

    private final Map<Path, byte[]> artifacts = new LinkedHashMap<>();
    private final Path tables;
    private final Path figures;
    private final String phase;

    public ArtifactBundle(Phase phase) {
        this.phase = phase.name().toLowerCase(Locale.ROOT);
        tables = Path.of("tables", this.phase, "java");
        figures = Path.of("figures", this.phase, "java");
    }

    public void addTable(String name, CsvTable table) throws IOException {
        add(tablePath(name), table.toCsv().getBytes(StandardCharsets.UTF_8));
    }

    public void addFigure(String name, JFreeChart chart, int width, int height) throws IOException {
        var image = new ByteArrayOutputStream();
        ChartUtils.writeChartAsPNG(image, chart, width, height);
        add(figurePath(name), image.toByteArray());
    }

    public void addFigure(String name, BufferedImage figure) throws IOException {
        var image = new ByteArrayOutputStream();
        if (!ImageIO.write(figure, "png", image)) {
            throw new IOException("PNG writer unavailable.");
        }
        add(figurePath(name), image.toByteArray());
    }

    public Path tablePath(String name) {
        return tables.resolve(fileName(name, ".csv"));
    }

    public Path figurePath(String name) {
        return figures.resolve(fileName(name, ".png"));
    }

    public Path reportDirectory() {
        return Path.of("html", phase, "java");
    }

    public void addReportFile(String filename, String content) {
        if (!filename.matches("[a-z0-9_-]+\\.(html|css)")) {
            throw new IllegalArgumentException("Invalid report filename: " + filename);
        }
        add(reportDirectory().resolve(filename), content.getBytes(StandardCharsets.UTF_8));
    }

    public Path publish(Path outputRoot, String manifestName, PreparedCohort cohort, boolean overwrite)
            throws IOException {
        if (artifacts.isEmpty()) {
            throw new IllegalStateException("No artifacts to publish.");
        }
        var hashes = new LinkedHashMap<String, String>();
        artifacts.forEach((path, data) -> hashes.put(path.toString().replace('\\', '/'), InputFiles.sha256(data)));

        var manifest = new LinkedHashMap<String, Object>();
        manifest.put("manifest_version", 1);
        manifest.put("implementation", "java");
        manifest.put("phase", phase);
        manifest.put("dataset", "full_prepared");
        var scope = new LinkedHashMap<String, Object>();
        scope.put("unit", "one representative encounter per patient");
        scope.put("patients", cohort.prepared().rows().size());
        scope.put("includes_test_patients", true);
        if ("analysis".equals(phase)) {
            var configuration = cohort.analysisConfig();
            scope.put("prediction_point", configuration.get("prediction_point").getAsString());
            manifest.put("configuration", configuration);
        }
        manifest.put("scope", scope);
        var runtime = new LinkedHashMap<String, String>();
        runtime.put("java", System.getProperty("java.version"));
        runtime.put("weka", WekaRuntime.VERSION);
        runtime.put("weka_jar_sha256", WekaRuntime.SHA256);
        manifest.put("runtime", runtime);
        manifest.put("input_sha256", cohort.inputChecksums());
        manifest.put("artifact_sha256", hashes);

        Path manifestPath = tables.resolve(fileName(manifestName, ".json"));
        var bundle = new LinkedHashMap<>(artifacts);
        var gson = new GsonBuilder().setPrettyPrinting().serializeNulls().create();
        bundle.put(manifestPath, (gson.toJson(manifest) + "\n").getBytes(StandardCharsets.UTF_8));
        cohort.verifyInputsUnchanged();
        write(outputRoot, bundle, overwrite);
        return outputRoot.resolve(manifestPath);
    }

    private static String fileName(String name, String extension) {
        if (!name.matches("[a-z0-9_]+")) {
            throw new IllegalArgumentException("Invalid artifact name: " + name);
        }
        return name + extension;
    }

    private void add(Path path, byte[] content) {
        if (artifacts.putIfAbsent(path, content) != null) {
            throw new IllegalArgumentException("Duplicate artifact: " + path);
        }
    }

    private record PendingWrite(Path destination, byte[] content, boolean replace) {}

    public static void write(Path outputRoot, Map<Path, byte[]> artifacts, boolean overwrite) throws IOException {
        var pending = new ArrayList<PendingWrite>();
        for (var entry : artifacts.entrySet()) {
            Path path = outputRoot.resolve(entry.getKey());
            if (!Files.exists(path)) {
                pending.add(new PendingWrite(path, entry.getValue(), false));
            } else if (!Arrays.equals(Files.readAllBytes(path), entry.getValue())) {
                if (!overwrite) {
                    throw new FileAlreadyExistsException("Existing output differs: " + path);
                }
                pending.add(new PendingWrite(path, entry.getValue(), true));
            }
        }

        for (var item : pending) {
            Path destination = item.destination();
            Files.createDirectories(destination.getParent());
            Path temp = Files.createTempFile(destination.getParent(), ".artifact-", ".tmp");
            try {
                Files.write(temp, item.content());
                if (item.replace()) {
                    Files.move(temp, destination, StandardCopyOption.REPLACE_EXISTING);
                } else {
                    Files.move(temp, destination);
                }
            } finally {
                Files.deleteIfExists(temp);
            }
        }
    }
}
