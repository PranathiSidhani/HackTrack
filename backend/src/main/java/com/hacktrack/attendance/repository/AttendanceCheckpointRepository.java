
package com.hacktrack.attendance.repository;

import com.hacktrack.attendance.entity.AttendanceCheckpoint;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface AttendanceCheckpointRepository
        extends JpaRepository<AttendanceCheckpoint, UUID> {

    List<AttendanceCheckpoint> findByHackathonId(UUID hackathonId);

    List<AttendanceCheckpoint> findByHackathonIdAndStatus(
            UUID hackathonId, String status);
}
