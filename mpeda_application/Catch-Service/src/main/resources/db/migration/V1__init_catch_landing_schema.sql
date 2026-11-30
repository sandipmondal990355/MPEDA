-- V1__init_catch_landing_schema.sql
-- MPEDA Seafood Traceability Catch, Landing and Lot Schema
-- trip_id, haul_id, species_id, landing_centre_id and catch_id (in landing_items and
-- lot_items) are logical references, so they have no foreign keys.

CREATE EXTENSION IF NOT EXISTS "pgcrypto";

-- 1. Catch Records Table
CREATE TABLE IF NOT EXISTS catch_records (
                                             id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    catch_no VARCHAR(60) NOT NULL UNIQUE,
    trip_id UUID NOT NULL,
    haul_id UUID,
    species_id UUID NOT NULL,
    quantity NUMERIC(14, 3) NOT NULL CHECK (quantity > 0),
    unit VARCHAR(20) NOT NULL DEFAULT 'KG',
    fishing_area_code VARCHAR(50),
    caught_at TIMESTAMP WITH TIME ZONE,
                            status VARCHAR(30) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'SUBMITTED', 'VALIDATED', 'ALLOCATED', 'CLOSED', 'REJECTED')),
    client_transaction_id VARCHAR(100) UNIQUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
                            );

CREATE INDEX IF NOT EXISTS idx_catch_records_trip_id ON catch_records(trip_id);
CREATE INDEX IF NOT EXISTS idx_catch_records_haul_id ON catch_records(haul_id);
CREATE INDEX IF NOT EXISTS idx_catch_records_species_id ON catch_records(species_id);
CREATE INDEX IF NOT EXISTS idx_catch_records_fishing_area_code ON catch_records(fishing_area_code);
CREATE INDEX IF NOT EXISTS idx_catch_records_status ON catch_records(status);

-- 2. Catch Locations Table
CREATE TABLE IF NOT EXISTS catch_locations (
                                               id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    catch_id UUID NOT NULL REFERENCES catch_records(id) ON DELETE CASCADE,
    latitude NUMERIC(10, 7) NOT NULL CHECK (latitude BETWEEN -90 AND 90),
    longitude NUMERIC(10, 7) NOT NULL CHECK (longitude BETWEEN -180 AND 180),
    captured_at TIMESTAMP WITH TIME ZONE NOT NULL
                                                            );

CREATE INDEX IF NOT EXISTS idx_catch_locations_catch_id ON catch_locations(catch_id);
CREATE INDEX IF NOT EXISTS idx_catch_locations_captured_at ON catch_locations(captured_at);

-- 3. Landings Table
CREATE TABLE IF NOT EXISTS landings (
                                        id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    trip_id UUID NOT NULL,
    landing_centre_id UUID NOT NULL,
    landed_at TIMESTAMP WITH TIME ZONE NOT NULL,
                            latitude NUMERIC(10, 7),
    longitude NUMERIC(10, 7),
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'CLOSED', 'REJECTED'))
    );

CREATE INDEX IF NOT EXISTS idx_landings_trip_id ON landings(trip_id);
CREATE INDEX IF NOT EXISTS idx_landings_landing_centre_id ON landings(landing_centre_id);
CREATE INDEX IF NOT EXISTS idx_landings_landed_at ON landings(landed_at);
CREATE INDEX IF NOT EXISTS idx_landings_status ON landings(status);

-- 4. Landing Items Table
CREATE TABLE IF NOT EXISTS landing_items (
                                             id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    landing_id UUID NOT NULL REFERENCES landings(id) ON DELETE CASCADE,
    catch_id UUID NOT NULL,
    quantity NUMERIC(14, 3) NOT NULL CHECK (quantity > 0),
    unit VARCHAR(20) NOT NULL DEFAULT 'KG'
    );

CREATE INDEX IF NOT EXISTS idx_landing_items_landing_id ON landing_items(landing_id);
CREATE INDEX IF NOT EXISTS idx_landing_items_catch_id ON landing_items(catch_id);

-- Not in the original spec: a catch appears at most once per landing.
-- The service looks landing items up by (landing_id, catch_id) for idempotent adds.
CREATE UNIQUE INDEX IF NOT EXISTS ux_landing_items_landing_id_catch_id ON landing_items(landing_id, catch_id);

-- 5. Lots Table
-- No ON DELETE CASCADE to landings: a landing that still has lots cannot be deleted.
CREATE TABLE IF NOT EXISTS lots (
                                    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    lot_no VARCHAR(80) NOT NULL UNIQUE,
    landing_id UUID NOT NULL REFERENCES landings(id),
    quantity NUMERIC(14, 3) NOT NULL CHECK (quantity > 0),
    unit VARCHAR(20) NOT NULL DEFAULT 'KG',
    status VARCHAR(30) NOT NULL DEFAULT 'CREATED' CHECK (status IN ('CREATED', 'AVAILABLE', 'PARTIALLY_ALLOCATED', 'FULLY_ALLOCATED', 'CLOSED')),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
                             );

CREATE INDEX IF NOT EXISTS idx_lots_landing_id ON lots(landing_id);
CREATE INDEX IF NOT EXISTS idx_lots_status ON lots(status);

-- 6. Lot Items Table
CREATE TABLE IF NOT EXISTS lot_items (
                                         id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    lot_id UUID NOT NULL REFERENCES lots(id) ON DELETE CASCADE,
    catch_id UUID NOT NULL,
    quantity NUMERIC(14, 3) NOT NULL CHECK (quantity > 0)
    );

CREATE INDEX IF NOT EXISTS idx_lot_items_lot_id ON lot_items(lot_id);
CREATE INDEX IF NOT EXISTS idx_lot_items_catch_id ON lot_items(catch_id);