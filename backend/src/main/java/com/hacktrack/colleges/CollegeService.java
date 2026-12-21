package com.hacktrack.colleges;

import static com.hacktrack.colleges.CollegeData.*;
import static com.hacktrack.common.enums.VerificationStatus.VERIFIED;
import static org.springframework.http.HttpStatus.*;
import com.hacktrack.auth.AuthDtos.Login;
import com.hacktrack.auth.AuthService;
import com.hacktrack.colleges.entity.*;
import com.hacktrack.colleges.repository.*;
import com.hacktrack.users.entity.User;
import com.hacktrack.users.repository.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
@Transactional
public class CollegeService {
    private final CollegeRepository colleges;
    private final CollegeRepresentativeRepository representatives;
    private final DepartmentRepository departments;
    private final StudentRepository students;
    private final UserRepository users;
    private final AuthService auth;
    private final PasswordEncoder encoder;
    private final JdbcClient db;

    private College verified(UUID id) {
        return colleges.findById(id).filter(c -> c.getVerificationStatus() == VERIFIED)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Verified college not found"));
    }

    College own(UUID user) {
        return representatives.findByUserId(user)
                .filter(r -> r.getVerificationStatus() == VERIFIED && r.getCollege().getVerificationStatus() == VERIFIED)
                .orElseThrow(() -> new ResponseStatusException(FORBIDDEN, "Verified college access required"))
                .getCollege();
    }

    public Status register(Registration input) {
        String name = input.name().strip().replaceAll("\\s+", " ");
        // Serialize duplicate submissions without changing the shared colleges schema.
        db.sql("SELECT pg_advisory_xact_lock(hashtext(lower(?)))").param(name)
                .query((rs, row) -> true).single();
        if (colleges.existsByNameIgnoreCase(name)) {
            throw new ResponseStatusException(CONFLICT, "College already registered or awaiting review");
        }
        var college = new College();
        college.setName(name);
        input.contact().apply(college);
        return apply(colleges.save(college), input.representative());
    }

    public Status request(Application input) {
        return apply(verified(input.collegeId()), input.representative());
    }

    private Status apply(College college, Applicant input) {
        String email = input.email().toLowerCase(Locale.ROOT);
        if (users.existsByEmail(email)) {
            throw new ResponseStatusException(CONFLICT, "Account or request already exists");
        }
        if (input.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(BAD_REQUEST, "Password exceeds 72 UTF-8 bytes");
        }
        User user = new User();
        user.setFullName(input.fullName().strip());
        user.setEmail(email);
        user.setPasswordHash(encoder.encode(input.password()));
        // Phase 6 must explicitly approve the affiliation and assign the persisted role.
        CollegeRepresentative rep = new CollegeRepresentative();
        rep.setCollege(college);
        rep.setUser(users.save(user));
        rep.setDesignation(input.designation().strip());
        return statusOf(representatives.saveAndFlush(rep));
    }

    public Status status(Login credentials) {
        var user = auth.authenticate(credentials);
        return statusOf(representatives.findByUserId(user.getId())
                .orElseThrow(() -> new ResponseStatusException(UNAUTHORIZED, "Authentication failed")));
    }

    private Status statusOf(CollegeRepresentative rep) {
        var c = rep.getCollege();
        return new Status(rep.getId(), c.getId(), c.getName(), c.getVerificationStatus(), rep.getVerificationStatus());
    }

    private Details details(College c) {
        var list = departments.findByCollegeIdOrderByName(c.getId()).stream().map(DepartmentView::from).toList();
        return new Details(c.getId(), c.getName(), c.getVerificationStatus(), c.getEmail(), c.getPhoneNumber(),
                c.getWebsite(), c.getAddressLine1(), c.getAddressLine2(), c.getCity(), c.getState(), c.getCountry(),
                c.getPostalCode(), list);
    }

    public Details mine(UUID user) {
        return details(own(user));
    }

    public Details update(UUID user, Contact contact) {
        var college = own(user);
        contact.apply(college);
        return details(college);
    }

    private Department scoped(UUID id, College college) {
        return departments.findByIdAndCollegeId(id, college.getId())
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Department not found"));
    }

    public DepartmentView saveDepartment(UUID user, UUID id, DepartmentInput input) {
        var college = own(user);
        var department = id == null ? new Department() : scoped(id, college);
        String name = input.name().strip();
        if (departments.findByCollegeIdAndNameIgnoreCase(college.getId(), name)
                .filter(d -> !d.getId().equals(id)).isPresent()) {
            throw new ResponseStatusException(CONFLICT, "Department already exists");
        }
        department.setName(name);
        department.setCollege(college);
        department.setCode(input.code());
        return DepartmentView.from(departments.saveAndFlush(department));
    }

    public void deleteDepartment(UUID user, UUID id) {
        var department = scoped(id, own(user));
        if (students.existsByDepartmentId(id)) {
            throw new ResponseStatusException(CONFLICT, "Students are still assigned to this department");
        }
        departments.delete(department);
        departments.flush();
    }
}
