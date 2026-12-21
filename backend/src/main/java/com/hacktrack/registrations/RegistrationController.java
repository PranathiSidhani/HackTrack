
package com.hacktrack.registrations;

import com.hacktrack.registrations.entity.Registration;
import com.hacktrack.users.entity.Student;
import com.hacktrack.users.repository.StudentRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class RegistrationController {

    private final RegistrationService registrationService;
    private final StudentRepository studentRepository;

    private UUID getAuthenticatedUserId(Authentication authentication) {
        if (!(authentication instanceof JwtAuthenticationToken jwtAuth)) {
            throw new AccessDeniedException("Invalid authentication");
        }

        return UUID.fromString(jwtAuth.getToken().getSubject());
    }

    private Student getAuthenticatedStudent(Authentication authentication) {
        UUID userId = getAuthenticatedUserId(authentication);

        return studentRepository.findByUserId(userId)
                .orElseThrow(() -> new AccessDeniedException(
                        "Student profile not found"
                ));
    }

    @PostMapping("/hackathons/{hackathonId}/registrations")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<Registration> registerTeam(
            @PathVariable UUID hackathonId,
            @RequestBody Map<String, String> request,
            Authentication authentication) {

        UUID teamId = UUID.fromString(request.get("teamId"));

        Student student = getAuthenticatedStudent(authentication);

        Registration registration =
                registrationService.registerTeam(
                        hackathonId,
                        teamId,
                        student.getId()
                );

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(registration);
    }

    @GetMapping("/hackathons/{hackathonId}/registrations")
    @PreAuthorize("hasRole('ORGANIZER')")
    public ResponseEntity<List<Registration>> getHackathonRegistrations(
            @PathVariable UUID hackathonId,
            Authentication authentication) {

        return ResponseEntity.ok(
                registrationService.getHackathonRegistrations(
                        hackathonId,
                        getAuthenticatedUserId(authentication)
                )
        );
    }

    @GetMapping("/students/{studentId}/registrations")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<List<Registration>> getStudentRegistrations(
            @PathVariable UUID studentId,
            Authentication authentication) {

        Student student = getAuthenticatedStudent(authentication);

        if (!student.getId().equals(studentId)) {
            throw new AccessDeniedException("Access denied");
        }

        return ResponseEntity.ok(
                registrationService.getStudentRegistrations(student.getId())
        );
    }

    @GetMapping("/teams/{teamId}/registrations")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<List<Registration>> getTeamRegistrations(
            @PathVariable UUID teamId,
            Authentication authentication) {

        Student student = getAuthenticatedStudent(authentication);

        return ResponseEntity.ok(
                registrationService.getTeamRegistrations(
                        teamId,
                        student.getId()
                )
        );
    }
}
