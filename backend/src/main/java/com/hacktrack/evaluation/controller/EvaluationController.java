
package com.hacktrack.evaluation.controller;

import com.hacktrack.evaluation.entity.Evaluation;
import com.hacktrack.evaluation.entity.EvaluationScore;
import com.hacktrack.evaluation.dto.EvaluationAggregationResponse;
import com.hacktrack.evaluation.service.EvaluationService;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/evaluations")
public class EvaluationController {

    private final EvaluationService evaluationService;

    public EvaluationController(
            EvaluationService evaluationService) {
        this.evaluationService = evaluationService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Evaluation submitEvaluation(
            @RequestParam UUID juryAssignmentId,
            @RequestParam UUID submissionId,
            @RequestParam UUID frameworkId,
            @RequestParam(required = false) String feedback,
            @RequestBody List<EvaluationScore> scores) {

        return evaluationService.submitEvaluation(
                juryAssignmentId,
                submissionId,
                frameworkId,
                feedback,
                scores);
    }

    @GetMapping("/submission/{submissionId}")
    public List<Evaluation> getSubmissionEvaluations(
            @PathVariable UUID submissionId) {
        return evaluationService.getSubmissionEvaluations(submissionId);
    }

    @GetMapping("/{evaluationId}/scores")
    public List<EvaluationScore> getEvaluationScores(
            @PathVariable UUID evaluationId) {
        return evaluationService.getEvaluationScores(evaluationId);
    }

    @GetMapping("/submission/{submissionId}/aggregate")
    public EvaluationAggregationResponse aggregateSubmissionEvaluations(
            @PathVariable UUID submissionId,
            @RequestParam UUID frameworkId) {

        return evaluationService.aggregateSubmissionEvaluations(
                submissionId,
                frameworkId);
    }
}
