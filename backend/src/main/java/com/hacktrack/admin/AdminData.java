package com.hacktrack.admin;

import com.hacktrack.colleges.CollegeData.Contact;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class AdminData {
    private AdminData() {}

    public enum Outcome { VERIFIED, REJECTED }
    public enum RoleName { ADMIN, STUDENT, ORGANIZER, COLLEGE_REPRESENTATIVE, JURY }
    public record Decision(@NotNull Outcome status, @NotBlank @Size(max = 500) String reason) {}
    public record Access(@NotNull Boolean active, @NotBlank @Size(max = 500) String reason) {}
    public record RoleChange(@NotNull RoleName role, @NotNull Boolean grant,
                             @NotBlank @Size(max = 500) String reason) {}
    public record Edit(@NotBlank @Size(max = 200) String name, @NotNull @Valid Contact contact,
                       @NotBlank @Size(max = 500) String reason) {}

    public record Page<T>(List<T> content, int page, int size, long totalElements, long totalPages) {}
    public record Account(UUID id, String fullName, String email, boolean active, List<String> roles,
                          boolean student, boolean eligibleRepresentative) {}
    public record CollegeRow(UUID id, String name, String city, String email, String verificationStatus,
                             Instant createdAt, long pendingRepresentatives) {}
    public record Applicant(UUID id, UUID userId, String fullName, String email, String designation,
                            boolean active, String verificationStatus, Instant createdAt) {}
    public record Event(UUID administratorId, String administrator, String targetType, UUID targetId,
                        String action, String previousValue, String newValue, String reason, Instant recordedAt) {}
    public record CollegeDetails(UUID id, String name, String verificationStatus, Instant createdAt,
                                 Contact contact, List<Applicant> representatives, List<Event> history) {}
}
