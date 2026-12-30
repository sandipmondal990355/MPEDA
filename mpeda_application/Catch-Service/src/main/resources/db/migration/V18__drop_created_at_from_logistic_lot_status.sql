-- V18__drop_created_at_from_logistic_lot_status.sql
-- Keep accepted_at and drop redundant created_at from logistic_lot_status

ALTER TABLE logistic_lot_status
    DROP COLUMN IF EXISTS created_at;
