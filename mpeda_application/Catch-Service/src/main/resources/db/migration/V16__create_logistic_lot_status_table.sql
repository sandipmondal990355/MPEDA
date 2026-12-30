-- V16__create_logistic_lot_status_table.sql
-- Stores per-lot acceptance/approval status against a logistics assignment

CREATE TABLE IF NOT EXISTS logistic_lot_status (
    id                UUID                     PRIMARY KEY DEFAULT gen_random_uuid(),
    logistic_id       UUID                     NOT NULL REFERENCES logistics (id) ON DELETE CASCADE,
    exporter_id       UUID                     NOT NULL,
    agent_id          UUID                     NOT NULL,
    lot_id            VARCHAR(100)             NOT NULL,
    accepted_quantity NUMERIC(12, 3),
    accepted_at       TIMESTAMP WITH TIME ZONE,
    approved_at       TIMESTAMP WITH TIME ZONE,
    status            VARCHAR(30)              NOT NULL
                          CHECK (status IN ('IN_TRANSIT', 'EXPORTER_ACCEPTED', 'AGENT_ACCEPTED')),
    created_at        TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_logistic_lot_status_logistic_lot UNIQUE (logistic_id, lot_id)
);

CREATE INDEX IF NOT EXISTS ix_logistic_lot_status_logistic_id ON logistic_lot_status (logistic_id);
CREATE INDEX IF NOT EXISTS ix_logistic_lot_status_exporter_id ON logistic_lot_status (exporter_id);
CREATE INDEX IF NOT EXISTS ix_logistic_lot_status_agent_id    ON logistic_lot_status (agent_id);
CREATE INDEX IF NOT EXISTS ix_logistic_lot_status_status      ON logistic_lot_status (status);
