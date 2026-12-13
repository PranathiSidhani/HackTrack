package com.hacktrack.auth;

import static org.springframework.http.HttpStatus.*;

import com.hacktrack.users.repository.UserRepository;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
class PasswordRecovery {
    private final Sessions sessions;
    private final JdbcClient db;
    private final UserRepository users;
    private final PasswordEncoder encoder;

    PasswordRecovery(Sessions sessions, JdbcClient db, UserRepository users, PasswordEncoder encoder) {
        this.sessions = sessions;
        this.db = db;
        this.users = users;
        this.encoder = encoder;
    }

    String issue(String email) {
        String token = sessions.newToken();
        int written = db.sql("""
                INSERT INTO password_reset_tokens (user_id, token_hash)
                SELECT id, ? FROM users WHERE email = ? AND is_active
                ON CONFLICT (user_id) DO UPDATE SET token_hash = EXCLUDED.token_hash,
                                                    expires_at = EXCLUDED.expires_at
                """).params(sessions.hash(token), email).update();
        return written == 1 ? token : null;
    }

    @Transactional
    public void reset(String token, String password) {
        if (AuthService.tooLong(password)) {
            throw new ResponseStatusException(BAD_REQUEST, "Password exceeds 72 UTF-8 bytes");
        }
        byte[] hash = sessions.hash(token);
        UUID id = db.sql("""
                SELECT u.id FROM users u JOIN password_reset_tokens t ON u.id = t.user_id
                WHERE t.token_hash = ? AND t.expires_at > clock_timestamp() AND u.is_active
                FOR UPDATE OF u
                """).param(hash).query(UUID.class).optional().orElseThrow(PasswordRecovery::invalid);
        // Recheck after acquiring the account lock. A concurrent request may have replaced the link.
        if (db.sql("""
                DELETE FROM password_reset_tokens
                WHERE user_id = ? AND token_hash = ? AND expires_at > clock_timestamp()
                """).params(id, hash).update() != 1) {
            throw invalid();
        }
        var user = users.findById(id).orElseThrow(PasswordRecovery::invalid);
        user.setPasswordHash(encoder.encode(password));
        users.flush();
        sessions.revokeAll(id);
    }

    private static ResponseStatusException invalid() {
        return new ResponseStatusException(BAD_REQUEST, "Invalid or expired reset link. Request a new link.");
    }
}
