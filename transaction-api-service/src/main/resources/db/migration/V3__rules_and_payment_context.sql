ALTER TABLE transactions ADD COLUMN IF NOT EXISTS customer_id       VARCHAR(255);
ALTER TABLE transactions ADD COLUMN IF NOT EXISTS merchant_category VARCHAR(255);
ALTER TABLE transactions ADD COLUMN IF NOT EXISTS device_id         VARCHAR(255);
ALTER TABLE transactions ADD COLUMN IF NOT EXISTS country           VARCHAR(255);
ALTER TABLE transactions ADD COLUMN IF NOT EXISTS decision_details  TEXT;

CREATE INDEX IF NOT EXISTS idx_transactions_customer_created ON transactions (customer_id, created_at);

CREATE TABLE IF NOT EXISTS fraud_rules (
    code        VARCHAR(255)   PRIMARY KEY,
    name        VARCHAR(255)   NOT NULL,
    description VARCHAR(255)   NOT NULL,
    enabled     BOOLEAN        NOT NULL,
    threshold   NUMERIC(38, 2) NOT NULL,
    updated_by  VARCHAR(255),
    updated_at  TIMESTAMPTZ(6)
);

INSERT INTO fraud_rules (code, name, description, enabled, threshold) VALUES
 ('HIGH_AMOUNT', 'High amount', 'Payment amount is above this value (INR)', TRUE, 50000),
 ('VELOCITY', 'Rapid payments', 'Customer already made at least this many payments in 10 minutes', TRUE, 3),
 ('AMOUNT_SPIKE', 'Unusual amount', 'Amount exceeds this multiple of the customer average (3+ approved payments)', TRUE, 5),
 ('NEW_DEVICE', 'New device', 'Unrecognised device and amount above this value (INR)', TRUE, 10000),
 ('FOREIGN_COUNTRY', 'Foreign payment', 'Country is not IN and amount is above this value (INR)', TRUE, 5000),
 ('MODEL_SCORE', 'Model risk score', 'Model fraud probability is at least this value (0 to 1)', TRUE, 0.25)
ON CONFLICT (code) DO NOTHING;
