CREATE TABLE tickets (
    id          BIGSERIAL    PRIMARY KEY,
    title       VARCHAR(120) NOT NULL,
    description TEXT,
    status      VARCHAR(20)  NOT NULL,
    priority    VARCHAR(10)  NOT NULL,
    created_at  TIMESTAMPTZ  NOT NULL,
    updated_at  TIMESTAMPTZ  NOT NULL
);

CREATE INDEX idx_tickets_status ON tickets (status);
