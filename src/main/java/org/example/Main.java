import io.javalin.Javalin;

void main() {

    Javalin app = Javalin.create(config -> {
        config.http.defaultContentType = "application/json";
    }).start(8080);

    app.get("/health", ctx -> {
        ctx.json(Map.of(
                "status" , "ok",
                "message", "ZipBase is running",
                "version", "1.0.0"
        ));
    });

    IO.println("ZipBase is running at http://www.localhost:8080");
    IO.println("Health check: http://www.localhost:8080/health");
}