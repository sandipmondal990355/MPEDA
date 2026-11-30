CREATE TABLE IF NOT EXISTS documents (
    id UUID PRIMARY KEY,
    original_file_name VARCHAR(255) NOT NULL,
    s3_bucket VARCHAR(100) NOT NULL,
    object_key VARCHAR(500) NOT NULL,
    content_type VARCHAR(100) NOT NULL,
    file_size BIGINT NOT NULL,
    file_checksum VARCHAR(100),
    resource_type VARCHAR(50) NOT NULL,
    resource_id VARCHAR(100) NOT NULL,
    document_category VARCHAR(100) NOT NULL,
    document_number VARCHAR(500),
    current_version INTEGER NOT NULL DEFAULT 1,
    uploaded_by VARCHAR(100),
    status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITHOUT TIME ZONE
);

CREATE INDEX IF NOT EXISTS idx_documents_resource ON documents (resource_type, resource_id);
CREATE INDEX IF NOT EXISTS idx_documents_uploaded_by ON documents (uploaded_by);
CREATE INDEX IF NOT EXISTS idx_documents_status ON documents (status);

CREATE TABLE IF NOT EXISTS document_versions (
    id UUID PRIMARY KEY,
    document_id UUID NOT NULL,
    version_number INTEGER NOT NULL,
    original_file_name VARCHAR(255) NOT NULL,
    s3_bucket VARCHAR(100) NOT NULL,
    object_key VARCHAR(500) NOT NULL,
    s3_version_id VARCHAR(100),
    content_type VARCHAR(100) NOT NULL,
    file_size BIGINT NOT NULL,
    file_checksum VARCHAR(100),
    document_number VARCHAR(500),
    uploaded_by VARCHAR(100),
    remarks VARCHAR(255),
    created_at TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_document_versions_document FOREIGN KEY (document_id) REFERENCES documents(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_doc_versions_doc_id ON document_versions (document_id);
CREATE UNIQUE INDEX IF NOT EXISTS idx_doc_versions_doc_ver ON document_versions (document_id, version_number);
