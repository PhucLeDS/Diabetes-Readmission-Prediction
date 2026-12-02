package shared;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Map;

/** Tracks exact input bytes, with LF checksums for project configuration. */
public final class InputFiles {
    private final Path root;
    private final Map<String, String> checksums = new LinkedHashMap<>();

    public InputFiles(Path root) {
        this.root = root.toAbsolutePath().normalize();
    }

    public byte[] read(String relativePath) throws IOException {
        byte[] content = Files.readAllBytes(root.resolve(relativePath));
        String digest = inputChecksum(relativePath, content);
        String previous = checksums.putIfAbsent(relativePath, digest);
        if (previous != null && !previous.equals(digest)) {
            throw new IOException("Input changed since loading: " + relativePath);
        }
        return content;
    }

    public byte[] readPreparationConfig(JsonObject configuration) throws IOException {
        String path = "config/preparation.json";
        byte[] content = read(path);
        if (!path.equals(configuration.get("path").getAsString())
                || !matchesInputChecksum(path, content, configuration.get("sha256").getAsString())) {
            throw new IOException("Preparation configuration differs from its manifest.");
        }
        return content;
    }

    public void verifyUnchanged() throws IOException {
        for (var entry : checksums.entrySet()) {
            Path path = root.resolve(entry.getKey());
            if (!inputChecksum(entry.getKey(), Files.readAllBytes(path)).equals(entry.getValue())) {
                throw new IOException("Input changed since loading: " + entry.getKey());
            }
        }
    }

    /** Protects all verified inputs and any additional paths reserved by a caller. */
    public void requireSeparateOutputs(Iterable<Path> outputs, Path... reserved) throws IOException {
        var protectedPaths = new ArrayList<Path>();
        checksums.keySet().forEach(path -> protectedPaths.add(root.resolve(path)));
        for (Path input : reserved) {
            protectedPaths.add(root.resolve(input));
        }
        for (Path output : outputs) {
            Path destination = output.toAbsolutePath().normalize();
            for (Path previous : protectedPaths) {
                Path protectedPath = previous.toAbsolutePath().normalize();
                if (destination.equals(protectedPath)
                        || Files.exists(destination) && Files.exists(protectedPath)
                                && Files.isSameFile(destination, protectedPath)) {
                    throw new IOException("Output overlaps an input or another output: " + destination);
                }
            }
            protectedPaths.add(destination);
        }
    }

    public Map<String, String> checksums() {
        return java.util.Collections.unmodifiableMap(new LinkedHashMap<>(checksums));
    }

    public static String text(byte[] content) throws IOException {
        String text = StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(content)).toString();
        return text.startsWith("\uFEFF") ? text.substring(1) : text;
    }

    public static JsonObject json(byte[] content) throws IOException {
        return JsonParser.parseString(text(content)).getAsJsonObject();
    }

    private static boolean isConfiguration(String relativePath) {
        Path path = Path.of(relativePath).normalize();
        return Path.of("config").equals(path.getParent()) && relativePath.endsWith(".json");
    }

    private static String lfText(byte[] content) {
        // ISO-8859-1 preserves every byte while replacing line endings.
        return new String(content, StandardCharsets.ISO_8859_1).replace("\r\n", "\n");
    }

    private static String inputChecksum(String relativePath, byte[] content) {
        return isConfiguration(relativePath) ? sha256(lfText(content).getBytes(StandardCharsets.ISO_8859_1))
                : sha256(content);
    }

    /** Accepts the canonical digest and legacy byte digests for project configuration. */
    public static boolean matchesInputChecksum(String relativePath, byte[] content, String expected) {
        if (sha256(content).equals(expected)) {
            return true;
        }
        if (!isConfiguration(relativePath)) {
            return false;
        }
        String lf = lfText(content);
        return sha256(lf.getBytes(StandardCharsets.ISO_8859_1)).equals(expected)
                || sha256(lf.replace("\n", "\r\n").getBytes(StandardCharsets.ISO_8859_1)).equals(expected);
    }

    public static String sha256(byte[] content) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content));
        } catch (NoSuchAlgorithmException error) {
            throw new IllegalStateException(error);
        }
    }
}
