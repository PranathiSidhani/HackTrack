
package com.hacktrack.evaluation.repository;

import com.hacktrack.evaluation.entity.EvaluationCriterion;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface EvaluationCriterionRepository
        extends JpaRepository<EvaluationCriterion, UUID> {

    List<EvaluationCriterion> findByFrameworkId(UUID frameworkId);

    void deleteByFrameworkId(UUID frameworkId);
}
