CREATE TABLE member1_admin_events (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    administrator_id UUID NOT NULL REFERENCES users(id),
    target_type VARCHAR(24) NOT NULL CHECK (target_type IN ('COLLEGE', 'REPRESENTATIVE', 'USER')),
    target_id UUID NOT NULL,
    action VARCHAR(32) NOT NULL,
    previous_value TEXT NOT NULL,
    new_value TEXT NOT NULL,
    reason VARCHAR(500) NOT NULL CHECK (length(btrim(reason)) > 0),
    recorded_at TIMESTAMPTZ NOT NULL DEFAULT clock_timestamp()
);

CREATE INDEX idx_member1_events_target ON member1_admin_events(target_type, target_id, recorded_at DESC);
CREATE INDEX idx_member1_events_actor ON member1_admin_events(administrator_id, recorded_at DESC);
