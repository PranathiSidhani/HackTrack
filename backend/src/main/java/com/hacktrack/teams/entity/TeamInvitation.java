
package com.hacktrack.teams.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "team_invitations")
@Getter
@Setter
@NoArgsConstructor
public class TeamInvitation {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "team_id", nullable = false)
    private UUID teamId;

    @Column(name = "hackathon_id", nullable = false)
    private UUID hackathonId;

    @Column(name = "invited_student_id", nullable = false)
    private UUID invitedStudentId;

    @Column(name = "invited_by_student_id", nullable = false)
    private UUID invitedByStudentId;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private InvitationStatus status = InvitationStatus.PENDING;

    @Column(columnDefinition = "TEXT")
    private String message;

    @Column(name = "expires_at")
    private OffsetDateTime expiresAt;

    @Column(name = "responded_at")
    private OffsetDateTime respondedAt;

    @Column(name = "created_at", insertable = false, updatable = false)
    private OffsetDateTime createdAt;
}
