CREATE TABLE list_entries (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    list_type     VARCHAR(10)    NOT NULL,
    subject_type  VARCHAR(20)    NOT NULL,
    subject_value VARCHAR(100)   NOT NULL,
    reason        VARCHAR(500),
    created_by    VARCHAR(50)    NOT NULL,
    created_at    TIMESTAMPTZ(6) NOT NULL,
    CONSTRAINT uq_list_subject UNIQUE (subject_type, subject_value)
);

CREATE TABLE case_notes (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    transaction_id VARCHAR(255)   NOT NULL,
    author         VARCHAR(50)    NOT NULL,
    note           VARCHAR(1000)  NOT NULL,
    created_at     TIMESTAMPTZ(6) NOT NULL
);

CREATE INDEX idx_case_notes_transaction ON case_notes (transaction_id, id);
