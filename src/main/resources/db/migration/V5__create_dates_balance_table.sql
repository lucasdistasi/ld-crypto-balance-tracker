CREATE TABLE dates_balance
(
    id          UUID PRIMARY KEY,
    date        DATE          NOT NULL UNIQUE,
    usd_balance NUMERIC(19, 4) NOT NULL
);
