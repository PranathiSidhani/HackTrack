
package com.hacktrack.results.service;

import com.hacktrack.results.entity.HackathonResult;
import com.hacktrack.results.entity.Award;
import com.hacktrack.results.repository.HackathonResultRepository;
import com.hacktrack.results.repository.AwardRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class ResultsService {

    private final HackathonResultRepository resultRepository;
    private final AwardRepository awardRepository;

    public ResultsService(
            HackathonResultRepository resultRepository,
            AwardRepository awardRepository) {
        this.resultRepository = resultRepository;
        this.awardRepository = awardRepository;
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

    public List<HackathonResult> getHackathonResults(
            UUID hackathonId) {
        return resultRepository.findByHackathonId(hackathonId);
    }

    public List<HackathonResult> getRoundRankings(UUID roundId) {
        return resultRepository.findByRoundIdOrderByFinalRankAsc(
                roundId);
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
}
