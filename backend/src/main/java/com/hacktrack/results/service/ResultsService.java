
package com.hacktrack.results.service;

import com.hacktrack.results.entity.HackathonResult;
import com.hacktrack.results.entity.Award;
import com.hacktrack.results.repository.HackathonResultRepository;
import com.hacktrack.results.repository.AwardRepository;

import com.hacktrack.evaluation.entity.Evaluation;
import com.hacktrack.evaluation.entity.EvaluationFramework;
import com.hacktrack.evaluation.repository.EvaluationRepository;
import com.hacktrack.evaluation.repository.EvaluationFrameworkRepository;

import com.hacktrack.jury.entity.JuryAssignment;
import com.hacktrack.jury.repository.JuryAssignmentRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ResultsService {

    private final HackathonResultRepository resultRepository;
    private final AwardRepository awardRepository;
    private final EvaluationRepository evaluationRepository;
    private final EvaluationFrameworkRepository frameworkRepository;
    private final JuryAssignmentRepository assignmentRepository;

    public ResultsService(
            HackathonResultRepository resultRepository,
            AwardRepository awardRepository,
            EvaluationRepository evaluationRepository,
            EvaluationFrameworkRepository frameworkRepository,
            JuryAssignmentRepository assignmentRepository) {

        this.resultRepository = resultRepository;
        this.awardRepository = awardRepository;
        this.evaluationRepository = evaluationRepository;
        this.frameworkRepository = frameworkRepository;
        this.assignmentRepository = assignmentRepository;
    }

    @Transactional
    public HackathonResult createResult(HackathonResult result) {

        if (result.getHackathonId() == null
                || result.getTeamId() == null
                || result.getRoundId() == null) {
            throw new IllegalArgumentException(
                    "Hackathon, team and round are required");
        }

        if (result.getFinalScore() == null
                || result.getFinalScore() < 0) {
            throw new IllegalArgumentException(
                    "A valid final score is required");
        }

        if (resultRepository
                .findByHackathonIdAndTeamIdAndRoundId(
                        result.getHackathonId(),
                        result.getTeamId(),
                        result.getRoundId()).isPresent()) {
            throw new IllegalArgumentException(
                    "Result already exists for this team and round");
        }

        result.setQualificationStatus("PENDING");
        result.setFinalRank(null);
        result.setPublishedAt(null);

        return resultRepository.save(result);
    }

    // Organizer access: all results
    public List<HackathonResult> getHackathonResults(
            UUID hackathonId) {
        return resultRepository.findByHackathonId(hackathonId);
    }

    // Organizer access: all round rankings
    public List<HackathonResult> getRoundRankings(UUID roundId) {
        return resultRepository.findByRoundIdOrderByFinalRankAsc(
                roundId);
    }

    @Transactional
    public List<HackathonResult> calculateRankings(UUID frameworkId) {

        EvaluationFramework framework =
                frameworkRepository.findById(frameworkId)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Evaluation framework not found"));

        if (framework.getAggregationMethod() == null
                || framework.getAggregationMethod().isBlank()) {
            throw new IllegalArgumentException(
                    "Aggregation method is not configured");
        }

        List<Evaluation> evaluations =
                evaluationRepository.findByFrameworkId(frameworkId)
                        .stream()
                        .filter(e -> "SUBMITTED".equalsIgnoreCase(
                                e.getEvaluationStatus()))
                        .collect(Collectors.toList());

        if (evaluations.isEmpty()) {
            throw new IllegalArgumentException(
                    "No submitted evaluations found for this framework");
        }

        Map<UUID, List<Double>> teamScores = new HashMap<>();

        for (Evaluation evaluation : evaluations) {

            if (evaluation.getTotalScore() == null) {
                throw new IllegalArgumentException(
                        "A submitted evaluation has no total score");
            }

            if (evaluation.getJuryAssignmentId() == null) {
                throw new IllegalArgumentException(
                        "Evaluation has no jury assignment");
            }

            JuryAssignment assignment =
                    assignmentRepository.findById(
                            evaluation.getJuryAssignmentId())
                            .orElseThrow(() ->
                                    new IllegalArgumentException(
                                            "Jury assignment not found"));

            if (!framework.getHackathonId().equals(
                        assignment.getHackathonId())
                    || !framework.getRoundId().equals(
                        assignment.getRoundId())) {
                throw new IllegalArgumentException(
                        "Evaluation and jury assignment do not match the framework");
            }

            if (assignment.getTeamId() == null) {
                throw new IllegalArgumentException(
                        "Jury assignment has no team assigned");
            }

            teamScores.computeIfAbsent(
                    assignment.getTeamId(),
                    key -> new ArrayList<>()
            ).add(evaluation.getTotalScore());
        }

        if (teamScores.isEmpty()) {
            throw new IllegalArgumentException(
                    "No team evaluations available");
        }

        String aggregationMethod =
                framework.getAggregationMethod()
                        .trim()
                        .toUpperCase(Locale.ROOT);

        Map<UUID, Double> aggregatedScores = new HashMap<>();

        for (Map.Entry<UUID, List<Double>> entry
                : teamScores.entrySet()) {

            aggregatedScores.put(
                    entry.getKey(),
                    aggregateScores(entry.getValue(), aggregationMethod)
            );
        }

        List<Map.Entry<UUID, Double>> rankedTeams =
                new ArrayList<>(aggregatedScores.entrySet());

        rankedTeams.sort(
                Map.Entry.<UUID, Double>comparingByValue()
                        .reversed()
        );

        List<HackathonResult> results = new ArrayList<>();

        int rank = 0;
        int position = 0;
        Double previousScore = null;

        for (Map.Entry<UUID, Double> entry : rankedTeams) {

            position++;

            if (previousScore == null
                    || Double.compare(
                            previousScore,
                            entry.getValue()) != 0) {
                rank = position;
            }

            UUID teamId = entry.getKey();

            HackathonResult result =
                    resultRepository
                            .findByHackathonIdAndTeamIdAndRoundId(
                                    framework.getHackathonId(),
                                    teamId,
                                    framework.getRoundId())
                            .orElseGet(HackathonResult::new);

            if (result.getPublishedAt() != null) {
                throw new IllegalArgumentException(
                        "Cannot recalculate rankings after results are published");
            }

            result.setHackathonId(framework.getHackathonId());
            result.setTeamId(teamId);
            result.setRoundId(framework.getRoundId());
            result.setFinalScore(entry.getValue());
            result.setFinalRank(rank);
            result.setQualificationStatus("PENDING");

            results.add(resultRepository.save(result));

            previousScore = entry.getValue();
        }

        return results;
    }

    private double aggregateScores(
            List<Double> scores,
            String aggregationMethod) {

        switch (aggregationMethod) {

            case "AVERAGE":
                return scores.stream()
                        .mapToDouble(Double::doubleValue)
                        .average()
                        .orElseThrow();

            case "MEDIAN":
                List<Double> sortedScores =
                        new ArrayList<>(scores);

                Collections.sort(sortedScores);

                int middle = sortedScores.size() / 2;

                if (sortedScores.size() % 2 == 0) {
                    return (
                            sortedScores.get(middle - 1)
                                    + sortedScores.get(middle)
                    ) / 2.0;
                }

                return sortedScores.get(middle);

            case "HIGHEST":
                return Collections.max(scores);

            case "LOWEST":
                return Collections.min(scores);

            default:
                throw new IllegalArgumentException(
                        "Unsupported aggregation method: "
                                + aggregationMethod);
        }
    }

    @Transactional
    public HackathonResult approveResult(UUID resultId) {

        HackathonResult result =
                resultRepository.findById(resultId)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Result not found"));

        if (result.getPublishedAt() != null) {
            throw new IllegalArgumentException(
                    "Published results cannot be approved again");
        }

        if (!"PENDING".equalsIgnoreCase(
                result.getQualificationStatus())) {
            throw new IllegalArgumentException(
                    "Only pending results can be approved");
        }

        result.setQualificationStatus("APPROVED");

        return resultRepository.save(result);
    }

    @Transactional
    public HackathonResult publishResult(UUID resultId) {

        HackathonResult result =
                resultRepository.findById(resultId)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Result not found"));

        if (result.getPublishedAt() != null) {
            throw new IllegalArgumentException(
                    "Result is already published");
        }

        if (!"APPROVED".equalsIgnoreCase(
                result.getQualificationStatus())) {
            throw new IllegalArgumentException(
                    "Result must be approved before publishing");
        }

        result.setQualificationStatus("PUBLISHED");
        result.setPublishedAt(LocalDateTime.now());

        return resultRepository.save(result);
    }

    @Transactional
    public Award createAward(Award award) {

        if (award.getHackathonId() == null
                || award.getTeamId() == null
                || award.getAwardName() == null
                || award.getAwardName().isBlank()) {
            throw new IllegalArgumentException(
                    "Hackathon, team and award name are required");
        }

        if (awardRepository
                .existsByHackathonIdAndTeamIdAndAwardName(
                        award.getHackathonId(),
                        award.getTeamId(),
                        award.getAwardName())) {
            throw new IllegalArgumentException(
                    "Award already exists for this team");
        }

        return awardRepository.save(award);
    }

    public List<Award> getHackathonAwards(UUID hackathonId) {
        return awardRepository.findByHackathonId(hackathonId);
    }

    // Participant access: published results only
    public List<HackathonResult> getPublishedHackathonResults(
            UUID hackathonId) {
        return resultRepository
                .findByHackathonIdAndQualificationStatusIgnoreCase(
                        hackathonId, "PUBLISHED");
    }

    public List<HackathonResult> getPublishedRoundRankings(
            UUID roundId) {
        return resultRepository
                .findByRoundIdAndQualificationStatusIgnoreCaseOrderByFinalRankAsc(
                        roundId, "PUBLISHED");
    }

    public List<HackathonResult> getPublishedTeamResults(
            UUID teamId) {
        return resultRepository
                .findByTeamIdAndQualificationStatusIgnoreCase(
                        teamId, "PUBLISHED");
    }
}
