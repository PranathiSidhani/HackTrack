package com.hacktrack.hackathons;

import com.hacktrack.hackathons.entity.HackathonRound;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/hackathons/{hackathonId}/rounds")
@RequiredArgsConstructor
public class HackathonRoundController {

    private final HackathonRoundService roundService;

    // Create a round
    @PostMapping
    public ResponseEntity<HackathonRound> createRound(
            @PathVariable UUID hackathonId,
            @RequestBody HackathonRound round) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(roundService.createRound(hackathonId, round));
    }

    // Get all rounds
    @GetMapping
    public ResponseEntity<List<HackathonRound>> getRounds(
            @PathVariable UUID hackathonId) {

        return ResponseEntity.ok(
                roundService.getRounds(hackathonId)
        );
    }

    // Update a round
    @PutMapping("/{roundId}")
    public ResponseEntity<HackathonRound> updateRound(
            @PathVariable UUID hackathonId,
            @PathVariable UUID roundId,
            @RequestBody HackathonRound round) {

        return ResponseEntity.ok(
                roundService.updateRound(hackathonId, roundId, round)
        );
    }

    // Activate a round
    @PatchMapping("/{roundId}/activate")
    public ResponseEntity<HackathonRound> activateRound(
            @PathVariable UUID hackathonId,
            @PathVariable UUID roundId) {

        return ResponseEntity.ok(
                roundService.activateRound(hackathonId, roundId)
        );
    }

    // Complete a round
    @PatchMapping("/{roundId}/complete")
    public ResponseEntity<HackathonRound> completeRound(
            @PathVariable UUID hackathonId,
            @PathVariable UUID roundId) {

        return ResponseEntity.ok(
                roundService.completeRound(hackathonId, roundId)
        );
    }

    // Delete a round
    @DeleteMapping("/{roundId}")
    public ResponseEntity<Void> deleteRound(
            @PathVariable UUID hackathonId,
            @PathVariable UUID roundId) {

        roundService.deleteRound(hackathonId, roundId);

        return ResponseEntity.noContent().build();
    }
}