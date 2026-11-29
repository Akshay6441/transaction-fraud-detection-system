CREATE TABLE app_users (
    username      VARCHAR(50)    PRIMARY KEY,
    password_hash VARCHAR(100)   NOT NULL,
    user_role     VARCHAR(20)    NOT NULL,
    enabled       BOOLEAN        NOT NULL,
    created_at    TIMESTAMPTZ(6) NOT NULL,
    created_by    VARCHAR(50)    NOT NULL
);

CREATE TABLE audit_log (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    created_at  TIMESTAMPTZ(6) NOT NULL,
    actor       VARCHAR(255)   NOT NULL,
    action_name VARCHAR(50)    NOT NULL,
    target      VARCHAR(255)   NOT NULL,
    detail      VARCHAR(1000)
);
