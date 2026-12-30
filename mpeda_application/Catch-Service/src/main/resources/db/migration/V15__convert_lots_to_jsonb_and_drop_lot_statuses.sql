-- V15__convert_lots_to_jsonb_and_drop_lot_statuses.sql
-- Replace separate lot_statuses column by converting logistics.lots from TEXT[] to JSONB

ALTER TABLE logistics
    ADD COLUMN IF NOT EXISTS lots_jsonb JSONB NOT NULL DEFAULT '[]'::jsonb;

UPDATE logistics
SET lots_jsonb = COALESCE(
    (
        SELECT jsonb_agg(jsonb_build_object('lotId', elem, 'status', 'IN_TRANSIT'))
        FROM unnest(lots) AS elem
    ),
    '[]'::jsonb
);

ALTER TABLE logistics
    DROP COLUMN IF EXISTS lot_statuses,
    DROP COLUMN IF EXISTS lots;

ALTER TABLE logistics
    RENAME COLUMN lots_jsonb TO lots;
