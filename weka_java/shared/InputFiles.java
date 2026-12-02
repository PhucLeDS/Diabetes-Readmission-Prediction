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
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Map;

/** Records checksums of the exact inputs consumed by the loader. */
public final class InputFiles {
    private final Path root;
    private final Map<String, String> checksums = new LinkedHashMap<>();

    public InputFiles(Path root) {
        this.root = root.toAbsolutePath().normalize();
    }

    public byte[] read(String relativePath) throws IOException {
        byte[] content = Files.readAllBytes(root.resolve(relativePath));
        String previous = checksums.putIfAbsent(relativePath, sha256(content));
        if (previous != null && !previous.equals(sha256(content))) {
            throw new IOException("Input changed since loading: " + relativePath);
        }
        return content;
    }

    public void verifyUnchanged() throws IOException {
        for (var entry : checksums.entrySet()) {
            Path path = root.resolve(entry.getKey());
            if (!sha256(Files.readAllBytes(path)).equals(entry.getValue())) {
                throw new IOException("Input changed since loading: " + entry.getKey());
            }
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

    public static String sha256(byte[] content) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content));
        } catch (NoSuchAlgorithmException error) {
            throw new IllegalStateException(error);
        }
    }
}
