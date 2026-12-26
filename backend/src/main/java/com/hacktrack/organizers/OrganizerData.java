
package com.hacktrack.organizers;

import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.UUID;

public final class OrganizerData {

    private OrganizerData() {
    }

    public record ApplicationRequest(
            @NotBlank @Size(max = 150) String fullName,
            @NotBlank @Email @Size(max = 255) String email,
            @NotBlank @Size(min = 12, max = 72) String password,
            @Size(max = 20) String phoneNumber,
            @NotNull UUID collegeId,
            @NotBlank @Size(max = 100) String designation,
            @NotBlank @Size(max = 5000) String reason) {
        @Override
        public String toString() {
            return "ApplicationRequest[redacted]";
        }
    }

    public enum Outcome {
        APPROVE,
        REJECT
    }

    public record Decision(
            @NotNull Outcome outcome,
            @NotBlank @Size(max = 500) String reason) {
    }

    public record ApplicationView(
            UUID id,
            String fullName,
            String email,
            String collegeName,
            String designation,
            String reason,
            String status,
            Instant createdAt,
            Instant collegeDecidedAt,
            String collegeDecisionReason,
            Instant adminDecidedAt,
            String adminDecisionReason) {
    }

    public record JuryRegistrationRequest(
            @NotBlank @Size(max = 150) String fullName,
            @NotBlank @Email @Size(max = 255) String email,
            @Size(max = 20) String phoneNumber) {
    }

    public record JuryMemberView(
            UUID id,
            String fullName,
            String email,
            String phoneNumber,
            Instant registeredAt) {
    }

}
