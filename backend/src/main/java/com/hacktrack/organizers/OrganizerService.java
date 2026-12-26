
package com.hacktrack.organizers;

import static com.hacktrack.auth.AuthDtos.*;

import com.hacktrack.auth.AuthDtos.Login;
import com.hacktrack.auth.AuthService;
import com.hacktrack.auth.Sessions;
import com.hacktrack.colleges.entity.College;
import com.hacktrack.colleges.entity.CollegeRepresentative;
import com.hacktrack.colleges.repository.CollegeRepository;
import com.hacktrack.colleges.repository.CollegeRepresentativeRepository;
import com.hacktrack.common.enums.VerificationStatus;
import com.hacktrack.organizers.entity.OrganizerApplication;
import com.hacktrack.organizers.entity.OrganizerApplication.Status;
import com.hacktrack.organizers.repository.OrganizerApplicationRepository;
import com.hacktrack.users.entity.Role;
import com.hacktrack.users.entity.User;
import com.hacktrack.users.repository.RoleRepository;
import com.hacktrack.users.repository.UserRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
@Transactional
public class OrganizerService {

    private final OrganizerApplicationRepository applications;
    private final UserRepository users;
    private final CollegeRepository colleges;
    private final CollegeRepresentativeRepository representatives;
    private final RoleRepository roles;
    private final PasswordEncoder passwordEncoder;
    private final AuthService auth;
    private final Sessions sessions;
    private final EntityManager entityManager;

    public OrganizerData.ApplicationView submit(
            OrganizerData.ApplicationRequest request) {

        String email = request.email().strip().toLowerCase(Locale.ROOT);

        if (request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Password exceeds the supported length.");
        }

        if (users.existsByEmail(email)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "An account with this email already exists.");
        }

        College college = colleges.findById(request.collegeId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Selected college was not found."));

        if (college.getVerificationStatus() != VerificationStatus.VERIFIED) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Applications require a verified college.");
        }

        User user = new User();
        user.setFullName(request.fullName().strip());
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setPhoneNumber(
                request.phoneNumber() == null
                        ? null
                        : request.phoneNumber().strip());

        users.saveAndFlush(user);

        OrganizerApplication application = new OrganizerApplication();
        application.setUser(user);
        application.setCollege(college);
        application.setDesignation(request.designation().strip());
        application.setReason(request.reason().strip());
        application.setStatus(Status.PENDING_COLLEGE);

        return view(applications.saveAndFlush(application));
    }

    @Transactional(readOnly = true)
    public OrganizerData.ApplicationView status(String email, String password) {

        User user = auth.authenticate(new Login(email, password));

        OrganizerApplication application = applications.findByUserId(user.getId())
        .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Invalid credentials or organizer application."));

        return view(application);
    }

    @Transactional(readOnly = true)
    public List<OrganizerData.ApplicationView> collegePending(UUID actorId) {

        CollegeRepresentative representative = verifiedRepresentative(actorId);

        return applications
                .findByCollegeIdAndStatusOrderByCreatedAtAsc(
                        representative.getCollege().getId(),
                        Status.PENDING_COLLEGE)
                .stream()
                .map(this::view)
                .toList();
    }

    public OrganizerData.ApplicationView collegeDecision(
            UUID actorId,
            UUID applicationId,
            OrganizerData.Decision decision) {

        CollegeRepresentative representative = verifiedRepresentative(actorId);

        OrganizerApplication application = applications.findByIdForUpdate(applicationId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Organizer application was not found."));

        // A representative can review applications from their own college only.
        if (!application.getCollege().getId()
                .equals(representative.getCollege().getId())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You cannot review applications belonging to another college.");
        }

        if (application.getStatus() != Status.PENDING_COLLEGE) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This application has already received a college decision.");
        }

        User actor = users.findById(actorId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Representative account was not found."));

        application.setCollegeDecidedBy(actor);
        application.setCollegeDecidedAt(Instant.now());
        application.setCollegeDecisionReason(decision.reason().strip());

        if (decision.outcome() == OrganizerData.Outcome.APPROVE) {
            application.setStatus(Status.PENDING_ADMIN);
        } else {
            application.setStatus(Status.COLLEGE_REJECTED);
        }

        return view(applications.saveAndFlush(application));
    }

    @Transactional(readOnly = true)
    public List<OrganizerData.ApplicationView> adminPending() {

        return applications.findByStatusOrderByCreatedAtAsc(Status.PENDING_ADMIN)
                .stream()
                .map(this::view)
                .toList();
    }

    public OrganizerData.ApplicationView adminDecision(
            Jwt jwt,
            UUID applicationId,
            OrganizerData.Decision decision) {

        UUID actorId;

        try {
            actorId = UUID.fromString(jwt.getSubject());
        } catch (RuntimeException exception) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Invalid Admin session.");
        }

        if (!sessions.currentRoles(jwt).contains("ADMIN")) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only an Admin can make the final decision.");
        }

        OrganizerApplication application = applications.findByIdForUpdate(applicationId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Organizer application was not found."));

        if (application.getStatus() != Status.PENDING_ADMIN) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This application is not awaiting an Admin decision.");
        }

        User actor = users.findById(actorId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Admin account was not found."));

        if (decision.outcome() == OrganizerData.Outcome.APPROVE) {

            User applicant = entityManager.find(
                    User.class,
                    application.getUser().getId(),
                    LockModeType.PESSIMISTIC_WRITE);

            if (applicant == null || !applicant.isActive()) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "The applicant account is unavailable.");
            }

            Role organizerRole = roles.findByName("ORGANIZER")
                    .orElseThrow(() -> new IllegalStateException(
                            "ORGANIZER role is missing from the database."));

            applicant.getRoles().add(organizerRole);

            application.setStatus(Status.APPROVED);

            // Invalidate any existing sessions after the role change.
            sessions.revokeAll(applicant.getId());

        } else {
            application.setStatus(Status.ADMIN_REJECTED);
        }

        application.setAdminDecidedBy(actor);
        application.setAdminDecidedAt(Instant.now());
        application.setAdminDecisionReason(decision.reason().strip());

        return view(applications.saveAndFlush(application));
    }

    private CollegeRepresentative verifiedRepresentative(UUID actorId) {

        CollegeRepresentative representative = representatives.findByUserId(actorId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "You are not registered as a college representative."));

        if (representative.getVerificationStatus() != VerificationStatus.VERIFIED
                || representative.getCollege().getVerificationStatus()
                        != VerificationStatus.VERIFIED) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "A verified representative of a verified college is required.");
        }

        return representative;
    }

    private OrganizerData.ApplicationView view(OrganizerApplication application) {

        return new OrganizerData.ApplicationView(
                application.getId(),
                application.getUser().getFullName(),
                application.getUser().getEmail(),
                application.getCollege().getName(),
                application.getDesignation(),
                application.getReason(),
                application.getStatus().name(),
                application.getCreatedAt(),
                application.getCollegeDecidedAt(),
                application.getCollegeDecisionReason(),
                application.getAdminDecidedAt(),
                application.getAdminDecisionReason());
    }
}
