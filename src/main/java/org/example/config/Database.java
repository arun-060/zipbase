package org.example.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

public class Database {
    private static HikariDataSource dataSource;
    private static final String DB_PATH = "./data/zipbase.db";

    public static void init() {
        try {
            // create data directory if it doesn't exist
            Path dataDir = Path.of("./data");
            if (!Files.exists(dataDir)) {
                Files.createDirectories(dataDir);
                IO.println("📁 Created data directory");
            }

            // configure HikariCP
            HikariConfig config = new HikariConfig();
            config.setJdbcUrl("jdbc:sqlite:" + DB_PATH);
            config.setMaximumPoolSize(10);
            config.setConnectionTimeout(30000);

            dataSource = new HikariDataSource(config);

            try (Connection conn = dataSource.getConnection();
                Statement stmt = conn.createStatement()) {
                stmt.execute("PRAGMA journal_mode=WAL;");
                stmt.execute("PRAGMA synchronous=NORMAL;");
                stmt.execute("PRAGMA cache_size=1000;");
            }

            createInitialSchema();
            IO.println("✅ Database initialized: " + DB_PATH);

        } catch (Exception e) {
            System.err.println("❌ Database initialization failed: " + e.getMessage());
            throw new RuntimeException(e);
        }
    }

    private static void createInitialSchema() throws SQLException {
        try (Connection conn = dataSource.getConnection();
            Statement stmt = conn.createStatement()) {
            stmt.execute("""
                CREATE TABLE IF NOT EXISTS users (
                    id TEXT PRIMARY KEY,
                    email TEXT UNIQUE NOT NULL,
                    username TEXT UNIQUE NOT NULL,
                    password_hash TEXT NOT NULL,
                    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
                    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP
                )
            """);
        }
        IO.println("✅ Created users table");
    }

    public static Connection getConnection() throws SQLException {
        return dataSource.getConnection();
    }

    public static void close() {
        if (dataSource != null && !dataSource.isClosed()) {
            dataSource.close();
            IO.println("📪 Database connection closed");
        }
    }

}
