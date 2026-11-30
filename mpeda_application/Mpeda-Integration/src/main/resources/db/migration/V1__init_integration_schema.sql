-- V1__init_integration_schema.sql
-- MPEDA Seafood Traceability Integration and Submission Schema
-- submissions.entity_id is a logical reference to the source entity, so it has no foreign key.

CREATE EXTENSION IF NOT EXISTS "pgcrypto";

-- 1. Submissions Table
CREATE TABLE IF NOT EXISTS submissions (
                                           id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    submission_no VARCHAR(80) NOT NULL UNIQUE,
    entity_type VARCHAR(60) NOT NULL,
    entity_id UUID NOT NULL,
    idempotency_key VARCHAR(120) NOT NULL UNIQUE,
    status VARCHAR(30) NOT NULL DEFAULT 'CREATED' CHECK (status IN ('CREATED', 'QUEUED', 'SUBMITTED', 'ACKNOWLEDGED', 'REJECTED', 'RETRYING', 'FAILED')),
    external_reference VARCHAR(150) UNIQUE,
    last_error_code VARCHAR(100),
    last_error_message VARCHAR(1000),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
                             );

CREATE INDEX IF NOT EXISTS idx_submissions_entity_type ON submissions(entity_type);
CREATE INDEX IF NOT EXISTS idx_submissions_entity_id ON submissions(entity_id);
CREATE INDEX IF NOT EXISTS idx_submissions_status ON submissions(status);

-- 2. Submission Payloads Table
CREATE TABLE IF NOT EXISTS submission_payloads (
                                                   id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    submission_id UUID NOT NULL REFERENCES submissions(id) ON DELETE CASCADE,
    payload_version INTEGER NOT NULL DEFAULT 1,
    format VARCHAR(20) NOT NULL DEFAULT 'JSON' CHECK (format IN ('JSON', 'XML', 'CSV')),
    payload_uri VARCHAR(1000) NOT NULL,
    sha256 CHAR(64) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
                                                               );

CREATE INDEX IF NOT EXISTS idx_submission_payloads_submission_id ON submission_payloads(submission_id);

-- 3. Submission Attempts Table
CREATE TABLE IF NOT EXISTS submission_attempts (
                                                   id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    submission_id UUID NOT NULL REFERENCES submissions(id) ON DELETE CASCADE,
    attempt_no INTEGER NOT NULL CHECK (attempt_no > 0),
    started_at TIMESTAMP WITH TIME ZONE NOT NULL,
    completed_at TIMESTAMP WITH TIME ZONE,
                                                               http_status INTEGER,
                                                               response_code VARCHAR(100),
    response_message VARCHAR(1000),
    success BOOLEAN NOT NULL DEFAULT FALSE
    );

CREATE INDEX IF NOT EXISTS idx_submission_attempts_submission_id ON submission_attempts(submission_id);
CREATE INDEX IF NOT EXISTS idx_submission_attempts_started_at ON submission_attempts(started_at);
CREATE INDEX IF NOT EXISTS idx_submission_attempts_success ON submission_attempts(success);

-- 4. Integration Endpoints Table
CREATE TABLE IF NOT EXISTS integration_endpoints (
                                                     id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    endpoint_code VARCHAR(80) NOT NULL UNIQUE,
    base_url VARCHAR(1000) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    timeout_ms INTEGER NOT NULL DEFAULT 30000 CHECK (timeout_ms > 0),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
                             );

CREATE INDEX IF NOT EXISTS idx_integration_endpoints_active ON integration_endpoints(active);

-- 5. External Status History Table
CREATE TABLE IF NOT EXISTS external_status_history (
                                                       id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    submission_id UUID NOT NULL REFERENCES submissions(id) ON DELETE CASCADE,
    external_status VARCHAR(80) NOT NULL,
    message VARCHAR(1000),
    received_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
                                                               );

CREATE INDEX IF NOT EXISTS idx_external_status_history_submission_id ON external_status_history(submission_id);
CREATE INDEX IF NOT EXISTS idx_external_status_history_external_status ON external_status_history(external_status);
CREATE INDEX IF NOT EXISTS idx_external_status_history_received_at ON external_status_history(received_at);

-- 6. Integration Reconciliation Table
CREATE TABLE IF NOT EXISTS integration_reconciliation (
                                                          id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    run_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    date_from TIMESTAMP WITH TIME ZONE NOT NULL,
    date_to TIMESTAMP WITH TIME ZONE NOT NULL,
                          records_checked INTEGER NOT NULL DEFAULT 0 CHECK (records_checked >= 0),
    mismatches INTEGER NOT NULL DEFAULT 0 CHECK (mismatches >= 0),
    details_json JSONB
    );

CREATE INDEX IF NOT EXISTS idx_integration_reconciliation_run_at ON integration_reconciliation(run_at);