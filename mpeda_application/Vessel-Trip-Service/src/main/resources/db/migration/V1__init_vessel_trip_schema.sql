-- -- V1__init_vessel_trip_schema.sql
-- -- MPEDA Seafood Traceability Vessel-Trip Schema
-- -- vessel_id, owner_id, master_user_id, departure_port_id, gear_id and actor_user_id
-- -- are logical references to other services, so they have no foreign keys.
--
-- CREATE EXTENSION IF NOT EXISTS "pgcrypto";
--
-- -- 1. Vessel Profiles Table
-- CREATE TABLE IF NOT EXISTS vessel_profiles (
--                                                id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
--     vessel_id UUID NOT NULL UNIQUE,
--     owner_id UUID,
--     master_user_id UUID,
--     license_no VARCHAR(100),
--     snapshot_json JSONB NOT NULL DEFAULT '{}'::jsonb,
--     created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
--                              );
--
-- CREATE INDEX IF NOT EXISTS idx_vessel_profiles_owner_id ON vessel_profiles(owner_id);
-- CREATE INDEX IF NOT EXISTS idx_vessel_profiles_master_user_id ON vessel_profiles(master_user_id);
--
-- -- 2. Trips Table
-- CREATE TABLE IF NOT EXISTS trips (
--                                      id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
--     trip_no VARCHAR(60) NOT NULL UNIQUE,
--     vessel_id UUID NOT NULL,
--     master_user_id UUID,
--     departure_port_id UUID,
--     departure_at TIMESTAMP WITH TIME ZONE,
--     arrival_at TIMESTAMP WITH TIME ZONE,
--                              status VARCHAR(30) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'ACTIVE', 'ARRIVED', 'CLOSED', 'CANCELLED')),
--     fishing_area_code VARCHAR(50),
--     created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
--     updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
--                              );
--
-- CREATE INDEX IF NOT EXISTS idx_trips_vessel_id ON trips(vessel_id);
-- CREATE INDEX IF NOT EXISTS idx_trips_master_user_id ON trips(master_user_id);
-- CREATE INDEX IF NOT EXISTS idx_trips_departure_at ON trips(departure_at);
-- CREATE INDEX IF NOT EXISTS idx_trips_arrival_at ON trips(arrival_at);
-- CREATE INDEX IF NOT EXISTS idx_trips_status ON trips(status);
-- CREATE INDEX IF NOT EXISTS idx_trips_fishing_area_code ON trips(fishing_area_code);
--
-- -- 3. Hauls Table
-- CREATE TABLE IF NOT EXISTS hauls (
--                                      id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
--     trip_id UUID NOT NULL REFERENCES trips(id) ON DELETE CASCADE,
--     haul_no VARCHAR(50) NOT NULL,
--     gear_id UUID,
--     started_at TIMESTAMP WITH TIME ZONE,
--     ended_at TIMESTAMP WITH TIME ZONE,
--                                                    area_code VARCHAR(50),
--     status VARCHAR(20) NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'CLOSED'))
--     );
--
-- CREATE INDEX IF NOT EXISTS idx_hauls_trip_id ON hauls(trip_id);
-- CREATE INDEX IF NOT EXISTS idx_hauls_gear_id ON hauls(gear_id);
-- CREATE INDEX IF NOT EXISTS idx_hauls_area_code ON hauls(area_code);
-- CREATE INDEX IF NOT EXISTS idx_hauls_status ON hauls(status);
--
-- -- Not in the original spec: a haul number is unique within a trip.
-- -- The service looks hauls up by (trip_id, haul_no) for idempotent haul creation.
-- CREATE UNIQUE INDEX IF NOT EXISTS ux_hauls_trip_id_haul_no ON hauls(trip_id, haul_no);
--
-- -- 4. Haul Locations Table
-- CREATE TABLE IF NOT EXISTS haul_locations (
--                                               id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
--     haul_id UUID NOT NULL REFERENCES hauls(id) ON DELETE CASCADE,
--     latitude NUMERIC(10, 7) NOT NULL CHECK (latitude BETWEEN -90 AND 90),
--     longitude NUMERIC(10, 7) NOT NULL CHECK (longitude BETWEEN -180 AND 180),
--     captured_at TIMESTAMP WITH TIME ZONE NOT NULL,
--                                                    accuracy_meters NUMERIC(8, 2)
--     );
--
-- CREATE INDEX IF NOT EXISTS idx_haul_locations_haul_id ON haul_locations(haul_id);
-- CREATE INDEX IF NOT EXISTS idx_haul_locations_captured_at ON haul_locations(captured_at);
--
-- -- 5. Trip Events Table
-- CREATE TABLE IF NOT EXISTS trip_events (
--                                            id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
--     trip_id UUID NOT NULL REFERENCES trips(id) ON DELETE CASCADE,
--     event_type VARCHAR(50) NOT NULL,
--     event_at TIMESTAMP WITH TIME ZONE NOT NULL,
--                                                    actor_user_id UUID,
--                                                    payload_json JSONB,
--                                                    client_transaction_id VARCHAR(100) UNIQUE
--     );
--
-- CREATE INDEX IF NOT EXISTS idx_trip_events_trip_id ON trip_events(trip_id);
-- CREATE INDEX IF NOT EXISTS idx_trip_events_event_type ON trip_events(event_type);
-- CREATE INDEX IF NOT EXISTS idx_trip_events_event_at ON trip_events(event_at);
-- CREATE INDEX IF NOT EXISTS idx_trip_events_actor_user_id ON trip_events(actor_user_id);
--
-- DO $$
-- BEGIN
--     IF EXISTS (SELECT 1 FROM trips WHERE status = 'DRAFT') THEN
--         RAISE EXCEPTION 'trips still contains DRAFT rows; start or cancel them before applying V2__trip_start_arrival';
-- END IF;
-- END $$;
--
-- -- 1. New columns (nullable, so existing trips stay valid)
-- ALTER TABLE trips ADD COLUMN IF NOT EXISTS expected_return_at TIMESTAMP WITH TIME ZONE;
-- ALTER TABLE trips ADD COLUMN IF NOT EXISTS departure_time TIME;
-- ALTER TABLE trips ADD COLUMN IF NOT EXISTS crew_member_size INTEGER;
--
-- ALTER TABLE trips DROP CONSTRAINT IF EXISTS chk_trips_crew_member_size;
-- ALTER TABLE trips ADD CONSTRAINT chk_trips_crew_member_size
--     CHECK (crew_member_size IS NULL OR crew_member_size > 0);
--
-- ALTER TABLE trips DROP CONSTRAINT IF EXISTS chk_trips_expected_return_after_departure;
-- ALTER TABLE trips ADD CONSTRAINT chk_trips_expected_return_after_departure
--     CHECK (expected_return_at IS NULL OR departure_at IS NULL OR expected_return_at >= departure_at);
--
-- CREATE INDEX IF NOT EXISTS idx_trips_expected_return_at ON trips(expected_return_at);
--
-- -- 2. Remove DRAFT from the status check and default new rows to ACTIVE
-- ALTER TABLE trips DROP CONSTRAINT IF EXISTS trips_status_check;
-- ALTER TABLE trips ADD CONSTRAINT trips_status_check
--     CHECK (status IN ('ACTIVE', 'ARRIVED', 'CLOSED', 'CANCELLED'));
-- ALTER TABLE trips ALTER COLUMN status SET DEFAULT 'ACTIVE';
--
-- -- 3. A vessel can have only one ACTIVE trip. This also closes the race between two
-- --    concurrent start requests that the service-level check cannot.
-- CREATE UNIQUE INDEX IF NOT EXISTS ux_trips_vessel_id_active ON trips(vessel_id) WHERE status = 'ACTIVE';


-------------------------------------
--
-- -- V1__init_vessel_trip_schema.sql
-- -- MPEDA Seafood Traceability Vessel-Trip Schema
-- -- vessel_id, owner_id, master_user_id, departure_port_id, gear_id and actor_user_id
-- -- are logical references to other services, so they have no foreign keys.
--
-- CREATE EXTENSION IF NOT EXISTS "pgcrypto";
--
-- -- 1. Vessel Profiles Table
-- CREATE TABLE IF NOT EXISTS vessel_profiles (
--                                                id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
--     vessel_id UUID NOT NULL UNIQUE,
--     owner_id UUID,
--     master_user_id UUID,
--     license_no VARCHAR(100),
--     snapshot_json JSONB NOT NULL DEFAULT '{}'::jsonb,
--     created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
--                              );
--
-- CREATE INDEX IF NOT EXISTS idx_vessel_profiles_owner_id ON vessel_profiles(owner_id);
-- CREATE INDEX IF NOT EXISTS idx_vessel_profiles_master_user_id ON vessel_profiles(master_user_id);
--
-- -- 2. Trips Table
-- -- A trip is created by the start-trip API (status ACTIVE) and finished by the arrival API (ARRIVED).
-- CREATE TABLE IF NOT EXISTS trips (
--                                      id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
--     trip_no VARCHAR(60) NOT NULL UNIQUE,
--     vessel_id UUID NOT NULL,
--     master_user_id UUID,
--     departure_port_id UUID,
--     departure_at TIMESTAMP WITH TIME ZONE,
--     departure_time TIME,
--     expected_return_at TIMESTAMP WITH TIME ZONE,
--     arrival_at TIMESTAMP WITH TIME ZONE,
--                              crew_member_size INTEGER CHECK (crew_member_size IS NULL OR crew_member_size > 0),
--     status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'ARRIVED', 'CLOSED', 'CANCELLED')),
--     fishing_area_code VARCHAR(50),
--     created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
--     updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
--                              CONSTRAINT chk_trips_expected_return_after_departure
--                              CHECK (expected_return_at IS NULL OR departure_at IS NULL OR expected_return_at >= departure_at)
--     );
--
-- CREATE INDEX IF NOT EXISTS idx_trips_vessel_id ON trips(vessel_id);
-- CREATE INDEX IF NOT EXISTS idx_trips_master_user_id ON trips(master_user_id);
-- CREATE INDEX IF NOT EXISTS idx_trips_departure_at ON trips(departure_at);
-- CREATE INDEX IF NOT EXISTS idx_trips_expected_return_at ON trips(expected_return_at);
-- CREATE INDEX IF NOT EXISTS idx_trips_arrival_at ON trips(arrival_at);
-- CREATE INDEX IF NOT EXISTS idx_trips_status ON trips(status);
-- CREATE INDEX IF NOT EXISTS idx_trips_fishing_area_code ON trips(fishing_area_code);
--
-- -- Not in the original spec: a vessel can have only one ACTIVE trip at a time.
-- CREATE UNIQUE INDEX IF NOT EXISTS ux_trips_vessel_id_active ON trips(vessel_id) WHERE status = 'ACTIVE';
--
-- -- 3. Hauls Table
-- CREATE TABLE IF NOT EXISTS hauls (
--                                      id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
--     trip_id UUID NOT NULL REFERENCES trips(id) ON DELETE CASCADE,
--     haul_no VARCHAR(50) NOT NULL,
--     gear_id UUID,
--     started_at TIMESTAMP WITH TIME ZONE,
--     ended_at TIMESTAMP WITH TIME ZONE,
--                                                    area_code VARCHAR(50),
--     status VARCHAR(20) NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'CLOSED'))
--     );
--
-- CREATE INDEX IF NOT EXISTS idx_hauls_trip_id ON hauls(trip_id);
-- CREATE INDEX IF NOT EXISTS idx_hauls_gear_id ON hauls(gear_id);
-- CREATE INDEX IF NOT EXISTS idx_hauls_area_code ON hauls(area_code);
-- CREATE INDEX IF NOT EXISTS idx_hauls_status ON hauls(status);
--
-- -- Not in the original spec: a haul number is unique within a trip.
-- -- The service looks hauls up by (trip_id, haul_no) for idempotent haul creation.
-- CREATE UNIQUE INDEX IF NOT EXISTS ux_hauls_trip_id_haul_no ON hauls(trip_id, haul_no);
--
-- -- 4. Haul Locations Table
-- CREATE TABLE IF NOT EXISTS haul_locations (
--                                               id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
--     haul_id UUID NOT NULL REFERENCES hauls(id) ON DELETE CASCADE,
--     latitude NUMERIC(10, 7) NOT NULL CHECK (latitude BETWEEN -90 AND 90),
--     longitude NUMERIC(10, 7) NOT NULL CHECK (longitude BETWEEN -180 AND 180),
--     captured_at TIMESTAMP WITH TIME ZONE NOT NULL,
--                                                    accuracy_meters NUMERIC(8, 2)
--     );
--
-- CREATE INDEX IF NOT EXISTS idx_haul_locations_haul_id ON haul_locations(haul_id);
-- CREATE INDEX IF NOT EXISTS idx_haul_locations_captured_at ON haul_locations(captured_at);
--
-- -- 5. Trip Events Table
-- CREATE TABLE IF NOT EXISTS trip_events (
--                                            id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
--     trip_id UUID NOT NULL REFERENCES trips(id) ON DELETE CASCADE,
--     event_type VARCHAR(50) NOT NULL,
--     event_at TIMESTAMP WITH TIME ZONE NOT NULL,
--                                                    actor_user_id UUID,
--                                                    payload_json JSONB,
--                                                    client_transaction_id VARCHAR(100) UNIQUE
--     );
--
-- CREATE INDEX IF NOT EXISTS idx_trip_events_trip_id ON trip_events(trip_id);
-- CREATE INDEX IF NOT EXISTS idx_trip_events_event_type ON trip_events(event_type);
-- CREATE INDEX IF NOT EXISTS idx_trip_events_event_at ON trip_events(event_at);
-- CREATE INDEX IF NOT EXISTS idx_trip_events_actor_user_id ON trip_events(actor_user_id);


-- V1__init_vessel_trip_schema.sql
-- MPEDA Seafood Traceability Vessel-Trip Schema
-- vessel_id, owner_id, master_user_id, departure_port_id, gear_id and actor_user_id
-- are logical references to other services, so they have no foreign keys.

CREATE EXTENSION IF NOT EXISTS "pgcrypto";

-- 1. Vessel Profiles Table
CREATE TABLE IF NOT EXISTS vessel_profiles (
                                               id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    vessel_id UUID NOT NULL UNIQUE,
    owner_id UUID,
    master_user_id UUID,
    license_no VARCHAR(100),
    snapshot_json JSONB NOT NULL DEFAULT '{}'::jsonb,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
                             );

CREATE INDEX IF NOT EXISTS idx_vessel_profiles_owner_id ON vessel_profiles(owner_id);
CREATE INDEX IF NOT EXISTS idx_vessel_profiles_master_user_id ON vessel_profiles(master_user_id);

-- 2. Trips Table
-- A trip is created by the start-trip API (status ACTIVE) and finished by the arrival API (ARRIVED).
CREATE TABLE IF NOT EXISTS trips (
                                     id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    trip_no VARCHAR(60) NOT NULL UNIQUE,
    vessel_id UUID NOT NULL,
    master_user_id UUID,
    departure_port_id UUID,
    departure_at TIMESTAMP WITH TIME ZONE,
    departure_time TIME,
    expected_return_at TIMESTAMP WITH TIME ZONE,
    arrival_at TIMESTAMP WITH TIME ZONE,
                             crew_member_size INTEGER CHECK (crew_member_size IS NULL OR crew_member_size > 0),
    status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'ARRIVED', 'CLOSED', 'CANCELLED')),
    fishing_area_code VARCHAR(50),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
                             CONSTRAINT chk_trips_expected_return_after_departure
                             CHECK (expected_return_at IS NULL OR departure_at IS NULL OR expected_return_at >= departure_at)
    );

CREATE INDEX IF NOT EXISTS idx_trips_vessel_id ON trips(vessel_id);
CREATE INDEX IF NOT EXISTS idx_trips_master_user_id ON trips(master_user_id);
CREATE INDEX IF NOT EXISTS idx_trips_departure_at ON trips(departure_at);
CREATE INDEX IF NOT EXISTS idx_trips_expected_return_at ON trips(expected_return_at);
CREATE INDEX IF NOT EXISTS idx_trips_arrival_at ON trips(arrival_at);
CREATE INDEX IF NOT EXISTS idx_trips_status ON trips(status);
CREATE INDEX IF NOT EXISTS idx_trips_fishing_area_code ON trips(fishing_area_code);

-- Not in the original spec: a vessel can have only one ACTIVE trip at a time.
CREATE UNIQUE INDEX IF NOT EXISTS ux_trips_vessel_id_active ON trips(vessel_id) WHERE status = 'ACTIVE';

-- 3. Hauls Table
CREATE TABLE IF NOT EXISTS hauls (
                                     id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    trip_id UUID NOT NULL REFERENCES trips(id) ON DELETE CASCADE,
    haul_no VARCHAR(50) NOT NULL,
    gear_id UUID,
    started_at TIMESTAMP WITH TIME ZONE,
    ended_at TIMESTAMP WITH TIME ZONE,
                                                   area_code VARCHAR(50),
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'CLOSED'))
    );

CREATE INDEX IF NOT EXISTS idx_hauls_trip_id ON hauls(trip_id);
CREATE INDEX IF NOT EXISTS idx_hauls_gear_id ON hauls(gear_id);
CREATE INDEX IF NOT EXISTS idx_hauls_area_code ON hauls(area_code);
CREATE INDEX IF NOT EXISTS idx_hauls_status ON hauls(status);

-- Not in the original spec: a haul number is unique within a trip.
-- The service looks hauls up by (trip_id, haul_no) for idempotent haul creation.
CREATE UNIQUE INDEX IF NOT EXISTS ux_hauls_trip_id_haul_no ON hauls(trip_id, haul_no);

-- 4. Haul Locations Table
CREATE TABLE IF NOT EXISTS haul_locations (
                                              id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    haul_id UUID NOT NULL REFERENCES hauls(id) ON DELETE CASCADE,
    latitude NUMERIC(10, 7) NOT NULL CHECK (latitude BETWEEN -90 AND 90),
    longitude NUMERIC(10, 7) NOT NULL CHECK (longitude BETWEEN -180 AND 180),
    captured_at TIMESTAMP WITH TIME ZONE NOT NULL,
                                                   accuracy_meters NUMERIC(8, 2)
    );

CREATE INDEX IF NOT EXISTS idx_haul_locations_haul_id ON haul_locations(haul_id);
CREATE INDEX IF NOT EXISTS idx_haul_locations_captured_at ON haul_locations(captured_at);

-- 5. Trip Events Table
CREATE TABLE IF NOT EXISTS trip_events (
                                           id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    trip_id UUID NOT NULL REFERENCES trips(id) ON DELETE CASCADE,
    event_type VARCHAR(50) NOT NULL,
    event_at TIMESTAMP WITH TIME ZONE NOT NULL,
                                                   actor_user_id UUID,
                                                   payload_json JSONB,
                                                   client_transaction_id VARCHAR(100) UNIQUE
    );

CREATE INDEX IF NOT EXISTS idx_trip_events_trip_id ON trip_events(trip_id);
CREATE INDEX IF NOT EXISTS idx_trip_events_event_type ON trip_events(event_type);
CREATE INDEX IF NOT EXISTS idx_trip_events_event_at ON trip_events(event_at);
CREATE INDEX IF NOT EXISTS idx_trip_events_actor_user_id ON trip_events(actor_user_id);