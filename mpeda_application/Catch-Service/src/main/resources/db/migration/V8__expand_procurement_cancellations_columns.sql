-- V8__expand_procurement_cancellations_columns.sql
-- Mirror procurement columns onto procurement_cancellations alongside procurement_id, cancelled_reason, and cancelled_at

ALTER TABLE procurement_cancellations
    ALTER COLUMN status TYPE VARCHAR(50);

ALTER TABLE procurement_cancellations
    ADD COLUMN IF NOT EXISTS buyer_id                    UUID,
    ADD COLUMN IF NOT EXISTS seller_id                   UUID,
    ADD COLUMN IF NOT EXISTS species_id                  UUID,
    ADD COLUMN IF NOT EXISTS vessel_id                   UUID,
    ADD COLUMN IF NOT EXISTS trip_id                     UUID,
    ADD COLUMN IF NOT EXISTS catch_id                    UUID,
    ADD COLUMN IF NOT EXISTS estimated_weight_by_captain NUMERIC(14, 3),
    ADD COLUMN IF NOT EXISTS actual_weight               NUMERIC(14, 3),
    ADD COLUMN IF NOT EXISTS variance                    NUMERIC(14, 3),
    ADD COLUMN IF NOT EXISTS available_quantity          NUMERIC(14, 3),
    ADD COLUMN IF NOT EXISTS comment                     TEXT,
    ADD COLUMN IF NOT EXISTS locked_at                   TIMESTAMP WITH TIME ZONE,
    ADD COLUMN IF NOT EXISTS locked_until                TIMESTAMP WITH TIME ZONE,
    ADD COLUMN IF NOT EXISTS confirmed_at                TIMESTAMP WITH TIME ZONE,
    ADD COLUMN IF NOT EXISTS created_at                  TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    ADD COLUMN IF NOT EXISTS updated_at                  TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP;

CREATE INDEX IF NOT EXISTS idx_procurement_cancellations_vessel_trip
    ON procurement_cancellations(vessel_id, trip_id);
CREATE INDEX IF NOT EXISTS idx_procurement_cancellations_catch_id
    ON procurement_cancellations(catch_id);
CREATE INDEX IF NOT EXISTS idx_procurement_cancellations_buyer_id
    ON procurement_cancellations(buyer_id);
CREATE INDEX IF NOT EXISTS idx_procurement_cancellations_seller_id
    ON procurement_cancellations(seller_id);
CREATE INDEX IF NOT EXISTS idx_procurement_cancellations_species_id
    ON procurement_cancellations(species_id);
