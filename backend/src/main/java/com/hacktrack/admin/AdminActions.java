package com.hacktrack.admin;

import static com.hacktrack.admin.AdminData.*;
import static com.hacktrack.common.enums.VerificationStatus.*;
import static org.springframework.http.HttpStatus.*;
import com.hacktrack.auth.Sessions;
import com.hacktrack.colleges.entity.*;
import com.hacktrack.colleges.repository.*;
import com.hacktrack.common.enums.VerificationStatus;
import com.hacktrack.users.entity.User;
import com.hacktrack.users.repository.*;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
@Transactional
public class AdminActions {
    private final JdbcClient db;
    private final EntityManager em;
    private final Sessions sessions;
    private final RoleRepository roles;
    private final CollegeRepository colleges;
    private final CollegeRepresentativeRepository representatives;
    private final StudentRepository students;

    private User begin(Jwt token) {
        // Serialize administrative decisions across application instances, then recheck the actor.
        db.sql("SELECT pg_advisory_xact_lock(hashtext('hacktrack.admin.writes'))")
                .query((rs, row) -> true).single();
        if (!sessions.currentRoles(token).contains("ADMIN")) {
            throw new ResponseStatusException(FORBIDDEN, "Administrator access required");
        }
        return em.find(User.class, UUID.fromString(token.getSubject()));
    }

    private <T> T lock(Class<T> type, UUID id) {
        var entity = em.find(type, id, LockModeType.PESSIMISTIC_WRITE);
        if (entity == null) throw new ResponseStatusException(NOT_FOUND, "Record not found");
        return entity;
    }

    private void event(User actor, String type, UUID target, String action, String before,
                       String after, String reason) {
        // The event and subsequent JDBC reads must observe the same changes as JPA.
        em.flush();
        db.sql("""
                INSERT INTO member1_admin_events
                    (administrator_id, target_type, target_id, action, previous_value, new_value, reason)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """).params(actor.getId(), type, target, action, before, after, reason.strip()).update();
    }

    private static void requirePending(VerificationStatus status) {
        if (status != PENDING) throw new ResponseStatusException(CONFLICT, "A decision is already recorded");
    }

    private static void preventSelf(User actor, UUID id) {
        if (actor.getId().equals(id)) throw new ResponseStatusException(FORBIDDEN, "Self-management is not permitted");
    }

    public void decideCollege(Jwt jwt, UUID id, Decision input) {
        var actor = begin(jwt);
        var c = lock(College.class, id);
        requirePending(c.getVerificationStatus());
        var applicants = representatives.findByCollegeId(id);
        for (var applicant : applicants) preventSelf(actor, applicant.getUser().getId());
        c.setVerificationStatus(VerificationStatus.valueOf(input.status().name()));
        c.setVerifiedBy(actor);
        c.setVerifiedAt(Instant.now());
        event(actor, "COLLEGE", id, "VERIFICATION", "PENDING", input.status().name(), input.reason());
        if (input.status() == Outcome.REJECTED) {
            for (var applicant : applicants) {
                if (applicant.getVerificationStatus() == PENDING) decide(actor, applicant, input);
            }
        }
    }

    public void decideRepresentative(Jwt jwt, UUID id, Decision input) {
        var actor = begin(jwt);
        var rep = lock(CollegeRepresentative.class, id);
        preventSelf(actor, rep.getUser().getId());
        requirePending(rep.getVerificationStatus());
        if (input.status() == Outcome.VERIFIED && rep.getCollege().getVerificationStatus() != VERIFIED) {
            throw new ResponseStatusException(CONFLICT, "Approve the college first");
        }
        decide(actor, rep, input);
    }

    private void decide(User actor, CollegeRepresentative rep, Decision decision) {
        User user = lock(User.class, rep.getUser().getId());
        boolean approve = decision.status() == Outcome.VERIFIED;
        if (approve && !user.isActive()) throw new ResponseStatusException(CONFLICT, "Account is inactive");
        rep.setVerificationStatus(approve ? VERIFIED : REJECTED);
        rep.setVerifiedAt(Instant.now());
        rep.setVerifiedBy(actor);
        event(actor, "REPRESENTATIVE", rep.getId(), "VERIFICATION", "PENDING", decision.status().name(), decision.reason());
        if (has(user, RoleName.COLLEGE_REPRESENTATIVE) != approve) {
            changeRole(actor, user, RoleName.COLLEGE_REPRESENTATIVE, approve, decision.reason());
        }
        sessions.revokeAll(user.getId());
    }

    private boolean has(User user, RoleName role) {
        return user.getRoles().stream().anyMatch(r -> r.getName().equals(role.name()));
    }

    private void protectLastAdmin(User user) {
        if (!user.isActive() || !has(user, RoleName.ADMIN)) return;
        boolean another = db.sql("""
                SELECT EXISTS (SELECT 1 FROM users u JOIN user_roles ur ON ur.user_id = u.id
                JOIN roles r ON r.id = ur.role_id WHERE u.is_active AND r.name = 'ADMIN' AND u.id <> ?)
                """).param(user.getId()).query(Boolean.class).single();
        if (!another) throw new ResponseStatusException(CONFLICT, "The last active administrator must remain active");
    }

    public void access(Jwt jwt, UUID id, Access input) {
        var actor = begin(jwt);
        var user = lock(User.class, id);
        if (!input.active()) protectLastAdmin(user);
        preventSelf(actor, id);
        if (user.isActive() == input.active()) throw new ResponseStatusException(CONFLICT, "Account status is unchanged");
        event(actor, "USER", id, "ACCOUNT_STATUS", String.valueOf(user.isActive()), input.active().toString(), input.reason());
        user.setActive(input.active());
        em.flush();
        sessions.revokeAll(id);
        db.sql("DELETE FROM password_reset_tokens WHERE user_id = ?").param(id).update();
    }

    public void role(Jwt jwt, UUID id, RoleChange input) {
        var actor = begin(jwt);
        var user = lock(User.class, id);
        var role = input.role();
        if (!input.grant() && role == RoleName.ADMIN) protectLastAdmin(user);
        preventSelf(actor, id);
        if (has(user, role) == input.grant()) throw new ResponseStatusException(CONFLICT, "Role is unchanged");
        if (input.grant()) {
            if (!user.isActive()) throw new ResponseStatusException(CONFLICT, "Account is inactive");
            if (role == RoleName.STUDENT && students.findByUserId(id).isEmpty()) {
                throw new ResponseStatusException(CONFLICT, "Student profile required");
            }
            if (role == RoleName.COLLEGE_REPRESENTATIVE && representatives.findByUserId(id)
                    .filter(r -> r.getVerificationStatus() == VERIFIED
                            && r.getCollege().getVerificationStatus() == VERIFIED).isEmpty()) {
                throw new ResponseStatusException(CONFLICT, "Verified representative and college required");
            }
        }
        changeRole(actor, user, role, input.grant(), input.reason());
        sessions.revokeAll(id);
    }

    private void changeRole(User actor, User user, RoleName role, boolean grant, String reason) {
        if (grant) user.getRoles().add(roles.findByName(role.name()).orElseThrow());
        else user.getRoles().removeIf(r -> r.getName().equals(role.name()));
        db.sql("DELETE FROM password_reset_tokens WHERE user_id = ?").param(user.getId()).update();
        event(actor, "USER", user.getId(), grant ? "GRANT_ROLE" : "REVOKE_ROLE",
                grant ? "" : role.name(), grant ? role.name() : "", reason);
    }

    public void edit(Jwt jwt, UUID id, Edit input) {
        var actor = begin(jwt);
        var c = lock(College.class, id);
        String name = input.name().strip().replaceAll("\\s+", " ");
        db.sql("SELECT pg_advisory_xact_lock(hashtext(lower(?)))").param(name)
                .query((rs, row) -> true).single();
        if (!name.equalsIgnoreCase(c.getName()) && colleges.existsByNameIgnoreCase(name)) {
            throw new ResponseStatusException(CONFLICT, "College name already in use");
        }
        String previous = c.getName() + " " + AdminQueries.contact(c);
        c.setName(name);
        input.contact().apply(c);
        event(actor, "COLLEGE", id, "EDIT", previous, name + " " + AdminQueries.contact(c), input.reason());
    }
}
