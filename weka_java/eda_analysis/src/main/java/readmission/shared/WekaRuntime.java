package readmission.shared;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import weka.core.Version;

/** Validates the Weka binary used by both the CLI and the Java kernel. */
final class WekaRuntime {
    static final String VERSION = "3.9.7";
    static final String SHA256 = "e60ffffbebbb49d1805a2b77075c869706802af93b8e876a8e0ac9a435698cc3";

    private WekaRuntime() {}

    static void verify() throws IOException {
        if (Runtime.version().feature() != 25) {
            throw new IOException("This module requires JDK 25. Found " + System.getProperty("java.version") + ".");
        }
        if (!VERSION.equals(Version.VERSION)) {
            throw new IOException("Use weka.jar from the Weka 3.9.7 distribution. Loaded " + Version.VERSION + ".");
        }
        try {
            var jar = Path.of(Version.class.getProtectionDomain().getCodeSource().getLocation().toURI());
            if (!Files.isRegularFile(jar) || !SHA256.equals(InputFiles.sha256(Files.readAllBytes(jar)))) {
                throw new IOException("Weka JAR checksum differs from the verified 3.9.7 distribution: " + jar);
            }
        } catch (URISyntaxException error) {
            throw new IOException("Could not locate the loaded Weka JAR.", error);
        }
    }
}
