-- =======================================================
-- Migration V9: Add is_deleted column to vessel_owner_captains
-- and drop captain FK cascade so deleted captain mappings are retained
-- =======================================================

ALTER TABLE vessel_owner_captains
    ADD COLUMN IF NOT EXISTS is_deleted BOOLEAN NOT NULL DEFAULT FALSE;

ALTER TABLE vessel_owner_captains
    DROP CONSTRAINT IF EXISTS fk_voc_captain;

CREATE INDEX IF NOT EXISTS idx_voc_owner_is_deleted
    ON vessel_owner_captains(owner_user_id, is_deleted);
