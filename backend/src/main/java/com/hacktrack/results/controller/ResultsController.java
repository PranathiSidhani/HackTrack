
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

    @PatchMapping("/{resultId}/publish")
    public HackathonResult publishResult(
            @PathVariable UUID resultId) {
        return resultsService.publishResult(resultId);
    }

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
}
