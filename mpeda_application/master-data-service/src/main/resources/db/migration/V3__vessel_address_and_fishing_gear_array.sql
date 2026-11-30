ALTER TABLE vessels ADD COLUMN address VARCHAR(500);

ALTER TABLE vessels DROP COLUMN fishing_gear;
ALTER TABLE vessels ADD COLUMN fishing_gear UUID[] NOT NULL DEFAULT '{}';

CREATE INDEX IF NOT EXISTS idx_vessels_fishing_gear ON vessels USING GIN (fishing_gear);
