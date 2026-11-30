-- =======================================================
-- Migration V14: Add home_port column to users table
-- =======================================================
ALTER TABLE users ADD COLUMN IF NOT EXISTS home_port VARCHAR(100);

CREATE INDEX IF NOT EXISTS idx_users_home_port ON users(home_port);
