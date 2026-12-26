package com.hacktrack;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.hacktrack.hackathons.entity.Hackathon;
import com.hacktrack.hackathons.entity.HackathonRound;
import com.hacktrack.hackathons.repository.HackathonRepository;
import com.hacktrack.hackathons.repository.HackathonRoundRepository;
import com.hacktrack.jury.entity.JuryAssignment;
import com.hacktrack.jury.repository.JuryAssignmentRepository;

import com.hacktrack.colleges.entity.College;
import com.hacktrack.colleges.repository.CollegeRepository;
import com.hacktrack.colleges.repository.CollegeRepresentativeRepository;
import com.hacktrack.common.enums.VerificationStatus;
import com.hacktrack.users.entity.User;
import com.hacktrack.users.repository.RoleRepository;
import com.hacktrack.users.repository.UserRepository;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest(properties = "spring.datasource.url=${TEST_DB_URL}")
@AutoConfigureMockMvc
@Transactional
class OrganizerIntegrationTests {

        @Autowired
        MockMvc mvc;
        @Autowired
        ObjectMapper json;
        @Autowired
        UserRepository users;
        @Autowired
        RoleRepository roles;
        @Autowired
        CollegeRepository colleges;
        @Autowired
        CollegeRepresentativeRepository representatives;
        @Autowired
        PasswordEncoder encoder;
        @Autowired
        HackathonRepository hackathons;
        @Autowired
        HackathonRoundRepository rounds;
        @Autowired
        JuryAssignmentRepository assignments;

        private final String password = UUID.randomUUID().toString();

        private ResultActions body(
                        MockHttpServletRequestBuilder request, Object value) throws Exception {

                return mvc.perform(request.contentType(MediaType.APPLICATION_JSON)
                                .content(json.writeValueAsBytes(value)));
        }

        private JsonNode data(ResultActions result) throws Exception {
                return json.readTree(
                                result.andReturn().getResponse().getContentAsByteArray())
                                .get("data");
        }

        private ResultActions login(String email) throws Exception {
                return body(post("/api/v1/auth/login"),
                                Map.of("email", email, "password", password));
        }

        private String token(String email) throws Exception {
                return "Bearer " + data(login(email)
                                .andExpect(status().isOk()))
                                .get("accessToken").asString();
        }

        private College college() {
                College college = new College();
                college.setName("Organizer Test College " + UUID.randomUUID());
                college.setVerificationStatus(VerificationStatus.VERIFIED);
                return colleges.saveAndFlush(college);
        }

        private User account(String role) {
                User user = new User();
                user.setFullName("Test " + role);
                user.setEmail(UUID.randomUUID() + "@example.invalid");
                user.setPasswordHash(encoder.encode(password));
                user.getRoles().add(roles.findByName(role).orElseThrow());
                return users.saveAndFlush(user);
        }

        private Hackathon createHackathon(UUID organizerId) {
                Hackathon hackathon = new Hackathon();

                hackathon.setCreatedBy(organizerId);
                hackathon.setTitle("Test Hackathon");
                hackathon.setDescription("Test description");
                hackathon.setStartDate(OffsetDateTime.now().plusDays(5));
                hackathon.setEndDate(OffsetDateTime.now().plusDays(10));
                hackathon.setRegistrationDeadline(OffsetDateTime.now().plusDays(3));
                hackathon.setUpdatedAt(OffsetDateTime.now());

                return hackathons.saveAndFlush(hackathon);
        }

        private HackathonRound createRound(UUID hackathonId) {
                HackathonRound round = new HackathonRound();

                round.setHackathonId(hackathonId);
                round.setName("Round 1");
                round.setRoundNumber(1);
                round.setUpdatedAt(OffsetDateTime.now());

                return rounds.saveAndFlush(round);
        }

        private JuryAssignment createAssignment(
                        UUID hackathonId,
                        UUID roundId,
                        UUID juryUserId) {

                JuryAssignment assignment = new JuryAssignment();

                assignment.setHackathonId(hackathonId);
                assignment.setRoundId(roundId);
                assignment.setJuryUserId(juryUserId);
                assignment.setAssignmentStatus("ACTIVE");

                return assignments.saveAndFlush(assignment);
        }

        private String representative(College college) throws Exception {
                String email = UUID.randomUUID() + "@example.invalid";

                Map<String, Object> representative = Map.of(
                                "fullName", "Test Representative",
                                "email", email,
                                "password", password,
                                "designation", "Faculty");

                body(post("/api/v1/college-representatives"),
                                Map.of(
                                                "collegeId", college.getId(),
                                                "representative", representative))
                                .andExpect(status().isCreated());

                User user = users.findByEmail(email).orElseThrow();

                var record = representatives.findByUserId(user.getId())
                                .orElseThrow();

                record.setVerificationStatus(VerificationStatus.VERIFIED);
                user.getRoles().add(
                                roles.findByName("COLLEGE_REPRESENTATIVE").orElseThrow());

                users.flush();

                return token(email);
        }

        private JsonNode submit(College college, String email) throws Exception {
                Map<String, Object> request = Map.of(
                                "fullName", "Organizer Applicant",
                                "email", email,
                                "password", password,
                                "collegeId", college.getId(),
                                "designation", "Faculty Coordinator",
                                "reason", "I want to organize inter-college hackathons.");

                return data(body(post("/api/v1/organizer-applications"), request)
                                .andExpect(status().isCreated())
                                .andExpect(jsonPath("$.data.status")
                                                .value("PENDING_COLLEGE")));
        }

        private void collegeDecision(
                        String token,
                        String applicationId,
                        String outcome) throws Exception {

                body(patch("/api/v1/organizer-applications/"
                                + applicationId + "/college-decision")
                                .header("Authorization", token),
                                Map.of("outcome", outcome, "reason", "College review completed."));
        }

        private void adminDecision(
                        String token,
                        String applicationId,
                        String outcome) throws Exception {

                body(patch("/api/v1/admin/organizer-applications/"
                                + applicationId + "/decision")
                                .header("Authorization", token),
                                Map.of("outcome", outcome, "reason", "Admin review completed."));
        }

        @Test
        void completesTwoStageApprovalAndAssignsOrganizerRoleOnlyAfterAdminApproval()
                        throws Exception {

                College college = college();
                String representativeToken = representative(college);

                User admin = account("ADMIN");
                String adminToken = token(admin.getEmail());

                String applicantEmail = UUID.randomUUID() + "@example.invalid";
                JsonNode application = submit(college, applicantEmail);
                String applicationId = application.get("id").asString();

                User applicant = users.findByEmail(applicantEmail).orElseThrow();

                // Applicant must not receive ORGANIZER during submission.
                assertThat(applicant.getRoles())
                                .noneMatch(role -> role.getName().equals("ORGANIZER"));

                // Applicant can check the initial status using credentials.
                body(post("/api/v1/organizer-applications/status"),
                                Map.of("email", applicantEmail, "password", password))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.data.status").value("PENDING_COLLEGE"));

                // College Representative approves.
                var collegeResult = data(body(
                                patch("/api/v1/organizer-applications/" + applicationId
                                                + "/college-decision")
                                                .header("Authorization", representativeToken),
                                Map.of("outcome", "APPROVE", "reason", "Verified faculty member."))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.data.status").value("PENDING_ADMIN")));

                assertThat(collegeResult.get("collegeDecisionReason").asString())
                                .isEqualTo("Verified faculty member.");

                // Role must still not be assigned after college approval.
                users.flush();
                assertThat(users.findByEmail(applicantEmail).orElseThrow().getRoles())
                                .noneMatch(role -> role.getName().equals("ORGANIZER"));

                // Admin queue must contain the application.
                mvc.perform(get("/api/v1/admin/organizer-applications")
                                .header("Authorization", adminToken))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.data[0].status").value("PENDING_ADMIN"));

                // Admin approves.
                body(patch("/api/v1/admin/organizer-applications/" + applicationId
                                + "/decision")
                                .header("Authorization", adminToken),
                                Map.of("outcome", "APPROVE", "reason", "Final approval granted."))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.data.status").value("APPROVED"));

                users.flush();

                // Only now is ORGANIZER assigned.
                assertThat(users.findByEmail(applicantEmail).orElseThrow().getRoles())
                                .anyMatch(role -> role.getName().equals("ORGANIZER"));

                // Duplicate application must be rejected.
                body(post("/api/v1/organizer-applications"),
                                Map.of(
                                                "fullName", "Duplicate Applicant",
                                                "email", applicantEmail,
                                                "password", password,
                                                "collegeId", college.getId(),
                                                "designation", "Faculty",
                                                "reason", "Duplicate application"))
                                .andExpect(status().isConflict());
        }

        @Test
        void representativeCannotReviewForeignCollegeAndCollegeRejectionIsFinal()
                        throws Exception {

                College ownCollege = college();
                College foreignCollege = college();

                String ownToken = representative(ownCollege);
                String foreignToken = representative(foreignCollege);

                String applicantEmail = UUID.randomUUID() + "@example.invalid";
                JsonNode application = submit(ownCollege, applicantEmail);
                String applicationId = application.get("id").asString();

                // Foreign representative cannot approve this application.
                body(patch("/api/v1/organizer-applications/" + applicationId
                                + "/college-decision")
                                .header("Authorization", foreignToken),
                                Map.of("outcome", "APPROVE", "reason", "Foreign review."))
                                .andExpect(status().isForbidden());

                // Own college representative rejects.
                body(patch("/api/v1/organizer-applications/" + applicationId
                                + "/college-decision")
                                .header("Authorization", ownToken),
                                Map.of("outcome", "REJECT", "reason", "Insufficient evidence."))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.data.status").value("COLLEGE_REJECTED"));

                // A second decision must be rejected.
                body(patch("/api/v1/organizer-applications/" + applicationId
                                + "/college-decision")
                                .header("Authorization", ownToken),
                                Map.of("outcome", "APPROVE", "reason", "Changed decision."))
                                .andExpect(status().isConflict());

                // Rejected application cannot enter the Admin queue.
                User admin = account("ADMIN");
                mvc.perform(get("/api/v1/admin/organizer-applications")
                                .header("Authorization", token(admin.getEmail())))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.data.length()").value(0));

                assertThat(users.findByEmail(applicantEmail).orElseThrow().getRoles())
                                .noneMatch(role -> role.getName().equals("ORGANIZER"));
        }

        @Test
        void adminRejectionIsFinalAndApplicantCanCheckStatus()
                        throws Exception {

                College college = college();
                String representativeToken = representative(college);

                User admin = account("ADMIN");
                String adminToken = token(admin.getEmail());

                String applicantEmail = UUID.randomUUID() + "@example.invalid";
                JsonNode application = submit(college, applicantEmail);
                String applicationId = application.get("id").asString();

                // College approves.
                body(patch("/api/v1/organizer-applications/" + applicationId
                                + "/college-decision")
                                .header("Authorization", representativeToken),
                                Map.of("outcome", "APPROVE", "reason", "College approved."))
                                .andExpect(status().isOk());

                // Admin rejects.
                body(patch("/api/v1/admin/organizer-applications/" + applicationId
                                + "/decision")
                                .header("Authorization", adminToken),
                                Map.of("outcome", "REJECT", "reason", "Final requirements not met."))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.data.status").value("ADMIN_REJECTED"));

                // Applicant can still check the final status.
                body(post("/api/v1/organizer-applications/status"),
                                Map.of("email", applicantEmail, "password", password))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.data.status").value("ADMIN_REJECTED"));

                // Rejected application cannot be approved again.
                body(patch("/api/v1/admin/organizer-applications/" + applicationId
                                + "/decision")
                                .header("Authorization", adminToken),
                                Map.of("outcome", "APPROVE", "reason", "Attempted second decision."))
                                .andExpect(status().isConflict());

                assertThat(users.findByEmail(applicantEmail).orElseThrow().getRoles())
                                .noneMatch(role -> role.getName().equals("ORGANIZER"));
        }

        @Test
        void organizerEndpointsRejectUnauthorizedUsers() throws Exception {

                College college = college();
                JsonNode application = submit(
                                college, UUID.randomUUID() + "@example.invalid");

                String applicationId = application.get("id").asString();

                // Anonymous requests cannot access college queue.
                mvc.perform(get("/api/v1/organizer-applications/college/pending"))
                                .andExpect(status().isUnauthorized());

                // Anonymous requests cannot access Admin queue.
                mvc.perform(get("/api/v1/admin/organizer-applications"))
                                .andExpect(status().isUnauthorized());

                // A non-Admin cannot access Admin queue.
                User jury = account("JURY");
                mvc.perform(get("/api/v1/admin/organizer-applications")
                                .header("Authorization", token(jury.getEmail())))
                                .andExpect(status().isForbidden());

                // A non-representative cannot review applications.
                mvc.perform(patch("/api/v1/organizer-applications/" + applicationId
                                + "/college-decision")
                                .header("Authorization", token(jury.getEmail()))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(json.writeValueAsBytes(
                                                Map.of("outcome", "APPROVE", "reason", "Unauthorized."))))
                                .andExpect(status().isForbidden());
        }

        @Test
        void organizerCanRegisterJuryMemberAndRetrieveOwnRoster()
                        throws Exception {

                User organizer = account("ORGANIZER");
                String organizerToken = token(organizer.getEmail());

                String juryEmail = UUID.randomUUID() + "@example.invalid";

                body(post("/api/v1/organizer/jury-members")
                                .header("Authorization", organizerToken),
                                Map.of(
                                                "fullName", "Test Jury Member",
                                                "email", juryEmail,
                                                "phoneNumber", "9876543210"))
                                .andExpect(status().isCreated())
                                .andExpect(jsonPath("$.success").value(true))
                                .andExpect(jsonPath("$.data.email").value(juryEmail))
                                .andExpect(jsonPath("$.data.fullName")
                                                .value("Test Jury Member"));

                User juryUser = users.findByEmail(juryEmail).orElseThrow();

                assertThat(juryUser.getRoles())
                                .anyMatch(role -> role.getName().equals("JURY"));

                assertThat(juryUser.getRoles())
                                .noneMatch(role -> role.getName().equals("ORGANIZER"));

                // The newly created account must not use the organizer's password.
                assertThat(encoder.matches(password, juryUser.getPasswordHash()))
                                .isFalse();

                // Organizer can retrieve the registered jury member.
                mvc.perform(get("/api/v1/organizer/jury-members")
                                .header("Authorization", organizerToken))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.data.length()").value(1))
                                .andExpect(jsonPath("$.data[0].email").value(juryEmail));
        }

        @Test
        void organizerCannotRegisterDuplicateJuryEmail()
                        throws Exception {

                User organizer = account("ORGANIZER");
                String organizerToken = token(organizer.getEmail());

                String juryEmail = UUID.randomUUID() + "@example.invalid";

                Map<String, Object> request = Map.of(
                                "fullName", "Duplicate Test Jury",
                                "email", juryEmail,
                                "phoneNumber", "9876543210");

                body(post("/api/v1/organizer/jury-members")
                                .header("Authorization", organizerToken),
                                request)
                                .andExpect(status().isCreated());

                // A second registration with the same email must fail.
                body(post("/api/v1/organizer/jury-members")
                                .header("Authorization", organizerToken),
                                request)
                                .andExpect(status().isConflict());
        }

        @Test
        void organizersCanOnlySeeTheirOwnRegisteredJuryMembers()
                        throws Exception {

                User organizerOne = account("ORGANIZER");
                User organizerTwo = account("ORGANIZER");

                String tokenOne = token(organizerOne.getEmail());
                String tokenTwo = token(organizerTwo.getEmail());

                String juryOneEmail = UUID.randomUUID() + "@example.invalid";
                String juryTwoEmail = UUID.randomUUID() + "@example.invalid";

                body(post("/api/v1/organizer/jury-members")
                                .header("Authorization", tokenOne),
                                Map.of(
                                                "fullName", "Organizer One Jury",
                                                "email", juryOneEmail))
                                .andExpect(status().isCreated());

                body(post("/api/v1/organizer/jury-members")
                                .header("Authorization", tokenTwo),
                                Map.of(
                                                "fullName", "Organizer Two Jury",
                                                "email", juryTwoEmail))
                                .andExpect(status().isCreated());

                // Organizer One must only see their own jury member.
                mvc.perform(get("/api/v1/organizer/jury-members")
                                .header("Authorization", tokenOne))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.data.length()").value(1))
                                .andExpect(jsonPath("$.data[0].email").value(juryOneEmail));

                // Organizer Two must only see their own jury member.
                mvc.perform(get("/api/v1/organizer/jury-members")
                                .header("Authorization", tokenTwo))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.data.length()").value(1))
                                .andExpect(jsonPath("$.data[0].email").value(juryTwoEmail));
        }

        @Test
        void onlyOrganizersCanAccessJuryMemberManagement()
                        throws Exception {

                // Anonymous requests must be rejected.
                mvc.perform(get("/api/v1/organizer/jury-members"))
                                .andExpect(status().isUnauthorized());

                mvc.perform(post("/api/v1/organizer/jury-members")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(json.writeValueAsBytes(
                                                Map.of(
                                                                "fullName", "Unauthorized Jury",
                                                                "email", "unauthorized@example.invalid"))))
                                .andExpect(status().isUnauthorized());

                // An authenticated non-organizer must also be rejected.
                User jury = account("JURY");
                String juryToken = token(jury.getEmail());

                mvc.perform(get("/api/v1/organizer/jury-members")
                                .header("Authorization", juryToken))
                                .andExpect(status().isForbidden());

                body(post("/api/v1/organizer/jury-members")
                                .header("Authorization", juryToken),
                                Map.of(
                                                "fullName", "Unauthorized Jury",
                                                "email", UUID.randomUUID() + "@example.invalid"))
                                .andExpect(status().isForbidden());
        }

        @Test
        void organizerCanRetrieveOwnJuryAssignments() throws Exception {
                User organizer = account("ORGANIZER");
                User jury = account("JURY");

                Hackathon hackathon = createHackathon(organizer.getId());
                HackathonRound round = createRound(hackathon.getId());

                createAssignment(
                                hackathon.getId(),
                                round.getId(),
                                jury.getId());

                mvc.perform(get("/api/v1/organizer/jury-assignments")
                                .header("Authorization", token(organizer.getEmail())))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.success").value(true))
                                .andExpect(jsonPath("$.data.length()").value(1))
                                .andExpect(jsonPath("$.data[0].hackathonId")
                                                .value(hackathon.getId().toString()))
                                .andExpect(jsonPath("$.data[0].roundId")
                                                .value(round.getId().toString()))
                                .andExpect(jsonPath("$.data[0].juryUserId")
                                                .value(jury.getId().toString()))
                                .andExpect(jsonPath("$.data[0].assignmentStatus")
                                                .value("ACTIVE"));
        }

        @Test
        void organizersCanOnlySeeTheirOwnJuryAssignments() throws Exception {
                User organizerOne = account("ORGANIZER");
                User organizerTwo = account("ORGANIZER");

                User juryOne = account("JURY");
                User juryTwo = account("JURY");

                Hackathon hackathonOne = createHackathon(organizerOne.getId());
                HackathonRound roundOne = createRound(hackathonOne.getId());

                Hackathon hackathonTwo = createHackathon(organizerTwo.getId());
                HackathonRound roundTwo = createRound(hackathonTwo.getId());

                createAssignment(
                                hackathonOne.getId(),
                                roundOne.getId(),
                                juryOne.getId());

                createAssignment(
                                hackathonTwo.getId(),
                                roundTwo.getId(),
                                juryTwo.getId());

                mvc.perform(get("/api/v1/organizer/jury-assignments")
                                .header("Authorization", token(organizerOne.getEmail())))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.data.length()").value(1))
                                .andExpect(jsonPath("$.data[0].hackathonId")
                                                .value(hackathonOne.getId().toString()));
        }

        @Test
        void onlyOrganizersCanAccessJuryAssignmentOverview() throws Exception {
                User student = account("STUDENT");

                mvc.perform(get("/api/v1/organizer/jury-assignments")
                                .header("Authorization", token(student.getEmail())))
                                .andExpect(status().isForbidden());
        }

}
