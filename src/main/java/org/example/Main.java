package org.example;

import io.javalin.Javalin;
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

        // Admin UI routes
        app.get("/_", ctx -> {
            InputStream is = Main.class.getResourceAsStream("/static/admin/login.html");
            String html = new String(is.readAllBytes(), StandardCharsets.UTF_8);
            ctx.html(html);
        });

        app.get("/_/", ctx -> {
            InputStream is = Main.class.getResourceAsStream("/static/admin/login.html");
            String html = new String(is.readAllBytes(), StandardCharsets.UTF_8);
            ctx.html(html);
        });

        app.get("/_/dashboard", ctx -> {
            InputStream is = Main.class.getResourceAsStream("/static/admin/dashboard.html");
            String html = new String(is.readAllBytes(), StandardCharsets.UTF_8);
            ctx.html(html);
        });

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