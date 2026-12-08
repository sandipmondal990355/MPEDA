-- V7__add_lot_id_to_procurement_and_drop_catch_lots.sql
-- 1. Drop redundant catch_lots table
-- 2. Add lot_id column to procurement table for species-wise lot generation

DROP TABLE IF EXISTS catch_lots;

ALTER TABLE procurement ADD COLUMN IF NOT EXISTS lot_id VARCHAR(80);

CREATE INDEX IF NOT EXISTS idx_procurement_lot_id ON procurement(lot_id);
