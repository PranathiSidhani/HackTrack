
package com.hacktrack.teams;

import com.hacktrack.hackathons.entity.Hackathon;
import com.hacktrack.hackathons.repository.HackathonRepository;
import com.hacktrack.teams.entity.*;
import com.hacktrack.teams.repository.*;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class TeamInvitationService {

    private final TeamInvitationRepository invitationRepository;
    private final TeamRepository teamRepository;
    private final TeamMemberRepository memberRepository;
    private final HackathonRepository hackathonRepository;

    // Send an invitation
    public TeamInvitation sendInvitation(
            UUID teamId,
            UUID inviterStudentId,
            UUID invitedStudentId,
            String message) {

        Team team = teamRepository.findById(teamId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Team not found"
                ));

        if (!team.getLeaderStudentId().equals(inviterStudentId)) {
            throw new SecurityException(
                    "Only the team leader can invite members"
            );
        }

        if (inviterStudentId.equals(invitedStudentId)) {
            throw new IllegalArgumentException(
                    "You cannot invite yourself"
            );
        }

        if (memberRepository.existsByHackathonIdAndStudentId(
                team.getHackathonId(), invitedStudentId)) {
            throw new IllegalStateException(
                    "Student already belongs to a team in this hackathon"
            );
        }

        Hackathon hackathon = hackathonRepository
                .findById(team.getHackathonId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Hackathon not found"
                ));

        if (memberRepository.findByTeamId(teamId).size()
                >= hackathon.getMaxTeamSize()) {
            throw new IllegalStateException(
                    "Team has reached its maximum size"
            );
        }

        if (invitationRepository
                .existsByTeamIdAndInvitedStudentIdAndStatus(
                        teamId,
                        invitedStudentId,
                        InvitationStatus.PENDING)) {
            throw new IllegalStateException(
                    "A pending invitation already exists"
            );
        }

        TeamInvitation invitation = new TeamInvitation();

        invitation.setTeamId(teamId);
        invitation.setHackathonId(team.getHackathonId());
        invitation.setInvitedByStudentId(inviterStudentId);
        invitation.setInvitedStudentId(invitedStudentId);
        invitation.setMessage(message);
        invitation.setStatus(InvitationStatus.PENDING);
        invitation.setExpiresAt(OffsetDateTime.now().plusDays(7));

        return invitationRepository.save(invitation);
    }

    // Get invitations received by a student
    @Transactional(readOnly = true)
    public List<TeamInvitation> getStudentInvitations(
            UUID studentId) {

        return invitationRepository
                .findByInvitedStudentId(studentId);
    }

    // Get invitations sent for a team
    @Transactional(readOnly = true)
    public List<TeamInvitation> getTeamInvitations(
            UUID teamId) {

        if (!teamRepository.existsById(teamId)) {
            throw new IllegalArgumentException(
                    "Team not found"
            );
        }

        return invitationRepository.findByTeamId(teamId);
    }

    // Accept an invitation
    public TeamInvitation acceptInvitation(
            UUID invitationId,
            UUID studentId) {

        TeamInvitation invitation = getPendingInvitation(
                invitationId, studentId
        );

        Team team = teamRepository.findById(invitation.getTeamId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Team not found"
                ));

        Hackathon hackathon = hackathonRepository
                .findById(invitation.getHackathonId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Hackathon not found"
                ));

        if (memberRepository.existsByHackathonIdAndStudentId(
                invitation.getHackathonId(), studentId)) {
            throw new IllegalStateException(
                    "Student already belongs to a team in this hackathon"
            );
        }

        if (memberRepository.findByTeamId(team.getId()).size()
                >= hackathon.getMaxTeamSize()) {
            throw new IllegalStateException(
                    "Team has reached its maximum size"
            );
        }

        TeamMember member = new TeamMember();
        member.setTeamId(team.getId());
        member.setHackathonId(team.getHackathonId());
        member.setStudentId(studentId);
        member.setMemberRole(TeamMemberRole.MEMBER);

        memberRepository.save(member);

        invitation.setStatus(InvitationStatus.ACCEPTED);
        invitation.setRespondedAt(OffsetDateTime.now());

        return invitationRepository.save(invitation);
    }

    // Reject an invitation
    public TeamInvitation rejectInvitation(
            UUID invitationId,
            UUID studentId) {

        TeamInvitation invitation = getPendingInvitation(
                invitationId, studentId
        );

        invitation.setStatus(InvitationStatus.REJECTED);
        invitation.setRespondedAt(OffsetDateTime.now());

        return invitationRepository.save(invitation);
    }

    // Validate invitation before responding
    private TeamInvitation getPendingInvitation(
            UUID invitationId,
            UUID studentId) {

        TeamInvitation invitation =
                invitationRepository.findById(invitationId)
                        .orElseThrow(() -> new IllegalArgumentException(
                                "Invitation not found"
                        ));

        if (!invitation.getInvitedStudentId().equals(studentId)) {
            throw new SecurityException(
                    "You are not authorized to respond to this invitation"
            );
        }

        if (invitation.getStatus() != InvitationStatus.PENDING) {
            throw new IllegalStateException(
                    "This invitation is no longer pending"
            );
        }

        if (invitation.getExpiresAt() != null
                && invitation.getExpiresAt().isBefore(
                        OffsetDateTime.now())) {

            invitation.setStatus(InvitationStatus.EXPIRED);
            invitation.setRespondedAt(OffsetDateTime.now());
            invitationRepository.save(invitation);

            throw new IllegalStateException(
                    "This invitation has expired"
            );
        }

        return invitation;
    }
}
