package com.hacktrack.payment.integration;

import java.time.Instant;
import java.util.UUID;

/**
 * Integration contract between Member 3 (Payment & QR Tickets) and Member 4 (Attendance & Checkpoints).
 * Implementations execute within the caller's database transaction so ticket check-in and attendance
 * persistence commit or roll back atomically.
 */
public interface TicketAttendanceIntegrationPort {

    record CheckpointValidationOutcome(
            boolean valid,
            String code,
            String message
    ) {
        public static CheckpointValidationOutcome ok() {
            return new CheckpointValidationOutcome(true, "VALID", "Checkpoint verified");
        }

        public static CheckpointValidationOutcome rejected(String code, String message) {
            return new CheckpointValidationOutcome(false, code, message);
        }
    }

    record QrAttendanceCheckInCommand(
            UUID ticketId,
            String ticketCode,
            UUID studentId,
            UUID registrationId,
            UUID hackathonId,
            UUID checkpointId,
            String attendanceType,
            Instant checkedInAt,
            String verificationStatus,
            UUID validatorUserId
    ) {}

    CheckpointValidationOutcome validateCheckpoint(UUID checkpointId, UUID hackathonId, Instant now);

    void recordQrCheckIn(QrAttendanceCheckInCommand command);
}