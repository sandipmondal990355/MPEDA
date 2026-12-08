-- V6__procurement_reasons_and_confirmed_roles.sql
-- 1. Rename procurement.remarks (VARCHAR) to procurement.reasons (TEXT[])
-- 2. Add reasons (TEXT[]) column to procurement_cancellations
-- 3. Allow role-prefixed *_CONFIRMED statuses (e.g., AGENT_CONFIRMED) in procurement.status check constraint

ALTER TABLE procurement ADD COLUMN IF NOT EXISTS reasons TEXT[] NOT NULL DEFAULT '{}';

DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM information_schema.columns
        WHERE table_schema = current_schema()
          AND table_name = 'procurement'
          AND column_name = 'remarks'
    ) THEN
        UPDATE procurement
        SET reasons = ARRAY[BTRIM(remarks)]
        WHERE remarks IS NOT NULL
          AND BTRIM(remarks) <> ''
          AND reasons = '{}';

        ALTER TABLE procurement DROP COLUMN remarks;
    END IF;
END $$;

ALTER TABLE procurement_cancellations
    ADD COLUMN IF NOT EXISTS reasons TEXT[] NOT NULL DEFAULT '{}';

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

ALTER TABLE procurement
    ADD CONSTRAINT chk_procurement_status
    CHECK (
        status = 'CONFIRMED'
        OR status LIKE '%\_CONFIRMED' ESCAPE '\'
        OR status = 'RESERVED'
        OR status LIKE '%\_RESERVED' ESCAPE '\'
    );
