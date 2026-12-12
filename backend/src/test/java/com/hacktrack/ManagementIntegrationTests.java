package com.hacktrack;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.hacktrack.colleges.entity.*;
import com.hacktrack.colleges.repository.*;
import com.hacktrack.common.enums.VerificationStatus;
import com.hacktrack.users.repository.*;
import com.hacktrack.users.entity.Student;
import com.hacktrack.users.entity.User;
import org.springframework.jdbc.core.simple.JdbcClient;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.*;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.*;

@SpringBootTest(properties = "spring.datasource.url=${TEST_DB_URL}")
@AutoConfigureMockMvc
@Transactional
class ManagementIntegrationTests {
    @Autowired JdbcClient db;
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired CollegeRepository colleges;
    @Autowired DepartmentRepository departments;
    @Autowired CollegeRepresentativeRepository reps;
    @Autowired UserRepository users;
    @Autowired RoleRepository roles;
    @Autowired StudentRepository students;

    private final String email = UUID.randomUUID() + "@example.invalid";
    private final String password = UUID.randomUUID().toString();
    private final Map<String, String> credentials = Map.of("email", email, "password", password);
    private final Map<String, String> applicant = Map.of("fullName", "Campus Lead", "designation", "Faculty",
            "email", email, "password", password);
    private final String me = "/api/v1/colleges/me";
    private final String units = me + "/departments";

    private String representative(College college) throws Exception {
        body(post("/api/v1/college-representatives"), Map.of("collegeId",college.getId(),
                "representative",applicant)).andExpect(status().isCreated());
        var user = users.findByEmail(email).orElseThrow();
        reps.findByUserId(user.getId()).orElseThrow().setVerificationStatus(VerificationStatus.VERIFIED);
        user.getRoles().add(roles.findByName("COLLEGE_REPRESENTATIVE").orElseThrow());
        users.flush();
        return bearer();
    }

    private Student member(College college, Department department, String roll, VerificationStatus state) {
        User user = new User();
        user.setFullName("Directory " + roll);
        user.setEmail(UUID.randomUUID() + "@example.invalid");
        user.setPasswordHash(UUID.randomUUID().toString());
        user.getRoles().add(roles.findByName("STUDENT").orElseThrow());
        Student student = new Student();
        student.setUser(users.save(user));
        student.setRollNumber(roll);
        student.setGraduationYear(2031);
        student.setCourse("Computing");
        student.setCollege(college);
        student.setDepartment(department);
        student.setVerificationStatus(state);
        return students.saveAndFlush(student);
    }

    @Test
    void directoryFiltersAndCountsAreInstitutionScoped() throws Exception {
        var own = college();
        var foreign = college();
        var unit = department(own);
        var outsider = department(foreign);
        var auth = representative(own);
        member(own, unit, "R1", VerificationStatus.VERIFIED);
        member(own, null, "R2", VerificationStatus.VERIFIED);
        member(own, unit, "R3", VerificationStatus.PENDING);
        member(own, unit, "R4", VerificationStatus.REJECTED);
        member(foreign, outsider, "R5", VerificationStatus.VERIFIED);
        String studentsPath = me + "/students";
        mvc.perform(get(studentsPath)).andExpect(status().isUnauthorized());
        mvc.perform(get(studentsPath).header("Authorization", auth).param("size","1").param("page","1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.totalElements").value(2))
                .andExpect(jsonPath("$.data.content[0].rollNumber").value("R2"));
        mvc.perform(get(studentsPath).header("Authorization", auth).param("departmentId", unit.getId().toString())
                .param("q","r1").param("graduationYear","2031"))
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.content[0].email").doesNotExist());
        mvc.perform(get(studentsPath).header("Authorization", auth).param("departmentId", outsider.getId().toString()))
                .andExpect(status().isBadRequest());
        mvc.perform(get(studentsPath).header("Authorization", auth).param("size","101"))
                .andExpect(status().isBadRequest());
        mvc.perform(get(me+"/dashboard").header("Authorization",auth))
                .andExpect(jsonPath("$.data.counts.total").value(4))
                .andExpect(jsonPath("$.data.counts.pending").value(1))
                .andExpect(jsonPath("$.data.counts.rejected").value(1))
                .andExpect(jsonPath("$.data.departments.length()").value(2));
    }

    @Test
    void reviewProtectsPendingDataAndRejectsStaleDuplicateAndForeignDecisions() throws Exception {
        var own = college();
        var auth = representative(own);
        var first = member(own,null,"Approve",VerificationStatus.PENDING);
        var second = member(own,null,"Reject",VerificationStatus.PENDING);
        var foreign = member(college(),null,"Other",VerificationStatus.PENDING);
        var list = data(mvc.perform(get(me+"/student-requests").header("Authorization",auth))
                .andExpect(jsonPath("$.data.totalElements").value(2))
                .andExpect(jsonPath("$.data.content[0].course").doesNotExist())
                .andExpect(jsonPath("$.data.content[0].email").doesNotExist()));
        var revisions = new HashMap<String,String>();
        for (var row : list.get("content")) revisions.put(row.get("rollNumber").asString(), row.get("revision").asString());
        String path = "/api/v1/students/" + first.getId() + "/verify";
        var decision = Map.of("status","VERIFIED","revision",revisions.get("Approve"));
        body(patch(path).header("Authorization",auth), Map.of("status","VERIFIED","revision","2000-01-01T00:00:00Z"))
                .andExpect(status().isConflict());
        body(patch("/api/v1/students/"+foreign.getId()+"/verify").header("Authorization", auth),
                Map.of("status","VERIFIED","revision",db.sql("SELECT updated_at FROM students WHERE id=?")
                        .param(foreign.getId()).query((rs,n) -> rs.getTimestamp(1).toInstant().toString()).single()))
                .andExpect(status().isConflict());
        body(patch(path).header("Authorization",auth),decision).andExpect(status().isOk());
        body(patch(path).header("Authorization",auth),decision).andExpect(status().isConflict());
        body(patch("/api/v1/students/"+second.getId()+"/verify").header("Authorization",auth),
                Map.of("status","REJECTED","revision",revisions.get("Reject"))).andExpect(status().isOk());
        mvc.perform(get(me+"/students").header("Authorization",auth))
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.content[0].verifiedAt").exists());
        assertThat(db.sql("SELECT verified_by FROM students WHERE id=?").param(first.getId()).query(UUID.class).single())
                .isEqualTo(users.findByEmail(email).orElseThrow().getId());
        assertThat(db.sql("SELECT verification_status FROM students WHERE id=?")
                .param(foreign.getId()).query(String.class).single()).isEqualTo("PENDING");
    }

    @Test
    void participationCountsOnlyConfirmedVerifiedMembersOfOwnCollege() throws Exception {
        var own = college();
        var auth = representative(own);
        var lead = member(own,null,"A",VerificationStatus.VERIFIED);
        var foreign = member(college(),null,"B",VerificationStatus.VERIFIED);
        var pending = member(own,null,"C",VerificationStatus.PENDING);
        var event = UUID.randomUUID();
        var team = UUID.randomUUID();
        db.sql("""
                INSERT INTO hackathons(id,created_by,title,description,start_date,end_date,registration_deadline,status)
                VALUES (?,?,'Test event','Integration test',now()+interval '1 day',now()+interval '2 days',now(),'PUBLISHED')
                """).params(event,lead.getUser().getId()).update();
        db.sql("INSERT INTO teams(id,hackathon_id,team_name,leader_student_id) VALUES (?,?,'Team',?)")
                .params(team,event,lead.getId()).update();
        for (var student : List.of(lead, foreign, pending)) {
            db.sql("INSERT INTO team_members(team_id,hackathon_id,student_id,member_role) VALUES (?,?,?,?)")
                    .params(team,event,student.getId(),student == lead ? "LEADER":"MEMBER").update();
        }
        db.sql("INSERT INTO registrations(team_id,hackathon_id,submitted_by_student_id,status) VALUES (?,?,?,'PENDING')")
                .params(team,event,lead.getId()).update();
        mvc.perform(get(me+"/participation").header("Authorization",auth))
                .andExpect(jsonPath("$.data.totalElements").value(0));
        db.sql("UPDATE registrations SET status='CONFIRMED' WHERE team_id=?").param(team).update();
        mvc.perform(get(me+"/participation").header("Authorization",auth))
                .andExpect(jsonPath("$.data.content[0].students").value(1))
                .andExpect(jsonPath("$.data.content[0].teams").value(1));
        mvc.perform(get(me+"/dashboard").header("Authorization",auth))
                .andExpect(jsonPath("$.data.participation.events").value(1))
                .andExpect(jsonPath("$.data.participation.students").value(1));
    }

    private College college() {
        College c = new College();
        c.setName("College " + UUID.randomUUID());
        c.setVerificationStatus(VerificationStatus.VERIFIED);
        return colleges.saveAndFlush(c);
    }

    private Department department(College c) {
        Department d = new Department();
        d.setName("Engineering");
        d.setCollege(c);
        return departments.saveAndFlush(d);
    }

    private ResultActions body(MockHttpServletRequestBuilder request, Object data) throws Exception {
        return mvc.perform(request.contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsBytes(data)));
    }

    private JsonNode data(ResultActions result) throws Exception {
        return mapper.readTree(result.andReturn().getResponse().getContentAsByteArray()).get("data");
    }

    private String bearer() throws Exception {
        return "Bearer " + data(body(post("/api/v1/auth/login"), credentials)
                .andExpect(status().isOk())).get("accessToken").asString();
    }

    @Test
    void ownProfileOnlyAndAssociationValidation() throws Exception {
        var own = college();
        var other = college();
        var department = department(own);
        var fields = new HashMap<String,Object>();
        fields.putAll(credentials);
        fields.put("fullName", "Student");
        fields.put("collegeId", own.getId());
        fields.put("rollNumber", "A1");
        body(post("/api/v1/auth/register"), fields).andExpect(status().isCreated());
        String token = bearer();
        String path = "/api/v1/users/me";
        mvc.perform(get(path).header("Authorization", token)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.student.completeness").value(50));
        body(put(path), fields).andExpect(status().isUnauthorized());
        mvc.perform(get(me).header("Authorization", token)).andExpect(status().isForbidden());
        fields.remove("email");
        fields.remove("password");
        fields.put("userId", UUID.randomUUID());
        body(put(path).header("Authorization", token), fields).andExpect(status().isBadRequest());
        fields.remove("userId");
        fields.put("collegeId", UUID.randomUUID());
        body(put(path).header("Authorization", token), fields).andExpect(status().isBadRequest());
        fields.put("collegeId", other.getId());
        fields.put("departmentId", department.getId());
        body(put(path).header("Authorization", token), fields).andExpect(status().isBadRequest());
        fields.put("collegeId", own.getId());
        fields.put("course", "BTech");
        fields.put("graduationYear", 2200);
        fields.put("phoneNumber", "1234567890");
        body(put(path).header("Authorization", token), fields).andExpect(status().isBadRequest());
        fields.put("graduationYear", 2030);
        var student = students.findByUserId(users.findByEmail(email).orElseThrow().getId()).orElseThrow();
        student.setVerificationStatus(VerificationStatus.VERIFIED);
        students.flush();
        body(put(path).header("Authorization", token), fields).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.student.completeness").value(100))
                .andExpect(jsonPath("$.data.student.verificationStatus").value("PENDING"));
        mvc.perform(get(path).header("Authorization", token))
                .andExpect(jsonPath("$.data.student.departmentName").value("Engineering"));
    }

    @Test
    void collegeAndApplicantRequireIndependentApproval() throws Exception {
        String name = "Campus " + UUID.randomUUID();
        var request = Map.of("name", name, "contact", Map.of("country", "India"), "representative", applicant);
        String path = "/api/v1/colleges";
        var response = data(body(post(path), request).andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.collegeStatus").value("PENDING"))
                .andExpect(jsonPath("$.data.representativeStatus").value("PENDING")));
        String id = response.get("collegeId").asString();
        mvc.perform(get(path + "/" + id)).andExpect(status().isNotFound());
        body(post(path), request).andExpect(status().isConflict());
        body(post("/api/v1/college-representatives/status"), credentials)
                .andExpect(jsonPath("$.data.collegeName").value(name));
        var user = users.findByEmail(email).orElseThrow();
        assertThat(user.getRoles()).isEmpty();
        body(post("/api/v1/auth/login"), credentials).andExpect(status().isUnauthorized());
        var rep = reps.findByUserId(user.getId()).orElseThrow();
        user.getRoles().add(roles.findByName("COLLEGE_REPRESENTATIVE").orElseThrow());
        rep.setVerificationStatus(VerificationStatus.VERIFIED);
        users.flush();
        body(post("/api/v1/auth/login"), credentials).andExpect(status().isUnauthorized());
    }

    @Test
    void representativeManagementIsScopedAndRevocable() throws Exception {
        var own = college();
        var foreign = department(college());
        var request = Map.of("collegeId", own.getId(), "representative", applicant);
        String path = "/api/v1/college-representatives";
        mvc.perform(get("/api/v1/colleges").param("q", own.getName()))
                .andExpect(jsonPath("$.data.length()").value(1));
        mvc.perform(get("/api/v1/colleges/" + own.getId())).andExpect(status().isOk());
        body(post(path), Map.of("role", "ADMIN", "collegeId", own.getId(), "representative", applicant))
                .andExpect(status().isBadRequest());
        body(post(path), request).andExpect(status().isCreated());
        body(post(path), request).andExpect(status().isConflict());
        var user = users.findByEmail(email).orElseThrow();
        var rep = reps.findByUserId(user.getId()).orElseThrow();
        user.getRoles().add(roles.findByName("COLLEGE_REPRESENTATIVE").orElseThrow());
        users.flush();
        body(post("/api/v1/auth/login"), credentials).andExpect(status().isUnauthorized());
        rep.setVerificationStatus(VerificationStatus.VERIFIED);
        reps.flush();
        String token = bearer();
        mvc.perform(get(me).header("Authorization", token)).andExpect(jsonPath("$.data.name").value(own.getName()));
        body(put(me).header("Authorization", token), Map.of("country","India","city","Pune"))
                .andExpect(jsonPath("$.data.city").value("Pune"));
        body(put(me).header("Authorization", token), Map.of("country","India","collegeId",foreign.getCollege().getId()))
                .andExpect(status().isBadRequest());
        var input = Map.of("name","Design");
        body(put(units + "/" + foreign.getId()).header("Authorization", token), input)
                .andExpect(status().isNotFound());
        mvc.perform(delete(units + "/" + foreign.getId()).header("Authorization", token))
                .andExpect(status().isNotFound());
        var id = data(body(post(units).header("Authorization", token), input)
                .andExpect(status().isCreated())).get("id").asString();
        body(post(units).header("Authorization", token), input).andExpect(status().isConflict());
        body(put(units + "/" + id).header("Authorization", token), Map.of("name","Arts"))
                .andExpect(jsonPath("$.data.name").value("Arts"));
        mvc.perform(delete(units + "/" + id).header("Authorization", token)).andExpect(status().isOk());
        rep.setVerificationStatus(VerificationStatus.REJECTED);
        reps.flush();
        mvc.perform(get(me).header("Authorization", token)).andExpect(status().isUnauthorized());
    }
}
