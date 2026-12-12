package com.hacktrack.payment.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class HackTrackLookupRepository {

    private final JdbcTemplate jdbc;

    public HackTrackLookupRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public record RegistrationPaymentContext(
        UUID registrationId,
        UUID hackathonId,
        UUID teamId,
        UUID leaderStudentId,
        String registrationStatus,
        BigDecimal registrationFee,
        String currency
    ) {}

    public Optional<RegistrationPaymentContext> findRegistrationContext(UUID registrationId) {
        List<RegistrationPaymentContext> rows = jdbc.query("""
            SELECT r.id AS registration_id,
                   r.hackathon_id,
                   r.team_id,
                   t.leader_student_id,
                   r.status AS registration_status,
                   h.registration_fee,
                   h.currency
            FROM registrations r
            JOIN teams t ON t.id = r.team_id
            JOIN hackathons h ON h.id = r.hackathon_id
            WHERE r.id = ?
            """,
            (rs, rowNum) -> new RegistrationPaymentContext(
                UUID.fromString(rs.getString("registration_id")),
                UUID.fromString(rs.getString("hackathon_id")),
                UUID.fromString(rs.getString("team_id")),
                UUID.fromString(rs.getString("leader_student_id")),
                rs.getString("registration_status"),
                rs.getBigDecimal("registration_fee"),
                rs.getString("currency").trim()
            ),
            registrationId
        );
        return rows.stream().findFirst();
    }

    public List<UUID> findTeamMemberStudentIds(UUID teamId) {
        return jdbc.query(
            "SELECT student_id FROM team_members WHERE team_id = ?",
            (rs, rowNum) -> UUID.fromString(rs.getString("student_id")),
            teamId
        );
    }

    public void markRegistrationConfirmed(UUID registrationId) {
        jdbc.update(
            "UPDATE registrations SET status = 'CONFIRMED', updated_at = CURRENT_TIMESTAMP WHERE id = ? AND status = 'PENDING_PAYMENT'",
            registrationId
        );
    }
}