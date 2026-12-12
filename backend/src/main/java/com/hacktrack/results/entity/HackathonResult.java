
package com.hacktrack.results.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "results")
public class HackathonResult {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "hackathon_id", nullable = false)
    private UUID hackathonId;

    @Column(name = "team_id", nullable = false)
    private UUID teamId;

    @Column(name = "round_id", nullable = false)
    private UUID roundId;

    @Column(name = "final_rank")
    private Integer finalRank;

    @Column(name = "final_score")
    private Double finalScore;

    @Column(name = "qualification_status", nullable = false)
    private String qualificationStatus;

    @Column(name = "published_at")
    private LocalDateTime publishedAt;

    public HackathonResult() {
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

    public UUID getTeamId() {
        return teamId;
    }

    public void setTeamId(UUID teamId) {
        this.teamId = teamId;
    }

    public UUID getRoundId() {
        return roundId;
    }

    public void setRoundId(UUID roundId) {
        this.roundId = roundId;
    }

    public Integer getFinalRank() {
        return finalRank;
    }

    public void setFinalRank(Integer finalRank) {
        this.finalRank = finalRank;
    }

    public Double getFinalScore() {
        return finalScore;
    }

    public void setFinalScore(Double finalScore) {
        this.finalScore = finalScore;
    }

    public String getQualificationStatus() {
        return qualificationStatus;
    }

    public void setQualificationStatus(String qualificationStatus) {
        this.qualificationStatus = qualificationStatus;
    }

    public LocalDateTime getPublishedAt() {
        return publishedAt;
    }

    public void setPublishedAt(LocalDateTime publishedAt) {
        this.publishedAt = publishedAt;
    }
}
