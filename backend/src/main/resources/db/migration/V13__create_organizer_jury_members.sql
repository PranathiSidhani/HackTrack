
CREATE TABLE organizer_jury_members (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    organizer_id UUID NOT NULL
        REFERENCES users(id) ON DELETE CASCADE,

    jury_user_id UUID NOT NULL
        REFERENCES users(id) ON DELETE CASCADE,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uk_organizer_jury_member
        UNIQUE (organizer_id, jury_user_id)
);

CREATE INDEX idx_organizer_jury_members_organizer
    ON organizer_jury_members(organizer_id);

CREATE INDEX idx_organizer_jury_members_jury_user
    ON organizer_jury_members(jury_user_id);
