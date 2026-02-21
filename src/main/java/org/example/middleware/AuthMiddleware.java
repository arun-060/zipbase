package org.example.middleware;

import io.javalin.http.Context;
import org.example.auth.JWTService;

import java.util.Map;

public class AuthMiddleware {
    public static void requireAuth(Context ctx) {
        String authHeader = ctx.header("Authorization");

        if (authHeader == null || authHeader.startsWith("Bearer ")) {
            ctx.status(401).json(Map.of("error", "No token provided"));
            return;
        }
        String token = authHeader.substring(7); // Remove "Bearer " prefix
        String userId = JWTService.getUserIdFromToken(token);

        if (userId == null) {
            ctx.status(401).json(Map.of("error", "Invalid or expired token"));
            return;
        }

        // Store userId in context for use in handlers
        ctx.attribute("userId", userId);
    }
}
