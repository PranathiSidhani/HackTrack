
package com.hacktrack.organizers;

import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/admin/organizer-applications")
@PreAuthorize("hasRole('ADMIN')")
public class AdminOrganizerApplicationController {

    private final OrganizerService organizerService;

    public record Result<T>(
            boolean success,
            String message,
            T data) {
    }

    @GetMapping
    public Result<List<OrganizerData.ApplicationView>> pending() {

        return new Result<>(
                true,
                "Applications awaiting Admin approval retrieved.",
                organizerService.adminPending());
    }

    @PatchMapping("/{applicationId}/decision")
    public Result<OrganizerData.ApplicationView> decision(
            JwtAuthenticationToken jwt,
            @PathVariable UUID applicationId,
            @Valid @RequestBody OrganizerData.Decision decision) {

        return new Result<>(
                true,
                "Admin decision recorded.",
                organizerService.adminDecision(
                        jwt.getToken(),
                        applicationId,
                        decision));
    }
}
