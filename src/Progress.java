import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

class Progress {
    static void set(Path directory, String message) throws IOException {
        Files.writeString(directory.resolve("progress.txt"), message);
    }

    static String get(Path directory) throws IOException {
        Path file = directory.resolve("progress.txt");
        if (!Files.isRegularFile(file)) return "Idle";
        long age = System.currentTimeMillis() - Files.getLastModifiedTime(file).toMillis();
        return Files.readString(file) + (age > 90_000 ? " (stalled)" : "");
    }
}
