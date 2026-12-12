package com.hacktrack.auth;

import static com.hacktrack.auth.AuthDtos.*;
import static org.springframework.http.HttpStatus.*;

import com.hacktrack.colleges.repository.*;
import com.hacktrack.common.enums.VerificationStatus;
import com.hacktrack.users.entity.*;
import com.hacktrack.users.repository.*;
import java.nio.charset.StandardCharsets;
import com.hacktrack.users.StudentProfile;
import java.util.Objects;
import java.util.Locale;
import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class AuthService {
    private final UserRepository users;
    private final StudentRepository students;
    private final CollegeRepository colleges;
    private final DepartmentRepository departments;
    private final RoleRepository roles;
    private final PasswordEncoder encoder;
    private final Sessions sessions;
    private final CollegeRepresentativeRepository representatives;
    private final String dummyHash;

    AuthService(UserRepository users, StudentRepository students, CollegeRepository colleges,
                DepartmentRepository departments, RoleRepository roles, PasswordEncoder encoder,
                Sessions sessions, CollegeRepresentativeRepository representatives) {
        this.representatives = representatives;
        this.users = users;
        this.students = students;
        this.colleges = colleges;
        this.departments = departments;
        this.roles = roles;
        this.encoder = encoder;
        this.sessions = sessions;
        dummyHash = encoder.encode(UUID.randomUUID().toString());
    }

    public Profile register(Registration request) {
        String email = request.email().toLowerCase(Locale.ROOT);
        if (tooLong(request.password())) {
            throw new ResponseStatusException(BAD_REQUEST, "Password exceeds 72 UTF-8 bytes");
        }
        if (users.existsByEmail(email)) {
            throw new ResponseStatusException(CONFLICT, "Registration conflict");
        }
        var college = colleges.findById(request.collegeId())
                .filter(c -> c.getVerificationStatus() == VerificationStatus.VERIFIED)
                .orElseThrow(() -> new ResponseStatusException(BAD_REQUEST, "Invalid college"));
        Student student = new Student();
        student.setCollege(college);
        if (request.departmentId() != null) {
            student.setDepartment(departments.findByIdAndCollegeId(request.departmentId(), college.getId())
                    .orElseThrow(() -> new ResponseStatusException(BAD_REQUEST, "Invalid department")));
        }
        User user = new User();
        user.setEmail(email);
        user.setFullName(request.fullName().strip());
        user.setPhoneNumber(request.phoneNumber());
        user.setPasswordHash(encoder.encode(request.password()));
        user.getRoles().add(roles.findByName("STUDENT").orElseThrow());
        student.setUser(users.save(user));
        student.setRollNumber(request.rollNumber().strip());
        student.setCourse(request.course());
        student.setGraduationYear(request.graduationYear());
        students.saveAndFlush(student);
        return Profile.of(user, student, false);
    }

    static boolean tooLong(String password) {
        return password.getBytes(StandardCharsets.UTF_8).length > 72;
    }

    public Tokens login(Login request) {
        return sessions.open(profile(authenticate(request).getId()));
    }

    public User authenticate(Login request) {
        var user = users.findForLoginByEmail(request.email().toLowerCase(Locale.ROOT));
        if (tooLong(request.password()) ||
                !encoder.matches(request.password(), user.map(User::getPasswordHash).orElse(dummyHash))) {
            throw unauthorized();
        }
        return user.filter(User::isActive).orElseThrow(AuthService::unauthorized);
    }

    public Tokens refresh(String token) {
        return sessions.rotate(token, this::profile);
    }

    public void logout(UUID session) {
        sessions.revoke(session);
    }

    @Transactional(readOnly = true)
    public Profile profile(UUID id) {
        User user = users.findById(id).filter(User::isActive)
                .filter(u -> !u.getRoles().isEmpty()).orElseThrow(AuthService::unauthorized);
        boolean approved = user.getRoles().stream().anyMatch(role -> role.getName().equals("COLLEGE_REPRESENTATIVE"))
                && representatives.findByUserId(id).filter(rep ->
                        rep.getVerificationStatus() == VerificationStatus.VERIFIED
                        && rep.getCollege().getVerificationStatus() == VerificationStatus.VERIFIED).isPresent();
        return Profile.of(user, students.findByUserId(id).orElse(null), approved);
    }

    public Profile updateStudent(UUID id, StudentProfile.Update input) {
        var student = students.findForUpdateByUserId(id)
                .orElseThrow(() -> new ResponseStatusException(FORBIDDEN, "Student profile required"));
        var college = colleges.findById(input.collegeId())
                .filter(c -> c.getVerificationStatus() == VerificationStatus.VERIFIED)
                .orElseThrow(() -> new ResponseStatusException(BAD_REQUEST, "Choose a verified college"));
        var department = input.departmentId() == null ? null
                : departments.findByIdAndCollegeId(input.departmentId(), college.getId())
                    .orElseThrow(() -> new ResponseStatusException(BAD_REQUEST, "Invalid department for this college"));
        UUID previous = student.getDepartment() == null ? null : student.getDepartment().getId();
        String roll = input.rollNumber().strip();
        if (!student.getCollege().getId().equals(college.getId()) || !Objects.equals(previous, input.departmentId())
                || !student.getRollNumber().equals(roll)) {
            student.setVerificationStatus(VerificationStatus.PENDING);
            student.setVerifiedBy(null);
            student.setVerifiedAt(null);
        }
        student.getUser().setFullName(input.fullName().strip());
        student.getUser().setPhoneNumber(input.phoneNumber());
        student.setCollege(college);
        student.setDepartment(department);
        student.setRollNumber(roll);
        student.setCourse(input.course() == null ? null : input.course().strip());
        student.setGraduationYear(input.graduationYear());
        students.flush();
        return profile(id);
    }

    static ResponseStatusException unauthorized() {
        return new ResponseStatusException(UNAUTHORIZED, "Authentication failed");
    }
}
