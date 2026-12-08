-- V5__update_procurement_schema.sql
-- 1. Remove supporting_evidence from procurement
-- 2. Allow role-based *_RESERVED statuses on procurement (and drop CANCELLED from procurement)
-- 3. Create procurement_cancellations table for cancelled/expired procurements

CREATE TABLE IF NOT EXISTS procurement_cancellations (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    procurement_id   UUID NOT NULL,
    status           VARCHAR(30) NOT NULL DEFAULT 'CANCELLED'
                         CHECK (status = 'CANCELLED'),
    cancelled_reason TEXT NOT NULL,
    cancelled_at     TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE UNIQUE INDEX IF NOT EXISTS ux_procurement_cancellations_procurement_id
    ON procurement_cancellations(procurement_id);
CREATE INDEX IF NOT EXISTS idx_procurement_cancellations_cancelled_at
    ON procurement_cancellations(cancelled_at);

-- Migrate any existing CANCELLED rows out of procurement before tightening constraints
INSERT INTO procurement_cancellations (procurement_id, status, cancelled_reason, cancelled_at)
SELECT id,
       'CANCELLED',
       COALESCE(NULLIF(BTRIM(remarks), ''), 'Legacy cancelled procurement'),
       COALESCE(updated_at, CURRENT_TIMESTAMP)
FROM procurement
WHERE status = 'CANCELLED'
ON CONFLICT (procurement_id) DO NOTHING;

DELETE FROM procurement WHERE status = 'CANCELLED';

-- Remove supporting_evidence column
ALTER TABLE procurement DROP COLUMN IF EXISTS supporting_evidence;

-- Drop old status check constraint(s) on procurement and allow *_RESERVED, RESERVED, CONFIRMED
DO $$
DECLARE
    con_name text;
BEGIN
    FOR con_name IN
        SELECT c.conname
        FROM pg_constraint c
        JOIN pg_class t ON c.conrelid = t.oid
        WHERE t.relname = 'procurement'
          AND c.contype = 'c'
          AND pg_get_constraintdef(c.oid) ILIKE '%status%'
    LOOP
        EXECUTE format('ALTER TABLE procurement DROP CONSTRAINT %I', con_name);
    END LOOP;
END $$;

ALTER TABLE procurement ALTER COLUMN status TYPE VARCHAR(50);

ALTER TABLE procurement
    ADD CONSTRAINT chk_procurement_status
    CHECK (status = 'CONFIRMED' OR status = 'RESERVED' OR status LIKE '%\_RESERVED' ESCAPE '\');

-- Recreate partial unique index so at most one active reserved lock exists per catch across all *_RESERVED statuses
DROP INDEX IF EXISTS ux_procurement_active_reserved_catch;
CREATE UNIQUE INDEX IF NOT EXISTS ux_procurement_active_reserved_catch
    ON procurement(catch_id)
    WHERE status = 'RESERVED' OR status LIKE '%\_RESERVED' ESCAPE '\';
