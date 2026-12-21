
package com.hacktrack.attendance.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;
import java.util.UUID;

public class CreateCheckpointRequest {

    @NotNull
    private UUID hackathonId;

    @NotBlank
    private String checkpointName;

    @NotBlank
    private String checkpointType;

    private LocalDateTime activeFrom;

    private LocalDateTime activeUntil;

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
}
