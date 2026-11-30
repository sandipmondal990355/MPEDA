-- =======================================================
-- Migration V3: Add password column to users and seed new system roles
-- =======================================================
ALTER TABLE users ADD COLUMN IF NOT EXISTS password VARCHAR(255);

-- Seed new system roles: SUPER_ADMIN, CMS_ADMIN, MPEDA_USER
INSERT INTO roles (name, description, is_active) VALUES
    ('SUPER_ADMIN', 'Super Administrator with full system control', true),
    ('CMS_ADMIN', 'Content Management System Administrator', true),
    ('MPEDA_USER', 'Internal MPEDA Operations Staff User', true)
ON CONFLICT (name) DO NOTHING;
