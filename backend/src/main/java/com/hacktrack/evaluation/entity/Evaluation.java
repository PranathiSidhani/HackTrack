
package com.hacktrack.evaluation.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "evaluations")
public class Evaluation {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "jury_assignment_id", nullable = false)
    private UUID juryAssignmentId;

    @Column(name = "submission_id", nullable = false)
    private UUID submissionId;

    @Column(name = "framework_id", nullable = false)
    private UUID frameworkId;

    @Column(name = "total_score")
    private Double totalScore;

    @Column(name = "feedback")
    private String feedback;

    @Column(name = "evaluation_status", nullable = false)
    private String evaluationStatus;

    @Column(name = "submitted_at")
    private LocalDateTime submittedAt;

    public Evaluation() {
    }

    public UUID getId() {
        return id;
    }

    public UUID getJuryAssignmentId() {
        return juryAssignmentId;
    }

    public void setJuryAssignmentId(UUID juryAssignmentId) {
        this.juryAssignmentId = juryAssignmentId;
    }

    public UUID getSubmissionId() {
        return submissionId;
    }

    public void setSubmissionId(UUID submissionId) {
        this.submissionId = submissionId;
    }

    public UUID getFrameworkId() {
        return frameworkId;
    }

    public void setFrameworkId(UUID frameworkId) {
        this.frameworkId = frameworkId;
    }

    public Double getTotalScore() {
        return totalScore;
    }

    public void setTotalScore(Double totalScore) {
        this.totalScore = totalScore;
    }

    public String getFeedback() {
        return feedback;
    }

    public void setFeedback(String feedback) {
        this.feedback = feedback;
    }

    public String getEvaluationStatus() {
        return evaluationStatus;
    }

    public void setEvaluationStatus(String evaluationStatus) {
        this.evaluationStatus = evaluationStatus;
    }

    public LocalDateTime getSubmittedAt() {
        return submittedAt;
    }

    public void setSubmittedAt(LocalDateTime submittedAt) {
        this.submittedAt = submittedAt;
    }
}
