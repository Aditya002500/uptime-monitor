CREATE TABLE accounts (
    email VARCHAR(254) PRIMARY KEY,
    password_hash VARCHAR(100) NOT NULL
);
ALTER TABLE monitors ADD COLUMN owner_email VARCHAR(254) REFERENCES accounts(email);
CREATE INDEX monitors_owner ON monitors(owner_email);
CREATE TABLE incidents (
    id BIGSERIAL PRIMARY KEY,
    monitor_id BIGINT NOT NULL REFERENCES monitors(id) ON DELETE CASCADE,
    started_at TIMESTAMPTZ NOT NULL,
    resolved_at TIMESTAMPTZ
);
CREATE UNIQUE INDEX incidents_open ON incidents(monitor_id) WHERE resolved_at IS NULL;
UPDATE monitors m SET last_checked_at = (SELECT max(checked_at) FROM check_results WHERE monitor_id = m.id);
