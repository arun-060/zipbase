package org.example;

import io.javalin.Javalin;
import io.javalin.http.Context;
import io.javalin.http.staticfiles.Location;
import org.example.auth.AuthController;
import org.example.config.Database;
import org.example.middleware.AuthMiddleware;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.Map;

public class Main {

    // Helper method with error handling
    private static void serveHtml(Context ctx, String filename) {
        try {
            InputStream is = Main.class.getResourceAsStream("/static/admin/" + filename);
            if (is == null) {
                // File not found - show error
                ctx.status(404).result("File not found: " + filename);
                System.err.println("❌ File not found: /static/admin/" + filename);
                System.err.println("Make sure file exists at: src/main/resources/static/admin/" + filename);
                return;
            }
            String html = new String(is.readAllBytes(), StandardCharsets.UTF_8);
            ctx.html(html);
        } catch (Exception e) {
            ctx.status(500).result("Error loading file: " + e.getMessage());
            System.err.println("❌ Error: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public static void main(String[] args) {
        Database.init();

        Javalin app = Javalin.create(config -> {
            config.http.defaultContentType = "application/json";
            config.bundledPlugins.enableCors(cors -> {
                cors.addRule(it -> it.anyHost());
            });
            config.staticFiles.add(staticFiles -> {
                staticFiles.hostedPath = "/";
                staticFiles.directory = "/static";
                staticFiles.location = Location.CLASSPATH;
            });
        }).start(8080);

        // Admin UI routes - using helper method
        app.get("/_", ctx -> serveHtml(ctx, "login.html"));
        app.get("/_/", ctx -> serveHtml(ctx, "login.html"));
        app.get("/_/dashboard", ctx -> serveHtml(ctx, "dashboard.html"));

        // API routes
        app.get("/health", ctx -> {
            ctx.json(Map.of(
                    "status", "ok",
                    "message", "ZipBase is running",
                    "version", "1.0.0",
                    "database", "connected"
            ));
        });

        app.get("/auth/setup-needed", ctx -> {
            try(Connection conn = Database.getConnection();
                Statement stmt = conn.createStatement();
                ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM users")) {
                boolean needsSetup = rs.next() && rs.getInt(1) == 0;
                ctx.json(Map.of("needsSetup", needsSetup));
            }
        });

        app.post("/auth/register", AuthController::register);
        app.post("/auth/login", AuthController::login);

        app.before("/api/*", AuthMiddleware::requireAuth);

        app.get("/api/me", ctx -> {
            String userId = ctx.attribute("userId");
            ctx.json(Map.of(
                    "message", "You are authenticated!",
                    "userId", userId
            ));
        });

        IO.println("🚀 ZipBase running on http://localhost:8080");
        IO.println("🔐 Admin panel: http://localhost:8080/_");

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            IO.println("\n🛑 shutting down");
            Database.close();
            app.stop();
        }));
    }
}