
package com.hacktrack.jury.controller;

import com.hacktrack.jury.entity.JuryAssignment;
import com.hacktrack.jury.service.JuryAssignmentService;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/jury/assignments")
public class JuryAssignmentController {

    private final JuryAssignmentService assignmentService;

    public JuryAssignmentController(
            JuryAssignmentService assignmentService) {
        this.assignmentService = assignmentService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ORGANIZER')")
    public JuryAssignment assignJury(
            JwtAuthenticationToken jwt,
            @RequestParam UUID hackathonId,
            @RequestParam UUID roundId,
            @RequestParam UUID juryUserId,
            @RequestParam(required = false) UUID teamId) {

        UUID organizerUserId = UUID.fromString(jwt.getToken().getSubject());

        return assignmentService.assignJury(
                organizerUserId,
                hackathonId,
                roundId,
                juryUserId,
                teamId);
    }

    @GetMapping("/my")
    @PreAuthorize("hasRole('JURY')")
    public List<JuryAssignment> getMyAssignments(
            JwtAuthenticationToken jwt) {

        UUID juryUserId = UUID.fromString(jwt.getToken().getSubject());

        return assignmentService.getJuryAssignments(juryUserId);
    }
}
