-- =======================================================
-- Migration V12: Add EXPORTER role to roles table
-- Used by both Mobile and Web channels
-- =======================================================

INSERT INTO roles (name, description, is_active) VALUES
    ('EXPORTER', 'Seafood Exporter', true)
ON CONFLICT (name) DO NOTHING;
