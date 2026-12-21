
package com.hacktrack.results.entity;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "awards")
public class Award {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "hackathon_id", nullable = false)
    private UUID hackathonId;

    @Column(name = "team_id", nullable = false)
    private UUID teamId;

    @Column(name = "award_name", nullable = false)
    private String awardName;

    @Column(name = "award_description")
    private String awardDescription;

    public Award() {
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

    public String getAwardName() {
        return awardName;
    }

    public void setAwardName(String awardName) {
        this.awardName = awardName;
    }

    public String getAwardDescription() {
        return awardDescription;
    }

    public void setAwardDescription(String awardDescription) {
        this.awardDescription = awardDescription;
    }
}
