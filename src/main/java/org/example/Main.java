import io.javalin.Javalin;
import org.example.config.Database;

void main(String[] args) {

    // initialize database
    Database.init();

    Javalin app = Javalin.create(config -> {
        config.http.defaultContentType = "application/json";
    }).start(8080);

    app.get("/health", ctx -> {
        ctx.json(Map.of(
                "status" , "ok",
                "message", "ZipBase is running",
                "version", "1.0.0",
                "database","connected"
        ));
    });

    IO.println("🚀 ZipBase running on http://localhost:8080");
    IO.println("📍 Health check: http://localhost:8080/health");

    // Graceful shutdown
    Runtime.getRuntime().addShutdownHook(new Thread(() -> {
        IO.println("\n🛑 shutting down");
        Database.close();
        app.stop();
    }));

}