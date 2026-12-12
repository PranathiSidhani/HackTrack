
package com.hacktrack.attendance.service;

import com.hacktrack.attendance.entity.AttendanceCheckpoint;
import com.hacktrack.attendance.entity.AttendanceRecord;
import com.hacktrack.attendance.repository.AttendanceCheckpointRepository;
import com.hacktrack.attendance.repository.AttendanceRecordRepository;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class AttendanceService {

    private final AttendanceCheckpointRepository checkpointRepository;
    private final AttendanceRecordRepository recordRepository;
    private final ObjectProvider<TicketVerificationService> ticketVerificationProvider;

    public AttendanceService(
            AttendanceCheckpointRepository checkpointRepository,
            AttendanceRecordRepository recordRepository,
            ObjectProvider<TicketVerificationService> ticketVerificationProvider) {

        this.checkpointRepository = checkpointRepository;
        this.recordRepository = recordRepository;
        this.ticketVerificationProvider = ticketVerificationProvider;
    }

    @Transactional
    public AttendanceRecord markAttendance(
            UUID ticketId,
            UUID authenticatedStudentId,
            UUID checkpointId,
            String attendanceType,
            UUID verifiedBy) {

        // Validate attendance type
        if (!"CHECK_IN".equals(attendanceType)
                && !"CHECK_OUT".equals(attendanceType)) {
            throw new IllegalArgumentException(
                    "Invalid attendance type");
        }

        // Find checkpoint
        AttendanceCheckpoint checkpoint =
                checkpointRepository.findById(checkpointId)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Checkpoint not found"));

        // Verify ticket using Member 3's implementation
        TicketVerificationService ticketService =
                ticketVerificationProvider.getIfAvailable();

        if (ticketService == null) {
            throw new IllegalStateException(
                    "Ticket verification module is not integrated yet");
        }

        ticketService.verifyTicket(
                ticketId,
                authenticatedStudentId,
                checkpoint.getHackathonId()
        );

        // Check checkpoint status
        if (!"ACTIVE".equalsIgnoreCase(checkpoint.getStatus())) {
            throw new IllegalArgumentException(
                    "Checkpoint is not active");
        }

        // Check checkpoint time
        LocalDateTime now = LocalDateTime.now();

        if (checkpoint.getActiveFrom() != null
                && now.isBefore(checkpoint.getActiveFrom())) {
            throw new IllegalArgumentException(
                    "Checkpoint is not open yet");
        }

        if (checkpoint.getActiveUntil() != null
                && now.isAfter(checkpoint.getActiveUntil())) {
            throw new IllegalArgumentException(
                    "Checkpoint has expired");
        }

        // Prevent duplicate attendance
        boolean alreadyMarked =
                recordRepository
                        .existsByTicketIdAndCheckpointIdAndAttendanceType(
                                ticketId,
                                checkpointId,
                                attendanceType);

        if (alreadyMarked) {
            throw new IllegalArgumentException(
                    "Attendance already recorded");
        }

        // Create attendance record
        AttendanceRecord record = new AttendanceRecord();

        record.setTicketId(ticketId);
        record.setCheckpointId(checkpointId);
        record.setAttendanceType(attendanceType);
        record.setScannedAt(now);
        record.setVerificationStatus("VERIFIED");
        record.setVerifiedBy(verifiedBy);

        return recordRepository.save(record);
    }
}
