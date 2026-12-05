import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

class Ocr {
    static String[] TEXT_EXTS = {".txt", ".md", ".markdown"};
    static String[] IMAGE_EXTS = {".png", ".jpg", ".jpeg", ".gif", ".bmp", ".tiff", ".tif", ".webp"};
    static String[] PDF_EXTS = {".pdf"};
    static final long COMMAND_TIMEOUT_MS = 30_000; // 30s per command

    static boolean isSupported(String filename) {
        String ext = extension(filename);
        for (String e : TEXT_EXTS) if (ext.equals(e)) return true;
        for (String e : IMAGE_EXTS) if (ext.equals(e)) return true;
        for (String e : PDF_EXTS) if (ext.equals(e)) return true;
        return false;
    }

    static String extract(Path file) throws IOException, InterruptedException {
        String ext = extension(file.getFileName().toString());
        for (String e : TEXT_EXTS) if (ext.equals(e)) return Files.readString(file);
        for (String e : PDF_EXTS) if (ext.equals(e)) return extractPdf(file);
        for (String e : IMAGE_EXTS) if (ext.equals(e)) return extractImage(file);
        throw new IOException("Unsupported file type: " + ext);
    }

    static String extractImage(Path image) throws IOException, InterruptedException {
        return run("tesseract", image.toString(), "stdout", "-l", "eng", "--psm", "3").strip();
    }

    static String extractPdf(Path pdf) throws IOException, InterruptedException {
        String text = run("pdftotext", "-enc", "UTF-8", pdf.toString(), "-");
        // Poppler emits a form feed per page, including pages with no text layer.
        String[] pages = text.split("\f", -1);
        int count = pages.length;
        if (count > 1 && pages[count - 1].isEmpty()) count--;
        int scans = 0;
        for (int i = 0; i < count; i++) if (pages[i].isBlank()) scans++;
        if (scans > 20) throw new IOException("More than 20 pages need OCR. Split the PDF into smaller parts.");
        Path temp = scans > 0 ? Files.createTempDirectory("studytutor-pdf") : null;
        StringBuilder result = new StringBuilder();
        try {
            for (int i = 0; i < count; i++) {
                String page = pages[i].strip();
                if (page.isEmpty()) {
                    String number = Integer.toString(i + 1);
                    Path prefix = temp.resolve("page");
                    run("pdftoppm", "-f", number, "-l", number, "-r", "200", "-png", "-singlefile",
                        pdf.toString(), prefix.toString());
                    page = extractImage(temp.resolve("page.png"));
                }
                if (!page.isBlank()) {
                    if (result.length() > 0) result.append("\n\n");
                    result.append(page);
                }
            }
            return result.toString();
        } finally {
            if (temp != null) deleteRecursively(temp.toFile());
        }
    }

    static String run(String... command) throws IOException, InterruptedException {
        Path dir = Files.createTempDirectory("studytutor-tool");
        Path output = dir.resolve("out"), error = dir.resolve("err");
        Process process = null;
        try {
            try {
                process = new ProcessBuilder(command).redirectOutput(output.toFile()).redirectError(error.toFile()).start();
            } catch (IOException e) {
                throw new IOException("Could not start " + command[0] + ". Check that Poppler and Tesseract are installed and on PATH.", e);
            }
            if (!process.waitFor(COMMAND_TIMEOUT_MS, java.util.concurrent.TimeUnit.MILLISECONDS))
                throw new IOException(command[0] + " took too long. Try a smaller file.");
            if (process.exitValue() != 0) {
                String detail = Files.readString(error).strip();
                throw new IOException(command[0] + " failed: " + detail.substring(0, Math.min(200, detail.length())));
            }
            return Files.readString(output);
        } finally {
            if (process != null && process.isAlive()) process.destroyForcibly().waitFor();
            deleteRecursively(dir.toFile());
        }
    }

    static String extension(String filename) {
        int dot = filename.lastIndexOf('.');
        return dot < 0 ? "" : filename.substring(dot).toLowerCase();
    }

    static void deleteRecursively(java.io.File file) {
        if (file == null) return;
        java.io.File[] children = file.listFiles();
        if (children != null)
            for (java.io.File c : children) deleteRecursively(c);
        file.delete();
    }
}
