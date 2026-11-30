-- =======================================================
-- Migration V7: Create deleted_users archive table
-- =======================================================
CREATE TABLE IF NOT EXISTS deleted_users (
    id UUID PRIMARY KEY,
    first_name VARCHAR(100) NOT NULL,
    middle_name VARCHAR(100),
    last_name VARCHAR(100) NOT NULL,
    user_id VARCHAR(50) NOT NULL,
    mobile_number VARCHAR(15),
    mobile_verified BOOLEAN NOT NULL DEFAULT FALSE,
    email VARCHAR(100),
    email_verified BOOLEAN NOT NULL DEFAULT FALSE,
    mpin VARCHAR(255),
    registration_number VARCHAR(100),
    address VARCHAR(500),
    organization_details VARCHAR(255),
    status VARCHAR(20) NOT NULL,
    language_id UUID NOT NULL,
    registration_status VARCHAR(50),
    registration_comment VARCHAR(500),
    created_at TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    deleted_by VARCHAR(50) NOT NULL,
    CONSTRAINT fk_deleted_users_language FOREIGN KEY (language_id) REFERENCES languages(id) ON DELETE RESTRICT
);

CREATE INDEX IF NOT EXISTS idx_deleted_users_user_id ON deleted_users(user_id);
CREATE INDEX IF NOT EXISTS idx_deleted_users_mobile_number ON deleted_users(mobile_number);
CREATE INDEX IF NOT EXISTS idx_deleted_users_email ON deleted_users(email);
CREATE INDEX IF NOT EXISTS idx_deleted_users_deleted_by ON deleted_users(deleted_by);
