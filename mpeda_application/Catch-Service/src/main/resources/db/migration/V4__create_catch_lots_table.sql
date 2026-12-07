-- V4__create_catch_lots_table.sql
-- MPEDA Catch Service - Species-wise Catch Lots generated from Actual Weight

CREATE TABLE IF NOT EXISTS catch_lots (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    lot_no       VARCHAR(80) NOT NULL UNIQUE,
    vessel_id    UUID NOT NULL,
    vessel_data  JSONB NOT NULL DEFAULT '{}'::jsonb,
    trip_id      UUID NOT NULL,
    trip_data    JSONB NOT NULL DEFAULT '{}'::jsonb,
    species_id   UUID NOT NULL,
    quantity     NUMERIC(14, 3) NOT NULL CHECK (quantity > 0),
    unit         VARCHAR(20) NOT NULL DEFAULT 'KG',
    buyer_id     UUID NOT NULL,
    seller_id    UUID NOT NULL,
    vessel_owner VARCHAR(255),
    lot_date     TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    status       VARCHAR(30) NOT NULL DEFAULT 'CREATED'
                     CHECK (status IN ('CREATED', 'AVAILABLE', 'PARTIALLY_ALLOCATED', 'FULLY_ALLOCATED', 'CLOSED')),
    created_at   TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at   TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_catch_lots_trip_id ON catch_lots(trip_id);
CREATE INDEX IF NOT EXISTS idx_catch_lots_vessel_trip ON catch_lots(vessel_id, trip_id);
CREATE INDEX IF NOT EXISTS idx_catch_lots_species_id ON catch_lots(species_id);
CREATE INDEX IF NOT EXISTS idx_catch_lots_buyer_id ON catch_lots(buyer_id);
CREATE INDEX IF NOT EXISTS idx_catch_lots_seller_id ON catch_lots(seller_id);
