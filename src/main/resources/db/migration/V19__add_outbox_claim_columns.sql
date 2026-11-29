
-- V15__add_outbox_claim_columns.sql

ALTER TABLE outbox_event
    ADD COLUMN locked_by VARCHAR(100),
    ADD COLUMN locked_until TIMESTAMPTZ,
    ADD COLUMN claim_token UUID;

-- Index for finding pending events that are due for publication
CREATE INDEX idx_outbox_pending_due
    ON outbox_event (next_attempt_at, created_at)
    WHERE status = 'PENDING';
