-- =======================================================
-- Migration V11: Drop redundant is_first_login column
-- Aligning Web User first login flow with Captain (mobile_verified)
-- =======================================================

ALTER TABLE users DROP COLUMN IF EXISTS is_first_login;
