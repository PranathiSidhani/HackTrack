
package com.hacktrack.jury.repository;

import com.hacktrack.jury.entity.JuryAssignment;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface JuryAssignmentRepository
        extends JpaRepository<JuryAssignment, UUID> {

    List<JuryAssignment> findByJuryUserId(UUID juryUserId);

    List<JuryAssignment> findByHackathonId(UUID hackathonId);

    List<JuryAssignment> findByRoundId(UUID roundId);

    List<JuryAssignment> findByJuryUserIdAndAssignmentStatus(
            UUID juryUserId, String assignmentStatus);

    boolean existsByJuryUserIdAndHackathonIdAndRoundIdAndTeamIdAndAssignmentStatus(
            UUID juryUserId,
            UUID hackathonId,
            UUID roundId,
            UUID teamId,
            String assignmentStatus);
}

