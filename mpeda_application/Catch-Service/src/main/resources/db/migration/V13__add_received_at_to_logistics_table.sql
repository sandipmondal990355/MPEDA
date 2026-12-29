-- V13__add_received_at_to_logistics_table.sql
-- Add received_at timestamp column to logistics table

ALTER TABLE logistics
    ADD COLUMN IF NOT EXISTS received_at TIMESTAMP WITH TIME ZONE;
