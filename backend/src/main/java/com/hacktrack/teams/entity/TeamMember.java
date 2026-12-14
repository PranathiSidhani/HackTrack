
package com.hacktrack.teams.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(
    name = "team_members",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uq_team_student",
            columnNames = {"team_id", "student_id"}
        ),
        @UniqueConstraint(
            name = "uq_hackathon_student",
            columnNames = {"hackathon_id", "student_id"}
        )
    }
)
@Getter
@Setter
@NoArgsConstructor
public class TeamMember {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "team_id", nullable = false)
    private UUID teamId;

    @Column(name = "hackathon_id", nullable = false)
    private UUID hackathonId;

    @Column(name = "student_id", nullable = false)
    private UUID studentId;

    @Enumerated(EnumType.STRING)
    @Column(name = "member_role", length = 20)
    private TeamMemberRole memberRole = TeamMemberRole.MEMBER;

    @Column(name = "joined_at", insertable = false, updatable = false)
    private OffsetDateTime joinedAt;
}
