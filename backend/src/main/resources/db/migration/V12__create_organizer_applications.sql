
CREATE TABLE organizer_applications (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    user_id UUID NOT NULL UNIQUE
        REFERENCES users(id) ON DELETE CASCADE,

    college_id UUID NOT NULL
        REFERENCES colleges(id),

    designation VARCHAR(100) NOT NULL,
    reason TEXT NOT NULL,

    status VARCHAR(30) NOT NULL DEFAULT 'PENDING_COLLEGE'
        CHECK (
            status IN (
                'PENDING_COLLEGE',
                'COLLEGE_REJECTED',
                'PENDING_ADMIN',
                'ADMIN_REJECTED',
                'APPROVED'
            )
        ),

    college_decided_by UUID REFERENCES users(id),
    college_decided_at TIMESTAMPTZ,
    college_decision_reason VARCHAR(500),

    admin_decided_by UUID REFERENCES users(id),
    admin_decided_at TIMESTAMPTZ,
    admin_decision_reason VARCHAR(500),

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_organizer_applications_college_status
    ON organizer_applications(college_id, status);

CREATE INDEX idx_organizer_applications_status
    ON organizer_applications(status);
