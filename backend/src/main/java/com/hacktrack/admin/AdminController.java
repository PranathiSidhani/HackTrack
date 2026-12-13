package com.hacktrack.admin;

import static com.hacktrack.admin.AdminData.*;
import com.hacktrack.common.enums.VerificationStatus;
import jakarta.validation.Valid;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminController {
    private final AdminQueries queries;
    private final AdminActions actions;

    public record Response<T>(boolean success, String message, T data) {
        Response(T data) { this(true, "Request successful", data); }
    }

    @GetMapping("/admin/users")
    public Response<Page<Account>> users(@RequestParam(defaultValue = "") String q,
            @RequestParam(required = false) RoleName role, @RequestParam(required = false) Boolean active,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return new Response<>(queries.users(q, role, active, page, size));
    }

    @PatchMapping("/admin/users/{id}/status")
    public Response<?> access(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @Valid @RequestBody Access body) {
        actions.access(jwt, id, body);
        return new Response<>(Map.of());
    }

    @PatchMapping("/admin/users/{id}/roles")
    public Response<?> role(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @Valid @RequestBody RoleChange body) {
        actions.role(jwt, id, body);
        return new Response<>(Map.of());
    }

    @GetMapping("/admin/colleges")
    public Response<Page<CollegeRow>> colleges(@RequestParam(defaultValue = "") String q,
            @RequestParam(required = false) VerificationStatus status,
            @RequestParam(defaultValue = "false") boolean pendingRepresentatives,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return new Response<>(queries.colleges(q, status, pendingRepresentatives, page, size));
    }

    @GetMapping("/admin/colleges/{id}")
    public Response<CollegeDetails> details(@PathVariable UUID id) {
        return new Response<>(queries.details(id));
    }

    @PutMapping("/admin/colleges/{id}")
    public Response<?> edit(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @Valid @RequestBody Edit body) {
        actions.edit(jwt, id, body);
        return new Response<>(Map.of());
    }

    @PatchMapping("/colleges/{id}/verify")
    public Response<?> college(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @Valid @RequestBody Decision body) {
        actions.decideCollege(jwt, id, body);
        return new Response<>(Map.of());
    }

    @PatchMapping("/admin/representatives/{id}/verify")
    public Response<?> representative(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
                                      @Valid @RequestBody Decision body) {
        actions.decideRepresentative(jwt, id, body);
        return new Response<>(Map.of());
    }
}
