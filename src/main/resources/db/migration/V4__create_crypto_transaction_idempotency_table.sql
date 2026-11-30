CREATE TABLE crypto_transaction_idempotency
(
    idempotency_key      VARCHAR(255) PRIMARY KEY,
    request_fingerprint  VARCHAR(64)  NOT NULL,
    created_at           TIMESTAMP    NOT NULL
);

CREATE INDEX idx_crypto_transaction_idempotency_created_at ON crypto_transaction_idempotency (created_at);
