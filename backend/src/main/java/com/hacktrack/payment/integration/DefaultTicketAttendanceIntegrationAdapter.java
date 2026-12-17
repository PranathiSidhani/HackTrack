
package com.hacktrack.payment.integration;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Component
public class DefaultTicketAttendanceIntegrationAdapter
        implements TicketAttendanceIntegrationPort {

    private final JdbcTemplate jdbc;

    public DefaultTicketAttendanceIntegrationAdapter(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public CheckpointValidationOutcome validateCheckpoint(
            UUID checkpointId,
            UUID hackathonId,
            Instant now) {

        if (checkpointId == null) {
            return CheckpointValidationOutcome.rejected(
                    "INVALID_CHECKPOINT",
                    "checkpointId is required for check-in");
        }

        if (!tableExists("attendance_checkpoints")) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Attendance checkpoints are not available");
        }

        var rows = jdbc.queryForList("""
                SELECT id, hackathon_id, status, active_from, active_until
                FROM attendance_checkpoints
                WHERE id = ?
                """, checkpointId);

        if (rows.isEmpty()) {
            return CheckpointValidationOutcome.rejected(
                    "INVALID_CHECKPOINT",
                    "Checkpoint does not exist");
        }

        Map<String, Object> cp = rows.getFirst();

        UUID cpHackathonId = toUuid(cp.get("hackathon_id"));

        if (!cpHackathonId.equals(hackathonId)) {
            return CheckpointValidationOutcome.rejected(
                    "CHECKPOINT_HACKATHON_MISMATCH",
                    "Checkpoint belongs to another hackathon");
        }

        String status = String.valueOf(cp.get("status"))
                .trim().toUpperCase();

        if (!"ACTIVE".equals(status)) {
            return CheckpointValidationOutcome.rejected(
                    "CHECKPOINT_INACTIVE",
                    "Checkpoint is not active");
        }

        Instant activeFrom = toInstant(cp.get("active_from"));

        if (activeFrom != null && now.isBefore(activeFrom)) {
            return CheckpointValidationOutcome.rejected(
                    "CHECKPOINT_INACTIVE",
                    "Checkpoint window has not started");
        }

        Instant activeUntil = toInstant(cp.get("active_until"));

        if (activeUntil != null && !now.isBefore(activeUntil)) {
            return CheckpointValidationOutcome.rejected(
                    "CHECKPOINT_INACTIVE",
                    "Checkpoint window has expired");
        }

        return CheckpointValidationOutcome.ok();
    }

    @Override
    public void recordQrCheckIn(QrAttendanceCheckInCommand command) {

        if (!tableExists("attendance_records")) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Attendance records are not available");
        }

        try {
            jdbc.update("""
                    INSERT INTO attendance_records (
                        id,
                        ticket_id,
                        checkpoint_id,
                        attendance_type,
                        scanned_at,
                        verification_status,
                        verified_by
                    )
                    VALUES (?, ?, ?, ?, ?, ?, ?)
                    """,
                    UUID.randomUUID(),
                    command.ticketId(),
                    command.checkpointId(),
                    command.attendanceType(),
                    Timestamp.from(command.checkedInAt()),
                    command.verificationStatus(),
                    command.validatorUserId()
            );

        } catch (DuplicateKeyException ex) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Duplicate attendance record for ticket, checkpoint and type");
        }
    }

    private boolean tableExists(String tableName) {
        String result = jdbc.queryForObject(
                "SELECT to_regclass(?)",
                String.class,
                "public." + tableName);

        return result != null;
    }

    private UUID toUuid(Object value) {
        if (value instanceof UUID uuid) {
            return uuid;
        }
        return UUID.fromString(String.valueOf(value));
    }

    private Instant toInstant(Object value) {
        if (value instanceof Timestamp timestamp) {
            return timestamp.toInstant();
        }
        if (value instanceof Instant instant) {
            return instant;
        }
        return null;
    }
}
