-- Migration V3: Haul master (fishing haul records)
CREATE TABLE IF NOT EXISTS hauls (
    id         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name       VARCHAR(150) NOT NULL,
    trip_id    UUID,
    haul_no    VARCHAR(50) NOT NULL,
    gear_id    UUID REFERENCES fishing_gears(id),
    started_at TIMESTAMP WITH TIME ZONE,
    ended_at   TIMESTAMP WITH TIME ZONE,
    area_code  VARCHAR(50),
    status     VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    CONSTRAINT chk_hauls_status CHECK (status IN ('OPEN', 'CLOSED'))
);

CREATE INDEX IF NOT EXISTS idx_hauls_trip_id   ON hauls(trip_id);
CREATE INDEX IF NOT EXISTS idx_hauls_gear_id   ON hauls(gear_id);
CREATE INDEX IF NOT EXISTS idx_hauls_area_code ON hauls(area_code);
CREATE INDEX IF NOT EXISTS idx_hauls_status    ON hauls(status);
