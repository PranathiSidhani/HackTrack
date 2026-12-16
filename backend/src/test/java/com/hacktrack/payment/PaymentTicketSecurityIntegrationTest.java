package com.hacktrack.payment;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.datasource.url=${TEST_DB_URL}")
@AutoConfigureMockMvc
class PaymentTicketSecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtEncoder jwtEncoder;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private TransactionTemplate txTemplate;

    private record AuthenticatedUserFixture(
            UUID collegeId,
            UUID userId,
            UUID studentId,
            UUID sessionId,
            String bearerToken
    ) {}

    private AuthenticatedUserFixture createAuthenticatedUser(String roleName, boolean createStudentProfile) {
        return txTemplate.execute(status -> {
            UUID collegeId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();
            UUID studentId = createStudentProfile ? UUID.randomUUID() : null;
            UUID sessionId = UUID.randomUUID();
            String suffix = UUID.randomUUID().toString().substring(0, 8);
            Instant now = Instant.now();
            Timestamp ts = Timestamp.from(now);

            jdbc.update("""
                    INSERT INTO users (id, full_name, email, password_hash, is_active, is_email_verified, created_at, updated_at)
                    VALUES (?, ?, ?, '$2a$12$dummyhashdummyhashdummyhashdummyhashdummyhashdummyha', true, true, ?, ?)
                    """, userId, "Sec User " + suffix, "sec_" + suffix + "@example.invalid", ts, ts);

            UUID roleId = jdbc.queryForObject("SELECT id FROM roles WHERE name = ?", UUID.class, roleName);
            jdbc.update("INSERT INTO user_roles (user_id, role_id) VALUES (?, ?)", userId, roleId);

            if (createStudentProfile) {
                jdbc.update("""
                        INSERT INTO colleges (id, name, city, state, country, email, verification_status, created_at, updated_at)
                        VALUES (?, ?, 'Hyderabad', 'Telangana', 'India', ?, 'VERIFIED', ?, ?)
                        """, collegeId, "Sec College " + suffix, "sec_col_" + suffix + "@example.invalid", ts, ts);

                jdbc.update("""
                        INSERT INTO students (id, user_id, college_id, roll_number, course, graduation_year, verification_status, created_at, updated_at)
                        VALUES (?, ?, ?, ?, 'B.Tech', 2027, 'VERIFIED', ?, ?)
                        """, studentId, userId, collegeId, "SEC_" + suffix, ts, ts);
            }

            byte[] refreshHash32 = new byte[32];
            java.nio.ByteBuffer.wrap(refreshHash32)
                    .putLong(sessionId.getMostSignificantBits())
                    .putLong(sessionId.getLeastSignificantBits());
            jdbc.update("""
                    INSERT INTO auth_sessions (id, user_id, refresh_hash, expires_at, created_at)
                    VALUES (?, ?, ?, ?, ?)
                    """, sessionId, userId, refreshHash32, Timestamp.from(now.plus(1, ChronoUnit.DAYS)), ts);

            var claims = JwtClaimsSet.builder()
                    .issuer("hacktrack")
                    .subject(userId.toString())
                    .claim("sid", sessionId.toString())
                    .issuedAt(now)
                    .expiresAt(now.plus(1, ChronoUnit.HOURS))
                    .build();
            String token = jwtEncoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();

            return new AuthenticatedUserFixture(createStudentProfile ? collegeId : null, userId, studentId, sessionId, "Bearer " + token);
        });
    }

    private void cleanupUser(AuthenticatedUserFixture f) {
        txTemplate.executeWithoutResult(status -> {
            jdbc.update("DELETE FROM ticket_validation_logs WHERE validator_user_id = ?", f.userId);
            jdbc.update("DELETE FROM auth_sessions WHERE id = ?", f.sessionId);
            if (f.studentId != null) {
                jdbc.update("DELETE FROM students WHERE id = ?", f.studentId);
            }
            jdbc.update("DELETE FROM user_roles WHERE user_id = ?", f.userId);
            jdbc.update("DELETE FROM users WHERE id = ?", f.userId);
            if (f.collegeId != null) {
                jdbc.update("DELETE FROM colleges WHERE id = ?", f.collegeId);
            }
        });
    }

    @Test
    void enforcesRuntimeRoleAuthorizationAcrossPaymentAndTicketEndpoints() throws Exception {
        AuthenticatedUserFixture student = createAuthenticatedUser("STUDENT", true);
        AuthenticatedUserFixture organizer = createAuthenticatedUser("ORGANIZER", false);
        AuthenticatedUserFixture admin = createAuthenticatedUser("ADMIN", false);

        try {
            mockMvc.perform(get("/api/v1/tickets/my"))
                    .andExpect(status().isUnauthorized());

            String scanJson = """
                    {"qrToken":"HT-FAKE.deadbeef","hackathonId":"%s","checkpointId":"%s"}
                    """.formatted(UUID.randomUUID(), UUID.randomUUID());

            mockMvc.perform(post("/api/v1/tickets/validate")
                            .header("Authorization", student.bearerToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(scanJson))
                    .andExpect(status().isForbidden());

            mockMvc.perform(post("/api/v1/tickets/check-in")
                            .header("Authorization", student.bearerToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(scanJson))
                    .andExpect(status().isForbidden());

            mockMvc.perform(get("/api/v1/payments/my")
                            .header("Authorization", organizer.bearerToken))
                    .andExpect(status().isForbidden());

            mockMvc.perform(post("/api/v1/payments/orders")
                            .header("Authorization", organizer.bearerToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"registrationId\":\"" + UUID.randomUUID() + "\"}"))
                    .andExpect(status().isForbidden());

            mockMvc.perform(get("/api/v1/tickets/my")
                            .header("Authorization", organizer.bearerToken))
                    .andExpect(status().isForbidden());

            mockMvc.perform(post("/api/v1/tickets/" + UUID.randomUUID() + "/regenerate")
                            .header("Authorization", organizer.bearerToken))
                    .andExpect(status().isForbidden());

            mockMvc.perform(get("/api/v1/tickets/my")
                            .header("Authorization", student.bearerToken))
                    .andExpect(status().isOk());

            mockMvc.perform(get("/api/v1/payments/my")
                            .header("Authorization", student.bearerToken))
                    .andExpect(status().isOk());

            mockMvc.perform(post("/api/v1/tickets/validate")
                            .header("Authorization", organizer.bearerToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(scanJson))
                    .andExpect(status().isOk());

            int adminCheckInStatus = mockMvc.perform(post("/api/v1/tickets/check-in")
                            .header("Authorization", admin.bearerToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(scanJson))
                    .andReturn()
                    .getResponse()
                    .getStatus();
            assertThat(adminCheckInStatus).isNotIn(401, 403);
        } finally {
            cleanupUser(student);
            cleanupUser(organizer);
            cleanupUser(admin);
        }
    }
}