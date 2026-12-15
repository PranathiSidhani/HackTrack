package com.hacktrack.payment.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "ticket_validation_logs")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class TicketValidationLog {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "ticket_id")
    private UUID ticketId;

    @Column(name = "submitted_token_hash", length = 64)
    private String submittedTokenHash;

    @Column(name = "validator_user_id")
    private UUID validatorUserId;

    @Column(name = "authenticated_student_id")
    private UUID authenticatedStudentId;

    @Column(name = "student_id")
    private UUID studentId;

    @Column(name = "hackathon_id")
    private UUID hackathonId;

    @Column(name = "checkpoint_id")
    private UUID checkpointId;

    @Column(name = "validation_result", nullable = false, length = 40)
    private String validationResult;

    @Column(columnDefinition = "TEXT")
    private String notes;

    @Column(name = "validated_at", nullable = false)
    @Builder.Default
    private Instant validatedAt = Instant.now();
}