CREATE TABLE holdings
(
    id               UUID PRIMARY KEY,
    coingecko_id     VARCHAR(255)    NOT NULL,
    coinmarketcap_id BIGINT          NOT NULL,
    holding          DECIMAL(38, 18) NOT NULL,
    platform_id      UUID            NOT NULL,
    CONSTRAINT fk_holdings_platform FOREIGN KEY (platform_id) REFERENCES platforms (id),
    CONSTRAINT chk_holdings_holding_positive CHECK (holding > 0)
);

CREATE UNIQUE INDEX idx_holdings_unique ON holdings (coingecko_id, coinmarketcap_id, platform_id);
CREATE UNIQUE INDEX idx_holdings_coingecko_platform ON holdings (coingecko_id, platform_id);
CREATE UNIQUE INDEX idx_holdings_coinmarketcap_platform ON holdings (coinmarketcap_id, platform_id);
