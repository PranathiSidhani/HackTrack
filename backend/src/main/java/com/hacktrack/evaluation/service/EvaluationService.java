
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
    private final SubmissionLookupRepository submissionRepository;

    public EvaluationService(
            EvaluationRepository evaluationRepository,
            EvaluationScoreRepository scoreRepository,
            EvaluationCriterionRepository criterionRepository,
            EvaluationFrameworkRepository frameworkRepository,
            JuryAssignmentRepository assignmentRepository,
            SubmissionLookupRepository submissionRepository) {

        this.evaluationRepository = evaluationRepository;
        this.scoreRepository = scoreRepository;
        this.criterionRepository = criterionRepository;
        this.frameworkRepository = frameworkRepository;
        this.assignmentRepository = assignmentRepository;
        this.submissionRepository = submissionRepository;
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

        SubmissionLookupRepository.SubmissionDetails submission =
                submissionRepository.findSubmissionDetails(submissionId)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Submission not found"));

        if (!Objects.equals(
                    assignment.getHackathonId(),
                    submission.hackathonId())
                || !Objects.equals(
                    assignment.getRoundId(),
                    submission.roundId())) {
            throw new IllegalArgumentException(
                    "Submission does not belong to the assigned hackathon and round");
        }

        if (assignment.getTeamId() != null
                && !assignment.getTeamId().equals(
                        submission.teamId())) {
            throw new IllegalArgumentException(
                    "Jury member is not assigned to this team's submission");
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

        if (!Objects.equals(
                    assignment.getHackathonId(),
                    framework.getHackathonId())
                || !Objects.equals(
                    assignment.getRoundId(),
                    framework.getRoundId())
                || !Objects.equals(
                    submission.hackathonId(),
                    framework.getHackathonId())
                || !Objects.equals(
                    submission.roundId(),
                    framework.getRoundId())) {
            throw new IllegalArgumentException(
                    "Assignment, submission and framework do not match");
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

        if (criteria.isEmpty() || scores.size() != criteria.size()) {
            throw new IllegalArgumentException(
                    "A score is required for every criterion");
        }

        Map<UUID, EvaluationCriterion> criterionMap = new HashMap<>();

        double totalWeight = 0;

        for (EvaluationCriterion criterion : criteria) {

            if (criterion.getId() == null
                    || criterion.getMaxMarks() == null
                    || !Double.isFinite(criterion.getMaxMarks())
                    || criterion.getMaxMarks() <= 0
                    || criterion.getWeightPercentage() == null
                    || !Double.isFinite(criterion.getWeightPercentage())
                    || criterion.getWeightPercentage() <= 0) {
                throw new IllegalArgumentException(
                        "Invalid evaluation criterion configuration");
            }

            criterionMap.put(criterion.getId(), criterion);
            totalWeight += criterion.getWeightPercentage();
        }

        if (Math.abs(totalWeight - 100.0) > 0.001) {
            throw new IllegalArgumentException(
                    "Total criterion weight must equal 100%");
        }

        Set<UUID> scoredCriteria = new HashSet<>();
        double totalScore = 0;

        for (EvaluationScore score : scores) {

            if (score == null || score.getCriterionId() == null) {
                throw new IllegalArgumentException(
                        "Invalid evaluation score");
            }

            EvaluationCriterion criterion =
                    criterionMap.get(score.getCriterionId());

            if (criterion == null
                    || !scoredCriteria.add(score.getCriterionId())) {
                throw new IllegalArgumentException(
                        "Invalid or duplicate criterion");
            }

            Double marks = score.getScore();

            if (marks == null
                    || !Double.isFinite(marks)
                    || marks < 0
                    || marks > criterion.getMaxMarks()) {
                throw new IllegalArgumentException(
                        "Score is outside the allowed marks");
            }

            totalScore +=
                    (marks / criterion.getMaxMarks())
                    * criterion.getWeightPercentage();

            if (!Double.isFinite(totalScore)) {
                throw new IllegalArgumentException(
                        "Invalid calculated evaluation score");
            }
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
            if (evaluation.getTotalScore() == null
                    || !Double.isFinite(evaluation.getTotalScore())) {
                throw new IllegalArgumentException(
                        "A submitted evaluation has an invalid total score");
            }

            scores.add(evaluation.getTotalScore());
        }

        if (framework.getAggregationMethod() == null
                || framework.getAggregationMethod().isBlank()) {
            throw new IllegalArgumentException(
                    "Aggregation method is not configured");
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
