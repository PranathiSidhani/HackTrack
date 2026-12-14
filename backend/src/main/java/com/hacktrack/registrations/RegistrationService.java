
package com.hacktrack.registrations;

import com.hacktrack.hackathons.entity.Hackathon;
import com.hacktrack.hackathons.entity.HackathonStatus;
import com.hacktrack.hackathons.repository.HackathonRepository;

import com.hacktrack.registrations.entity.Registration;
import com.hacktrack.registrations.entity.RegistrationStatus;
import com.hacktrack.registrations.repository.RegistrationRepository;

import com.hacktrack.teams.entity.Team;
import com.hacktrack.teams.entity.TeamMember;
import com.hacktrack.teams.repository.TeamMemberRepository;
import com.hacktrack.teams.repository.TeamRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class RegistrationService {

    private final RegistrationRepository registrationRepository;
    private final HackathonRepository hackathonRepository;
    private final TeamRepository teamRepository;
    private final TeamMemberRepository memberRepository;

    // Register a team - team leader only
    public Registration registerTeam(
            UUID hackathonId,
            UUID teamId,
            UUID studentId) {

        Hackathon hackathon = hackathonRepository.findById(hackathonId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Hackathon not found"
                ));

        if (hackathon.getStatus() != HackathonStatus.PUBLISHED) {
            throw new IllegalStateException(
                    "This hackathon is not accepting registrations"
            );
        }

        OffsetDateTime now = OffsetDateTime.now();

        if (hackathon.getRegistrationStart() != null
                && now.isBefore(hackathon.getRegistrationStart())) {
            throw new IllegalStateException(
                    "Registration has not started yet"
            );
        }

        if (now.isAfter(hackathon.getRegistrationDeadline())) {
            throw new IllegalStateException(
                    "Registration deadline has passed"
            );
        }

        Team team = teamRepository.findById(teamId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Team not found"
                ));

        if (!team.getHackathonId().equals(hackathonId)) {
            throw new IllegalArgumentException(
                    "Team does not belong to this hackathon"
            );
        }

        if (!team.getLeaderStudentId().equals(studentId)) {
            throw new AccessDeniedException(
                    "Only the team leader can register this team"
            );
        }

        List<TeamMember> members = memberRepository.findByTeamId(teamId);

        if (members.stream().noneMatch(
                member -> member.getStudentId().equals(studentId))) {
            throw new AccessDeniedException(
                    "Team leader must be a member of the team"
            );
        }

        long teamSize = members.size();

        if (teamSize < hackathon.getMinTeamSize()) {
            throw new IllegalStateException(
                    "Team does not meet the minimum team size"
            );
        }

        if (teamSize > hackathon.getMaxTeamSize()) {
            throw new IllegalStateException(
                    "Team exceeds the maximum team size"
            );
        }

        if (registrationRepository.findByHackathonIdAndTeamId(
                hackathonId, teamId).isPresent()) {
            throw new IllegalStateException(
                    "Team is already registered for this hackathon"
            );
        }

        Registration registration = new Registration();

        registration.setHackathonId(hackathonId);
        registration.setTeamId(teamId);
        registration.setSubmittedByStudentId(studentId);

        if (hackathon.getRegistrationFee().signum() > 0) {
            registration.setStatus(
                    RegistrationStatus.PENDING_PAYMENT
            );
        } else {
            registration.setStatus(
                    RegistrationStatus.PENDING
            );
        }

        return registrationRepository.save(registration);
    }

    // Get registrations for a hackathon - owner only
    @Transactional(readOnly = true)
    public List<Registration> getHackathonRegistrations(
            UUID hackathonId,
            UUID authenticatedUserId) {

        Hackathon hackathon = hackathonRepository.findById(hackathonId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Hackathon not found"
                ));

        if (!hackathon.getCreatedBy().equals(authenticatedUserId)) {
            throw new AccessDeniedException(
                    "You are not authorized to view these registrations"
            );
        }

        return registrationRepository.findByHackathonId(hackathonId);
    }

    // Get registrations belonging to a student's teams
    @Transactional(readOnly = true)
    public List<Registration> getStudentRegistrations(
            UUID studentId) {

        List<TeamMember> memberships =
                memberRepository.findByStudentId(studentId);

        return memberships.stream()
                .flatMap(membership ->
                        registrationRepository.findByTeamId(
                                membership.getTeamId()
                        ).stream()
                )
                .toList();
    }

    // Get registrations for a team - team members only
    @Transactional(readOnly = true)
    public List<Registration> getTeamRegistrations(
            UUID teamId,
            UUID studentId) {

        if (!teamRepository.existsById(teamId)) {
            throw new IllegalArgumentException(
                    "Team not found"
            );
        }

        boolean isMember = memberRepository.findByTeamId(teamId)
                .stream()
                .anyMatch(member ->
                        member.getStudentId().equals(studentId)
                );

        if (!isMember) {
            throw new AccessDeniedException(
                    "You are not a member of this team"
            );
        }

        return registrationRepository.findByTeamId(teamId);
    }
}
