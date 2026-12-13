package com.hacktrack;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

import com.hacktrack.auth.AuthDtos.Login;
import com.hacktrack.users.entity.User;
import jakarta.validation.Validator;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.MockMvcPrint;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;
import com.hacktrack.users.repository.*;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.support.TransactionTemplate;

// Explicitly selected with -Dtest=LocalAdminProvisioner. Never packaged with the application.
@EnabledIfEnvironmentVariable(named = "DB_URL",
        matches = "jdbc:postgresql://127[.]0[.]0[.]1:5432/hacktrack(_test)?")
@EnabledIfEnvironmentVariable(named = "PROVISION_LOCAL_ADMIN", matches = "yes")
@SpringBootTest
@AutoConfigureMockMvc(print = MockMvcPrint.NONE)
class LocalAdminProvisioner {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired Validator validator;
    @Autowired TransactionTemplate tx;
    @Autowired UserRepository users;
    @Autowired RoleRepository roles;
    @Autowired PasswordEncoder encoder;
    @Autowired JdbcClient db;

    @Test
    void createFirstLocalAdministrator() {
        String email = System.getenv().getOrDefault("LOCAL_ADMIN_EMAIL", "").strip().toLowerCase(Locale.ROOT);
        String password = System.getenv().getOrDefault("LOCAL_ADMIN_PASSWORD", "");
        if (!email.matches("[^\\s@]+@[^\\s@]+[.][^\\s@]+") || email.length() > 255
                || !validator.validateValue(Login.class, "email", email).isEmpty()) {
            throw new IllegalArgumentException("Invalid administrator email");
        }
        if (password.isBlank() || password.length() < 16 || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException("Administrator password must be 16+ characters and at most 72 UTF-8 bytes");
        }
        tx.executeWithoutResult(status -> {
            if (!db.sql("""
                    SELECT inet_server_addr() = '127.0.0.1'::inet AND current_database() IN ('hacktrack','hacktrack_test')
                    """).query(Boolean.class).single()) throw new IllegalStateException("Local development only");
            db.sql("SELECT pg_advisory_xact_lock(hashtext('hacktrack.admin.writes'))").query((rs, n) -> true).single();
            if (db.sql("""
                    SELECT EXISTS (SELECT 1 FROM user_roles ur JOIN roles r ON r.id=ur.role_id WHERE r.name='ADMIN')
                    """).query(Boolean.class).single()) {
                throw new IllegalStateException("Administrator already exists. No changes made.");
            }
            if (users.existsByEmail(email)) {
                throw new IllegalStateException("Email already registered. No changes made.");
            }
            var user = new User();
            user.setEmail(email);
            user.setFullName("Local Administrator");
            user.setPasswordHash(encoder.encode(password));
            user.getRoles().add(roles.findByName("ADMIN").orElseThrow());
            users.saveAndFlush(user);
            db.sql("""
                    INSERT INTO member1_admin_events
                    (administrator_id,target_type,target_id,action,previous_value,new_value,reason)
                    VALUES (?, 'USER', ?, 'LOCAL_BOOTSTRAP', '', 'ADMIN', 'Explicit development provisioning')
                    """).params(user.getId(), user.getId()).update();
            verifyAccess(email, password);
            if (Boolean.parseBoolean(System.getenv("LOCAL_ADMIN_VERIFY_ONLY"))) status.setRollbackOnly();
        });
    }

    private void verifyAccess(String email, String password) {
        try {
            var response = mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                    .content(json.writeValueAsBytes(new Login(email, password)))).andReturn().getResponse();
            if (response.getStatus() != 200) throw new IllegalStateException();
            var data = json.readTree(response.getContentAsByteArray()).get("data");
            String auth = "Bearer " + data.get("accessToken").asString();
            if (!"admin".equals(data.get("user").get("role").asString())
                    || mvc.perform(get("/api/v1/admin/users").param("size", "1")
                            .header("Authorization", auth)).andReturn().getResponse().getStatus() != 200
                    || mvc.perform(post("/api/v1/auth/logout").header("Authorization", auth))
                            .andReturn().getResponse().getStatus() != 200) {
                throw new IllegalStateException();
            }
        } catch (Exception failure) {
            // Do not include request bodies or credentials in the Surefire report.
            throw new IllegalStateException("Login verification failed. No changes made.");
        }
    }
}
