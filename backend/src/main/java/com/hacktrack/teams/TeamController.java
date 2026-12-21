
package com.hacktrack.teams;

import com.hacktrack.teams.entity.Team;
import com.hacktrack.teams.entity.TeamMember;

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
public class TeamController {

    private final TeamService teamService;

    // Create a team
    @PostMapping("/hackathons/{hackathonId}/teams")
    public ResponseEntity<Team> createTeam(
            @PathVariable UUID hackathonId,
            @RequestBody Map<String, String> request) {

        UUID leaderStudentId = UUID.fromString(
                request.get("leaderStudentId")
        );

        Team team = teamService.createTeam(
                hackathonId,
                request.get("teamName"),
                leaderStudentId
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(team);
    }

    // Get all teams in a hackathon
    @GetMapping("/hackathons/{hackathonId}/teams")
    public ResponseEntity<List<Team>> getHackathonTeams(
            @PathVariable UUID hackathonId) {

        return ResponseEntity.ok(
                teamService.getHackathonTeams(hackathonId)
        );
    }

    // Get all teams belonging to a student
    @GetMapping("/students/{studentId}/teams")
    public ResponseEntity<List<Team>> getStudentTeams(
            @PathVariable UUID studentId) {

        return ResponseEntity.ok(
                teamService.getStudentTeams(studentId)
        );
    }

    // Get team details
    @GetMapping("/teams/{teamId}")
    public ResponseEntity<Team> getTeam(
            @PathVariable UUID teamId) {

        return ResponseEntity.ok(
                teamService.getTeam(teamId)
        );
    }

    // Get team members
    @GetMapping("/teams/{teamId}/members")
    public ResponseEntity<List<TeamMember>> getTeamMembers(
            @PathVariable UUID teamId) {

        return ResponseEntity.ok(
                teamService.getTeamMembers(teamId)
        );
    }

    // Add a member
    @PostMapping("/teams/{teamId}/members")
    public ResponseEntity<TeamMember> addMember(
            @PathVariable UUID teamId,
            @RequestBody Map<String, String> request) {

        UUID studentId = UUID.fromString(
                request.get("studentId")
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(
                teamService.addMember(teamId, studentId)
        );
    }
}
