
package com.hacktrack.evaluation.controller;

import com.hacktrack.evaluation.entity.EvaluationFramework;
import com.hacktrack.evaluation.entity.EvaluationCriterion;
import com.hacktrack.evaluation.service.EvaluationFrameworkService;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/evaluations/frameworks")
public class EvaluationFrameworkController {

    private final EvaluationFrameworkService frameworkService;

    public EvaluationFrameworkController(
            EvaluationFrameworkService frameworkService) {
        this.frameworkService = frameworkService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EvaluationFramework createFramework(
            @RequestBody EvaluationFramework framework) {

        return frameworkService.createFramework(framework);
    }

    @PatchMapping("/{frameworkId}/activate")
    public EvaluationFramework activateFramework(
            @PathVariable UUID frameworkId) {

        return frameworkService.activateFramework(frameworkId);
    }

    @GetMapping("/hackathon/{hackathonId}")
    public List<EvaluationFramework> getFrameworks(
            @PathVariable UUID hackathonId) {

        return frameworkService.getFrameworks(hackathonId);
    }

    @GetMapping("/{frameworkId}/criteria")
    public List<EvaluationCriterion> getCriteria(
            @PathVariable UUID frameworkId) {

        return frameworkService.getCriteria(frameworkId);
    }

    @PostMapping("/{frameworkId}/criteria")
    @ResponseStatus(HttpStatus.CREATED)
    public List<EvaluationCriterion> saveCriteria(
            @PathVariable UUID frameworkId,
            @RequestBody List<EvaluationCriterion> criteria) {

        return frameworkService.saveCriteria(frameworkId, criteria);
    }
}
