ALTER TABLE transactions ADD COLUMN IF NOT EXISTS created_by      VARCHAR(255);
ALTER TABLE transactions ADD COLUMN IF NOT EXISTS risk_score      DOUBLE PRECISION;
ALTER TABLE transactions ADD COLUMN IF NOT EXISTS decision_source VARCHAR(255);
ALTER TABLE transactions ADD COLUMN IF NOT EXISTS decision_reason VARCHAR(255);
ALTER TABLE transactions ADD COLUMN IF NOT EXISTS scored_at       TIMESTAMPTZ(6);
ALTER TABLE transactions ADD COLUMN IF NOT EXISTS reviewed_by     VARCHAR(255);
ALTER TABLE transactions ADD COLUMN IF NOT EXISTS review_note     VARCHAR(500);

CREATE INDEX IF NOT EXISTS idx_transactions_status_created ON transactions (status, created_at);

CREATE TABLE IF NOT EXISTS outbox_events (
    id             VARCHAR(255)   PRIMARY KEY,
    transaction_id VARCHAR(255)   NOT NULL,
    payload        TEXT           NOT NULL,
    created_at     TIMESTAMPTZ(6) NOT NULL,
    published_at   TIMESTAMPTZ(6)
);

CREATE INDEX IF NOT EXISTS idx_outbox_unpublished ON outbox_events (published_at, created_at);
