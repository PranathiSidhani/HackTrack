-- =========================================================
-- HACKTRACK
-- V11: Payment Order Deduplication, Webhook State Machine &
--      QR Validation / Check-In Hardening
-- =========================================================

-- 1. Prevent multiple active (CREATED) payment orders for the same registration
CREATE UNIQUE INDEX IF NOT EXISTS uq_active_payment_order_per_registration
    ON payment_orders(registration_id)
    WHERE status = 'CREATED';

-- 2. Add reliable state-machine & retry columns to payment_webhook_events
ALTER TABLE payment_webhook_events
    ADD COLUMN IF NOT EXISTS status VARCHAR(25) NOT NULL DEFAULT 'PROCESSED',
    ADD COLUMN IF NOT EXISTS attempt_count INTEGER NOT NULL DEFAULT 1,
    ADD COLUMN IF NOT EXISTS error_message TEXT,
    ADD COLUMN IF NOT EXISTS received_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    ADD COLUMN IF NOT EXISTS updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP;

ALTER TABLE payment_webhook_events
    ALTER COLUMN processed_at DROP NOT NULL,
    ALTER COLUMN processed_at DROP DEFAULT;

ALTER TABLE payment_webhook_events
    DROP CONSTRAINT IF EXISTS chk_payment_webhook_events_status;

ALTER TABLE payment_webhook_events
    ADD CONSTRAINT chk_payment_webhook_events_status
        CHECK (status IN ('RECEIVED', 'PROCESSED', 'FAILED'));

CREATE INDEX IF NOT EXISTS idx_payment_webhook_events_status_order
    ON payment_webhook_events(status, razorpay_order_id);

-- 3. Enrich ticket_validation_logs for Member 4 Attendance & Checkpoint auditing
ALTER TABLE ticket_validation_logs
    ADD COLUMN IF NOT EXISTS student_id UUID REFERENCES students(id),
    ADD COLUMN IF NOT EXISTS hackathon_id UUID REFERENCES hackathons(id);

CREATE INDEX IF NOT EXISTS idx_ticket_validation_logs_ticket
    ON ticket_validation_logs(ticket_id, validated_at DESC);

CREATE INDEX IF NOT EXISTS idx_ticket_validation_logs_hackathon
    ON ticket_validation_logs(hackathon_id, validated_at DESC);