
-- =========================================================
-- HACKTRACK
-- V10: Attendance, Jury, Evaluation and Results
-- =========================================================

-- ATTENDANCE CHECKPOINTS
CREATE TABLE attendance_checkpoints (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hackathon_id UUID NOT NULL REFERENCES hackathons(id),
    checkpoint_name VARCHAR(255) NOT NULL,
    checkpoint_type VARCHAR(255) NOT NULL,
    active_from TIMESTAMP,
    active_until TIMESTAMP,
    status VARCHAR(255) NOT NULL
);

-- ATTENDANCE RECORDS
CREATE TABLE attendance_records (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    ticket_id UUID NOT NULL REFERENCES qr_tickets(id),
    checkpoint_id UUID NOT NULL REFERENCES attendance_checkpoints(id),
    attendance_type VARCHAR(255) NOT NULL,
    scanned_at TIMESTAMP NOT NULL,
    verification_status VARCHAR(255) NOT NULL,
    verified_by UUID REFERENCES users(id),
    CONSTRAINT uk_ticket_checkpoint_type
        UNIQUE (ticket_id, checkpoint_id, attendance_type)
);

-- JURY ASSIGNMENTS
CREATE TABLE jury_assignments (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hackathon_id UUID NOT NULL REFERENCES hackathons(id),
    round_id UUID NOT NULL,
    jury_user_id UUID NOT NULL REFERENCES users(id),
    team_id UUID,
    assignment_status VARCHAR(255) NOT NULL,
    CONSTRAINT fk_jury_round_hackathon
        FOREIGN KEY (round_id, hackathon_id)
        REFERENCES hackathon_rounds(id, hackathon_id),
    CONSTRAINT fk_jury_team_hackathon
        FOREIGN KEY (team_id, hackathon_id)
        REFERENCES teams(id, hackathon_id)
);

-- EVALUATION FRAMEWORKS
CREATE TABLE evaluation_frameworks (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hackathon_id UUID NOT NULL REFERENCES hackathons(id),
    round_id UUID NOT NULL,
    framework_name VARCHAR(255) NOT NULL,
    evaluation_method VARCHAR(255) NOT NULL,
    aggregation_method VARCHAR(255) NOT NULL,
    status VARCHAR(255) NOT NULL,
    version INTEGER NOT NULL,
    CONSTRAINT fk_framework_round_hackathon
        FOREIGN KEY (round_id, hackathon_id)
        REFERENCES hackathon_rounds(id, hackathon_id)
);

-- EVALUATION CRITERIA
CREATE TABLE evaluation_criteria (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    framework_id UUID NOT NULL REFERENCES evaluation_frameworks(id),
    criterion_name VARCHAR(255) NOT NULL,
    description VARCHAR(255),
    max_marks DOUBLE PRECISION NOT NULL,
    weight_percentage DOUBLE PRECISION NOT NULL,
    display_order INTEGER
);

-- EVALUATIONS
CREATE TABLE evaluations (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    jury_assignment_id UUID NOT NULL REFERENCES jury_assignments(id),
    submission_id UUID NOT NULL REFERENCES submissions(id),
    framework_id UUID NOT NULL REFERENCES evaluation_frameworks(id),
    total_score DOUBLE PRECISION,
    feedback VARCHAR(255),
    evaluation_status VARCHAR(255) NOT NULL,
    submitted_at TIMESTAMP
);

-- EVALUATION SCORES
CREATE TABLE evaluation_scores (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    evaluation_id UUID NOT NULL REFERENCES evaluations(id),
    criterion_id UUID NOT NULL REFERENCES evaluation_criteria(id),
    score DOUBLE PRECISION NOT NULL,
    comments VARCHAR(255)
);

-- RESULTS
CREATE TABLE results (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hackathon_id UUID NOT NULL REFERENCES hackathons(id),
    team_id UUID NOT NULL,
    round_id UUID NOT NULL,
    final_rank INTEGER,
    final_score DOUBLE PRECISION,
    qualification_status VARCHAR(255) NOT NULL,
    published_at TIMESTAMP,
    CONSTRAINT fk_result_team_hackathon
        FOREIGN KEY (team_id, hackathon_id)
        REFERENCES teams(id, hackathon_id),
    CONSTRAINT fk_result_round_hackathon
        FOREIGN KEY (round_id, hackathon_id)
        REFERENCES hackathon_rounds(id, hackathon_id)
);

-- AWARDS
CREATE TABLE awards (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hackathon_id UUID NOT NULL REFERENCES hackathons(id),
    team_id UUID NOT NULL,
    award_name VARCHAR(255) NOT NULL,
    award_description VARCHAR(255),
    CONSTRAINT fk_award_team_hackathon
        FOREIGN KEY (team_id, hackathon_id)
        REFERENCES teams(id, hackathon_id)
);

-- INDEXES
CREATE INDEX idx_attendance_checkpoint_hackathon
    ON attendance_checkpoints(hackathon_id);

CREATE INDEX idx_attendance_record_ticket
    ON attendance_records(ticket_id);

CREATE INDEX idx_jury_assignment_user
    ON jury_assignments(jury_user_id);

CREATE INDEX idx_evaluation_submission
    ON evaluations(submission_id);

CREATE INDEX idx_results_hackathon
    ON results(hackathon_id);

CREATE INDEX idx_awards_hackathon
    ON awards(hackathon_id);
