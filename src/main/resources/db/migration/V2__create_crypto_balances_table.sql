CREATE TABLE crypto_balances
(
    id                   UUID PRIMARY KEY,
    coingecko_id VARCHAR(255)    NOT NULL,
    coinmarketcap_id   BIGINT          NOT NULL,
    quantity             DECIMAL(38, 18) NOT NULL,
    platform_id          UUID            NOT NULL,
    CONSTRAINT fk_crypto_balance_platform FOREIGN KEY (platform_id) REFERENCES platforms (id)
);

CREATE UNIQUE INDEX idx_crypto_balances_unique ON crypto_balances (coingecko_id, coinmarketcap_id, platform_id);
