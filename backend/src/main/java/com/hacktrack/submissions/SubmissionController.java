
package com.hacktrack.submissions;

import com.hacktrack.submissions.entity.Submission;
import com.hacktrack.submissions.entity.SubmissionStatus;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class SubmissionController {

    private final SubmissionService submissionService;

    // Save a submission draft
    @PostMapping("/teams/{teamId}/rounds/{roundId}/submissions")
    public ResponseEntity<Submission> saveDraft(
            @PathVariable UUID teamId,
            @PathVariable UUID roundId,
            @RequestBody Map<String, String> request) {

        Submission submission = submissionService.saveDraft(
                teamId,
                roundId,
                UUID.fromString(request.get("studentId")),
                request.get("projectTitle"),
                request.get("description"),
                request.get("githubUrl"),
                request.get("demoUrl"),
                request.get("videoUrl")
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(submission);
    }

    // Submit a draft
    @PatchMapping("/submissions/{submissionId}/submit")
    public ResponseEntity<Submission> submit(
            @PathVariable UUID submissionId,
            @RequestBody Map<String, String> request) {

        Submission submission = submissionService.submit(
                submissionId,
                UUID.fromString(request.get("studentId"))
        );

        return ResponseEntity.ok(submission);
    }

    // Get team submissions
    @GetMapping("/teams/{teamId}/submissions")
    public ResponseEntity<List<Submission>> getTeamSubmissions(
            @PathVariable UUID teamId) {

        return ResponseEntity.ok(
                submissionService.getTeamSubmissions(teamId));
    }

    // Get hackathon submissions (organizer only)
    @GetMapping("/hackathons/{hackathonId}/submissions")
    public ResponseEntity<List<Submission>> getHackathonSubmissions(
            @PathVariable UUID hackathonId,
            @RequestParam UUID organizerId) {

        return ResponseEntity.ok(
                submissionService.getHackathonSubmissions(
                        hackathonId, organizerId));
    }

    // Get round submissions (organizer only)
    @GetMapping("/rounds/{roundId}/submissions")
    public ResponseEntity<List<Submission>> getRoundSubmissions(
            @PathVariable UUID roundId,
            @RequestParam UUID organizerId) {

        return ResponseEntity.ok(
                submissionService.getRoundSubmissions(
                        roundId, organizerId));
    }

    // Move submission into review
    @PatchMapping("/submissions/{submissionId}/review/start")
    public ResponseEntity<Submission> startReview(
            @PathVariable UUID submissionId,
            @RequestBody Map<String, String> request) {

        Submission submission = submissionService.startReview(
                submissionId,
                UUID.fromString(request.get("organizerId"))
        );

        return ResponseEntity.ok(submission);
    }

    // Accept or reject submission
    @PatchMapping("/submissions/{submissionId}/review/decision")
    public ResponseEntity<Submission> reviewSubmission(
            @PathVariable UUID submissionId,
            @RequestBody Map<String, String> request) {

        SubmissionStatus decision = SubmissionStatus.valueOf(
                request.get("decision").toUpperCase()
        );

        Submission submission = submissionService.reviewSubmission(
                submissionId,
                UUID.fromString(request.get("organizerId")),
                decision
        );

        return ResponseEntity.ok(submission);
    }
}
