-- V3__create_procurement_table.sql
-- MPEDA Catch Service - Procurement & Weight Variance Schema

CREATE TABLE IF NOT EXISTS procurement (
    id                          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    buyer_id                    UUID NOT NULL,
    seller_id                   UUID NOT NULL,
    species_id                  UUID NOT NULL,
    vessel_id                   UUID NOT NULL,
    trip_id                     UUID NOT NULL,
    catch_id                    UUID NOT NULL REFERENCES catch_records(id),
    estimated_weight_by_captain NUMERIC(14, 3) NOT NULL CHECK (estimated_weight_by_captain > 0),
    actual_weight               NUMERIC(14, 3) NOT NULL CHECK (actual_weight > 0),
    variance                    NUMERIC(14, 3) NOT NULL,
    available_quantity          NUMERIC(14, 3) NOT NULL CHECK (available_quantity >= 0),
    remarks                     VARCHAR(500),
    comment                     TEXT,
    supporting_evidence         TEXT[] NOT NULL DEFAULT '{}',
    status                      VARCHAR(30) NOT NULL DEFAULT 'RESERVED'
                                    CHECK (status IN ('RESERVED', 'CONFIRMED', 'CANCELLED')),
    locked_at                   TIMESTAMP WITH TIME ZONE,
    locked_until                TIMESTAMP WITH TIME ZONE,
    confirmed_at                TIMESTAMP WITH TIME ZONE,
    created_at                  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at                  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_procurement_vessel_trip ON procurement(vessel_id, trip_id);
CREATE INDEX IF NOT EXISTS idx_procurement_trip_vessel_id ON procurement(trip_id, vessel_id, id);
CREATE INDEX IF NOT EXISTS idx_procurement_catch_id ON procurement(catch_id);
CREATE INDEX IF NOT EXISTS idx_procurement_buyer_id ON procurement(buyer_id);
CREATE INDEX IF NOT EXISTS idx_procurement_seller_id ON procurement(seller_id);
CREATE INDEX IF NOT EXISTS idx_procurement_species_id ON procurement(species_id);
CREATE INDEX IF NOT EXISTS idx_procurement_status_locked_until ON procurement(status, locked_until);

-- At most one active RESERVED lock per catch record at any time (cleared on CONFIRMED / CANCELLED or 30m expiry)
CREATE UNIQUE INDEX IF NOT EXISTS ux_procurement_active_reserved_catch
    ON procurement(catch_id)
    WHERE status = 'RESERVED';
