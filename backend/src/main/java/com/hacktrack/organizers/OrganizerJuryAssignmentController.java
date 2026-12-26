package com.hacktrack.organizers;

import com.hacktrack.jury.entity.JuryAssignment;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/organizer/jury-assignments")
@PreAuthorize("hasRole('ORGANIZER')")
public class OrganizerJuryAssignmentController {

    private final OrganizerJuryAssignmentService assignmentService;

    @GetMapping
    public Result<List<JuryAssignment>> getOrganizerAssignments(
            JwtAuthenticationToken jwt) {

        UUID organizerId = UUID.fromString(
                jwt.getToken().getSubject());

        List<JuryAssignment> assignments = assignmentService.getOrganizerAssignments(organizerId);

        return new Result<>(
                true,
                "Jury assignments retrieved successfully",
                assignments);
    }

    public record Result<T>(
            boolean success,
            String message,
            T data) {
    }
}