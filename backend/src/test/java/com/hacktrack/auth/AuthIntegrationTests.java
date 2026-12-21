package com.hacktrack.auth;

import static org.mockito.Mockito.*;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.hacktrack.colleges.entity.College;
import com.hacktrack.colleges.repository.CollegeRepository;
import com.hacktrack.common.enums.VerificationStatus;
import com.hacktrack.users.repository.UserRepository;
import java.time.Instant;
import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.test.web.servlet.*;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.*;

@SpringBootTest(properties = {"spring.datasource.url=${TEST_DB_URL}",
        "hacktrack.mail-from=recovery@example.invalid",
        "hacktrack.reset-url=https://example.invalid/reset-password"})
@AutoConfigureMockMvc
@org.springframework.context.annotation.Import(AuthIntegrationTests.AdminProbe.class)
@Transactional
class AuthIntegrationTests {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired CollegeRepository colleges;
    @Autowired UserRepository users;
    @Autowired PasswordEncoder encoder;
    @Autowired JwtEncoder signer;
    @Autowired JwtDecoder decoder;
    @Autowired JdbcClient db;

    final String password = UUID.randomUUID().toString();
    final String email = UUID.randomUUID() + "@example.invalid";
    final Map<String, Object> registration = new HashMap<>();

    @Test
    void publicRegistrationLookupExposesOnlyVerifiedCollegeOptions() throws Exception {
        var pending = new College();
        pending.setName("Pending " + UUID.randomUUID());
        colleges.saveAndFlush(pending);
        var department = new com.hacktrack.colleges.entity.Department();
        department.setCollege(colleges.findById((UUID) registration.get("collegeId")).orElseThrow());
        department.setName("Engineering");
        departments.saveAndFlush(department);
        var options = data(mvc.perform(get("/api/v1/colleges")).andExpect(status().isOk()));
        assertThat(options.toString()).doesNotContain(pending.getId().toString(), "email", "verifiedBy");
        assertThat(options.toString()).contains(registration.get("collegeId").toString(),
                department.getId().toString(), "Engineering");
    }

    @Autowired com.hacktrack.colleges.repository.DepartmentRepository departments;

    @MockitoBean JavaMailSender sender;
    @MockitoSpyBean RecoveryMail mail;

    @Test
    void credentialsAreRedactedInDiagnosticOutput() {
        String secret = UUID.randomUUID().toString();
        assertThat(new RecoveryController.Reset(secret, secret).toString()).isEqualTo("Reset[redacted]");
        assertThat(new AuthDtos.Login(email, secret).toString()).isEqualTo("Login[redacted]");
        assertThat(new AuthDtos.Tokens(secret, secret, 900, null).toString()).isEqualTo("Tokens[redacted]");
    }

    private void synchronousDelivery() {
        // Keep delivery in the test transaction so registration fixtures are visible.
        doAnswer(call -> {
            mail.deliver(call.getArgument(0));
            return null;
        }).when(mail).enqueue(anyString());
    }

    private String link() throws Exception {
        var body = send("forgot-password", Map.of("email", email)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isEmpty()).andReturn().getResponse().getContentAsString();
        var capture = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(sender).send(capture.capture());
        var message = capture.getValue();
        assertThat(message.getTo()).containsExactly(email);
        String token = message.getText().split("#token=")[1].split("\\s")[0];
        assertThat(token.length()).isEqualTo(43);
        assertThat(body.contains(token)).isFalse();
        clearInvocations(sender);
        return token;
    }

    private ResultActions reset(String token, String value) throws Exception {
        return send("reset-password", Map.of("token", token, "newPassword", value));
    }

    @Test
    void passwordChangeConsumesLinkAndRevokesEveryLogin() throws Exception {
        synchronousDelivery();
        var first = login();
        var credentials = Map.of("email", email, "password", password);
        var second = data(send("login", credentials));
        String token = link();
        var id = users.findByEmail(email).orElseThrow().getId();
        double seconds = db.sql("""
                SELECT EXTRACT(EPOCH FROM expires_at - clock_timestamp())
                FROM password_reset_tokens WHERE user_id = ? AND octet_length(token_hash) = 32
                """).param(id).query(Double.class).single();
        assertThat(seconds).isBetween(880.0, 900.0);
        reset(token, "short").andExpect(status().isBadRequest());
        reset(token, "é".repeat(40)).andExpect(status().isBadRequest());
        String next = UUID.randomUUID().toString();
        reset(token, next).andExpect(status().isOk());
        reset(token, password).andExpect(status().isBadRequest());
        for (var session : List.of(first, second)) {
            me(session.get("accessToken").asString()).andExpect(status().isUnauthorized());
            send("refresh", Map.of("refreshToken", session.get("refreshToken").asString()))
                    .andExpect(status().isUnauthorized());
        }
        send("login", credentials).andExpect(status().isUnauthorized());
        send("login", Map.of("email", email, "password", next)).andExpect(status().isOk());
        assertThat(encoder.matches(next, users.findByEmail(email).orElseThrow().getPasswordHash())).isTrue();
    }

    @Test
    void rejectsSupersededExpiredAndUnknownLinks() throws Exception {
        synchronousDelivery();
        login();
        String old = link();
        String current = link();
        reset(old, password).andExpect(status().isBadRequest());
        reset("x".repeat(43), password).andExpect(status().isBadRequest());
        reset("bad", password).andExpect(status().isBadRequest());
        db.sql("UPDATE password_reset_tokens SET expires_at = now() - interval '1 minute' WHERE user_id = ?")
                .param(users.findByEmail(email).orElseThrow().getId()).update();
        reset(current, UUID.randomUUID().toString()).andExpect(status().isBadRequest());
        send("login", Map.of("email", email, "password", password)).andExpect(status().isOk());
    }

    @Test
    void samePublicResponseAndThrottleForUnknownAccounts() throws Exception {
        synchronousDelivery();
        var unknown = Map.of("email", UUID.randomUUID() + "@example.invalid");
        String response = send("forgot-password", unknown).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        verifyNoInteractions(sender);
        login();
        send("forgot-password", Map.of("email", email)).andExpect(status().isOk())
                .andExpect(content().string(response));
        send("forgot-password", unknown).andExpect(status().isOk());
        send("forgot-password", unknown).andExpect(status().isOk());
        send("forgot-password", unknown).andExpect(status().isTooManyRequests());
    }

    @BeforeEach
    void setup() {
        College college = new College();
        college.setName("Test College");
        college.setVerificationStatus(VerificationStatus.VERIFIED);
        registration.put("collegeId", colleges.saveAndFlush(college).getId());
        registration.put("rollNumber", "42");
        registration.put("fullName", "Student Test");
        registration.put("email", email);
        registration.put("password", password);
    }

    private ResultActions send(String path, Object body) throws Exception {
        return mvc.perform(post("/api/v1/auth/" + path).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsBytes(body)));
    }

    private JsonNode data(ResultActions result) throws Exception {
        return json.readTree(result.andReturn().getResponse().getContentAsByteArray()).get("data");
    }

    private JsonNode login() throws Exception {
        send("register", registration).andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.role").value("student"))
                .andExpect(jsonPath("$.data.studentId").isNotEmpty())
                .andExpect(jsonPath("$.data.passwordHash").doesNotExist());
        return data(send("login", Map.of("email", email, "password", password)).andExpect(status().isOk()));
    }

    private ResultActions me(String token) throws Exception {
        return mvc.perform(get("/api/v1/users/me").header("Authorization", "Bearer " + token));
    }

    @Test
    void registrationAndCredentials() throws Exception {
        var tokens = login();
        var stored = users.findByEmail(email).orElseThrow();
        assertThat(stored.getPasswordHash()).startsWith("$2");
        assertThat(encoder.matches(password, stored.getPasswordHash())).isTrue();
        me(tokens.get("accessToken").asString()).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.email").value(email));
        registration.put("email", email.toUpperCase(Locale.ROOT));
        send("register", registration).andExpect(status().isConflict());
        send("login", Map.of("email", email, "password", UUID.randomUUID().toString()))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.success").value(false));
        stored.setActive(false);
        users.flush();
        me(tokens.get("accessToken").asString()).andExpect(status().isUnauthorized());
        send("login", Map.of("email", email, "password", password)).andExpect(status().isUnauthorized());
    }

    @Test
    void refusesPrivilegedRolesAndInvalidInput() throws Exception {
        for (String role : List.of("ADMIN", "ORGANIZER", "JURY", "COLLEGE_REPRESENTATIVE")) {
            registration.put("role", role);
            send("register", registration).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors.role").exists());
        }
        registration.remove("role");
        registration.put("roles", List.of("ADMIN"));
        send("register", registration).andExpect(status().isBadRequest());
        registration.remove("roles");
        registration.put("password", "x");
        send("register", registration).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.password").exists());
        registration.put("password", "é".repeat(40));
        send("register", registration).andExpect(status().isBadRequest());
        assertThat(users.existsByEmail(email)).isFalse();
    }

    @Test
    void rejectsMissingMalformedTamperedAndExpiredAccessTokens() throws Exception {
        mvc.perform(get("/api/v1/users/me")).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errors").exists());
        me("invalid").andExpect(status().isUnauthorized());
        String valid = login().get("accessToken").asString();
        var jwt = decoder.decode(valid);
        int i = valid.lastIndexOf('.') + 1;
        me(valid.substring(0, i) + (valid.charAt(i) == 'A' ? "B" : "A") + valid.substring(i + 1))
                .andExpect(status().isUnauthorized());
        var expired = JwtClaimsSet.builder().issuer("hacktrack").subject(jwt.getSubject())
                .claim("sid", jwt.getClaimAsString("sid"))
                .issuedAt(Instant.now().minusSeconds(300)).expiresAt(Instant.now().minusSeconds(120)).build();
        me(signer.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), expired))
                .getTokenValue()).andExpect(status().isUnauthorized());
        mvc.perform(patch("/api/v1/colleges/" + UUID.randomUUID() + "/verify")
                .header("Authorization", "Bearer " + valid)).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void rotationAndLogoutRevokeBothCredentials() throws Exception {
        var original = login();
        var first = Map.of("refreshToken", original.get("refreshToken").asString());
        var rotated = data(send("refresh", first).andExpect(status().isOk()));
        var next = Map.of("refreshToken", rotated.get("refreshToken").asString());
        assertThat(next).isNotEqualTo(first);
        send("refresh", first).andExpect(status().isUnauthorized());
        String access = rotated.get("accessToken").asString();
        me(access).andExpect(status().isOk());
        mvc.perform(post("/api/v1/auth/logout").header("Authorization", "Bearer " + access))
                .andExpect(status().isOk());
        me(access).andExpect(status().isUnauthorized());
        me(original.get("accessToken").asString()).andExpect(status().isUnauthorized());
        send("refresh", next).andExpect(status().isUnauthorized());
    }

    @Test
    void expiredSessionBlocksRefreshAndAccess() throws Exception {
        var tokens = login();
        String access = tokens.get("accessToken").asString();
        db.sql("""
                UPDATE auth_sessions SET created_at = now() - interval '2 days',
                    expires_at = now() - interval '1 day' WHERE id = ?
                """).param(UUID.fromString(decoder.decode(access).getClaimAsString("sid"))).update();
        send("refresh", Map.of("refreshToken", tokens.get("refreshToken").asString()))
                .andExpect(status().isUnauthorized());
        me(access).andExpect(status().isUnauthorized());
    }

    // Only mounted in this test context. Exercises the real admin path matcher.
    @org.springframework.web.bind.annotation.RestController
    static class AdminProbe {
        @org.springframework.web.bind.annotation.GetMapping("/api/v1/admin/probe")
        String probe() {
            return "ok";
        }
    }

    @Test
    void activeSessionUsesCurrentDatabasePermissions() throws Exception {
        String token = login().get("accessToken").asString();
        var id = UUID.fromString(decoder.decode(token).getSubject());
        var probe = get("/api/v1/admin/probe").header("Authorization", "Bearer " + token);
        mvc.perform(probe).andExpect(status().isForbidden());
        db.sql("INSERT INTO user_roles (user_id, role_id) SELECT ?, id FROM roles WHERE name = 'ADMIN'")
                .param(id).update();
        mvc.perform(probe).andExpect(status().isOk());
        db.sql("DELETE FROM user_roles WHERE user_id = ? AND role_id = (SELECT id FROM roles WHERE name = 'ADMIN')")
                .param(id).update();
        mvc.perform(probe).andExpect(status().isForbidden());
    }

    @Test
    void logoutIsScopedToTheCurrentLogin() throws Exception {
        String first = login().get("accessToken").asString();
        String second = data(send("login", Map.of("email", email, "password", password)))
                .get("accessToken").asString();
        mvc.perform(post("/api/v1/auth/logout").header("Authorization", "Bearer " + first))
                .andExpect(status().isOk());
        me(first).andExpect(status().isUnauthorized());
        me(second).andExpect(status().isOk());
    }

    @Test
    void restrictsCorsOrigins() throws Exception {
        String origin = "http://127.0.0.1:5173";
        mvc.perform(options("/api/v1/users/me").header("Origin", origin)
                .header("Access-Control-Request-Method", "GET")).andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", origin));
        mvc.perform(options("/api/v1/users/me").header("Origin", "https://example.invalid")
                .header("Access-Control-Request-Method", "GET")).andExpect(status().isForbidden());
    }
}
