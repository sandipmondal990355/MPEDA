-- Migration V6: Add REJECT to vessels status check constraint
ALTER TABLE vessels DROP CONSTRAINT IF EXISTS vessels_status_check;
ALTER TABLE vessels ADD CONSTRAINT vessels_status_check CHECK (status IN ('ACTIVE', 'INACTIVE', 'SUSPENDED', 'REJECT'));
