-- V1__init_master_data_schema.sql
-- MPEDA Seafood Traceability Master Data Schema

CREATE EXTENSION IF NOT EXISTS "pgcrypto";

-- 1. Species Table
CREATE TABLE IF NOT EXISTS species (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    faocode VARCHAR(20) NOT NULL UNIQUE,
    common_name VARCHAR(200) NOT NULL,
    scientific_name VARCHAR(250) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_species_common_name ON species(common_name);
CREATE INDEX IF NOT EXISTS idx_species_active ON species(active);

-- 2. Fishing Gears Table
CREATE TABLE IF NOT EXISTS fishing_gears (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    code VARCHAR(40) NOT NULL UNIQUE,
    name VARCHAR(150) NOT NULL,
    description VARCHAR(500),
    active BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE INDEX IF NOT EXISTS idx_fishing_gears_active ON fishing_gears(active);

-- 3. Harbours Table
CREATE TABLE IF NOT EXISTS harbours (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    code VARCHAR(40) NOT NULL UNIQUE,
    name VARCHAR(200) NOT NULL,
    state VARCHAR(100),
    country VARCHAR(100) NOT NULL DEFAULT 'INDIA',
    latitude NUMERIC(10, 7),
    longitude NUMERIC(10, 7),
    active BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE INDEX IF NOT EXISTS idx_harbours_name ON harbours(name);
CREATE INDEX IF NOT EXISTS idx_harbours_state ON harbours(state);
CREATE INDEX IF NOT EXISTS idx_harbours_active ON harbours(active);

-- 4. Landing Centres Table
CREATE TABLE IF NOT EXISTS landing_centres (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    harbour_id UUID NOT NULL REFERENCES harbours(id) ON DELETE CASCADE,
    code VARCHAR(40) NOT NULL UNIQUE,
    name VARCHAR(200) NOT NULL,
    latitude NUMERIC(10, 7),
    longitude NUMERIC(10, 7),
    active BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE INDEX IF NOT EXISTS idx_landing_centres_harbour_id ON landing_centres(harbour_id);
CREATE INDEX IF NOT EXISTS idx_landing_centres_name ON landing_centres(name);
CREATE INDEX IF NOT EXISTS idx_landing_centres_active ON landing_centres(active);

-- 5. Vessels Table
CREATE TABLE IF NOT EXISTS vessels (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    registration_no VARCHAR(80) NOT NULL UNIQUE,
    name VARCHAR(200) NOT NULL,
    imo_no VARCHAR(20) UNIQUE,
    owner_id UUID,
    flag_country VARCHAR(100) NOT NULL DEFAULT 'INDIA',
    license_no VARCHAR(100) UNIQUE,
    size VARCHAR(100),
    status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE', 'SUSPENDED')),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_vessels_name ON vessels(name);
CREATE INDEX IF NOT EXISTS idx_vessels_owner_id ON vessels(owner_id);
CREATE INDEX IF NOT EXISTS idx_vessels_status ON vessels(status);

-- 6. Exporters Table
CREATE TABLE IF NOT EXISTS exporters (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    code VARCHAR(50) NOT NULL UNIQUE,
    name VARCHAR(250) NOT NULL,
    license_no VARCHAR(100) UNIQUE,
    address VARCHAR(500),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE'))
);

CREATE INDEX IF NOT EXISTS idx_exporters_name ON exporters(name);
CREATE INDEX IF NOT EXISTS idx_exporters_status ON exporters(status);

-- 7. Processing Plants Table
CREATE TABLE IF NOT EXISTS processing_plants (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    code VARCHAR(50) NOT NULL UNIQUE,
    name VARCHAR(250) NOT NULL,
    license_no VARCHAR(100) UNIQUE,
    address VARCHAR(500),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE'))
);

CREATE INDEX IF NOT EXISTS idx_processing_plants_name ON processing_plants(name);
CREATE INDEX IF NOT EXISTS idx_processing_plants_status ON processing_plants(status);

-- 8. Vehicles Table
CREATE TABLE IF NOT EXISTS vehicles (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    registration_no VARCHAR(30) NOT NULL UNIQUE,
    vehicle_type VARCHAR(50) NOT NULL,
    owner_name VARCHAR(200) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE'))
);

CREATE INDEX IF NOT EXISTS idx_vehicles_type ON vehicles(vehicle_type);
CREATE INDEX IF NOT EXISTS idx_vehicles_status ON vehicles(status);

-- 9. Reference Values Table
CREATE TABLE IF NOT EXISTS reference_values (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    type VARCHAR(80) NOT NULL,
    code VARCHAR(80) NOT NULL,
    label VARCHAR(200) NOT NULL,
    sort_order INTEGER NOT NULL DEFAULT 0,
    active BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE INDEX IF NOT EXISTS idx_reference_values_type ON reference_values(type);
CREATE INDEX IF NOT EXISTS idx_reference_values_code ON reference_values(code);
CREATE INDEX IF NOT EXISTS idx_reference_values_active ON reference_values(active);

ALTER TABLE vessels ADD COLUMN call_sign    VARCHAR(50);
ALTER TABLE vessels ADD COLUMN fishing_gear VARCHAR(150);
ALTER TABLE vessels ADD COLUMN home_port    VARCHAR(150);

ALTER TABLE vessels ALTER COLUMN owner_id   SET NOT NULL;
ALTER TABLE vessels ALTER COLUMN license_no SET NOT NULL;
