-- The database's tables. Spring Boot runs this file every time the service starts.
-- IF NOT EXISTS means: create the table the first time, then leave it (and its data) alone.
CREATE TABLE IF NOT EXISTS api_keys (
    key_hash   CHAR(64) PRIMARY KEY,                           -- the key's hash, never the key itself
    email      VARCHAR(320) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL    -- filled in automatically
);
