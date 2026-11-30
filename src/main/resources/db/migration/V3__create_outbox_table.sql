CREATE TABLE outbox
(
    id           UUID PRIMARY KEY,
    aggregate_id VARCHAR(255) NOT NULL,
    topic        VARCHAR(255) NOT NULL,
    type         VARCHAR(255) NOT NULL,
    payload      JSONB        NOT NULL,
    created_at   TIMESTAMP    NOT NULL
);

CREATE INDEX idx_outbox_created_at ON outbox (created_at);
