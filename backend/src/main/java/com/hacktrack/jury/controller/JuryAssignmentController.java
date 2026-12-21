
package com.hacktrack.jury.controller;

import com.hacktrack.jury.entity.JuryAssignment;
import com.hacktrack.jury.service.JuryAssignmentService;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/jury/assignments")
public class JuryAssignmentController {

    private final JuryAssignmentService assignmentService;

    public JuryAssignmentController(
            JuryAssignmentService assignmentService) {
        this.assignmentService = assignmentService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public JuryAssignment assignJury(
            @RequestParam UUID hackathonId,
            @RequestParam UUID roundId,
            @RequestParam UUID juryUserId,
            @RequestParam(required = false) UUID teamId) {

        return assignmentService.assignJury(
                hackathonId,
                roundId,
                juryUserId,
                teamId);
    }

    @GetMapping("/my")
    public List<JuryAssignment> getMyAssignments(
            @RequestParam UUID juryUserId) {

        return assignmentService.getJuryAssignments(juryUserId);
    }

}
