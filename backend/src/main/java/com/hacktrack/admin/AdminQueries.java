package com.hacktrack.admin;

import static com.hacktrack.admin.AdminData.*;
import static org.springframework.http.HttpStatus.*;
import com.hacktrack.colleges.CollegeData.Contact;
import com.hacktrack.colleges.entity.College;
import com.hacktrack.colleges.repository.CollegeRepository;
import com.hacktrack.common.enums.VerificationStatus;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminQueries {
    private final JdbcClient db;
    private final CollegeRepository colleges;

    private void validate(String query, int page, int size) {
        if (query.length() > 255 || page < 0 || size < 1 || size > 100) {
            throw new ResponseStatusException(BAD_REQUEST, "Invalid search or page size");
        }
    }

    public Page<Account> users(String q, RoleName role, Boolean active, int page, int size) {
        validate(q, page, size);
        String where = """
                FROM users u WHERE strpos(lower(u.full_name || ' ' || u.email),lower(:q)) > 0
                AND (:active = '' OR u.is_active::text = :active)
                AND (:role = '' OR EXISTS (SELECT 1 FROM user_roles ur JOIN roles r ON r.id = ur.role_id
                         WHERE ur.user_id = u.id AND r.name = :role))
                """;
        var params = Map.of("q", q.strip(), "role", Objects.toString(role, ""),
                "active", Objects.toString(active, ""));
        long total = db.sql("SELECT count(*) " + where).params(params).query(Long.class).single();
        var rows = db.sql("""
                SELECT u.id, u.full_name, u.email, u.is_active,
                    (SELECT string_agg(r.name, ',' ORDER BY r.name) FROM user_roles ur
                     JOIN roles r ON r.id = ur.role_id WHERE ur.user_id = u.id) AS assigned,
                    EXISTS (SELECT 1 FROM students s WHERE s.user_id = u.id) AS student,
                    EXISTS (SELECT 1 FROM college_representatives cr JOIN colleges c ON c.id = cr.college_id
                            WHERE cr.user_id = u.id AND cr.verification_status = 'VERIFIED'
                            AND c.verification_status = 'VERIFIED') AS eligible
                """ + where + " ORDER BY u.created_at DESC, u.id LIMIT :size OFFSET :offset")
                .params(params).param("size", size).param("offset", (long) page * size)
                .query((rs, i) -> {
                    String names = rs.getString("assigned");
                    return new Account(rs.getObject("id", UUID.class), rs.getString("full_name"),
                            rs.getString("email"), rs.getBoolean("is_active"),
                            names == null ? List.of() : List.of(names.split(",")),
                            rs.getBoolean("student"), rs.getBoolean("eligible"));
                }).list();
        return new Page<>(rows, page, size, total, (total + size - 1) / size);
    }

    public Page<CollegeRow> colleges(String q, VerificationStatus status, boolean pendingRepresentatives,
                                    int page, int size) {
        validate(q, page, size);
        String where = """
                FROM colleges c WHERE strpos(lower(concat_ws(' ', c.name, c.city, c.email)),lower(:q)) > 0
                AND (:status = '' OR c.verification_status = :status)
                AND (NOT :pending OR EXISTS (SELECT 1 FROM college_representatives cr
                      WHERE cr.college_id = c.id AND cr.verification_status = 'PENDING'))
                """;
        var params = Map.of("q", q.strip(), "status", Objects.toString(status, ""), "pending", pendingRepresentatives);
        long total = db.sql("SELECT count(*) " + where).params(params).query(Long.class).single();
        var rows = db.sql("""
                SELECT c.id, c.name, c.city, c.email, c.verification_status, c.created_at,
                    (SELECT count(*) FROM college_representatives cr WHERE cr.college_id = c.id
                      AND cr.verification_status = 'PENDING') AS pending_representatives
                """ + where + " ORDER BY c.created_at DESC, c.id LIMIT :size OFFSET :offset")
                .params(params).param("size", size).param("offset", (long) page * size)
                .query(CollegeRow.class).list();
        return new Page<>(rows, page, size, total, (total + size - 1) / size);
    }

    static Contact contact(College c) {
        return new Contact(c.getEmail(), c.getPhoneNumber(), c.getWebsite(), c.getAddressLine1(),
                c.getAddressLine2(), c.getCity(), c.getState(), c.getCountry(), c.getPostalCode(), null, null);
    }

    public CollegeDetails details(UUID id) {
        var c = colleges.findById(id).orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "College not found"));
        var requests = db.sql("""
                SELECT cr.id, cr.user_id, u.full_name, u.email, cr.designation, u.is_active AS active,
                       cr.verification_status, cr.created_at FROM college_representatives cr
                JOIN users u ON u.id = cr.user_id WHERE cr.college_id = ?
                ORDER BY cr.created_at DESC, cr.id
                """).param(id).query(Applicant.class).list();
        var events = db.sql("""
                SELECT e.administrator_id, u.full_name AS administrator, e.target_type, e.target_id,
                       e.action, e.previous_value, e.new_value, e.reason, e.recorded_at
                FROM member1_admin_events e JOIN users u ON u.id = e.administrator_id
                WHERE (e.target_type = 'COLLEGE' AND e.target_id = :id)
                   OR (e.target_type = 'REPRESENTATIVE' AND e.target_id IN
                       (SELECT id FROM college_representatives WHERE college_id = :id))
                ORDER BY e.recorded_at DESC
                """).param("id", id).query(Event.class).list();
        return new CollegeDetails(id, c.getName(), c.getVerificationStatus().name(),
                c.getCreatedAt(), contact(c), requests, events);
    }
}
