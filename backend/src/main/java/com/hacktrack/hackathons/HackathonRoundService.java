
package com.hacktrack.hackathons;

import com.hacktrack.hackathons.entity.Hackathon;
import com.hacktrack.hackathons.entity.HackathonRound;
import com.hacktrack.hackathons.entity.RoundStatus;
import com.hacktrack.hackathons.repository.HackathonRepository;
import com.hacktrack.hackathons.repository.HackathonRoundRepository;
import com.hacktrack.submissions.repository.SubmissionRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class HackathonRoundService {

    private final HackathonRepository hackathonRepository;
    private final HackathonRoundRepository roundRepository;
    private final SubmissionRepository submissionRepository;

    // Create a round
    public HackathonRound createRound(
            UUID hackathonId,
            HackathonRound round) {

        Hackathon hackathon = getHackathon(hackathonId);

        validateRound(round, hackathon);

        if (roundRepository.findByHackathonIdAndRoundNumber(
                hackathonId, round.getRoundNumber()
        ).isPresent()) {
            throw new IllegalStateException(
                    "A round with this number already exists"
            );
        }

        round.setId(null);
        round.setHackathonId(hackathonId);
        round.setStatus(RoundStatus.PLANNED);

        return roundRepository.save(round);
    }

    // Get all rounds of a hackathon
    @Transactional(readOnly = true)
    public List<HackathonRound> getRounds(UUID hackathonId) {

        getHackathon(hackathonId);

        return roundRepository
                .findByHackathonIdOrderByRoundNumberAsc(hackathonId);
    }

    // Update a round
    public HackathonRound updateRound(
            UUID hackathonId,
            UUID roundId,
            HackathonRound updatedRound) {

        Hackathon hackathon = getHackathon(hackathonId);
        HackathonRound round = getRound(hackathonId, roundId);

        validateRound(updatedRound, hackathon);

        if (!round.getRoundNumber().equals(
                updatedRound.getRoundNumber())
                && roundRepository.findByHackathonIdAndRoundNumber(
                        hackathonId,
                        updatedRound.getRoundNumber()
                ).isPresent()) {

            throw new IllegalStateException(
                    "A round with this number already exists"
            );
        }

        if (round.getStatus() == RoundStatus.COMPLETED) {
            throw new IllegalStateException(
                    "Completed rounds cannot be edited"
            );
        }

        round.setName(updatedRound.getName());
        round.setDescription(updatedRound.getDescription());
        round.setRoundNumber(updatedRound.getRoundNumber());
        round.setStartDate(updatedRound.getStartDate());
        round.setEndDate(updatedRound.getEndDate());
        round.setSubmissionDeadline(
                updatedRound.getSubmissionDeadline()
        );
        round.setQualificationRequired(
                updatedRound.getQualificationRequired()
        );

        return roundRepository.save(round);
    }

    // Activate a round
    public HackathonRound activateRound(
            UUID hackathonId,
            UUID roundId) {

        getHackathon(hackathonId);
        HackathonRound round = getRound(hackathonId, roundId);

        if (round.getStatus() != RoundStatus.PLANNED) {
            throw new IllegalStateException(
                    "Only planned rounds can be activated"
            );
        }

        if (roundRepository.existsByHackathonIdAndStatus(
                hackathonId, RoundStatus.ACTIVE)) {
            throw new IllegalStateException(
                    "Another round is already active in this hackathon"
            );
        }

        round.setStatus(RoundStatus.ACTIVE);

        return roundRepository.save(round);
    }

    // Complete a round
    public HackathonRound completeRound(
            UUID hackathonId,
            UUID roundId) {

        getHackathon(hackathonId);
        HackathonRound round = getRound(hackathonId, roundId);

        if (round.getStatus() != RoundStatus.ACTIVE) {
            throw new IllegalStateException(
                    "Only active rounds can be completed"
            );
        }

        round.setStatus(RoundStatus.COMPLETED);

        return roundRepository.save(round);
    }

    // Delete a round
    public void deleteRound(
            UUID hackathonId,
            UUID roundId) {

        getHackathon(hackathonId);
        HackathonRound round = getRound(hackathonId, roundId);

        if (round.getStatus() != RoundStatus.PLANNED) {
            throw new IllegalStateException(
                    "Only planned rounds can be deleted"
            );
        }

        if (submissionRepository.existsByRoundId(roundId)) {
            throw new IllegalStateException(
                    "Rounds with existing submissions cannot be deleted"
            );
        }

        roundRepository.delete(round);
    }

    // Get hackathon
    private Hackathon getHackathon(UUID hackathonId) {

        return hackathonRepository.findById(hackathonId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Hackathon not found"
                ));
    }

    // Get round and verify its hackathon
    private HackathonRound getRound(
            UUID hackathonId,
            UUID roundId) {

        HackathonRound round = roundRepository.findById(roundId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Round not found"
                ));

        if (!round.getHackathonId().equals(hackathonId)) {
            throw new IllegalArgumentException(
                    "This round does not belong to the specified hackathon"
            );
        }

        return round;
    }

    // Validate round details
    private void validateRound(
            HackathonRound round,
            Hackathon hackathon) {

        if (round.getName() == null
                || round.getName().isBlank()) {
            throw new IllegalArgumentException(
                    "Round name is required"
            );
        }

        if (round.getRoundNumber() == null
                || round.getRoundNumber() < 1) {
            throw new IllegalArgumentException(
                    "Round number must be at least 1"
            );
        }

        if (round.getStartDate() != null
                && round.getEndDate() != null
                && !round.getEndDate().isAfter(
                        round.getStartDate())) {
            throw new IllegalArgumentException(
                    "Round end date must be after start date"
            );
        }

        if (round.getStartDate() != null
                && round.getStartDate().isBefore(
                        hackathon.getStartDate())) {
            throw new IllegalArgumentException(
                    "Round cannot start before the hackathon"
            );
        }

        if (round.getEndDate() != null
                && round.getEndDate().isAfter(
                        hackathon.getEndDate())) {
            throw new IllegalArgumentException(
                    "Round cannot end after the hackathon"
            );
        }

        if (round.getSubmissionDeadline() != null) {

            if (round.getStartDate() != null
                    && round.getSubmissionDeadline().isBefore(
                            round.getStartDate())) {
                throw new IllegalArgumentException(
                        "Submission deadline cannot be before round start date"
                );
            }

            if (round.getEndDate() != null
                    && round.getSubmissionDeadline().isAfter(
                            round.getEndDate())) {
                throw new IllegalArgumentException(
                        "Submission deadline cannot be after round end date"
                );
            }

            if (round.getSubmissionDeadline().isAfter(
                    hackathon.getEndDate())) {
                throw new IllegalArgumentException(
                        "Submission deadline cannot be after hackathon end date"
                );
            }
        }
    }
}
