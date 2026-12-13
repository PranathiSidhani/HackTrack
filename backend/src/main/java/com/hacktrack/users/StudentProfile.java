package com.hacktrack.users;

import com.hacktrack.common.enums.VerificationStatus;
import com.hacktrack.users.entity.Student;
import jakarta.validation.constraints.*;
import java.util.UUID;
import java.util.stream.Stream;

public record StudentProfile(UUID collegeId, String collegeName, VerificationStatus collegeStatus,
                             UUID departmentId, String departmentName, String rollNumber,
                             String course, Integer graduationYear, VerificationStatus verificationStatus,
                             int completeness) {
    public record Update(@NotBlank @Size(max = 150) String fullName,
                         @Pattern(regexp = "^$|[+]?[0-9][0-9 ()-]{5,18}") String phoneNumber,
                         @NotNull UUID collegeId, UUID departmentId,
                         @NotBlank @Size(max = 50) String rollNumber,
                         @Size(max = 100) String course,
                         @Min(2000) @Max(2100) Integer graduationYear,
                         @Null UUID userId, @Null UUID studentId, @Null Object verificationStatus,
                         @Null Object role, @Null Object roles) {}

    public static StudentProfile from(Student student) {
        var college = student.getCollege();
        var department = student.getDepartment();
        var user = student.getUser();
        // Eight equally weighted profile fields. Approval is independent of completion.
        long filled = Stream.of(user.getFullName(), user.getEmail(), user.getPhoneNumber(),
                college.getId(), department == null ? null : department.getId(),
                student.getRollNumber(), student.getCourse(), student.getGraduationYear())
                .filter(value -> value != null && !value.toString().isBlank()).count();
        return new StudentProfile(college.getId(), college.getName(), college.getVerificationStatus(),
                department == null ? null : department.getId(), department == null ? null : department.getName(),
                student.getRollNumber(), student.getCourse(), student.getGraduationYear(),
                student.getVerificationStatus(), (int) Math.round(filled * 100.0 / 8));
    }
}
