
package com.hacktrack.organizers;

import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/organizer-applications")
public class OrganizerController {

    private final OrganizerService organizerService;

    public record Result<T>(
            boolean success,
            String message,
            T data) {
    }

    public record StatusRequest(
            @jakarta.validation.constraints.NotBlank
            @jakarta.validation.constraints.Email
            String email,

            @jakarta.validation.constraints.NotBlank
            String password) {
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Result<OrganizerData.ApplicationView> submit(
            @Valid @RequestBody OrganizerData.ApplicationRequest request) {

        return new Result<>(
                true,
                "Organizer application submitted successfully.",
                organizerService.submit(request));
    }

    @PostMapping("/status")
    public Result<OrganizerData.ApplicationView> status(
            @Valid @RequestBody StatusRequest request) {

        return new Result<>(
                true,
                "Organizer application status retrieved.",
                organizerService.status(request.email(), request.password()));
    }

    @GetMapping("/college/pending")
    @PreAuthorize("hasRole('COLLEGE_REPRESENTATIVE')")
    public Result<List<OrganizerData.ApplicationView>> collegePending(
            JwtAuthenticationToken jwt) {

        UUID actorId = UUID.fromString(jwt.getToken().getSubject());

        return new Result<>(
                true,
                "Pending college applications retrieved.",
                organizerService.collegePending(actorId));
    }

    @PatchMapping("/{applicationId}/college-decision")
    @PreAuthorize("hasRole('COLLEGE_REPRESENTATIVE')")
    public Result<OrganizerData.ApplicationView> collegeDecision(
            JwtAuthenticationToken jwt,
            @PathVariable UUID applicationId,
            @Valid @RequestBody OrganizerData.Decision decision) {

        UUID actorId = UUID.fromString(jwt.getToken().getSubject());

        return new Result<>(
                true,
                "College decision recorded.",
                organizerService.collegeDecision(actorId, applicationId, decision));
    }
}
