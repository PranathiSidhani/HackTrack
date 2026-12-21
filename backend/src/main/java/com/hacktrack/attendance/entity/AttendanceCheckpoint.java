
package com.hacktrack.attendance.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "attendance_checkpoints")
public class AttendanceCheckpoint {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "hackathon_id", nullable = false)
    private UUID hackathonId;

    @Column(name = "checkpoint_name", nullable = false)
    private String checkpointName;

    @Column(name = "checkpoint_type", nullable = false)
    private String checkpointType;

    @Column(name = "active_from")
    private LocalDateTime activeFrom;

    @Column(name = "active_until")
    private LocalDateTime activeUntil;

    @Column(name = "status", nullable = false)
    private String status;

    public AttendanceCheckpoint() {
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

    public String getCheckpointName() {
        return checkpointName;
    }

    public void setCheckpointName(String checkpointName) {
        this.checkpointName = checkpointName;
    }

    public String getCheckpointType() {
        return checkpointType;
    }

    public void setCheckpointType(String checkpointType) {
        this.checkpointType = checkpointType;
    }

    public LocalDateTime getActiveFrom() {
        return activeFrom;
    }

    public void setActiveFrom(LocalDateTime activeFrom) {
        this.activeFrom = activeFrom;
    }

    public LocalDateTime getActiveUntil() {
        return activeUntil;
    }

    public void setActiveUntil(LocalDateTime activeUntil) {
        this.activeUntil = activeUntil;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
