
package com.hacktrack.evaluation.repository;

import com.hacktrack.evaluation.entity.EvaluationFramework;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface EvaluationFrameworkRepository
        extends JpaRepository<EvaluationFramework, UUID> {

    List<EvaluationFramework> findByHackathonId(UUID hackathonId);

    List<EvaluationFramework> findByRoundId(UUID roundId);

    List<EvaluationFramework> findByHackathonIdAndRoundId(
            UUID hackathonId, UUID roundId);

    List<EvaluationFramework> findByHackathonIdAndRoundIdAndStatus(
            UUID hackathonId, UUID roundId, String status);
}
