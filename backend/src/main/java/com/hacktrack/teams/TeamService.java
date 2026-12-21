
package com.hacktrack.teams;

import com.hacktrack.hackathons.entity.Hackathon;
import com.hacktrack.hackathons.repository.HackathonRepository;
import com.hacktrack.teams.entity.Team;
import com.hacktrack.teams.entity.TeamMember;
import com.hacktrack.teams.entity.TeamMemberRole;
import com.hacktrack.teams.repository.TeamMemberRepository;
import com.hacktrack.teams.repository.TeamRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class TeamService {

    private final TeamRepository teamRepository;
    private final TeamMemberRepository teamMemberRepository;
    private final HackathonRepository hackathonRepository;

    // Create a team
    public Team createTeam(
            UUID hackathonId,
            String teamName,
            UUID leaderStudentId) {

        Hackathon hackathon = hackathonRepository.findById(hackathonId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Hackathon not found"
                ));

        if (teamName == null || teamName.isBlank()) {
            throw new IllegalArgumentException(
                    "Team name is required"
            );
        }

        if (teamRepository.existsByHackathonIdAndTeamName(
                hackathonId, teamName)) {
            throw new IllegalStateException(
                    "Team name already exists in this hackathon"
            );
        }

        if (teamMemberRepository.existsByHackathonIdAndStudentId(
                hackathonId, leaderStudentId)) {
            throw new IllegalStateException(
                    "Student already belongs to a team in this hackathon"
            );
        }

        Team team = new Team();
        team.setHackathonId(hackathonId);
        team.setTeamName(teamName.trim());
        team.setLeaderStudentId(leaderStudentId);

        team = teamRepository.save(team);

        TeamMember leader = new TeamMember();
        leader.setTeamId(team.getId());
        leader.setHackathonId(hackathonId);
        leader.setStudentId(leaderStudentId);
        leader.setMemberRole(TeamMemberRole.LEADER);

        teamMemberRepository.save(leader);

        return team;
    }

    // Get all teams in a hackathon
    @Transactional(readOnly = true)
    public List<Team> getHackathonTeams(UUID hackathonId) {

        if (!hackathonRepository.existsById(hackathonId)) {
            throw new IllegalArgumentException(
                    "Hackathon not found"
            );
        }

        return teamRepository.findByHackathonId(hackathonId);
    }

    // Get all teams belonging to a student
    @Transactional(readOnly = true)
    public List<Team> getStudentTeams(UUID studentId) {

        List<TeamMember> memberships =
                teamMemberRepository.findByStudentId(studentId);

        return memberships.stream()
                .map(membership -> teamRepository.findById(
                        membership.getTeamId()
                ).orElse(null))
                .filter(team -> team != null)
                .toList();
    }

    // Get team details
    @Transactional(readOnly = true)
    public Team getTeam(UUID teamId) {

        return teamRepository.findById(teamId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Team not found"
                ));
    }

    // Get team members
    @Transactional(readOnly = true)
    public List<TeamMember> getTeamMembers(UUID teamId) {

        if (!teamRepository.existsById(teamId)) {
            throw new IllegalArgumentException(
                    "Team not found"
            );
        }

        return teamMemberRepository.findByTeamId(teamId);
    }

    // Add a member to a team
    public TeamMember addMember(
            UUID teamId,
            UUID studentId) {

        Team team = getTeam(teamId);

        Hackathon hackathon = hackathonRepository
                .findById(team.getHackathonId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Hackathon not found"
                ));

        if (teamMemberRepository.existsByHackathonIdAndStudentId(
                team.getHackathonId(), studentId)) {
            throw new IllegalStateException(
                    "Student already belongs to a team in this hackathon"
            );
        }

        long currentSize = teamMemberRepository
                .findByTeamId(teamId).size();

        if (currentSize >= hackathon.getMaxTeamSize()) {
            throw new IllegalStateException(
                    "Team has reached its maximum size"
            );
        }

        TeamMember member = new TeamMember();
        member.setTeamId(teamId);
        member.setHackathonId(team.getHackathonId());
        member.setStudentId(studentId);
        member.setMemberRole(TeamMemberRole.MEMBER);

        return teamMemberRepository.save(member);
    }
}
