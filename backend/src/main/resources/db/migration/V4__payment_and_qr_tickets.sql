-- =========================================================
-- HACKTRACK
-- V4: Payment Orders, Transactions, Webhooks & QR Tickets
-- =========================================================

CREATE TABLE payment_orders (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    registration_id UUID NOT NULL REFERENCES registrations(id) ON DELETE RESTRICT,
    initiated_by_student_id UUID NOT NULL REFERENCES students(id),
    razorpay_order_id VARCHAR(100) NOT NULL UNIQUE,
    amount_paise BIGINT NOT NULL CHECK (amount_paise > 0),
    currency CHAR(3) NOT NULL DEFAULT 'INR',
    status VARCHAR(25) NOT NULL DEFAULT 'CREATED'
        CHECK (status IN ('CREATED', 'PAID', 'FAILED', 'CANCELLED')),
    receipt VARCHAR(100) NOT NULL UNIQUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_payment_orders_registration ON payment_orders(registration_id);
CREATE INDEX idx_payment_orders_student ON payment_orders(initiated_by_student_id);

CREATE TABLE payment_transactions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    payment_order_id UUID NOT NULL REFERENCES payment_orders(id),
    registration_id UUID NOT NULL REFERENCES registrations(id),
    razorpay_payment_id VARCHAR(100) NOT NULL UNIQUE,
    razorpay_order_id VARCHAR(100) NOT NULL,
    razorpay_signature VARCHAR(255),
    amount_paise BIGINT NOT NULL CHECK (amount_paise > 0),
    currency CHAR(3) NOT NULL DEFAULT 'INR',
    status VARCHAR(25) NOT NULL
        CHECK (status IN ('CAPTURED', 'FAILED', 'REFUNDED')),
    failure_reason TEXT,
    verified_via VARCHAR(30) NOT NULL
        CHECK (verified_via IN ('FRONTEND_VERIFY', 'WEBHOOK')),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_payment_transactions_registration ON payment_transactions(registration_id);

CREATE TABLE payment_webhook_events (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    event_id VARCHAR(120) NOT NULL UNIQUE,
    event_type VARCHAR(80) NOT NULL,
    razorpay_order_id VARCHAR(100),
    razorpay_payment_id VARCHAR(100),
    payload TEXT NOT NULL,
    processed_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE qr_tickets (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    ticket_code VARCHAR(32) NOT NULL UNIQUE,
    token_hash VARCHAR(64) NOT NULL UNIQUE,
    token_version INTEGER NOT NULL DEFAULT 1,
    registration_id UUID NOT NULL REFERENCES registrations(id),
    hackathon_id UUID NOT NULL REFERENCES hackathons(id),
    student_id UUID NOT NULL REFERENCES students(id),
    payment_transaction_id UUID NOT NULL REFERENCES payment_transactions(id),
    status VARCHAR(25) NOT NULL DEFAULT 'ACTIVE'
        CHECK (status IN ('ACTIVE', 'CHECKED_IN', 'REVOKED', 'EXPIRED')),
    checked_in_at TIMESTAMP WITH TIME ZONE,
    revoked_reason TEXT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE UNIQUE INDEX uq_active_ticket_per_student_reg
    ON qr_tickets(registration_id, student_id)
    WHERE status IN ('ACTIVE', 'CHECKED_IN');

CREATE INDEX idx_qr_tickets_student ON qr_tickets(student_id);
CREATE INDEX idx_qr_tickets_registration ON qr_tickets(registration_id);

CREATE TABLE ticket_validation_logs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    ticket_id UUID REFERENCES qr_tickets(id),
    submitted_token_hash VARCHAR(64),
    validator_user_id UUID REFERENCES users(id),
    authenticated_student_id UUID REFERENCES students(id),
    checkpoint_id UUID,
    validation_result VARCHAR(40) NOT NULL,
    notes TEXT,
    validated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);