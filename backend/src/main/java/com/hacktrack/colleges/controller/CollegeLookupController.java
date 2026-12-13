package com.hacktrack.colleges.controller;

import java.util.*;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CollegeLookupController {
    private final JdbcClient db;

    public CollegeLookupController(JdbcClient db) {
        this.db = db;
    }

    public record DepartmentOption(UUID id, String name) {}
    public record CollegeOption(UUID id, String name, List<DepartmentOption> departments) {}
    public record Lookup(boolean success, String message, Collection<CollegeOption> data) {}

    @GetMapping("/api/v1/colleges")
    public Lookup colleges(@RequestParam(defaultValue = "") String q) {
        return lookup(q, null);
    }

    @GetMapping("/api/v1/colleges/{id}")
    public CollegeController.Result<CollegeOption> details(@PathVariable UUID id) {
        return new CollegeController.Result<>(lookup("", id).data().stream().findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "College not found")));
    }

    private Lookup lookup(String q, UUID filterId) {
        // Public registration needs only verified institution names and identifiers.
        var colleges = new LinkedHashMap<UUID, CollegeOption>();
        db.sql("""
                SELECT c.id, c.name, d.id, d.name
                FROM colleges c LEFT JOIN departments d ON d.college_id = c.id
                WHERE c.verification_status = 'VERIFIED'
                  AND strpos(lower(c.name), lower(:query)) > 0
                  AND (:id::uuid IS NULL OR c.id = :id)
                ORDER BY c.name, c.id, d.name
                """).param("query", q.strip()).param("id", filterId, java.sql.Types.OTHER).query(rs -> {
                    while (rs.next()) {
                        var id = rs.getObject(1, UUID.class);
                        String name = rs.getString(2);
                        var college = colleges.computeIfAbsent(id,
                                key -> new CollegeOption(key, name, new ArrayList<>()));
                        var departmentId = rs.getObject(3, UUID.class);
                        if (departmentId != null) {
                            college.departments().add(new DepartmentOption(departmentId, rs.getString(4)));
                        }
                    }
                    return colleges.size();
                });
        return new Lookup(true, "Verified colleges", colleges.values());
    }
}
