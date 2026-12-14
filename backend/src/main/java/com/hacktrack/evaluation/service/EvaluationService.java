
package com.hacktrack.evaluation.service;

import com.hacktrack.evaluation.entity.*;
import com.hacktrack.evaluation.repository.*;
import com.hacktrack.evaluation.dto.EvaluationAggregationResponse;
import com.hacktrack.jury.entity.JuryAssignment;
import com.hacktrack.jury.repository.JuryAssignmentRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

@Service
public class EvaluationService {

    private final EvaluationRepository evaluationRepository;
    private final EvaluationScoreRepository scoreRepository;
    private final EvaluationCriterionRepository criterionRepository;
    private final EvaluationFrameworkRepository frameworkRepository;
    private final JuryAssignmentRepository assignmentRepository;

    public EvaluationService(
            EvaluationRepository evaluationRepository,
            EvaluationScoreRepository scoreRepository,
            EvaluationCriterionRepository criterionRepository,
            EvaluationFrameworkRepository frameworkRepository,
            JuryAssignmentRepository assignmentRepository) {

        this.evaluationRepository = evaluationRepository;
        this.scoreRepository = scoreRepository;
        this.criterionRepository = criterionRepository;
        this.frameworkRepository = frameworkRepository;
        this.assignmentRepository = assignmentRepository;
    }

    @Transactional
    public Evaluation submitEvaluation(
            UUID juryAssignmentId,
            UUID submissionId,
            UUID frameworkId,
            String feedback,
            List<EvaluationScore> scores) {

        JuryAssignment assignment =
                assignmentRepository.findById(juryAssignmentId)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Jury assignment not found"));

        if (!"ACTIVE".equalsIgnoreCase(
                assignment.getAssignmentStatus())) {
            throw new IllegalArgumentException(
                    "Jury assignment is not active");
        }

        EvaluationFramework framework =
                frameworkRepository.findById(frameworkId)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Framework not found"));

        if (!"ACTIVE".equalsIgnoreCase(framework.getStatus())) {
            throw new IllegalArgumentException(
                    "Evaluation framework is not active");
        }

        if (!assignment.getHackathonId().equals(
                    framework.getHackathonId())
                || !assignment.getRoundId().equals(
                    framework.getRoundId())) {
            throw new IllegalArgumentException(
                    "Assignment and framework do not match");
        }

        if (evaluationRepository
                .existsByJuryAssignmentIdAndSubmissionId(
                        juryAssignmentId, submissionId)) {
            throw new IllegalArgumentException(
                    "Evaluation already submitted");
        }

        if (scores == null || scores.isEmpty()) {
            throw new IllegalArgumentException(
                    "Evaluation scores are required");
        }

        List<EvaluationCriterion> criteria =
                criterionRepository.findByFrameworkId(frameworkId);

        if (scores.size() != criteria.size()) {
            throw new IllegalArgumentException(
                    "A score is required for every criterion");
        }

        Map<UUID, EvaluationCriterion> criterionMap = new HashMap<>();

        for (EvaluationCriterion criterion : criteria) {
            criterionMap.put(criterion.getId(), criterion);
        }

        Set<UUID> scoredCriteria = new HashSet<>();
        double totalScore = 0;

        for (EvaluationScore score : scores) {

            EvaluationCriterion criterion =
                    criterionMap.get(score.getCriterionId());

            if (criterion == null
                    || !scoredCriteria.add(score.getCriterionId())) {
                throw new IllegalArgumentException(
                        "Invalid or duplicate criterion");
            }

            if (score.getScore() == null
                    || score.getScore() < 0
                    || score.getScore() > criterion.getMaxMarks()) {
                throw new IllegalArgumentException(
                        "Score is outside the allowed marks");
            }

            totalScore +=
                    (score.getScore() / criterion.getMaxMarks())
                    * criterion.getWeightPercentage();
        }

        Evaluation evaluation = new Evaluation();
        evaluation.setJuryAssignmentId(juryAssignmentId);
        evaluation.setSubmissionId(submissionId);
        evaluation.setFrameworkId(frameworkId);
        evaluation.setFeedback(feedback);
        evaluation.setTotalScore(totalScore);
        evaluation.setEvaluationStatus("SUBMITTED");
        evaluation.setSubmittedAt(LocalDateTime.now());

        Evaluation savedEvaluation =
                evaluationRepository.save(evaluation);

        for (EvaluationScore score : scores) {
            score.setEvaluationId(savedEvaluation.getId());
        }

        scoreRepository.saveAll(scores);

        return savedEvaluation;
    }

    public List<Evaluation> getSubmissionEvaluations(
            UUID submissionId) {
        return evaluationRepository.findBySubmissionId(submissionId);
    }

    public List<EvaluationScore> getEvaluationScores(
            UUID evaluationId) {
        return scoreRepository.findByEvaluationId(evaluationId);
    }

    @Transactional(readOnly = true)
    public EvaluationAggregationResponse aggregateSubmissionEvaluations(
            UUID submissionId,
            UUID frameworkId) {

        EvaluationFramework framework =
                frameworkRepository.findById(frameworkId)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Framework not found"));

        List<Evaluation> evaluations =
                evaluationRepository
                        .findBySubmissionIdAndFrameworkIdAndEvaluationStatusIgnoreCase(
                                submissionId,
                                frameworkId,
                                "SUBMITTED");

        if (evaluations.isEmpty()) {
            throw new IllegalArgumentException(
                    "No submitted evaluations found");
        }

        List<Double> scores = new ArrayList<>();

        for (Evaluation evaluation : evaluations) {
            if (evaluation.getTotalScore() == null) {
                throw new IllegalArgumentException(
                        "A submitted evaluation has no total score");
            }

            scores.add(evaluation.getTotalScore());
        }

        String aggregationMethod =
                framework.getAggregationMethod()
                        .trim()
                        .toUpperCase(Locale.ROOT);

        double aggregatedScore;

        switch (aggregationMethod) {

            case "AVERAGE":
                aggregatedScore = scores.stream()
                        .mapToDouble(Double::doubleValue)
                        .average()
                        .orElseThrow();
                break;

            case "MEDIAN":
                Collections.sort(scores);

                int middle = scores.size() / 2;

                if (scores.size() % 2 == 0) {
                    aggregatedScore =
                            (scores.get(middle - 1)
                                    + scores.get(middle)) / 2.0;
                } else {
                    aggregatedScore = scores.get(middle);
                }
                break;

            case "HIGHEST":
                aggregatedScore = Collections.max(scores);
                break;

            case "LOWEST":
                aggregatedScore = Collections.min(scores);
                break;

            default:
                throw new IllegalArgumentException(
                        "Unsupported aggregation method: "
                                + aggregationMethod);
        }

        return new EvaluationAggregationResponse(
                submissionId,
                frameworkId,
                aggregationMethod,
                scores.size(),
                aggregatedScore
        );
    }
}
