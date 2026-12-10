-- V11__add_captain_approved_canceled_by.sql
-- Add optional captain_id & approved_by to procurement
-- and optional captain_id & canceled_by to procurement_cancellations

ALTER TABLE procurement
    ADD COLUMN IF NOT EXISTS captain_id  UUID,
    ADD COLUMN IF NOT EXISTS approved_by UUID;

CREATE INDEX IF NOT EXISTS idx_procurement_captain_id
    ON procurement(captain_id);

CREATE INDEX IF NOT EXISTS idx_procurement_approved_by
    ON procurement(approved_by);

ALTER TABLE procurement_cancellations
    ADD COLUMN IF NOT EXISTS captain_id  UUID,
    ADD COLUMN IF NOT EXISTS canceled_by UUID;

CREATE INDEX IF NOT EXISTS idx_procurement_cancellations_captain_id
    ON procurement_cancellations(captain_id);

CREATE INDEX IF NOT EXISTS idx_procurement_cancellations_canceled_by
    ON procurement_cancellations(canceled_by);
