CREATE TABLE crypto_price_targets
(
    id               UUID PRIMARY KEY,
    coingecko_id     VARCHAR(255)    NOT NULL,
    coinmarketcap_id BIGINT          NOT NULL,
    target_price     NUMERIC(38, 18) NOT NULL,
    CONSTRAINT chk_crypto_price_targets_coingecko_id_not_blank CHECK (BTRIM(coingecko_id) <> ''),
    CONSTRAINT chk_crypto_price_targets_coinmarketcap_id_positive CHECK (coinmarketcap_id > 0),
    CONSTRAINT chk_crypto_price_targets_target_price_positive CHECK (target_price > 0),
    CONSTRAINT uq_crypto_price_targets_coingecko_target_price UNIQUE (coingecko_id, target_price)
);
