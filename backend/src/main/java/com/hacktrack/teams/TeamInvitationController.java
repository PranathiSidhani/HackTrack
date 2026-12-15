
package com.hacktrack.teams;

import com.hacktrack.teams.entity.TeamInvitation;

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
public class TeamInvitationController {

    private final TeamInvitationService invitationService;

    // Send an invitation
    @PostMapping("/teams/{teamId}/invitations")
    public ResponseEntity<TeamInvitation> sendInvitation(
            @PathVariable UUID teamId,
            @RequestBody Map<String, String> request) {

        UUID inviterStudentId = UUID.fromString(
                request.get("inviterStudentId")
        );

        UUID invitedStudentId = UUID.fromString(
                request.get("invitedStudentId")
        );

        TeamInvitation invitation =
                invitationService.sendInvitation(
                        teamId,
                        inviterStudentId,
                        invitedStudentId,
                        request.get("message")
                );

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(invitation);
    }

    // Get invitations received by a student
    @GetMapping("/students/{studentId}/invitations")
    public ResponseEntity<List<TeamInvitation>> getStudentInvitations(
            @PathVariable UUID studentId) {

        return ResponseEntity.ok(
                invitationService.getStudentInvitations(studentId)
        );
    }

    // Get invitations sent for a team
    @GetMapping("/teams/{teamId}/invitations")
    public ResponseEntity<List<TeamInvitation>> getTeamInvitations(
            @PathVariable UUID teamId) {

        return ResponseEntity.ok(
                invitationService.getTeamInvitations(teamId)
        );
    }

    // Accept an invitation
    @PatchMapping("/invitations/{invitationId}/accept")
    public ResponseEntity<TeamInvitation> acceptInvitation(
            @PathVariable UUID invitationId,
            @RequestBody Map<String, String> request) {

        UUID studentId = UUID.fromString(
                request.get("studentId")
        );

        return ResponseEntity.ok(
                invitationService.acceptInvitation(
                        invitationId, studentId
                )
        );
    }

    // Reject an invitation
    @PatchMapping("/invitations/{invitationId}/reject")
    public ResponseEntity<TeamInvitation> rejectInvitation(
            @PathVariable UUID invitationId,
            @RequestBody Map<String, String> request) {

        UUID studentId = UUID.fromString(
                request.get("studentId")
        );

        return ResponseEntity.ok(
                invitationService.rejectInvitation(
                        invitationId, studentId
                )
        );
    }
}
