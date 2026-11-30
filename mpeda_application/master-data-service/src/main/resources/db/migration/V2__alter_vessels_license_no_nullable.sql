-- Migration V2: Make license_no optional (nullable) on vessels table
ALTER TABLE vessels ALTER COLUMN license_no DROP NOT NULL;
