import io.javalin.Javalin;
import io.javalin.http.staticfiles.Location;
import org.example.auth.AuthController;
import org.example.config.Database;
import org.example.middleware.AuthMiddleware;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;

void main(String[] args) {

    // initialize database
    Database.init();

    Javalin app = Javalin.create(config -> {
        config.http.defaultContentType = "application/json";

        config.bundledPlugins.enableCors(cors -> {
            cors.addRule(it -> it.anyHost());
        });
        // static file rendering
        config.staticFiles.add(staticFiles -> {
            staticFiles.hostedPath = "/";
            staticFiles.directory = "/static";
            staticFiles.location = Location.CLASSPATH;
        });
    }).start(8080);

    // ==== PUBLIC ROUTE ====

    app.get("/auth/setup-needed", ctx -> {
        try(Connection conn = Database.getConnection();
            Statement stmt = conn.createStatement();
            ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM users")) {

            boolean needsSetup = rs.next() && rs.getInt(1) == 0;
            ctx.json(Map.of("needsSetup", needsSetup));

        }
    });

    app.get("/health", ctx -> {
        ctx.json(Map.of(
                "status" , "ok",
                "message", "ZipBase is running",
                "version", "1.0.0",
                "database","connected"
        ));
    });

    app.post("/auth/register", AuthController::register);
    app.post("/auth/login", AuthController::login);

    // ==== PROTECTED ROUTES ====

    app.before("/api/*", AuthMiddleware::requireAuth);

    IO.println("🚀 ZipBase running on http://localhost:8080");
    IO.println("📍 Health check: http://localhost:8080/health");

    // Graceful shutdown
    Runtime.getRuntime().addShutdownHook(new Thread(() -> {
        IO.println("\n🛑 shutting down");
        Database.close();
        app.stop();
    }));

}