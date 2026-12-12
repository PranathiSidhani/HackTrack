-- An affiliation alone never grants authority over an institution.
ALTER TABLE college_representatives
    ADD COLUMN verification_status VARCHAR(20) NOT NULL DEFAULT 'PENDING'
        CHECK (verification_status IN ('PENDING', 'VERIFIED', 'REJECTED')),
    ADD COLUMN verified_by UUID REFERENCES users(id) ON DELETE SET NULL,
    ADD COLUMN verified_at TIMESTAMPTZ;

CREATE INDEX idx_representatives_verification_status
    ON college_representatives(verification_status);
