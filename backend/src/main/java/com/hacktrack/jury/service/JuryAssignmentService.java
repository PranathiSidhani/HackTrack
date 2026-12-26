
package com.hacktrack.jury.service;

import com.hacktrack.hackathons.entity.Hackathon;
import com.hacktrack.hackathons.repository.HackathonRepository;
import com.hacktrack.hackathons.repository.HackathonRoundRepository;
import com.hacktrack.jury.entity.JuryAssignment;
import com.hacktrack.jury.repository.JuryAssignmentRepository;
import com.hacktrack.users.entity.User;
import com.hacktrack.users.repository.UserRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class JuryAssignmentService {

    private final JuryAssignmentRepository assignmentRepository;
    private final HackathonRepository hackathonRepository;
    private final HackathonRoundRepository roundRepository;
    private final UserRepository userRepository;

    public JuryAssignmentService(
            JuryAssignmentRepository assignmentRepository,
            HackathonRepository hackathonRepository,
            HackathonRoundRepository roundRepository,
            UserRepository userRepository) {

        this.assignmentRepository = assignmentRepository;
        this.hackathonRepository = hackathonRepository;
        this.roundRepository = roundRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public JuryAssignment assignJury(
            UUID organizerUserId,
            UUID hackathonId,
            UUID roundId,
            UUID juryUserId,
            UUID teamId) {

        if (organizerUserId == null
                || hackathonId == null
                || roundId == null
                || juryUserId == null) {

            throw new IllegalArgumentException(
                    "Organizer, hackathon, round and jury member are required");
        }

        // Verify hackathon exists and belongs to this organizer.
        Hackathon hackathon = hackathonRepository.findById(hackathonId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Hackathon not found"));

        if (!organizerUserId.equals(hackathon.getCreatedBy())) {
            throw new IllegalArgumentException(
                    "You are not authorized to manage this hackathon");
        }

        // Verify that the round belongs to the selected hackathon.
        if (!roundRepository.existsByIdAndHackathonId(
                roundId, hackathonId)) {

            throw new IllegalArgumentException(
                    "The selected round does not belong to this hackathon");
        }

        // Verify that the selected account exists and is active.
        User juryUser = userRepository.findById(juryUserId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Jury member account not found"));

        if (!juryUser.isActive()) {
            throw new IllegalArgumentException(
                    "This jury member account is inactive");
        }

        // Verify that the account has the JURY role.
        boolean hasJuryRole = juryUser.getRoles()
                .stream()
                .anyMatch(role -> "JURY".equals(role.getName()));

        if (!hasJuryRole) {
            throw new IllegalArgumentException(
                    "Selected user does not have the JURY role");
        }

        // Prevent duplicate active assignments.
        boolean alreadyAssigned = assignmentRepository
                .existsByJuryUserIdAndHackathonIdAndRoundIdAndTeamIdAndAssignmentStatus(
                        juryUserId,
                        hackathonId,
                        roundId,
                        teamId,
                        "ACTIVE");

        if (alreadyAssigned) {
            throw new IllegalArgumentException(
                    "Jury member is already assigned to this team and round");
        }

        JuryAssignment assignment = new JuryAssignment();

        assignment.setHackathonId(hackathonId);
        assignment.setRoundId(roundId);
        assignment.setJuryUserId(juryUserId);
        assignment.setTeamId(teamId);
        assignment.setAssignmentStatus("ACTIVE");

        return assignmentRepository.save(assignment);
    }

    @Transactional(readOnly = true)
    public List<JuryAssignment> getJuryAssignments(UUID juryUserId) {

        if (juryUserId == null) {
            throw new IllegalArgumentException(
                    "Jury member ID is required");
        }

        return assignmentRepository.findByJuryUserIdAndAssignmentStatus(
                juryUserId, "ACTIVE");
    }
}
