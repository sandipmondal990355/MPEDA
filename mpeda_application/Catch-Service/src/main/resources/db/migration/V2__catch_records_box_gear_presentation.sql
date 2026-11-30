ALTER TABLE catch_records ADD COLUMN IF NOT EXISTS total_box            INTEGER;
ALTER TABLE catch_records ADD COLUMN IF NOT EXISTS estimated_box_weight NUMERIC(14,3);
ALTER TABLE catch_records ADD COLUMN IF NOT EXISTS presentation         VARCHAR(100);
ALTER TABLE catch_records ADD COLUMN IF NOT EXISTS catch_date           DATE;
ALTER TABLE catch_records ADD COLUMN IF NOT EXISTS fishing_gear         UUID[] NOT NULL DEFAULT '{}';

CREATE INDEX IF NOT EXISTS ix_catch_records_catch_date   ON catch_records(catch_date);
CREATE INDEX IF NOT EXISTS ix_catch_records_fishing_gear ON catch_records USING GIN (fishing_gear);