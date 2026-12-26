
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
@RequestMapping("/api/v1/organizer/jury-members")
@PreAuthorize("hasRole('ORGANIZER')")
public class OrganizerJuryController {

    private final OrganizerJuryService juryService;

    public record Result<T>(
            boolean success,
            String message,
            T data) {
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Result<OrganizerData.JuryMemberView> register(
            JwtAuthenticationToken jwt,
            @Valid @RequestBody OrganizerData.JuryRegistrationRequest request) {

        UUID organizerId = UUID.fromString(
                jwt.getToken().getSubject());

        return new Result<>(
                true,
                "Jury member registered successfully. Password setup invitation scheduled.",
                juryService.registerJuryMember(organizerId, request));
    }

    @GetMapping
    public Result<List<OrganizerData.JuryMemberView>> list(
            JwtAuthenticationToken jwt) {

        UUID organizerId = UUID.fromString(
                jwt.getToken().getSubject());

        return new Result<>(
                true,
                "Organizer jury members retrieved successfully.",
                juryService.getJuryMembers(organizerId));
    }
}
