CREATE TABLE crypto_goals
(
    id               UUID PRIMARY KEY,
    coingecko_id     VARCHAR(255)    NOT NULL,
    coinmarketcap_id BIGINT          NOT NULL,
    target_quantity  NUMERIC(38, 18) NOT NULL,
    CONSTRAINT chk_crypto_goals_target_quantity_positive CHECK (target_quantity > 0),
    CONSTRAINT uq_crypto_goals_coingecko_id UNIQUE (coingecko_id),
    CONSTRAINT uq_crypto_goals_coinmarketcap_id UNIQUE (coinmarketcap_id)
);
