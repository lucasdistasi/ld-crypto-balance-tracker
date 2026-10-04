CREATE TABLE platforms
(
    id            UUID PRIMARY KEY,
    name          VARCHAR(64) NOT NULL,
    platform_type VARCHAR(32) NOT NULL
);

CREATE UNIQUE INDEX idx_platforms_name_upper ON platforms (UPPER(name));
