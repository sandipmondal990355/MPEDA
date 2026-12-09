-- V10__add_pending_approval_status.sql
-- Allow PENDING_APPROVAL and role-prefixed *_PENDING_APPROVAL statuses in procurement.status check constraint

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
        OR status = 'PENDING_APPROVAL'
        OR status LIKE '%\_PENDING\_APPROVAL' ESCAPE '\'
    );
