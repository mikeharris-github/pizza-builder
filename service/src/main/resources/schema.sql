-- The database's tables. Spring Boot runs this file every time the service starts.
-- IF NOT EXISTS means: create the table the first time, then leave it (and its data) alone.
CREATE TABLE IF NOT EXISTS api_keys (
    key_hash   CHAR(64) PRIMARY KEY,                           -- the key's hash, never the key itself
    email      VARCHAR(320) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL    -- filled in automatically
);

-- Added after the first keys were made, so those older keys have nothing here.
ALTER TABLE api_keys ADD COLUMN IF NOT EXISTS last_four VARCHAR(4);

-- One-time codes from sign-in links. Each one works for a few minutes.
CREATE TABLE IF NOT EXISTS sign_in_codes (
    code_hash  CHAR(64) PRIMARY KEY,                           -- the code's hash, never the code itself
    email      VARCHAR(320) NOT NULL,
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL
);

-- Who is signed in. The browser's cookie holds the session's ID; we keep only its hash.
CREATE TABLE IF NOT EXISTS sessions (
    session_hash CHAR(64) PRIMARY KEY,
    email        VARCHAR(320) NOT NULL,
    expires_at   TIMESTAMP WITH TIME ZONE NOT NULL
);

-- Results of the simulated identity check, one row per person.
-- Only the result is kept. The form's answers, like the fake Social Security number, never are.
CREATE TABLE IF NOT EXISTS verifications (
    email  VARCHAR(320) PRIMARY KEY,
    status VARCHAR(20) NOT NULL,                               -- approved, needs_info or rejected
    tries  INT NOT NULL
);

-- Which kind of key it is: sandbox or production. Keys made before this was added are all sandbox.
ALTER TABLE api_keys ADD COLUMN IF NOT EXISTS environment VARCHAR(10) DEFAULT 'sandbox' NOT NULL;

-- Individual or business, and which numbers need fixing (like "taxId,idNumber").
ALTER TABLE verifications ADD COLUMN IF NOT EXISTS account_type VARCHAR(10) DEFAULT 'individual' NOT NULL;
ALTER TABLE verifications ADD COLUMN IF NOT EXISTS needs VARCHAR(50) DEFAULT '' NOT NULL;
-- Anyone paused before this was added was fixing their own number.
UPDATE verifications SET needs = 'idNumber' WHERE status = 'needs_info' AND needs = '';

-- The funnel's history: one row each time a developer reaches a step for the first time.
-- api_keys says what someone has now. This table says what they did, and when.
CREATE TABLE IF NOT EXISTS events (
    email       VARCHAR(320) NOT NULL,                         -- who (saved in lowercase)
    name        VARCHAR(40) NOT NULL,                          -- what: signed_up, first_call, first_quote or first_order
    happened_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL   -- when (filled in automatically)
);

-- Where each developer's calls come from: one row the first time they call from each source.
-- So someone who clicks "Test my key" on Monday and calls from their own code on Wednesday has two rows.
CREATE TABLE IF NOT EXISTS call_sources (
    email       VARCHAR(320) NOT NULL,                         -- who (saved in lowercase)
    source      VARCHAR(20) NOT NULL,                          -- where from: button, ai_agent or own_code
    happened_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,  -- when (filled in automatically)
    PRIMARY KEY (email, source)                                -- never two rows for the same person and source
);

-- Failed orders: one row for every attempt, so five errors from one developer are five rows.
CREATE TABLE IF NOT EXISTS order_errors (
    email       VARCHAR(320) NOT NULL,                         -- who (saved in lowercase)
    status      INT NOT NULL,                                  -- like 404. 500s are our fault, not theirs
    code        VARCHAR(40),                                   -- like quote_not_found. Empty if it isn't one of ours
    happened_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL   -- when (filled in automatically)
);
