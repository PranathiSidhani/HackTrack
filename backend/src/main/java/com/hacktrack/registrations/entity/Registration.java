
package com.hacktrack.registrations.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(
    name = "registrations",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uq_hackathon_team_registration",
            columnNames = {"hackathon_id", "team_id"}
        )
    }
)
@Getter
@Setter
@NoArgsConstructor
public class Registration {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "hackathon_id", nullable = false)
    private UUID hackathonId;

    @Column(name = "team_id", nullable = false)
    private UUID teamId;

    @Column(name = "submitted_by_student_id", nullable = false)
    private UUID submittedByStudentId;

    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private RegistrationStatus status =
            RegistrationStatus.PENDING;

    @Column(name = "registered_at", insertable = false, updatable = false)
    private OffsetDateTime registeredAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        updatedAt = OffsetDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = OffsetDateTime.now();
    }
}
