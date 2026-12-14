
package com.hacktrack.results.controller;

import com.hacktrack.results.entity.HackathonResult;
import com.hacktrack.results.entity.Award;
import com.hacktrack.results.service.ResultsService;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/results")
public class ResultsController {

    private final ResultsService resultsService;

    public ResultsController(ResultsService resultsService) {
        this.resultsService = resultsService;
    }

    // Organizer endpoints

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public HackathonResult createResult(
            @RequestBody HackathonResult result) {
        return resultsService.createResult(result);
    }

    @GetMapping("/hackathon/{hackathonId}")
    public List<HackathonResult> getHackathonResults(
            @PathVariable UUID hackathonId) {
        return resultsService.getHackathonResults(hackathonId);
    }

    @GetMapping("/round/{roundId}/rankings")
    public List<HackathonResult> getRoundRankings(
            @PathVariable UUID roundId) {
        return resultsService.getRoundRankings(roundId);
    }

    @PostMapping("/calculate/{frameworkId}")
    public List<HackathonResult> calculateRankings(
            @PathVariable UUID frameworkId) {
        return resultsService.calculateRankings(frameworkId);
    }

    @PatchMapping("/{resultId}/approve")
    public HackathonResult approveResult(
            @PathVariable UUID resultId) {
        return resultsService.approveResult(resultId);
    }

    @PatchMapping("/{resultId}/publish")
    public HackathonResult publishResult(
            @PathVariable UUID resultId) {
        return resultsService.publishResult(resultId);
    }

    // Award endpoints

    @PostMapping("/awards")
    @ResponseStatus(HttpStatus.CREATED)
    public Award createAward(@RequestBody Award award) {
        return resultsService.createAward(award);
    }

    @GetMapping("/awards/hackathon/{hackathonId}")
    public List<Award> getHackathonAwards(
            @PathVariable UUID hackathonId) {
        return resultsService.getHackathonAwards(hackathonId);
    }

    // Participant endpoints: published results only

    @GetMapping("/published/hackathon/{hackathonId}")
    public List<HackathonResult> getPublishedHackathonResults(
            @PathVariable UUID hackathonId) {
        return resultsService.getPublishedHackathonResults(hackathonId);
    }

    @GetMapping("/published/round/{roundId}/rankings")
    public List<HackathonResult> getPublishedRoundRankings(
            @PathVariable UUID roundId) {
        return resultsService.getPublishedRoundRankings(roundId);
    }

    @GetMapping("/published/team/{teamId}")
    public List<HackathonResult> getPublishedTeamResults(
            @PathVariable UUID teamId) {
        return resultsService.getPublishedTeamResults(teamId);
    }
}
