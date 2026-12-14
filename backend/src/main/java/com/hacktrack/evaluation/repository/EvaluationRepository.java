
package com.hacktrack.evaluation.repository;

import com.hacktrack.evaluation.entity.Evaluation;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface EvaluationRepository
        extends JpaRepository<Evaluation, UUID> {

    List<Evaluation> findByJuryAssignmentId(UUID juryAssignmentId);

    List<Evaluation> findBySubmissionId(UUID submissionId);

    List<Evaluation> findByFrameworkId(UUID frameworkId);

    boolean existsByJuryAssignmentIdAndSubmissionId(
            UUID juryAssignmentId, UUID submissionId);

    List<Evaluation> findBySubmissionIdAndFrameworkIdAndEvaluationStatusIgnoreCase(
            UUID submissionId,
            UUID frameworkId,
            String evaluationStatus);
}
