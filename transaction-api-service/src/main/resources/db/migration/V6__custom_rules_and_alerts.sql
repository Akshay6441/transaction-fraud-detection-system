CREATE TABLE custom_rules (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name       VARCHAR(60)    NOT NULL,
    conditions TEXT           NOT NULL,
    action     VARCHAR(10)    NOT NULL,
    enabled    BOOLEAN        NOT NULL,
    created_by VARCHAR(50)    NOT NULL,
    created_at TIMESTAMPTZ(6) NOT NULL
);

CREATE TABLE alerts (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    transaction_id  VARCHAR(255)   NOT NULL,
    severity        VARCHAR(10)    NOT NULL,
    message         VARCHAR(500)   NOT NULL,
    created_at      TIMESTAMPTZ(6) NOT NULL,
    acknowledged_by VARCHAR(50),
    acknowledged_at TIMESTAMPTZ(6)
);

CREATE INDEX idx_alerts_open ON alerts (acknowledged_at, id);
