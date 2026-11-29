CREATE TABLE crypto_transaction_idempotency
(
    idempotency_key      VARCHAR(255) PRIMARY KEY,
    request_fingerprint  VARCHAR(64)  NOT NULL,
    created_at           TIMESTAMP    NOT NULL
);
