
package com.hacktrack.evaluation.service;

import com.hacktrack.evaluation.entity.EvaluationFramework;
import com.hacktrack.evaluation.entity.EvaluationCriterion;
import com.hacktrack.evaluation.repository.EvaluationFrameworkRepository;
import com.hacktrack.evaluation.repository.EvaluationCriterionRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class EvaluationFrameworkService {

    private final EvaluationFrameworkRepository frameworkRepository;
    private final EvaluationCriterionRepository criterionRepository;

    public EvaluationFrameworkService(
            EvaluationFrameworkRepository frameworkRepository,
            EvaluationCriterionRepository criterionRepository) {

        this.frameworkRepository = frameworkRepository;
        this.criterionRepository = criterionRepository;
    }

    @Transactional
    public EvaluationFramework createFramework(
            EvaluationFramework framework) {

        if (framework == null
                || framework.getHackathonId() == null
                || framework.getRoundId() == null
                || framework.getFrameworkName() == null
                || framework.getFrameworkName().isBlank()) {

            throw new IllegalArgumentException(
                    "Hackathon, round and framework name are required");
        }

        List<EvaluationFramework> existing =
                frameworkRepository.findByHackathonIdAndRoundId(
                        framework.getHackathonId(),
                        framework.getRoundId());

        int nextVersion = existing.stream()
                .mapToInt(f -> f.getVersion() == null ? 0 : f.getVersion())
                .max()
                .orElse(0) + 1;

        framework.setVersion(nextVersion);
        framework.setStatus("DRAFT");

        return frameworkRepository.save(framework);
    }

    @Transactional
    public EvaluationFramework activateFramework(UUID frameworkId) {

        EvaluationFramework framework =
                frameworkRepository.findById(frameworkId)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Framework not found"));

        if (!"DRAFT".equalsIgnoreCase(framework.getStatus())) {
            throw new IllegalArgumentException(
                    "Only draft frameworks can be activated");
        }

        List<EvaluationCriterion> criteria =
                criterionRepository.findByFrameworkId(frameworkId);

        if (criteria == null || criteria.isEmpty()) {
            throw new IllegalArgumentException(
                    "Add evaluation criteria before activating the framework");
        }

        if (framework.getAggregationMethod() == null
                || framework.getAggregationMethod().isBlank()) {
            throw new IllegalArgumentException(
                    "Aggregation method must be configured");
        }

        framework.setStatus("ACTIVE");

        return frameworkRepository.save(framework);
    }

    public List<EvaluationFramework> getFrameworks(UUID hackathonId) {
        return frameworkRepository.findByHackathonId(hackathonId);
    }

    public List<EvaluationCriterion> getCriteria(UUID frameworkId) {
        return criterionRepository.findByFrameworkId(frameworkId);
    }

    @Transactional
    public List<EvaluationCriterion> saveCriteria(
            UUID frameworkId,
            List<EvaluationCriterion> criteria) {

        EvaluationFramework framework =
                frameworkRepository.findById(frameworkId)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Framework not found"));

        if (!"DRAFT".equalsIgnoreCase(framework.getStatus())) {
            throw new IllegalArgumentException(
                    "Only draft frameworks can be modified");
        }

        if (criteria == null || criteria.isEmpty()) {
            throw new IllegalArgumentException(
                    "At least one evaluation criterion is required");
        }

        double totalWeight = 0;

        for (EvaluationCriterion criterion : criteria) {

            if (criterion == null
                    || criterion.getCriterionName() == null
                    || criterion.getCriterionName().isBlank()
                    || criterion.getMaxMarks() == null
                    || !Double.isFinite(criterion.getMaxMarks())
                    || criterion.getMaxMarks() <= 0
                    || criterion.getWeightPercentage() == null
                    || !Double.isFinite(criterion.getWeightPercentage())
                    || criterion.getWeightPercentage() <= 0
                    || criterion.getWeightPercentage() > 100) {

                throw new IllegalArgumentException(
                        "Invalid evaluation criterion");
            }

            totalWeight += criterion.getWeightPercentage();
            criterion.setFrameworkId(frameworkId);
        }

        if (!Double.isFinite(totalWeight)
                || Math.abs(totalWeight - 100.0) > 0.001) {

            throw new IllegalArgumentException(
                    "Total criterion weight must equal 100%");
        }

        criterionRepository.deleteByFrameworkId(frameworkId);

        return criterionRepository.saveAll(criteria);
    }
}
