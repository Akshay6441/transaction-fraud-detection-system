ALTER TABLE transactions ADD COLUMN email       VARCHAR(255);
ALTER TABLE transactions ADD COLUMN phone       VARCHAR(20);
ALTER TABLE transactions ADD COLUMN ip_address  VARCHAR(45);
ALTER TABLE transactions ADD COLUMN assigned_to VARCHAR(50);

CREATE INDEX idx_transactions_assigned ON transactions (assigned_to);

CREATE TABLE case_evidence (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    transaction_id VARCHAR(255)   NOT NULL,
    file_name      VARCHAR(100)   NOT NULL,
    content_type   VARCHAR(50)    NOT NULL,
    size_bytes     INTEGER        NOT NULL,
    content        BYTEA          NOT NULL,
    uploaded_by    VARCHAR(50)    NOT NULL,
    uploaded_at    TIMESTAMPTZ(6) NOT NULL
);

CREATE INDEX idx_evidence_transaction ON case_evidence (transaction_id, id);

CREATE TABLE sanctions_entries (
    id       BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name     VARCHAR(100)   NOT NULL UNIQUE,
    source   VARCHAR(100)   NOT NULL,
    added_by VARCHAR(50)    NOT NULL,
    added_at TIMESTAMPTZ(6) NOT NULL
);

-- Invented names for demonstration. This is not a real sanctions list.
INSERT INTO sanctions_entries (name, source, added_by, added_at) VALUES
 ('ivan example petrov', 'SAMPLE', 'system', now()),
 ('sample shell holdings', 'SAMPLE', 'system', now()),
 ('zed fictional trading', 'SAMPLE', 'system', now());

INSERT INTO fraud_rules (code, name, description, enabled, threshold) VALUES
 ('SANCTIONS', 'Sanctions screening', 'Cardholder or merchant name matches the screening list at least this closely (0.5 to 1)', TRUE, 0.85),
 ('DISPOSABLE_EMAIL', 'Disposable email', 'Throwaway email address and amount above this value (INR)', TRUE, 1000),
 ('FAKE_PHONE', 'Suspicious phone number', 'Phone number looks invented and amount above this value (INR)', TRUE, 1000),
 ('SHARED_CONTACT', 'Shared contact details', 'Device, email, phone or IP also used by at least this many other customers', TRUE, 3)
ON CONFLICT (code) DO NOTHING;
