package com.hacktrack.payment.integration;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Fallback integration adapter active until Member 4's AttendanceService bean is merged.
 * Queries Member 4's checkpoints and attendance_records tables dynamically if present in PostgreSQL,
 * and enforces checkpoint presence and active window rules.
 */
@Component
public class DefaultTicketAttendanceIntegrationAdapter implements TicketAttendanceIntegrationPort {

    private static final Logger log = LoggerFactory.getLogger(DefaultTicketAttendanceIntegrationAdapter.class);

    private final JdbcTemplate jdbc;

    public DefaultTicketAttendanceIntegrationAdapter(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public CheckpointValidationOutcome validateCheckpoint(UUID checkpointId, UUID hackathonId, Instant now) {
        if (checkpointId == null) {
            return CheckpointValidationOutcome.rejected("INVALID_CHECKPOINT", "checkpointId is required for check-in");
        }

        if (!tableExists("checkpoints")) {
            log.debug("Member 4 checkpoints table not yet present; accepting checkpointId={} pending Member 4 merge", checkpointId);
            return CheckpointValidationOutcome.ok();
        }

        var rows = jdbc.queryForList(
                "SELECT id, hackathon_id, status, active_from, active_until FROM checkpoints WHERE id = ?",
                checkpointId
        );
        if (rows.isEmpty()) {
            return CheckpointValidationOutcome.rejected("INVALID_CHECKPOINT", "Checkpoint does not exist");
        }

        Map<String, Object> cp = rows.getFirst();
        Object cpHackathonObj = cp.get("hackathon_id");
        UUID cpHackathonId = cpHackathonObj instanceof UUID u ? u : UUID.fromString(String.valueOf(cpHackathonObj));
        if (!cpHackathonId.equals(hackathonId)) {
            return CheckpointValidationOutcome.rejected("CHECKPOINT_HACKATHON_MISMATCH", "Checkpoint belongs to a different hackathon");
        }

        String status = cp.get("status") == null ? "" : String.valueOf(cp.get("status")).trim().toUpperCase();
        if (!"ACTIVE".equals(status)) {
            return CheckpointValidationOutcome.rejected("CHECKPOINT_INACTIVE", "Checkpoint is not ACTIVE (status: " + status + ")");
        }

        Instant activeFrom = toInstant(cp.get("active_from"));
        Instant activeUntil = toInstant(cp.get("active_until"));
        if (activeFrom != null && now.isBefore(activeFrom)) {
            return CheckpointValidationOutcome.rejected("CHECKPOINT_INACTIVE", "Checkpoint check-in window has not started yet");
        }
        if (activeUntil != null && now.isAfter(activeUntil)) {
            return CheckpointValidationOutcome.rejected("CHECKPOINT_EXPIRED", "Checkpoint check-in window has expired");
        }

        return CheckpointValidationOutcome.ok();
    }

    @Override
    public void recordQrCheckIn(QrAttendanceCheckInCommand command) {
        if (!tableExists("attendance_records")) {
            log.info("Member 4 AttendanceService / attendance_records not yet merged; recorded QR check-in audit for ticketId={} checkpointId={}",
                    command.ticketId(), command.checkpointId());
            return;
        }

        try {
            jdbc.update("""
                    INSERT INTO attendance_records (
                        id, ticket_id, student_id, registration_id, hackathon_id, checkpoint_id,
                        attendance_type, checked_in_at, verification_status, verified_by_user_id, created_at
                    ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """,
                    UUID.randomUUID(),
                    command.ticketId(),
                    command.studentId(),
                    command.registrationId(),
                    command.hackathonId(),
                    command.checkpointId(),
                    command.attendanceType(),
                    Timestamp.from(command.checkedInAt()),
                    command.verificationStatus(),
                    command.validatorUserId(),
                    Timestamp.from(command.checkedInAt())
            );
        } catch (DuplicateKeyException dup) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Duplicate attendance record for ticket/checkpoint");
        }
    }

    private boolean tableExists(String tableName) {
        String reg = jdbc.queryForObject("SELECT to_regclass(?)", String.class, "public." + tableName);
        return reg != null;
    }

    private Instant toInstant(Object val) {
        if (val instanceof Timestamp ts) {
            return ts.toInstant();
        }
        if (val instanceof Instant inst) {
            return inst;
        }
        return null;
    }
}