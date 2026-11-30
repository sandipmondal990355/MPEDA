-- =======================================================
-- Migration V2: Make address and organization_details nullable in users table
-- =======================================================
ALTER TABLE users ALTER COLUMN address DROP NOT NULL;
ALTER TABLE users ALTER COLUMN organization_details DROP NOT NULL;
