package org.example.auth;

import io.javalin.http.Context;
import java.util.Map;

public class AuthController {

    public static void register(Context ctx) {
        try {
            // parsing request body
            Map<String, String> body = ctx.bodyAsClass(Map.class);
            String email = body.get("email");
            String username = body.get("username");
            String password = body.get("password");

            // validation
            if (email == null || email.isBlank()) {
                ctx.status(400).json(Map.of("error", "Email is required"));
                return;
            }
            if (username == null || username.isBlank()) {
                ctx.status(400).json(Map.of("error", "Username is required"));
                return;
            }
            if (password == null || password.length() < 6) {
                ctx.status(400).json(Map.of("error", "Password must be at least 6 characters"));
                return;
            }

            // check if the user exists
            User existingUser = UserRepository.findByEmail(email);
            if (existingUser != null) {
                ctx.status(409).json(Map.of("error", "User with this email already exists"));
                return;
            }
            User user = UserRepository.createUser(email, username, password);

            String token = JWTService.generateToken(user.getId(), user.getEmail());

            ctx.status(201).json(Map.of(
                    "message", "User registered successfully",
                    "token", token,
                    "user",  Map.of(
                            "id", user.getId(),
                            "email", user.getEmail(),
                            "username", user.getUsername()
                    )
            ));
            IO.print("✅ New user registered: " + email);

        } catch (Exception e) {
            System.err.println("❌ Registration error: " + e.getMessage());
            ctx.status(500).json(Map.of("error", "Registration failed: " + e.getMessage()));
        }
    }

    public static void login(Context ctx) {
        try {
            Map<String, String> body = ctx.bodyAsClass(Map.class);
            String email = body.get("email");
            String password = body.get("password");

            if (email == null || email.isBlank()) {
                ctx.status(400).json(Map.of("error", "Email is required"));
                return;
            }
            if (password == null || password.isBlank()) {
                ctx.status(400).json(Map.of("error", "Password id required"));
                return;
            }

            User user = UserRepository.findByEmail(email);
            if (user == null) {
                ctx.status(400).json(Map.of("error", "Invalid email or password"));
                return;
            }
            if (!UserRepository.verifyPassword(password, user.getPasswordHash())) {
                ctx.status(401).json(Map.of("error", "Invalid email or password"));
                return;
            }

            String token = JWTService.generateToken(user.getId(), user.getEmail());

            ctx.json(Map.of(
                    "message", "Login successful",
                    "token", token,
                    "user", Map.of(
                            "id", user.getId(),
                            "email", user.getEmail(),
                            "username", user.getUsername()
                    )
            ));

            IO.println("✅ User logged in: " + email);

        } catch (Exception e) {
            System.err.println("❌ Login failed: " + e.getMessage());
            ctx.status(500).json(Map.of("error", "Login failed: " + e.getMessage()));
        }
    }

}
