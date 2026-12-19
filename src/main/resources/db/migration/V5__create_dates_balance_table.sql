CREATE TABLE dates_balance
(
    id          UUID PRIMARY KEY,
    date        DATE          NOT NULL UNIQUE,
    balance     NUMERIC(19, 4) NOT NULL,
    btc_balance NUMERIC(16, 8) NULL
);
