CREATE TABLE IF NOT EXISTS transactions (
    id               VARCHAR(255)   PRIMARY KEY,
    card_holder_name VARCHAR(255)   NOT NULL,
    merchant_name    VARCHAR(255)   NOT NULL,
    amount           NUMERIC(38, 2) NOT NULL,
    currency         VARCHAR(255)   NOT NULL,
    status           VARCHAR(255)   NOT NULL,
    created_at       TIMESTAMPTZ(6) NOT NULL,
    reviewed_at      TIMESTAMPTZ(6)
);
