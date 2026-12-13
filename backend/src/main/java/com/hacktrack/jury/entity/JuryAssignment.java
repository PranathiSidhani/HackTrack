
package com.hacktrack.jury.entity;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "jury_assignments")
public class JuryAssignment {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "hackathon_id", nullable = false)
    private UUID hackathonId;

    @Column(name = "round_id", nullable = false)
    private UUID roundId;

    @Column(name = "jury_user_id", nullable = false)
    private UUID juryUserId;

    @Column(name = "team_id")
    private UUID teamId;

    @Column(name = "assignment_status", nullable = false)
    private String assignmentStatus;

    public JuryAssignment() {
    }

    public UUID getId() {
        return id;
    }

    public UUID getHackathonId() {
        return hackathonId;
    }

    public void setHackathonId(UUID hackathonId) {
        this.hackathonId = hackathonId;
    }

    public UUID getRoundId() {
        return roundId;
    }

    public void setRoundId(UUID roundId) {
        this.roundId = roundId;
    }

    public UUID getJuryUserId() {
        return juryUserId;
    }

    public void setJuryUserId(UUID juryUserId) {
        this.juryUserId = juryUserId;
    }

    public UUID getTeamId() {
        return teamId;
    }

    public void setTeamId(UUID teamId) {
        this.teamId = teamId;
    }

    public String getAssignmentStatus() {
        return assignmentStatus;
    }

    public void setAssignmentStatus(String assignmentStatus) {
        this.assignmentStatus = assignmentStatus;
    }
}
