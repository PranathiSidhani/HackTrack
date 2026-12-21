package com.hacktrack.payment.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "qr_tickets")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class QrTicket {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "ticket_code", nullable = false, unique = true, length = 32)
    private String ticketCode;

    @Column(name = "token_hash", nullable = false, unique = true, length = 64)
    private String tokenHash;

    @Column(name = "token_version", nullable = false)
    private Integer tokenVersion = 1;

    @Column(name = "registration_id", nullable = false)
    private UUID registrationId;

    @Column(name = "hackathon_id", nullable = false)
    private UUID hackathonId;

    @Column(name = "student_id", nullable = false)
    private UUID studentId;

    @Column(name = "payment_transaction_id", nullable = false)
    private UUID paymentTransactionId;

    @Column(nullable = false, length = 25)
    private String status;

    @Column(name = "checked_in_at")
    private Instant checkedInAt;

    @Column(name = "revoked_reason", columnDefinition = "TEXT")
    private String revokedReason;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();
}