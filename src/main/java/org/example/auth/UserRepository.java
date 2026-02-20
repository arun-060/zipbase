package org.example.auth;

import org.example.config.Database;
import org.mindrot.jbcrypt.BCrypt;

import java.sql.*;
import java.util.UUID;

public class UserRepository {
    public static User createUser(String email, String username, String password) throws SQLException {
        String id = UUID.randomUUID().toString();
        String passwordHash = BCrypt.hashpw(password, BCrypt.gensalt());

        String sql = "INSERT INTO users (id, email, username, password_hash) VALUES (?, ?, ?, ?)";

        try (Connection conn = Database.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, id);
            stmt.setString(2, email);
            stmt.setString(3, username);
            stmt.setString(4, passwordHash);
            stmt.executeUpdate();

            return new User(id, email, username, passwordHash);
        }
    }

    public static User findByEmail(String email) throws SQLException {
        String sql = "SELECT * FROM users WHERE email = ?";

        try (Connection conn = Database.getConnection();
            PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, email);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                User user = new User(
                        rs.getString("id"),
                        rs.getString("email"),
                        rs.getString("username"),
                        rs.getString("password_hash")
                );
                user.setCreatedAt(rs.getString("created_at"));
                user.setUpdatedAt(rs.getString("updated_at"));

                return user;
            }
            return null;
        }
    }

    public static boolean verifyPassword(String password, String passwordHash) {
        return BCrypt.checkpw(password, passwordHash);
    }
}
