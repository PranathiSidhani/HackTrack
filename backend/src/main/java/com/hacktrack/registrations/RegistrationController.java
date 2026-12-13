
package com.hacktrack.registrations;

import com.hacktrack.registrations.entity.Registration;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class RegistrationController {

    private final RegistrationService registrationService;

    // Register a team
    @PostMapping("/hackathons/{hackathonId}/registrations")
    public ResponseEntity<Registration> registerTeam(
            @PathVariable UUID hackathonId,
            @RequestBody Map<String, String> request) {

        UUID teamId = UUID.fromString(
                request.get("teamId")
        );

        UUID studentId = UUID.fromString(
                request.get("studentId")
        );

        Registration registration =
                registrationService.registerTeam(
                        hackathonId,
                        teamId,
                        studentId
                );

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(registration);
    }

    // Get hackathon registrations
    @GetMapping("/hackathons/{hackathonId}/registrations")
    public ResponseEntity<List<Registration>> getHackathonRegistrations(
            @PathVariable UUID hackathonId) {

        return ResponseEntity.ok(
                registrationService.getHackathonRegistrations(
                        hackathonId
                )
        );
    }

    // Get student registrations
    @GetMapping("/students/{studentId}/registrations")
    public ResponseEntity<List<Registration>> getStudentRegistrations(
            @PathVariable UUID studentId) {

        return ResponseEntity.ok(
                registrationService.getStudentRegistrations(studentId)
        );
    }

    // Get team registrations
    @GetMapping("/teams/{teamId}/registrations")
    public ResponseEntity<List<Registration>> getTeamRegistrations(
            @PathVariable UUID teamId) {

        return ResponseEntity.ok(
                registrationService.getTeamRegistrations(teamId)
        );
    }
}
