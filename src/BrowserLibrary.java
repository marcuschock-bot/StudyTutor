import com.sun.net.httpserver.HttpExchange;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.HexFormat;

final class BrowserLibrary {
    private static final String COOKIE = "__Host-studytutor";
    private static final SecureRandom RANDOM = new SecureRandom();
    static final boolean ENABLED = "1".equals(System.getenv("STUDYTUTOR_PRIVATE_LIBRARIES"))
        || Files.exists(App.ROOT.resolve(".private-libraries"));

    private static String token(HttpExchange ex) {
        String cookies = ex.getRequestHeaders().getFirst("Cookie");
        if (cookies != null) {
            for (String entry : cookies.split(";")) {
                String value = entry.strip();
                if (value.matches(COOKIE + "=[0-9a-f]{64}")) return value.substring(COOKIE.length() + 1);
            }
        }
        return null;
    }

    static void start(HttpExchange ex) throws Exception {
        if (ENABLED && token(ex) == null) {
            byte[] bytes = new byte[32];
            RANDOM.nextBytes(bytes);
            ex.getResponseHeaders().set("Set-Cookie", COOKIE + "=" + HexFormat.of().formatHex(bytes)
                + "; Path=/; Secure; HttpOnly; SameSite=Strict; Max-Age=31536000");
        }
        App.json(ex, 200, "{\"privateLibrary\":" + ENABLED + "}");
    }

    static Path directory(HttpExchange ex) throws Exception {
        Path data = App.ROOT.resolve("data");
        if (!ENABLED) return data;
        String token = token(ex);
        if (token == null) throw new AppException(401, "Refresh the page and allow cookies to open your library.");
        byte[] digest = MessageDigest.getInstance("SHA-256").digest(HexFormat.of().parseHex(token));
        return data.resolve("browsers").resolve(HexFormat.of().formatHex(digest));
    }
}
