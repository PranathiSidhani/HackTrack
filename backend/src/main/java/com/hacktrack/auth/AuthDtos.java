package com.hacktrack.auth;

import com.hacktrack.users.StudentProfile;
import com.hacktrack.users.entity.Student;
import com.hacktrack.users.entity.Role;
import com.hacktrack.users.entity.User;
import jakarta.validation.constraints.*;
import java.util.List;
import java.util.UUID;

public final class AuthDtos {
    private AuthDtos() {}

    public record Registration(
            @NotBlank @Size(max = 150) String fullName,
            @NotBlank @Email @Size(max = 255) String email,
            @NotBlank @Size(min = 12, max = 72) String password,
            @Size(max = 20) String phoneNumber,
            @NotNull UUID collegeId,
            UUID departmentId,
            @NotBlank @Size(max = 50) String rollNumber,
            @Size(max = 100) String course,
            @Min(2000) @Max(2100) Integer graduationYear,
            @Null(message = "Roles are assigned by the server") Object role,
            @Null(message = "Roles are assigned by the server") Object roles) {
        @Override public String toString() { return "Registration[redacted]"; }
    }

    public record Login(@NotBlank @Email @Size(max = 255) String email,
                        @NotBlank @Size(max = 72) String password) {
        @Override public String toString() { return "Login[redacted]"; }
    }

    public record Refresh(@NotBlank @Pattern(regexp = "[A-Za-z0-9_-]{43}") String refreshToken) {
        @Override public String toString() { return "Refresh[redacted]"; }
    }

    public record Profile(UUID userId, String fullName, String email, String phoneNumber,
                          UUID studentId, List<String> roles, String role, StudentProfile student) {
        static Profile of(User user, Student student, boolean authorizedCollege) {
            var names = user.getRoles().stream().map(Role::getName)
                    .filter(name -> !"COLLEGE_REPRESENTATIVE".equals(name) || authorizedCollege)
                    .sorted().toList();
            if (names.isEmpty()) throw AuthService.unauthorized();
            // Provisional UI alias. Authorities always use the persisted role names.
            String role = switch (names.getFirst()) {
                case "COLLEGE_REPRESENTATIVE" -> "college";
                default -> names.getFirst().toLowerCase(java.util.Locale.ROOT);
            };
            return new Profile(user.getId(), user.getFullName(), user.getEmail(),
                    user.getPhoneNumber(), student == null ? null : student.getId(), names, role,
                    student == null ? null : StudentProfile.from(student));
        }
    }

    public record Tokens(String accessToken, String refreshToken, long expiresIn, Profile user) {
        @Override public String toString() { return "Tokens[redacted]"; }
    }
}
