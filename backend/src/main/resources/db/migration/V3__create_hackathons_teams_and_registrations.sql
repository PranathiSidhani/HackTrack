
-- =========================================================
-- HACKTRACK
-- V3: Hackathons, Rounds, Teams, Registrations
--     and Project Submissions
-- =========================================================


-- =========================================================
-- 1. HACKATHONS
-- =========================================================

CREATE TABLE hackathons (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    created_by UUID NOT NULL
        REFERENCES users(id),

    title VARCHAR(200) NOT NULL,
    description TEXT NOT NULL,
    domain VARCHAR(100),

    mode VARCHAR(20) NOT NULL DEFAULT 'ONLINE'
        CHECK (mode IN ('ONLINE', 'OFFLINE', 'HYBRID')),

    venue VARCHAR(255),
    city VARCHAR(100),
    state VARCHAR(100),
    country VARCHAR(100) DEFAULT 'India',
    online_url VARCHAR(500),

    start_date TIMESTAMP WITH TIME ZONE NOT NULL,
    end_date TIMESTAMP WITH TIME ZONE NOT NULL,

    registration_start TIMESTAMP WITH TIME ZONE,
    registration_deadline TIMESTAMP WITH TIME ZONE NOT NULL,

    registration_fee NUMERIC(10,2) NOT NULL DEFAULT 0
        CHECK (registration_fee >= 0),

    currency CHAR(3) NOT NULL DEFAULT 'INR',

    min_team_size INTEGER NOT NULL DEFAULT 1
        CHECK (min_team_size >= 1),

    max_team_size INTEGER NOT NULL DEFAULT 4
        CHECK (max_team_size >= min_team_size),

    eligibility_description TEXT,

    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT'
        CHECK (status IN (
            'DRAFT',
            'PUBLISHED',
            'CANCELLED',
            'COMPLETED'
        )),

    published_at TIMESTAMP WITH TIME ZONE,

    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_hackathon_dates
        CHECK (end_date > start_date),

    CONSTRAINT chk_registration_dates
        CHECK (
            registration_start IS NULL
            OR registration_start <= registration_deadline
        ),

    CONSTRAINT chk_registration_deadline
        CHECK (registration_deadline <= end_date)
);

CREATE INDEX idx_hackathons_created_by
ON hackathons(created_by);

CREATE INDEX idx_hackathons_status
ON hackathons(status);

CREATE INDEX idx_hackathons_domain
ON hackathons(domain);

CREATE INDEX idx_hackathons_start_date
ON hackathons(start_date);


-- =========================================================
-- 2. HACKATHON ROUNDS
-- =========================================================

CREATE TABLE hackathon_rounds (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    hackathon_id UUID NOT NULL
        REFERENCES hackathons(id) ON DELETE CASCADE,

    name VARCHAR(150) NOT NULL,
    description TEXT,

    round_number INTEGER NOT NULL
        CHECK (round_number >= 1),

    start_date TIMESTAMP WITH TIME ZONE,
    end_date TIMESTAMP WITH TIME ZONE,
    submission_deadline TIMESTAMP WITH TIME ZONE,

    qualification_required BOOLEAN NOT NULL DEFAULT TRUE,

    status VARCHAR(20) NOT NULL DEFAULT 'PLANNED'
        CHECK (status IN (
            'PLANNED',
            'ACTIVE',
            'COMPLETED'
        )),

    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uq_hackathon_round_number
        UNIQUE (hackathon_id, round_number),

    CONSTRAINT uq_round_id_hackathon
        UNIQUE (id, hackathon_id),

    CONSTRAINT chk_round_dates
        CHECK (
            start_date IS NULL
            OR end_date IS NULL
            OR end_date > start_date
        )
);

CREATE INDEX idx_hackathon_rounds_hackathon
ON hackathon_rounds(hackathon_id);


-- =========================================================
-- 3. TEAMS
-- =========================================================

CREATE TABLE teams (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    hackathon_id UUID NOT NULL
        REFERENCES hackathons(id) ON DELETE CASCADE,

    team_name VARCHAR(100) NOT NULL,

    leader_student_id UUID NOT NULL
        REFERENCES students(id),

    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uq_team_name_per_hackathon
        UNIQUE (hackathon_id, team_name),

    CONSTRAINT uq_team_id_hackathon
        UNIQUE (id, hackathon_id)
);

CREATE INDEX idx_teams_hackathon
ON teams(hackathon_id);

CREATE INDEX idx_teams_leader
ON teams(leader_student_id);


-- =========================================================
-- 4. TEAM MEMBERS
-- =========================================================

CREATE TABLE team_members (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    team_id UUID NOT NULL,
    hackathon_id UUID NOT NULL,

    student_id UUID NOT NULL
        REFERENCES students(id),

    member_role VARCHAR(20) NOT NULL DEFAULT 'MEMBER'
        CHECK (member_role IN ('LEADER', 'MEMBER')),

    joined_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_team_member_team_hackathon
        FOREIGN KEY (team_id, hackathon_id)
        REFERENCES teams(id, hackathon_id)
        ON DELETE CASCADE,

    CONSTRAINT uq_team_member
        UNIQUE (team_id, student_id),

    CONSTRAINT uq_student_team_per_hackathon
        UNIQUE (hackathon_id, student_id)
);

CREATE INDEX idx_team_members_student
ON team_members(student_id);

CREATE INDEX idx_team_members_team
ON team_members(team_id);

-- Only one team member can have the LEADER role per team.

CREATE UNIQUE INDEX uq_team_single_leader
ON team_members(team_id)
WHERE member_role = 'LEADER';


-- A team's designated leader must belong to that team.
-- Deferred to allow team and membership creation
-- within the same database transaction.

ALTER TABLE teams
ADD CONSTRAINT fk_team_leader_membership
FOREIGN KEY (id, leader_student_id)
REFERENCES team_members(team_id, student_id)
DEFERRABLE INITIALLY DEFERRED;


-- =========================================================
-- 5. TEAM INVITATIONS
-- =========================================================

CREATE TABLE team_invitations (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    team_id UUID NOT NULL,
    hackathon_id UUID NOT NULL,

    invited_student_id UUID NOT NULL
        REFERENCES students(id),

    invited_by_student_id UUID NOT NULL
        REFERENCES students(id),

    status VARCHAR(20) NOT NULL DEFAULT 'PENDING'
        CHECK (status IN (
            'PENDING',
            'ACCEPTED',
            'REJECTED',
            'CANCELLED',
            'EXPIRED'
        )),

    message TEXT,

    expires_at TIMESTAMP WITH TIME ZONE,
    responded_at TIMESTAMP WITH TIME ZONE,

    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_invitation_team_hackathon
        FOREIGN KEY (team_id, hackathon_id)
        REFERENCES teams(id, hackathon_id)
        ON DELETE CASCADE,

    CONSTRAINT fk_invitation_sender_team_member
        FOREIGN KEY (team_id, invited_by_student_id)
        REFERENCES team_members(team_id, student_id),

    CONSTRAINT chk_invitation_not_self
        CHECK (invited_student_id <> invited_by_student_id)
);

CREATE INDEX idx_team_invitations_student
ON team_invitations(invited_student_id);

CREATE INDEX idx_team_invitations_team
ON team_invitations(team_id);

CREATE INDEX idx_team_invitations_status
ON team_invitations(status);

-- A team cannot have multiple pending invitations
-- for the same student. Historical invitations remain stored.

CREATE UNIQUE INDEX uq_pending_team_invitation
ON team_invitations(team_id, invited_student_id)
WHERE status = 'PENDING';


-- =========================================================
-- 6. REGISTRATIONS
-- =========================================================

CREATE TABLE registrations (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    hackathon_id UUID NOT NULL,
    team_id UUID NOT NULL,

    submitted_by_student_id UUID NOT NULL
        REFERENCES students(id),

    status VARCHAR(25) NOT NULL DEFAULT 'PENDING_PAYMENT'
        CHECK (status IN (
            'PENDING_PAYMENT',
            'PENDING',
            'CONFIRMED',
            'REJECTED',
            'CANCELLED',
            'WITHDRAWN'
        )),

    registered_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_registration_team_hackathon
        FOREIGN KEY (team_id, hackathon_id)
        REFERENCES teams(id, hackathon_id),

    CONSTRAINT fk_registration_submitter_team_member
        FOREIGN KEY (team_id, submitted_by_student_id)
        REFERENCES team_members(team_id, student_id),

    CONSTRAINT uq_team_hackathon_registration
        UNIQUE (hackathon_id, team_id)
);

CREATE INDEX idx_registrations_hackathon
ON registrations(hackathon_id);

CREATE INDEX idx_registrations_team
ON registrations(team_id);

CREATE INDEX idx_registrations_status
ON registrations(status);


-- =========================================================
-- 7. PROJECT SUBMISSIONS
-- =========================================================

CREATE TABLE submissions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    team_id UUID NOT NULL,
    hackathon_id UUID NOT NULL,
    round_id UUID NOT NULL,

    submitted_by_student_id UUID NOT NULL
        REFERENCES students(id),

    project_title VARCHAR(200) NOT NULL,
    description TEXT NOT NULL,

    github_url VARCHAR(500),
    demo_url VARCHAR(500),
    video_url VARCHAR(500),

    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT'
        CHECK (status IN (
            'DRAFT',
            'SUBMITTED',
            'UNDER_REVIEW',
            'ACCEPTED',
            'REJECTED'
        )),

    submitted_at TIMESTAMP WITH TIME ZONE,

    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_submission_team_hackathon
        FOREIGN KEY (team_id, hackathon_id)
        REFERENCES teams(id, hackathon_id),

    CONSTRAINT fk_submission_round_hackathon
        FOREIGN KEY (round_id, hackathon_id)
        REFERENCES hackathon_rounds(id, hackathon_id),

    CONSTRAINT fk_submission_submitter_team_member
        FOREIGN KEY (team_id, submitted_by_student_id)
        REFERENCES team_members(team_id, student_id),

    CONSTRAINT uq_team_submission_per_round
        UNIQUE (team_id, round_id)
);

CREATE INDEX idx_submissions_team
ON submissions(team_id);

CREATE INDEX idx_submissions_hackathon
ON submissions(hackathon_id);

CREATE INDEX idx_submissions_round
ON submissions(round_id);

CREATE INDEX idx_submissions_status
ON submissions(status);


-- =========================================================
-- 8. SUBMISSION FILES
-- =========================================================

CREATE TABLE submission_files (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    submission_id UUID NOT NULL
        REFERENCES submissions(id) ON DELETE CASCADE,

    uploaded_by_student_id UUID NOT NULL
        REFERENCES students(id),

    original_filename VARCHAR(255) NOT NULL,

    storage_key VARCHAR(500) NOT NULL UNIQUE,

    content_type VARCHAR(150),

    file_size_bytes BIGINT NOT NULL
        CHECK (file_size_bytes > 0),

    uploaded_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_submission_files_submission
ON submission_files(submission_id);

CREATE INDEX idx_submission_files_uploader
ON submission_files(uploaded_by_student_id);


-- =========================================================
-- END OF V3 MIGRATION
-- =========================================================
