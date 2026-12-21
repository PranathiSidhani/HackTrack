
package com.hacktrack.attendance.repository;

import com.hacktrack.attendance.entity.AttendanceRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface AttendanceRecordRepository
        extends JpaRepository<AttendanceRecord, UUID> {

    boolean existsByTicketIdAndCheckpointIdAndAttendanceType(
            UUID ticketId,
            UUID checkpointId,
            String attendanceType);

    boolean existsByTicketIdAndCheckpointIdAndAttendanceTypeIgnoreCase(
            UUID ticketId,
            UUID checkpointId,
            String attendanceType);

    List<AttendanceRecord> findByTicketId(UUID ticketId);

    List<AttendanceRecord> findByCheckpointId(UUID checkpointId);

    List<AttendanceRecord> findByVerifiedBy(UUID verifiedBy);
}
