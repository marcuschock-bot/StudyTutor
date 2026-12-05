import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

final class LocalConfig {
    static String get(String name, String fallback) {
        String value = System.getenv(name);
        Path file = Path.of(".env");
        if (value == null && Files.exists(file)) {
            try (var reader = Files.newBufferedReader(file)) {
                for (String line; (line = reader.readLine()) != null;) {
                    int separator = line.indexOf('=');
                    if (separator >= 0 && line.substring(0, separator).strip().equals(name))
                        value = line.substring(separator + 1).strip();
                }
            } catch (IOException e) {
                throw new IllegalStateException("Could not read StudyTutor's .env file.", e);
            }
        }
        if (value == null) return fallback;
        value = value.strip();
        if (value.length() >= 2 && ((value.startsWith("\"") && value.endsWith("\""))
                || (value.startsWith("'") && value.endsWith("'")))) {
            value = value.substring(1, value.length() - 1);
        }
        return value.isBlank() ? fallback : value;
    }
}
