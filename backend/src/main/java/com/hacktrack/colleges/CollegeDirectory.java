package com.hacktrack.colleges;

import static org.springframework.http.HttpStatus.*;
import com.hacktrack.common.enums.VerificationStatus;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CollegeDirectory {
    private final JdbcClient db;
    private final CollegeService colleges;

    public record Page<T>(List<T> content, int page, int size, long totalElements, long totalPages) {}
    public record Decision(@NotNull VerificationStatus status, @NotNull Instant revision) {}
    public record StudentRow(UUID id, String fullName, String rollNumber, String department,
                             String course, Integer graduationYear, Instant verifiedAt, long registrations) {}
    public record RequestRow(UUID id, String fullName, String rollNumber, String department, Instant revision) {}
    public record Breakdown(UUID id, String name, long verified, long pending) {}
    public record Counts(long total, long verified, long pending, long rejected) {}
    public record Participation(long students, long teams, long events) {}
    public record Dashboard(String college, Counts counts, Participation participation, List<Breakdown> departments) {}
    public record EventRow(UUID id, String title, Instant startDate, long students, long teams) {}

    // Registrations are read-only. Never count another institution's team members.
    private static final String PARTICIPATION = """
            FROM students s
            JOIN team_members tm ON tm.student_id = s.id
            JOIN registrations r ON r.team_id = tm.team_id AND r.hackathon_id = tm.hackathon_id
            JOIN hackathons h ON h.id = r.hackathon_id
            WHERE s.college_id = :college AND s.verification_status = 'VERIFIED'
              AND r.status = 'CONFIRMED' AND h.status IN ('PUBLISHED','COMPLETED')
            """;

    public Dashboard dashboard(UUID user) {
        var college = colleges.own(user);
        UUID id = college.getId();
        var counts = db.sql("""
                SELECT count(*) AS total,
                    count(*) FILTER (WHERE verification_status='VERIFIED') AS verified,
                    count(*) FILTER (WHERE verification_status='PENDING') AS pending,
                    count(*) FILTER (WHERE verification_status='REJECTED') AS rejected
                FROM students WHERE college_id = ?
                """).param(id).query(Counts.class).single();
        var participation = db.sql("""
                SELECT count(DISTINCT s.id) AS students, count(DISTINCT tm.team_id) AS teams,
                       count(DISTINCT h.id) AS events
                """ + PARTICIPATION).param("college", id).query(Participation.class).single();
        var breakdown = db.sql("""
                SELECT d.id, d.name,
                    count(*) FILTER (WHERE s.verification_status='VERIFIED') AS verified,
                    count(*) FILTER (WHERE s.verification_status='PENDING') AS pending
                FROM departments d LEFT JOIN students s ON s.department_id = d.id AND s.college_id = d.college_id
                WHERE d.college_id = :college GROUP BY d.id
                UNION ALL
                SELECT NULL, 'Unassigned',
                    count(*) FILTER (WHERE verification_status='VERIFIED'),
                    count(*) FILTER (WHERE verification_status='PENDING')
                FROM students WHERE college_id = :college AND department_id IS NULL HAVING count(*) > 0
                ORDER BY name
                """).param("college", id).query(Breakdown.class).list();
        return new Dashboard(college.getName(), counts, participation, breakdown);
    }

    private <T> Page<T> page(String sql, Map<String, ?> params, String order, int index, int size, Class<T> type) {
        if (index < 0 || size < 1 || size > 100) throw new ResponseStatusException(BAD_REQUEST, "Invalid page or size");
        long count = db.sql("SELECT count(*) FROM (" + sql + ") records").params(params)
                .query(Long.class).single();
        var rows = db.sql(sql + " ORDER BY " + order + " LIMIT :limit OFFSET :offset")
                .params(params).param("limit", size).param("offset", (long) index * size).query(type).list();
        return new Page<>(rows, index, size, count, (count + size - 1) / size);
    }

    public Page<EventRow> participation(UUID user, int index, int size) {
        String sql = """
                SELECT h.id, h.title, h.start_date, count(DISTINCT s.id) AS students,
                    count(DISTINCT tm.team_id) AS teams
                """ + PARTICIPATION + " GROUP BY h.id";
        return page(sql, Map.of("college", colleges.own(user).getId()), "start_date DESC, id", index, size, EventRow.class);
    }

    public Page<?> students(UUID user, boolean requests, String query, UUID department, Integer year,
                            int index, int size) {
        UUID id = colleges.own(user).getId();
        if (query.length() > 150 || (year != null && (year < 2000 || year > 2100 || requests))) {
            throw new ResponseStatusException(BAD_REQUEST, "Invalid search or graduation year");
        }
        var params = new HashMap<String, Object>();
        params.put("college", id);
        params.put("query", query.strip());
        params.put("status", requests ? "PENDING" : "VERIFIED");
        String where = """
                FROM students s JOIN users u ON u.id = s.user_id
                LEFT JOIN departments d ON d.id = s.department_id AND d.college_id = s.college_id
                WHERE s.college_id = :college AND s.verification_status = :status
                AND strpos(lower(u.full_name || ' ' || s.roll_number), lower(:query)) > 0
                """;
        if (department != null) {
            if (!db.sql("SELECT EXISTS (SELECT 1 FROM departments WHERE id = ? AND college_id = ?)")
                    .params(department, id).query(Boolean.class).single()) {
                throw new ResponseStatusException(BAD_REQUEST, "Invalid department");
            }
            params.put("department", department);
            where += " AND s.department_id = :department";
        }
        if (year != null) {
            params.put("year", year);
            where += " AND s.graduation_year = :year";
        }
        if (requests) {
            // Pending associations expose only the fields needed to check institution membership.
            return page("""
                    SELECT s.id, u.full_name, s.roll_number, d.name AS department, s.updated_at AS revision
                    """ + where, params, "s.updated_at, s.id", index, size, RequestRow.class);
        }
        return page("""
                SELECT s.id, u.full_name, s.roll_number, d.name AS department, s.course,
                       s.graduation_year, s.verified_at,
                       (SELECT count(DISTINCT r.hackathon_id) FROM team_members tm
                        JOIN registrations r ON r.team_id = tm.team_id AND r.hackathon_id = tm.hackathon_id
                        JOIN hackathons h ON h.id = r.hackathon_id
                        WHERE tm.student_id = s.id AND r.status = 'CONFIRMED' AND h.status IN ('PUBLISHED','COMPLETED')) AS registrations
                """ + where, params, "lower(u.full_name), s.id", index, size, StudentRow.class);
    }

    @Transactional
    public void decide(UUID actor, boolean admin, UUID student, Decision decision) {
        if (decision.status() == VerificationStatus.PENDING) {
            throw new ResponseStatusException(BAD_REQUEST, "Select verified or rejected");
        }
        String scope = admin ? "" : " AND s.college_id = :college";
        var statement = db.sql("""
                UPDATE students s SET verification_status = :status, verified_by = :actor,
                       verified_at = clock_timestamp(), updated_at = clock_timestamp()
                WHERE s.id = :student AND s.user_id <> :actor AND s.verification_status = 'PENDING'
                  AND s.updated_at = :revision
                  AND EXISTS (SELECT 1 FROM colleges c WHERE c.id=s.college_id AND c.verification_status='VERIFIED')
                """ + scope).param("status", decision.status().name()).param("actor", actor)
                .param("student", student).param("revision", java.sql.Timestamp.from(decision.revision()));
        if (!admin) statement.param("college", colleges.own(actor).getId());
        if (statement.update() != 1) {
            throw new ResponseStatusException(CONFLICT, "Request unavailable or changed. Refresh the list.");
        }
    }
}
