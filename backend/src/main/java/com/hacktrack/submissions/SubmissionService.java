
package com.hacktrack.submissions;

import com.hacktrack.submissions.entity.Submission;
import com.hacktrack.submissions.entity.SubmissionStatus;
import com.hacktrack.submissions.repository.SubmissionRepository;

import com.hacktrack.hackathons.entity.Hackathon;
import com.hacktrack.hackathons.entity.HackathonRound;
import com.hacktrack.hackathons.entity.RoundStatus;
import com.hacktrack.hackathons.repository.HackathonRepository;
import com.hacktrack.hackathons.repository.HackathonRoundRepository;

import com.hacktrack.teams.entity.Team;
import com.hacktrack.teams.repository.TeamRepository;
import com.hacktrack.teams.repository.TeamMemberRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class SubmissionService {

    private final SubmissionRepository submissionRepository;
    private final HackathonRepository hackathonRepository;
    private final HackathonRoundRepository roundRepository;
    private final TeamRepository teamRepository;
    private final TeamMemberRepository memberRepository;

    public Submission saveDraft(
            UUID teamId,
            UUID roundId,
            UUID studentId,
            String projectTitle,
            String description,
            String githubUrl,
            String demoUrl,
            String videoUrl) {

        Team team = teamRepository.findById(teamId)
                .orElseThrow(() -> new IllegalArgumentException("Team not found"));

        HackathonRound round = roundRepository.findById(roundId)
                .orElseThrow(() -> new IllegalArgumentException("Round not found"));

        if (!team.getHackathonId().equals(round.getHackathonId())) {
            throw new IllegalArgumentException(
                    "Team and round do not belong to the same hackathon");
        }

        if (memberRepository.findByTeamIdAndStudentId(teamId, studentId).isEmpty()) {
            throw new SecurityException(
                    "Only team members can save project submissions");
        }

        if (round.getStatus() == RoundStatus.COMPLETED) {
            throw new IllegalStateException("This round has already been completed");
        }

        validateDeadline(round);

        projectTitle = validateRequiredText(projectTitle, "Project title", 200);
        description = validateRequiredText(description, "Project description", 10000);

        githubUrl = validateOptionalUrl(githubUrl, "GitHub URL");
        demoUrl = validateOptionalUrl(demoUrl, "Demo URL");
        videoUrl = validateOptionalUrl(videoUrl, "Video URL");

        Submission submission = submissionRepository
                .findByTeamIdAndRoundId(teamId, roundId)
                .orElseGet(Submission::new);

        if (submission.getStatus() != SubmissionStatus.DRAFT) {
            throw new IllegalStateException("Submitted work cannot be edited");
        }

        submission.setTeamId(teamId);
        submission.setHackathonId(team.getHackathonId());
        submission.setRoundId(roundId);
        submission.setSubmittedByStudentId(studentId);
        submission.setProjectTitle(projectTitle);
        submission.setDescription(description);
        submission.setGithubUrl(githubUrl);
        submission.setDemoUrl(demoUrl);
        submission.setVideoUrl(videoUrl);
        submission.setStatus(SubmissionStatus.DRAFT);

        return submissionRepository.save(submission);
    }

    public Submission submit(UUID submissionId, UUID studentId) {

        Submission submission = submissionRepository.findById(submissionId)
                .orElseThrow(() -> new IllegalArgumentException("Submission not found"));

        if (memberRepository.findByTeamIdAndStudentId(
                submission.getTeamId(), studentId).isEmpty()) {
            throw new SecurityException("Only team members can submit this project");
        }

        if (submission.getStatus() != SubmissionStatus.DRAFT) {
            throw new IllegalStateException("Only draft submissions can be submitted");
        }

        HackathonRound round = roundRepository.findById(submission.getRoundId())
                .orElseThrow(() -> new IllegalArgumentException("Round not found"));

        if (!submission.getHackathonId().equals(round.getHackathonId())) {
            throw new IllegalStateException(
                    "Submission and round do not belong to the same hackathon");
        }

        if (round.getStatus() != RoundStatus.ACTIVE) {
            throw new IllegalStateException(
                    "Only active rounds accept final submissions");
        }

        validateDeadline(round);

        submission.setStatus(SubmissionStatus.SUBMITTED);
        submission.setSubmittedAt(OffsetDateTime.now());

        return submissionRepository.save(submission);
    }

    // Organizer: move a submitted project into review
    public Submission startReview(UUID submissionId, UUID organizerId) {

        Submission submission = getSubmission(submissionId);

        verifyOrganizer(submission.getHackathonId(), organizerId);

        if (submission.getStatus() != SubmissionStatus.SUBMITTED) {
            throw new IllegalStateException(
                    "Only submitted projects can be moved into review");
        }

        submission.setStatus(SubmissionStatus.UNDER_REVIEW);

        return submissionRepository.save(submission);
    }

    // Organizer: accept or reject a project
    public Submission reviewSubmission(
            UUID submissionId,
            UUID organizerId,
            SubmissionStatus decision) {

        Submission submission = getSubmission(submissionId);

        verifyOrganizer(submission.getHackathonId(), organizerId);

        if (submission.getStatus() != SubmissionStatus.UNDER_REVIEW) {
            throw new IllegalStateException(
                    "Only projects under review can receive a final decision");
        }

        if (decision != SubmissionStatus.ACCEPTED
                && decision != SubmissionStatus.REJECTED) {
            throw new IllegalArgumentException(
                    "Decision must be ACCEPTED or REJECTED");
        }

        submission.setStatus(decision);

        return submissionRepository.save(submission);
    }

    // Verify hackathon ownership
    private void verifyOrganizer(UUID hackathonId, UUID organizerId) {

        Hackathon hackathon = hackathonRepository.findById(hackathonId)
                .orElseThrow(() -> new IllegalArgumentException("Hackathon not found"));

        if (!hackathon.getCreatedBy().equals(organizerId)) {
            throw new SecurityException(
                    "Only the hackathon organizer can review submissions");
        }
    }

    private Submission getSubmission(UUID submissionId) {
        return submissionRepository.findById(submissionId)
                .orElseThrow(() -> new IllegalArgumentException("Submission not found"));
    }

    private String validateRequiredText(
            String value, String fieldName, int maxLength) {

        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " is required");
        }

        String trimmedValue = value.trim();

        if (trimmedValue.length() > maxLength) {
            throw new IllegalArgumentException(
                    fieldName + " cannot exceed " + maxLength + " characters");
        }

        return trimmedValue;
    }

    private String validateOptionalUrl(String value, String fieldName) {

        if (value == null || value.isBlank()) {
            return null;
        }

        String trimmedValue = value.trim();

        if (trimmedValue.length() > 500) {
            throw new IllegalArgumentException(
                    fieldName + " cannot exceed 500 characters");
        }

        try {
            URI uri = URI.create(trimmedValue);

            if (!uri.isAbsolute()
                    || uri.getHost() == null
                    || !("http".equalsIgnoreCase(uri.getScheme())
                    || "https".equalsIgnoreCase(uri.getScheme()))) {
                throw new IllegalArgumentException("Invalid URL");
            }

        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException(
                    "Please provide a valid " + fieldName, exception);
        }

        return trimmedValue;
    }

    private void validateDeadline(HackathonRound round) {

        if (round.getSubmissionDeadline() != null
                && OffsetDateTime.now().isAfter(round.getSubmissionDeadline())) {
            throw new IllegalStateException("Submission deadline has passed");
        }
    }

    @Transactional(readOnly = true)
    public List<Submission> getTeamSubmissions(UUID teamId) {
        return submissionRepository.findByTeamId(teamId);
    }

    @Transactional(readOnly = true)
    public List<Submission> getHackathonSubmissions(
            UUID hackathonId, UUID organizerId) {

        verifyOrganizer(hackathonId, organizerId);

        return submissionRepository.findByHackathonId(hackathonId);
    }

    @Transactional(readOnly = true)
    public List<Submission> getRoundSubmissions(
            UUID roundId, UUID organizerId) {

        HackathonRound round = roundRepository.findById(roundId)
                .orElseThrow(() -> new IllegalArgumentException("Round not found"));

        verifyOrganizer(round.getHackathonId(), organizerId);

        return submissionRepository.findByRoundId(roundId);
    }
}
