
package com.hacktrack.attendance.service;

import com.hacktrack.attendance.entity.AttendanceCheckpoint;
import com.hacktrack.attendance.entity.AttendanceRecord;
import com.hacktrack.attendance.repository.AttendanceCheckpointRepository;
import com.hacktrack.attendance.repository.AttendanceRecordRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class AttendanceService {

    private final AttendanceCheckpointRepository checkpointRepository;
    private final AttendanceRecordRepository recordRepository;

    public AttendanceService(
            AttendanceCheckpointRepository checkpointRepository,
            AttendanceRecordRepository recordRepository) {
        this.checkpointRepository = checkpointRepository;
        this.recordRepository = recordRepository;
    }

    @Transactional
    public AttendanceRecord markCheckOut(
            UUID ticketId,
            UUID checkpointId,
            UUID verifiedBy) {

        AttendanceCheckpoint checkpoint = checkpointRepository
                .findById(checkpointId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Checkpoint not found"));

        if (!"ACTIVE".equalsIgnoreCase(checkpoint.getStatus())) {
            throw new IllegalArgumentException(
                    "Checkpoint is not active");
        }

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

        boolean checkedIn = recordRepository
                .existsByTicketIdAndCheckpointIdAndAttendanceType(
                        ticketId, checkpointId, "QR_CHECK_IN");

        if (!checkedIn) {
            throw new IllegalArgumentException(
                    "Student must check in before checking out");
        }

        boolean alreadyCheckedOut = recordRepository
                .existsByTicketIdAndCheckpointIdAndAttendanceType(
                        ticketId, checkpointId, "CHECK_OUT");

        if (alreadyCheckedOut) {
            throw new IllegalArgumentException(
                    "Check-out already recorded");
        }

        AttendanceRecord record = new AttendanceRecord();
        record.setTicketId(ticketId);
        record.setCheckpointId(checkpointId);
        record.setAttendanceType("CHECK_OUT");
        record.setScannedAt(now);
        record.setVerificationStatus("VERIFIED");
        record.setVerifiedBy(verifiedBy);

        return recordRepository.save(record);
    }
}
