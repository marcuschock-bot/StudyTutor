import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public class App {
    static final Path ROOT = Path.of("").toAbsolutePath();
    static final Path WEB = ROOT.resolve("web");
    static final AiService AI = new AiService();
    private static final Object[] libraryLocks = new Object[256];
    static {
        for (int i = 0; i < libraryLocks.length; i++) libraryLocks[i] = new Object();
    }
    static int PORT = 8080;

    public static void main(String[] args) throws IOException {
        if (args.length > 0) PORT = Integer.parseInt(args[0]);
        HttpServer server = HttpServer.create(new InetSocketAddress(PORT), 0);
        server.createContext("/", App::serveStatic);
        server.createContext("/api/", App::serveApi);
        server.setExecutor(java.util.concurrent.Executors.newVirtualThreadPerTaskExecutor());
        server.start();
        System.out.println("StudyTutor running on http://localhost:" + PORT);
    }

    static void serveStatic(HttpExchange ex) throws IOException {
        String path = ex.getRequestURI().getPath();
        if ("/".equals(path)) path = "/index.html";
        Path file = WEB.resolve(path.substring(1)).normalize();
        if (!file.startsWith(WEB) || !Files.isRegularFile(file)) {
            respond(ex, 404, "Not found", "text/plain");
            return;
        }
        String type = "application/octet-stream";
        String name = file.getFileName().toString();
        if (name.endsWith(".html")) type = "text/html; charset=utf-8";
        else if (name.endsWith(".css")) type = "text/css; charset=utf-8";
        else if (name.endsWith(".js")) type = "application/javascript; charset=utf-8";
        else if (name.endsWith(".png")) type = "image/png";
        else if (name.endsWith(".svg")) type = "image/svg+xml";
        respondBytes(ex, 200, Files.readAllBytes(file), type);
    }

    static void serveApi(HttpExchange ex) throws IOException {
        String method = ex.getRequestMethod();
        String path = ex.getRequestURI().getPath();
        try {
            ex.getResponseHeaders().set("Cache-Control", "private, no-store");
            if ("/api/session".equals(path) && "GET".equals(method)) { BrowserLibrary.start(ex); return; }
            if ("/api/health".equals(path)) { respond(ex, 200, "ok", "text/plain"); return; }
            if ("/api/ai-status".equals(path)) { json(ex, 200, "{\"available\":" + AI.available() + ",\"model\":\"" + AI.MODEL + "\"}"); return; }
            if (path.startsWith("/api/extract/") && "POST".equals(method)) {
                Api.previewFile(ex, path.substring("/api/extract/".length())); return;
            }
            Path directory = BrowserLibrary.directory(ex);
            if ("/api/progress".equals(path)) { json(ex, 200, "{\"status\":\"" + escape(Progress.get(directory)) + "\"}"); return; }
            // Serialize changes to the same text files, while other libraries can keep serving requests.
            synchronized (libraryLocks[Math.floorMod(directory.hashCode(), libraryLocks.length)]) {
                serveLibrary(ex, directory, method, path);
            }
        } catch (InvalidMaterialException e) {
            json(ex, 400, "{\"error\":\"" + escape(e.getMessage()) + "\"}");
        } catch (AppException e) {
            respond(ex, e.status, json("{\"error\":\"" + escape(e.getMessage()) + "\"}"), "application/json");
        } catch (Exception e) {
            respond(ex, 500, json("{\"error\":\"" + escape(e.getMessage()) + "\"}"), "application/json");
        }
    }

    private static void serveLibrary(HttpExchange ex, Path directory, String method, String path) throws Exception {
        Api api = new Api(directory);
        if ("/api/materials".equals(path) && "GET".equals(method)) { api.listMaterials(ex); return; }
        if ("/api/materials".equals(path) && "POST".equals(method)) { api.uploadMaterial(ex); return; }
        if (path.startsWith("/api/materials/") && "DELETE".equals(method)) { api.deleteMaterial(ex, path); return; }
        if (path.startsWith("/api/materials/") && "GET".equals(method)) { api.getMaterial(ex, path); return; }
        if (path.startsWith("/api/export-notes/") && "GET".equals(method)) { api.exportNotes(ex, path); return; }
        if (path.startsWith("/api/rebuild-notes/") && "POST".equals(method)) { api.rebuildNotes(ex, path); return; }
        if (path.startsWith("/api/rebuild-quiz/") && "POST".equals(method)) { api.rebuildQuiz(ex, path); return; }
        if (path.startsWith("/api/quiz/") && "GET".equals(method)) { api.getQuiz(ex, path); return; }
        if (path.startsWith("/api/answer/") && "POST".equals(method)) { api.submitAnswer(ex, path); return; }
        if (path.startsWith("/api/notes/") && "GET".equals(method)) { api.getNotes(ex, path); return; }
        if ("/api/chat".equals(path) && "POST".equals(method)) { api.chat(ex); return; }
        respond(ex, 404, "Unknown endpoint", "text/plain");
    }

    static String readBody(HttpExchange ex) throws IOException {
        return new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
    }

    static void respond(HttpExchange ex, int code, String body, String type) throws IOException {
        respondBytes(ex, code, body.getBytes(StandardCharsets.UTF_8), type);
    }

    static void respondBytes(HttpExchange ex, int code, byte[] body, String type) throws IOException {
        ex.getResponseHeaders().set("Content-Type", type);
        ex.sendResponseHeaders(code, body.length);
        try (OutputStream out = ex.getResponseBody()) { out.write(body); }
    }

    static void json(HttpExchange ex, int code, String body) throws IOException {
        respond(ex, code, body, "application/json; charset=utf-8");
    }

    static String json(String s) { return s; }

    static String escape(String s) {
        if (s == null) return "";
        String quoted = new com.google.gson.JsonPrimitive(s).toString();
        return quoted.substring(1, quoted.length() - 1);
    }
}

class AppException extends Exception {
    final int status;
    AppException(int status, String message) { super(message); this.status = status; }
}
