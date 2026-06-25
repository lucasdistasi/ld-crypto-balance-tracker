CREATE TABLE platforms
(
    id   UUID PRIMARY KEY,
    name VARCHAR(64) NOT NULL
);

CREATE UNIQUE INDEX idx_platforms_name_lower ON platforms (LOWER(name));
