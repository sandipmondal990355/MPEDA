-- V12__create_logistics_table.sql
-- MPEDA Catch Service - Assign Transportation (Logistics) Table

CREATE TABLE IF NOT EXISTS logistics (
    id                  UUID                     PRIMARY KEY DEFAULT gen_random_uuid(),
    exporter_id         UUID                     NOT NULL,
    exporter_name       VARCHAR(255)             NOT NULL,
    mobile_number       VARCHAR(20)              NOT NULL,
    vehicle_id          UUID                     NOT NULL,
    registration_number VARCHAR(100)             NOT NULL,
    vehicle_details     VARCHAR(255)             NOT NULL,
    plant_id            UUID                     NOT NULL,
    plant_address       TEXT                     NOT NULL,
    lots                TEXT[]                   NOT NULL DEFAULT '{}',
    assigned_at         TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    agent_id            UUID                     NOT NULL,
    status              VARCHAR(30)              NOT NULL DEFAULT 'ASSIGNED'
                            CHECK (status IN ('ASSIGNED', 'RECEIVED', 'CANCELED')),
    remarks             TEXT,
    created_at          TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS ix_logistics_agent_id    ON logistics (agent_id);
CREATE INDEX IF NOT EXISTS ix_logistics_exporter_id ON logistics (exporter_id);
CREATE INDEX IF NOT EXISTS ix_logistics_vehicle_id  ON logistics (vehicle_id);
CREATE INDEX IF NOT EXISTS ix_logistics_plant_id    ON logistics (plant_id);
CREATE INDEX IF NOT EXISTS ix_logistics_status      ON logistics (status);
CREATE INDEX IF NOT EXISTS ix_logistics_assigned_at ON logistics (assigned_at);
