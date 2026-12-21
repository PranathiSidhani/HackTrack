
package com.hacktrack.jury.service;

import com.hacktrack.jury.entity.JuryAssignment;
import com.hacktrack.jury.repository.JuryAssignmentRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class JuryAssignmentService {

    private final JuryAssignmentRepository assignmentRepository;

    public JuryAssignmentService(
            JuryAssignmentRepository assignmentRepository) {
        this.assignmentRepository = assignmentRepository;
    }

    @Transactional
    public JuryAssignment assignJury(
            UUID hackathonId,
            UUID roundId,
            UUID juryUserId,
            UUID teamId) {

        if (hackathonId == null
                || roundId == null
                || juryUserId == null) {

            throw new IllegalArgumentException(
                    "Hackathon, round and jury member are required");
        }

        boolean alreadyAssigned =
                assignmentRepository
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

    public List<JuryAssignment> getJuryAssignments(UUID juryUserId) {

        if (juryUserId == null) {
            throw new IllegalArgumentException(
                    "Jury member ID is required");
        }

        return assignmentRepository.findByJuryUserIdAndAssignmentStatus(
                juryUserId, "ACTIVE");
    }
}
