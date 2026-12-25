package ui;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

/**
 * Serves the static GUI pages in {@code pages/} over http://127.0.0.1:&lt;port&gt;/ for the UI tests.
 *
 * <p>The pages share session and account state through {@code localStorage}. Browsers treat
 * {@code file://} origins inconsistently for storage, so the tests use this tiny embedded server
 * instead of opening the HTML files directly.</p>
 */
final class PagesServer {

    private static final Map<String, String> CONTENT_TYPES = Map.of(
            "html", "text/html; charset=utf-8",
            "css", "text/css; charset=utf-8",
            "js", "application/javascript; charset=utf-8",
            "png", "image/png",
            "jpg", "image/jpeg",
            "svg", "image/svg+xml"
    );

    private final HttpServer server;
    private final Path pagesDir;

    private PagesServer(HttpServer server, Path pagesDir) {
        this.server = server;
        this.pagesDir = pagesDir;
    }

    static PagesServer start() {
        Path pagesDir = repoRoot().resolve("pages");
        if (!Files.isDirectory(pagesDir)) {
            throw new IllegalStateException("Pages directory not found: " + pagesDir);
        }
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.createContext("/", exchange -> handle(exchange, pagesDir));
            server.setExecutor(null);
            server.start();
            return new PagesServer(server, pagesDir);
        } catch (IOException e) {
            throw new IllegalStateException("Could not start the local pages server", e);
        }
    }

    String baseUrl() {
        return "http://127.0.0.1:" + server.getAddress().getPort() + "/";
    }

    void stop() {
        server.stop(0);
    }

    static Path repoRoot() {
        Path dir = Path.of("").toAbsolutePath();
        for (int i = 0; i < 8 && dir != null; i++) {
            if (Files.isRegularFile(dir.resolve(Path.of("pages", "app-state.js")))) {
                return dir;
            }
            dir = dir.getParent();
        }
        throw new IllegalStateException("Could not find repository root (pages/app-state.js) starting from "
                + Path.of("").toAbsolutePath());
    }

    private static void handle(HttpExchange exchange, Path pagesDir) {
        try {
            String requestPath = exchange.getRequestURI().getPath();
            if (requestPath == null || requestPath.equals("/")) {
                requestPath = "/login.html";
            }
            String relative = requestPath.startsWith("/") ? requestPath.substring(1) : requestPath;
            if (relative.contains("..")) {
                respond(exchange, 400, "text/plain; charset=utf-8", "Bad request".getBytes(StandardCharsets.UTF_8));
                return;
            }
            Path file = pagesDir.resolve(relative).normalize();
            if (!file.startsWith(pagesDir) || !Files.isRegularFile(file)) {
                respond(exchange, 404, "text/plain; charset=utf-8", "Not found".getBytes(StandardCharsets.UTF_8));
                return;
            }
            String fileName = file.getFileName().toString();
            int dot = fileName.lastIndexOf('.');
            String extension = dot >= 0 ? fileName.substring(dot + 1).toLowerCase() : "";
            String contentType = CONTENT_TYPES.getOrDefault(extension, "application/octet-stream");
            respond(exchange, 200, contentType, Files.readAllBytes(file));
        } catch (Exception e) {
            try {
                respond(exchange, 500, "text/plain; charset=utf-8",
                        ("Server error: " + e.getMessage()).getBytes(StandardCharsets.UTF_8));
            } catch (IOException ignored) {
                // Nothing else can be done for a broken exchange.
            }
        } finally {
            exchange.close();
        }
    }

    private static void respond(HttpExchange exchange, int status, String contentType, byte[] body) throws IOException {
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        exchange.sendResponseHeaders(status, body.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(body);
        }
    }
}
