package com.hacktrack.auth;

import static com.hacktrack.auth.AuthDtos.*;

import java.nio.charset.StandardCharsets;
import java.security.*;
import java.time.Instant;
import java.util.*;
import java.util.function.Function;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Component;

@Component
public class Sessions {
    private static final long ACCESS_SECONDS = 900;
    private final SecureRandom random = new SecureRandom();
    private final JdbcClient db;
    private final JwtEncoder signer;

    Sessions(JdbcClient db, JwtEncoder signer) {
        this.db = db;
        this.signer = signer;
    }

    String newToken() {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    byte[] hash(String token) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.US_ASCII));
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException(impossible);
        }
    }

    Tokens open(Profile user) {
        var id = UUID.randomUUID();
        String token = newToken();
        db.sql("""
                INSERT INTO auth_sessions (id,user_id,refresh_hash,expires_at)
                VALUES (?,?,?,CURRENT_TIMESTAMP + INTERVAL '7 days')
                """).params(id, user.userId(), hash(token)).update();
        return issue(id, token, user);
    }

    private record Session(UUID id, UUID userId) {}

    Tokens rotate(String previous, Function<UUID, Profile> loadUser) {
        String next = newToken();
        // Compare and replace under the row lock. Only one concurrent refresh can succeed.
        Session session = db.sql("""
                UPDATE auth_sessions SET refresh_hash = ?
                WHERE refresh_hash = ? AND revoked_at IS NULL AND expires_at > CURRENT_TIMESTAMP
                RETURNING id, user_id
                """).params(hash(next), hash(previous))
                .query((rs, row) -> new Session(rs.getObject(1, UUID.class), rs.getObject(2, UUID.class)))
                .optional().orElseThrow(AuthService::unauthorized);
        return issue(session.id(), next, loadUser.apply(session.userId()));
    }

    public void revokeAll(UUID userId) {
        db.sql("UPDATE auth_sessions SET revoked_at = CURRENT_TIMESTAMP WHERE user_id = ? AND revoked_at IS NULL")
                .param(userId).update();
    }

    void revoke(UUID session) {
        db.sql("UPDATE auth_sessions SET revoked_at = CURRENT_TIMESTAMP WHERE id = ? AND revoked_at IS NULL")
                .param(session).update();
    }

    public List<String> currentRoles(Jwt jwt) {
        UUID sid;
        UUID user;
        try {
            sid = UUID.fromString(jwt.getClaimAsString("sid"));
            user = UUID.fromString(jwt.getSubject());
        } catch (IllegalArgumentException | NullPointerException ex) {
            return List.of();
        }
        return db.sql("""
                SELECT r.name FROM auth_sessions s
                JOIN users u ON u.id = s.user_id
                JOIN user_roles ur ON ur.user_id = u.id
                JOIN roles r ON r.id = ur.role_id
                WHERE s.id = ? AND u.id = ? AND u.is_active
                  AND s.revoked_at IS NULL AND s.expires_at > CURRENT_TIMESTAMP
                  AND (r.name <> 'COLLEGE_REPRESENTATIVE' OR EXISTS (
                      SELECT 1 FROM college_representatives cr JOIN colleges c ON c.id = cr.college_id
                      WHERE cr.user_id = u.id AND cr.verification_status = 'VERIFIED'
                        AND c.verification_status = 'VERIFIED'))
                """).params(sid, user).query(String.class).list();
    }

    private Tokens issue(UUID id, String token, Profile user) {
        Instant now = Instant.now();
        var claims = JwtClaimsSet.builder().issuer("hacktrack").subject(user.userId().toString())
                .issuedAt(now).expiresAt(now.plusSeconds(ACCESS_SECONDS)).id(UUID.randomUUID().toString())
                .claim("sid", id.toString()).claim("roles", user.roles()).build();
        var header = JwsHeader.with(MacAlgorithm.HS256).build();
        var access = signer.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return new Tokens(access, token, ACCESS_SECONDS, user);
    }
}
