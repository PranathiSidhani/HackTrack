package com.hacktrack.colleges.controller;

import com.hacktrack.colleges.CollegeDirectory;
import com.hacktrack.colleges.controller.CollegeController.Result;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1")
public class DirectoryController {
    private final CollegeDirectory service;

    private UUID actor(JwtAuthenticationToken token) {
        return UUID.fromString(token.getToken().getSubject());
    }

    @GetMapping("/colleges/me/dashboard")
    public Result<?> dashboard(JwtAuthenticationToken token) {
        return new Result<>(service.dashboard(actor(token)));
    }

    @GetMapping("/colleges/me/participation")
    public Result<?> participation(JwtAuthenticationToken token, @RequestParam(defaultValue = "0") int page,
                                   @RequestParam(defaultValue = "20") int size) {
        return new Result<>(service.participation(actor(token), page, size));
    }

    @GetMapping("/colleges/me/students")
    public Result<?> students(JwtAuthenticationToken token, @RequestParam(defaultValue = "") String q,
                              @RequestParam(required = false) UUID departmentId,
                              @RequestParam(required = false) Integer graduationYear,
                              @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return new Result<>(service.students(actor(token), false, q, departmentId, graduationYear, page, size));
    }

    @GetMapping("/colleges/me/student-requests")
    public Result<?> requests(JwtAuthenticationToken token, @RequestParam(defaultValue = "") String q,
                              @RequestParam(required = false) UUID departmentId,
                              @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return new Result<>(service.students(actor(token), true, q, departmentId, null, page, size));
    }

    @PatchMapping("/students/{id}/verify")
    @PreAuthorize("hasAnyRole('ADMIN', 'COLLEGE_REPRESENTATIVE')")
    public Result<?> verify(JwtAuthenticationToken token, @PathVariable UUID id,
                            @Valid @RequestBody CollegeDirectory.Decision body) {
        boolean admin = token.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        service.decide(actor(token), admin, id, body);
        return new Result<>(body.status());
    }
}
