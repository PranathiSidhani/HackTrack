
package com.hacktrack.attendance.service;

import com.hacktrack.attendance.entity.AttendanceRecord;
import com.hacktrack.attendance.repository.AttendanceRecordRepository;

import org.springframework.stereotype.Service;
import java.util.List;
import java.util.UUID;

@Service
public class AttendanceHistoryService {

    private final AttendanceRecordRepository recordRepository;

    public AttendanceHistoryService(
            AttendanceRecordRepository recordRepository) {
        this.recordRepository = recordRepository;
    }

    // Get attendance history using a student's ticket ID
    public List<AttendanceRecord> getStudentAttendance(UUID ticketId) {
        return recordRepository.findByTicketId(ticketId);
    }

    // Get attendance records for a checkpoint
    public List<AttendanceRecord> getCheckpointAttendance(
            UUID checkpointId) {
        return recordRepository.findByCheckpointId(checkpointId);
    }

    // Get attendance records verified by an organizer
    public List<AttendanceRecord> getVerifiedAttendance(UUID verifiedBy) {
        return recordRepository.findByVerifiedBy(verifiedBy);
    }
}
