-- Migration V7: change vessels.home_port from VARCHAR to UUID
-- Existing free-text values cannot be cast to UUID, so clear them first
UPDATE vessels SET home_port = NULL;
ALTER TABLE vessels ALTER COLUMN home_port TYPE UUID USING home_port::uuid;
