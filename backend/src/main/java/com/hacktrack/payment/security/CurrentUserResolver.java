package com.hacktrack.payment.security;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@Component
public class CurrentUserResolver {

    private final JdbcTemplate jdbc;

    public CurrentUserResolver(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public UUID resolveUserId(Authentication auth) {
        if (auth == null || !auth.isAuthenticated() || auth.getName() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required");
        }
        String principalName = auth.getName();
        try {
            return UUID.fromString(principalName);
        } catch (IllegalArgumentException ignored) {
            List<UUID> ids = jdbc.query(
                    "SELECT id FROM users WHERE LOWER(email) = LOWER(?)",
                    (rs, rowNum) -> UUID.fromString(rs.getString("id")),
                    principalName
            );
            return ids.stream().findFirst()
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));
        }
    }

    public UUID resolveStudentId(Authentication auth) {
        UUID userId = resolveUserId(auth);
        List<UUID> ids = jdbc.query(
                "SELECT id FROM students WHERE user_id = ?",
                (rs, rowNum) -> UUID.fromString(rs.getString("id")),
                userId
        );
        return ids.stream().findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Student profile not found"));
    }
}