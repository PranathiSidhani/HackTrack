
package com.hacktrack.organizers.entity;

import com.hacktrack.colleges.entity.College;
import com.hacktrack.users.entity.User;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

@Getter
@Setter
@Entity
@Table(name = "organizer_applications")
public class OrganizerApplication {

    public enum Status {
        PENDING_COLLEGE,
        COLLEGE_REJECTED,
        PENDING_ADMIN,
        ADMIN_REJECTED,
        APPROVED
    }

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "college_id", nullable = false)
    private College college;

    @Column(name = "designation", nullable = false, length = 100)
    private String designation;

    @Column(name = "reason", nullable = false, columnDefinition = "TEXT")
    private String reason;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private Status status = Status.PENDING_COLLEGE;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "college_decided_by")
    private User collegeDecidedBy;

    @Column(name = "college_decided_at")
    private Instant collegeDecidedAt;

    @Column(name = "college_decision_reason", length = 500)
    private String collegeDecisionReason;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "admin_decided_by")
    private User adminDecidedBy;

    @Column(name = "admin_decided_at")
    private Instant adminDecidedAt;

    @Column(name = "admin_decision_reason", length = 500)
    private String adminDecisionReason;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
