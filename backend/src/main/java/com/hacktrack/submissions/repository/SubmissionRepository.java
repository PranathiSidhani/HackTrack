
package com.hacktrack.submissions.repository;

import com.hacktrack.submissions.entity.Submission;
import com.hacktrack.submissions.entity.SubmissionStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SubmissionRepository
        extends JpaRepository<Submission, UUID> {

    List<Submission> findByTeamId(UUID teamId);

    List<Submission> findByHackathonId(UUID hackathonId);

    List<Submission> findByRoundId(UUID roundId);

    boolean existsByRoundId(UUID roundId);

    Optional<Submission> findByTeamIdAndRoundId(
            UUID teamId,
            UUID roundId
    );

    List<Submission> findByHackathonIdAndStatus(
            UUID hackathonId,
            SubmissionStatus status
    );
}
