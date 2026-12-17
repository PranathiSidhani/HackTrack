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
        String hackathonTitle,
        UUID teamId,
        String teamName,
        UUID leaderStudentId,
        String registrationStatus,
        BigDecimal registrationFee,
        String currency
    ) {}

    public record TeamMemberInfo(
        UUID studentId,
        String fullName,
        String email,
        String memberRole
    ) {}

    public Optional<RegistrationPaymentContext> findRegistrationContext(UUID registrationId) {
        List<RegistrationPaymentContext> rows = jdbc.query("""
            SELECT r.id AS registration_id,
                   r.hackathon_id,
                   h.title AS hackathon_title,
                   r.team_id,
                   t.team_name,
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
                rs.getString("hackathon_title"),
                UUID.fromString(rs.getString("team_id")),
                rs.getString("team_name"),
                UUID.fromString(rs.getString("leader_student_id")),
                rs.getString("registration_status"),
                rs.getBigDecimal("registration_fee"),
                rs.getString("currency").trim()
            ),
            registrationId
        );
        return rows.stream().findFirst();
    }

    public List<TeamMemberInfo> findTeamMembers(UUID teamId) {
        return jdbc.query("""
            SELECT tm.student_id,
                   u.full_name,
                   u.email,
                   tm.member_role
            FROM team_members tm
            JOIN students s ON s.id = tm.student_id
            JOIN users u ON u.id = s.user_id
            WHERE tm.team_id = ?
            ORDER BY CASE WHEN tm.member_role = 'LEADER' THEN 0 ELSE 1 END, tm.joined_at ASC
            """,
            (rs, rowNum) -> new TeamMemberInfo(
                UUID.fromString(rs.getString("student_id")),
                rs.getString("full_name"),
                rs.getString("email"),
                rs.getString("member_role")
            ),
            teamId
        );
    }

    public List<UUID> findTeamMemberStudentIds(UUID teamId) {
        return jdbc.query(
            "SELECT student_id FROM team_members WHERE team_id = ?",
            (rs, rowNum) -> UUID.fromString(rs.getString("student_id")),
            teamId
        );
    }

    public boolean isStudentInRegistrationTeam(UUID registrationId, UUID studentId) {
        Integer count = jdbc.queryForObject("""
            SELECT COUNT(*)
            FROM registrations r
            JOIN team_members tm ON tm.team_id = r.team_id
            WHERE r.id = ? AND tm.student_id = ?
            """,
            Integer.class,
            registrationId,
            studentId
        );
        return count != null && count > 0;
    }

    public void markRegistrationConfirmed(UUID registrationId) {
        jdbc.update(
            "UPDATE registrations SET status = 'CONFIRMED', updated_at = CURRENT_TIMESTAMP WHERE id = ? AND status IN ('PENDING_PAYMENT', 'PENDING')",
            registrationId
        );
    }
}