package shared;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.NotDirectoryException;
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
    private final Path directory;
    private final String phase;

    public ArtifactBundle(Phase phase) {
        this.phase = phase.name().toLowerCase(Locale.ROOT);
        directory = Path.of(this.phase, "java");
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
        return directory.resolve(fileName(name, ".csv"));
    }

    public Path figurePath(String name) {
        return directory.resolve(fileName(name, ".png"));
    }

    public record Scope(String dataset, Map<String, Object> values, JsonObject configuration) {
        public static Scope fullCohort(PreparedCohort cohort, JsonObject configuration) {
            var values = new LinkedHashMap<String, Object>();
            values.put("unit", "one representative encounter per patient");
            values.put("patients", cohort.prepared().rows().size());
            values.put("includes_test_patients", true);
            if (configuration != null) {
                values.put("prediction_point", configuration.get("prediction_point").getAsString());
            }
            return new Scope("full_prepared", values, configuration);
        }
    }

    public Path publish(Path outputRoot, String manifestName, PreparedCohort cohort, Scope scope,
                        boolean overwrite, InputFiles... additionalInputs) throws IOException {
        if (artifacts.isEmpty()) {
            throw new IllegalStateException("No artifacts to publish.");
        }
        var hashes = new LinkedHashMap<String, String>();
        artifacts.forEach((path, data) -> hashes.put(path.toString().replace('\\', '/'), InputFiles.sha256(data)));

        var manifest = new LinkedHashMap<String, Object>();
        manifest.put("manifest_version", 1);
        manifest.put("implementation", "java");
        manifest.put("phase", phase);
        manifest.put("dataset", scope.dataset());
        manifest.put("scope", scope.values());
        if (scope.configuration() != null) {
            manifest.put("configuration", scope.configuration());
        }
        var runtime = new LinkedHashMap<String, String>();
        runtime.put("java", System.getProperty("java.version"));
        runtime.put("weka", WekaRuntime.VERSION);
        runtime.put("weka_jar_sha256", WekaRuntime.SHA256);
        manifest.put("runtime", runtime);
        var inputs = new LinkedHashMap<>(cohort.inputChecksums());
        for (InputFiles additional : additionalInputs) {
            inputs.putAll(additional.checksums());
        }
        manifest.put("input_sha256", inputs);
        manifest.put("artifact_sha256", hashes);

        Path manifestPath = directory.resolve(fileName(manifestName, ".json"));
        var bundle = new LinkedHashMap<>(artifacts);
        var gson = new GsonBuilder().setPrettyPrinting().serializeNulls().create();
        bundle.put(manifestPath, (gson.toJson(manifest) + "\n").getBytes(StandardCharsets.UTF_8));
        cohort.verifyInputsUnchanged();
        for (InputFiles additional : additionalInputs) {
            additional.verifyUnchanged();
        }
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

    /**
     * Stages the whole bundle before publishing in iteration order. Pass the manifest last.
     * If publication is interrupted, readers can detect mixed versions by checking the manifest.
     */
    public static void write(Path outputRoot, Map<Path, byte[]> artifacts, boolean overwrite) throws IOException {
        write(outputRoot, artifacts, overwrite, ArtifactBundle::publishFile);
    }

    @FunctionalInterface
    interface FilePublisher {
        void publish(Path staged, Path destination, boolean replace) throws IOException;
    }

    static void write(Path outputRoot, Map<Path, byte[]> artifacts, boolean overwrite,
                      FilePublisher publisher) throws IOException {
        writeFiles(resolveDestinations(outputRoot, artifacts), overwrite, publisher);
    }

    /** Publishes a single bundle with explicit destinations, even across output directories. */
    public static void writeFiles(Map<Path, byte[]> artifacts, boolean overwrite) throws IOException {
        writeFiles(artifacts, overwrite, ArtifactBundle::publishFile);
    }

    private static void writeFiles(Map<Path, byte[]> artifacts, boolean overwrite, FilePublisher publisher)
            throws IOException {
        var pending = preflight(artifacts, overwrite);
        var staged = new LinkedHashMap<PendingWrite, Path>();
        IOException failure = null;
        try {
            for (var item : pending) {
                Path parent = item.destination().getParent();
                Files.createDirectories(parent);
                Path temp = Files.createTempFile(parent, ".artifact-", ".tmp");
                staged.put(item, temp);
                Files.write(temp, item.content());
            }
            for (var entry : staged.entrySet()) {
                var item = entry.getKey();
                try {
                    publisher.publish(entry.getValue(), item.destination(), item.replace());
                } catch (IOException error) {
                    throw new IOException("Could not publish " + item.destination() + ". Retry the export.", error);
                }
            }
        } catch (IOException error) {
            failure = error;
            throw error;
        } finally {
            IOException cleanupFailure = failure;
            for (Path temp : staged.values()) {
                try {
                    Files.deleteIfExists(temp);
                } catch (IOException error) {
                    if (cleanupFailure == null) {
                        cleanupFailure = error;
                    } else {
                        cleanupFailure.addSuppressed(error);
                    }
                }
            }
            if (failure == null && cleanupFailure != null) {
                throw cleanupFailure;
            }
        }
    }

    private static Map<Path, byte[]> resolveDestinations(Path outputRoot, Map<Path, byte[]> artifacts) {
        Path root = outputRoot.toAbsolutePath().normalize();
        var destinations = new LinkedHashMap<Path, byte[]>();
        for (var entry : artifacts.entrySet()) {
            Path relative = entry.getKey();
            Path destination = root.resolve(relative).normalize();
            if (relative.getRoot() != null || destination.equals(root) || !destination.startsWith(root)) {
                throw new IllegalArgumentException("Artifact must be inside the output directory: " + relative);
            }
            if (destinations.putIfAbsent(destination, entry.getValue()) != null) {
                throw new IllegalArgumentException("Duplicate artifact destination: " + destination);
            }
        }

        return destinations;
    }

    private static ArrayList<PendingWrite> preflight(Map<Path, byte[]> artifacts, boolean overwrite) throws IOException {
        var destinations = new LinkedHashMap<Path, byte[]>();
        for (var entry : artifacts.entrySet()) {
            Path destination = entry.getKey().toAbsolutePath().normalize();
            if (destinations.putIfAbsent(destination, entry.getValue()) != null) {
                throw new IllegalArgumentException("Duplicate artifact destination: " + destination);
            }
        }

        var pending = new ArrayList<PendingWrite>();
        for (var entry : destinations.entrySet()) {
            Path destination = entry.getKey();
            for (Path parent = destination.getParent(); parent != null; parent = parent.getParent()) {
                if (destinations.containsKey(parent) || (Files.exists(parent) && !Files.isDirectory(parent))) {
                    throw new NotDirectoryException(parent.toString());
                }
            }
            boolean exists = Files.exists(destination);
            if (exists && !Files.isRegularFile(destination)) {
                throw new FileAlreadyExistsException("Artifact destination is not a regular file: " + destination);
            }
            if (exists && Arrays.equals(Files.readAllBytes(destination), entry.getValue())) {
                continue;
            }
            if (exists && !overwrite) {
                throw new FileAlreadyExistsException("Existing output differs: " + destination);
            }
            pending.add(new PendingWrite(destination, entry.getValue(), exists));
        }
        return pending;
    }

    private static void publishFile(Path staged, Path destination, boolean replace) throws IOException {
        if (replace) {
            Files.move(staged, destination, StandardCopyOption.REPLACE_EXISTING);
            return;
        }
        try {
            Files.move(staged, destination);
        } catch (FileAlreadyExistsException error) {
            if (!Files.isRegularFile(destination) || Files.mismatch(staged, destination) != -1) {
                throw error;
            }
        }
    }
}
