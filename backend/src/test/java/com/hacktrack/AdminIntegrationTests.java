package com.hacktrack;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.hacktrack.users.entity.User;
import com.hacktrack.users.repository.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.*;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.*;

@SpringBootTest(properties = "spring.datasource.url=${TEST_DB_URL}")
@AutoConfigureMockMvc(printOnlyOnFailure = false, print = org.springframework.boot.webmvc.test.autoconfigure.MockMvcPrint.NONE)
@Transactional
class AdminIntegrationTests {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired UserRepository users;
    @Autowired RoleRepository roles;
    @Autowired PasswordEncoder encoder;

    private final String password = UUID.randomUUID().toString();
    private final String email = UUID.randomUUID() + "@example.invalid";
    private final Map<String, String> approve = Map.of("status","VERIFIED","reason","Documents checked");
    private final Map<String, String> reject = Map.of("status","REJECTED","reason","Missing evidence");
    private final String adminUsers = "/api/v1/admin/users";
    private final String records = "/api/v1/admin/colleges";
    private final String reps = "/api/v1/admin/representatives/";
    private User admin;
    private String bearer;

    @BeforeEach
    void setup() throws Exception {
        admin = account("ADMIN");
        bearer = token(login(admin.getEmail()));
    }

    private User account(String role) {
        User user = new User();
        user.setEmail(UUID.randomUUID() + "@example.invalid");
        user.setFullName("Test " + role);
        user.setPasswordHash(encoder.encode(password));
        user.getRoles().add(roles.findByName(role).orElseThrow());
        return users.saveAndFlush(user);
    }

    private JsonNode data(ResultActions result) throws Exception {
        return json.readTree(result.andReturn().getResponse().getContentAsByteArray()).get("data");
    }

    private ResultActions body(MockHttpServletRequestBuilder request, Object body) throws Exception {
        return mvc.perform(request.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(body)));
    }

    private ResultActions login(String address) throws Exception {
        return body(post("/api/v1/auth/login"), Map.of("email",address,"password",password));
    }

    private String token(ResultActions login) throws Exception {
        return "Bearer " + data(login.andExpect(status().isOk())).get("accessToken").asString();
    }

    private ResultActions change(String path, Object value) throws Exception {
        return body(patch(path).header("Authorization", bearer), value);
    }

    private JsonNode apply() throws Exception {
        return data(body(post("/api/v1/colleges"), Map.of("name","Campus " + UUID.randomUUID(),
                "contact",Map.of("country","India"), "representative", Map.of("email",email,
                "password",password,"fullName","Campus Officer","designation","Faculty")))
                .andExpect(status().isCreated()));
    }

    @Test
    void separateApprovalsAreAuditedAndFinal() throws Exception {
        var pending = apply();
        String id = pending.get("collegeId").asString();
        String verify = "/api/v1/colleges/" + id + "/verify";
        String representative = reps + pending.get("requestId").asString() + "/verify";
        UUID userId = users.findByEmail(email).orElseThrow().getId();
        mvc.perform(get(records).param("status","PENDING").param("pendingRepresentatives","true")
                .header("Authorization",bearer)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].pendingRepresentatives").value(1));
        change(representative,approve).andExpect(status().isConflict());
        change(verify,approve).andExpect(status().isOk());
        change(verify,reject).andExpect(status().isConflict());
        change(adminUsers + "/" + userId + "/roles", Map.of("role","COLLEGE_REPRESENTATIVE",
                "grant",true,"reason","Missing approval")).andExpect(status().isConflict());
        login(email).andExpect(status().isUnauthorized());
        change(representative,approve).andExpect(status().isOk());
        change(representative,approve).andExpect(status().isConflict());
        String auth = token(login(email));
        mvc.perform(get("/api/v1/colleges/me").header("Authorization",auth)).andExpect(status().isOk());
        mvc.perform(get(records + "/" + id).header("Authorization",bearer)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.history.length()").value(2))
                .andExpect(jsonPath("$.data.history[0].administratorId").value(admin.getId().toString()))
                .andExpect(jsonPath("$.data.history[0].recordedAt").exists())
                .andExpect(jsonPath("$.data.history[0].reason").value("Documents checked"));
        change(adminUsers + "/" + userId + "/roles", Map.of("role","COLLEGE_REPRESENTATIVE",
                "grant",false,"reason","Term ended")).andExpect(status().isOk());
        mvc.perform(get("/api/v1/colleges/me").header("Authorization",auth)).andExpect(status().isUnauthorized());
    }

    @Test
    void rejectCollegeClosesPendingAffiliation() throws Exception {
        var pending = apply();
        String id = pending.get("collegeId").asString();
        String path = "/api/v1/colleges/" + id + "/verify";
        change(path,Map.of("status","REJECTED","reason"," ")).andExpect(status().isBadRequest());
        change(path,reject).andExpect(status().isOk());
        change(path,approve).andExpect(status().isConflict());
        mvc.perform(get(records + "/" + id).header("Authorization",bearer))
                .andExpect(jsonPath("$.data.verificationStatus").value("REJECTED"))
                .andExpect(jsonPath("$.data.representatives[0].verificationStatus").value("REJECTED"));
        login(email).andExpect(status().isUnauthorized());
    }

    @Test
    void representativeCanBeRejectedSeparatelyAndRecordsEdited() throws Exception {
        var pending = apply();
        String id = pending.get("collegeId").asString();
        change("/api/v1/colleges/" + id + "/verify",approve).andExpect(status().isOk());
        change(reps + pending.get("requestId").asString() + "/verify", reject).andExpect(status().isOk());
        login(email).andExpect(status().isUnauthorized());
        body(put(records + "/" + id).header("Authorization",bearer),Map.of("name","Campus "+id,
                "contact",Map.of("country","India","city","Mumbai"),"reason","Contact correction"))
                .andExpect(status().isOk());
        mvc.perform(get(records + "/" + id).header("Authorization",bearer))
                .andExpect(jsonPath("$.data.contact.city").value("Mumbai"))
                .andExpect(jsonPath("$.data.representatives[0].verificationStatus").value("REJECTED"));
    }

    @Test
    void unauthorizedAccessSelfEscalationAndLastAdminProtection() throws Exception {
        String outsider = token(login(account("JURY").getEmail()));
        mvc.perform(get(adminUsers)).andExpect(status().isUnauthorized());
        mvc.perform(get(records).header("Authorization",outsider)).andExpect(status().isForbidden());
        body(patch("/api/v1/colleges/" + UUID.randomUUID() + "/verify")
                .header("Authorization", outsider),approve).andExpect(status().isForbidden());
        String path = adminUsers + "/" + admin.getId();
        var grant = Map.of("role","ADMIN","grant",true,"reason","Escalation");
        body(patch(path + "/roles").header("Authorization",outsider),grant).andExpect(status().isForbidden());
        change(path + "/roles",grant).andExpect(status().isForbidden());
        change(path + "/status", Map.of("active",false,"reason","Test")).andExpect(status().isConflict());
        change(path + "/roles",Map.of("role","ADMIN","grant",false,"reason","Test")).andExpect(status().isConflict());
        mvc.perform(get(adminUsers).param("size","101").header("Authorization",bearer))
                .andExpect(status().isBadRequest());
    }

    private void invalidated(JsonNode session) throws Exception {
        mvc.perform(get("/api/v1/users/me").header("Authorization","Bearer "+session.get("accessToken").asString()))
                .andExpect(status().isUnauthorized());
        body(post("/api/v1/auth/refresh"), Map.of("refreshToken",session.get("refreshToken").asString()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void searchFilterChangeRoleAndDeactivate() throws Exception {
        var target = account("JURY");
        String path = adminUsers + "/" + target.getId();
        var initial = data(login(target.getEmail()));
        mvc.perform(get(adminUsers).param("q",target.getEmail()).param("size","1")
                .param("active","true").param("role","JURY").header("Authorization",bearer))
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.content[0].passwordHash").doesNotExist());
        change(path+"/roles",Map.of("role","ADMIN","grant",true,"reason","Authorized")).andExpect(status().isOk());
        invalidated(initial);
        var elevated = data(login(target.getEmail()));
        mvc.perform(get(adminUsers).header("Authorization","Bearer "+elevated.get("accessToken").asString()))
                .andExpect(status().isOk());
        change(path+"/status",Map.of("active",false,"reason","Suspended")).andExpect(status().isOk());
        invalidated(elevated);
        login(target.getEmail()).andExpect(status().isUnauthorized());
        change(path+"/status",Map.of("active",true,"reason","Restored")).andExpect(status().isOk());
        invalidated(elevated);
        login(target.getEmail()).andExpect(status().isOk());
    }
}
