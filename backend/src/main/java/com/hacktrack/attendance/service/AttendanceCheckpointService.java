
package com.hacktrack.attendance.service;

import com.hacktrack.attendance.dto.CreateCheckpointRequest;
import com.hacktrack.attendance.entity.AttendanceCheckpoint;
import com.hacktrack.attendance.repository.AttendanceCheckpointRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AttendanceCheckpointService {

    private final AttendanceCheckpointRepository checkpointRepository;

    public AttendanceCheckpointService(
            AttendanceCheckpointRepository checkpointRepository) {
        this.checkpointRepository = checkpointRepository;
    }

    @Transactional
    public AttendanceCheckpoint createCheckpoint(
            CreateCheckpointRequest request) {

        if (request.getActiveFrom() != null
                && request.getActiveUntil() != null
                && !request.getActiveUntil().isAfter(
                        request.getActiveFrom())) {
            throw new IllegalArgumentException(
                    "End time must be after start time");
        }

        AttendanceCheckpoint checkpoint = new AttendanceCheckpoint();

        checkpoint.setHackathonId(request.getHackathonId());
        checkpoint.setCheckpointName(request.getCheckpointName());
        checkpoint.setCheckpointType(request.getCheckpointType());
        checkpoint.setActiveFrom(request.getActiveFrom());
        checkpoint.setActiveUntil(request.getActiveUntil());
        checkpoint.setStatus("ACTIVE");

        return checkpointRepository.save(checkpoint);
    }
}
