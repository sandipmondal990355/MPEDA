-- V14__add_lot_statuses_to_logistics_table.sql
-- Store per-lot status (e.g. IN_TRANSIT) alongside lotId in logistics

ALTER TABLE logistics
    ADD COLUMN IF NOT EXISTS lot_statuses JSONB NOT NULL DEFAULT '[]'::jsonb;