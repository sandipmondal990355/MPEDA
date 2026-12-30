-- V17__unique_lot_id_in_logistic_lot_status.sql
-- Enforce global uniqueness of lot_id across the entire logistic_lot_status table

ALTER TABLE logistic_lot_status
    DROP CONSTRAINT IF EXISTS uq_logistic_lot_status_logistic_lot;

ALTER TABLE logistic_lot_status
    ADD CONSTRAINT uq_logistic_lot_status_lot_id UNIQUE (lot_id);
