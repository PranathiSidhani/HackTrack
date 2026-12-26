
package com.hacktrack.jury.repository;

import com.hacktrack.jury.entity.JuryAssignment;

import org.springframework.data.jpa.repository.JpaRepository;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.hacktrack.hackathons.entity.Hackathon;

import java.util.List;
import java.util.UUID;

public interface JuryAssignmentRepository
        extends JpaRepository<JuryAssignment, UUID> {

    List<JuryAssignment> findByJuryUserId(UUID juryUserId);

    List<JuryAssignment> findByHackathonId(UUID hackathonId);

    @Query("""
                    SELECT ja
                    FROM JuryAssignment ja, Hackathon h
                    WHERE h.id = ja.hackathonId
                    AND h.createdBy = :organizerId
                    ORDER BY ja.id
                    """)
    List<JuryAssignment> findByOrganizerId(
                    @Param("organizerId") UUID organizerId);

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

