-- Reporting & Audit service schema (gen_random_uuid() is built in since PostgreSQL 13)

CREATE TABLE audit_events (
    id             UUID                     NOT NULL DEFAULT gen_random_uuid(),
    event_time     TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    actor_user_id  UUID,
    actor_type     VARCHAR(40)              NOT NULL,
    action         VARCHAR(80)              NOT NULL,
    entity_type    VARCHAR(60)              NOT NULL,
    entity_id      UUID                     NOT NULL,
    before_data    JSONB,
    after_data     JSONB,
    correlation_id VARCHAR(100),
    ip_address     INET,
    CONSTRAINT pk_audit_events PRIMARY KEY (id)
);
CREATE INDEX ix_audit_events_event_time     ON audit_events (event_time);
CREATE INDEX ix_audit_events_actor_user_id  ON audit_events (actor_user_id);
CREATE INDEX ix_audit_events_action         ON audit_events (action);
CREATE INDEX ix_audit_events_entity_type    ON audit_events (entity_type);
CREATE INDEX ix_audit_events_entity_id      ON audit_events (entity_id);
CREATE INDEX ix_audit_events_correlation_id ON audit_events (correlation_id);
CREATE INDEX ix_audit_events_entity_time    ON audit_events (entity_type, entity_id, event_time);
-- Backs the idempotent "record audit event" API: the same correlation id + action + entity is stored once.
CREATE UNIQUE INDEX ux_audit_events_idempotency
    ON audit_events (correlation_id, action, entity_type, entity_id) WHERE correlation_id IS NOT NULL;

CREATE TABLE traceability_snapshots (
    id            UUID                     NOT NULL DEFAULT gen_random_uuid(),
    lot_id        UUID                     NOT NULL,
    snapshot_at   TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    snapshot_json JSONB                    NOT NULL,
    checksum      CHAR(64)                 NOT NULL,
    CONSTRAINT pk_traceability_snapshots PRIMARY KEY (id)
);
CREATE INDEX ix_traceability_snapshots_lot_id      ON traceability_snapshots (lot_id);
CREATE INDEX ix_traceability_snapshots_snapshot_at ON traceability_snapshots (snapshot_at);

CREATE TABLE report_definitions (
    id               UUID         NOT NULL DEFAULT gen_random_uuid(),
    report_code      VARCHAR(80)  NOT NULL,
    name             VARCHAR(200) NOT NULL,
    query_definition TEXT         NOT NULL,
    active           BOOLEAN      NOT NULL DEFAULT TRUE,
    CONSTRAINT pk_report_definitions PRIMARY KEY (id),
    CONSTRAINT ux_report_definitions_code UNIQUE (report_code)
);
CREATE INDEX ix_report_definitions_active ON report_definitions (active);

CREATE TABLE report_runs (
    id                   UUID                     NOT NULL DEFAULT gen_random_uuid(),
    report_definition_id UUID                     NOT NULL,
    requested_by         UUID                     NOT NULL,
    parameters_json      JSONB,
    status               VARCHAR(20)              NOT NULL DEFAULT 'QUEUED',
    file_uri             VARCHAR(1000),
    started_at           TIMESTAMP WITH TIME ZONE,
    completed_at         TIMESTAMP WITH TIME ZONE,
    CONSTRAINT pk_report_runs PRIMARY KEY (id),
    CONSTRAINT fk_report_runs_definition FOREIGN KEY (report_definition_id) REFERENCES report_definitions (id),
    CONSTRAINT ck_report_runs_status CHECK (status IN ('QUEUED','RUNNING','COMPLETED','FAILED'))
);
CREATE INDEX ix_report_runs_definition_id ON report_runs (report_definition_id);
CREATE INDEX ix_report_runs_requested_by  ON report_runs (requested_by);
CREATE INDEX ix_report_runs_status        ON report_runs (status);

CREATE TABLE dashboard_snapshots (
    id            UUID                     NOT NULL DEFAULT gen_random_uuid(),
    snapshot_date DATE                     NOT NULL DEFAULT CURRENT_DATE,
    metrics_json  JSONB                    NOT NULL,
    created_at    TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_dashboard_snapshots PRIMARY KEY (id),
    CONSTRAINT ux_dashboard_snapshots_date UNIQUE (snapshot_date)
);
