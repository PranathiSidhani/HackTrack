package com.hacktrack.evaluation.dto;

import java.util.UUID;

public record EvaluationAggregationResponse(
        UUID submissionId,
        UUID frameworkId,
        String aggregationMethod,
        int evaluationCount,
        double aggregatedScore
) {
}