-- =======================================================
-- 1. Languages Table
-- =======================================================
CREATE TABLE IF NOT EXISTS languages (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    code VARCHAR(10) UNIQUE NOT NULL,
    name VARCHAR(50) NOT NULL,
    native_name VARCHAR(50),
    is_active BOOLEAN NOT NULL DEFAULT true,
    created_at TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_languages_code ON languages(code);

-- =======================================================
-- 2. Permissions Table
-- =======================================================
CREATE TABLE IF NOT EXISTS permissions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(100) UNIQUE NOT NULL,
    description VARCHAR(255),
    module VARCHAR(50),
    created_at TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_permissions_name ON permissions(name);
CREATE INDEX IF NOT EXISTS idx_permissions_module ON permissions(module);

-- =======================================================
-- 3. Roles Table
-- =======================================================
CREATE TABLE IF NOT EXISTS roles (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(50) UNIQUE NOT NULL,
    description VARCHAR(255),
    is_active BOOLEAN NOT NULL DEFAULT true,
    created_at TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_roles_name ON roles(name);

-- =======================================================
-- 4. Role Permissions Table (Dedicated Entity)
-- =======================================================
CREATE TABLE IF NOT EXISTS role_permissions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    role_id UUID NOT NULL,
    permission_id UUID NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT true,
    assigned_by VARCHAR(50),
    assigned_at TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_role_permissions_role FOREIGN KEY (role_id) REFERENCES roles(id) ON DELETE CASCADE,
    CONSTRAINT fk_role_permissions_permission FOREIGN KEY (permission_id) REFERENCES permissions(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_role_permissions_role_id ON role_permissions(role_id);
CREATE INDEX IF NOT EXISTS idx_role_permissions_permission_id ON role_permissions(permission_id);

-- =======================================================
-- 5. Users Table
-- =======================================================
CREATE TABLE IF NOT EXISTS users (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    first_name VARCHAR(100) NOT NULL,
    middle_name VARCHAR(100),
    last_name VARCHAR(100) NOT NULL,
    user_id VARCHAR(50) UNIQUE NOT NULL,
    mobile_number VARCHAR(15) UNIQUE,
    mobile_verified BOOLEAN NOT NULL DEFAULT FALSE,
    email VARCHAR(100) UNIQUE,
    email_verified BOOLEAN NOT NULL DEFAULT FALSE,
    mpin VARCHAR(255),
    registration_number VARCHAR(100),
    address VARCHAR(500) NOT NULL,
    organization_details VARCHAR(255) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    language_id UUID NOT NULL,
    registration_status VARCHAR(50),
    registration_comment VARCHAR(500),
    created_at TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_users_language FOREIGN KEY (language_id) REFERENCES languages(id) ON DELETE RESTRICT
);

CREATE INDEX IF NOT EXISTS idx_users_user_id ON users(user_id);
CREATE INDEX IF NOT EXISTS idx_users_mobile_number ON users(mobile_number);
CREATE INDEX IF NOT EXISTS idx_users_email ON users(email);
CREATE INDEX IF NOT EXISTS idx_users_registration_number ON users(registration_number);
CREATE INDEX IF NOT EXISTS idx_users_status ON users(status);
CREATE INDEX IF NOT EXISTS idx_users_registration_status ON users(registration_status);
CREATE INDEX IF NOT EXISTS idx_users_language_id ON users(language_id);

-- =======================================================
-- 6. User Roles Table (Dedicated Entity - linked to users.user_id)
-- =======================================================
CREATE TABLE IF NOT EXISTS user_roles (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id VARCHAR(50) NOT NULL,
    role_id UUID NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT true,
    assigned_by VARCHAR(50),
    assigned_at TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_user_roles_user FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE,
    CONSTRAINT fk_user_roles_role FOREIGN KEY (role_id) REFERENCES roles(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_user_roles_user_id ON user_roles(user_id);
CREATE INDEX IF NOT EXISTS idx_user_roles_role_id ON user_roles(role_id);

-- =======================================================
-- 7. Seed Initial Stakeholder Roles & Languages
-- =======================================================
INSERT INTO roles (name, description, is_active) VALUES
    ('VESSEL_OPERATOR', 'Vessel Operator / Fisherman Stakeholder', true),
    ('AGENT', 'Handling / Commission Agent Stakeholder', true),
    ('EXPORTER', 'Seafood Exporter Stakeholder', true),
    ('PROCESSING_UNIT', 'Fish Processing Unit Stakeholder', true),
    ('MPEDA_OFFICER', 'MPEDA Official / Verifying Officer', true)
ON CONFLICT (name) DO NOTHING;

INSERT INTO languages (code, name, native_name, is_active) VALUES
    ('en', 'English', 'English', true),
    ('hi', 'Hindi', 'à¤¹à¤¿à¤¨à¥à¤¦à¥€', true),
    ('te', 'Telugu', 'à°¤à±†à°²à±à°—à±', true),
    ('ta', 'Tamil', 'à®¤à®®à®¿à®´à¯', true),
    ('ml', 'Malayalam', 'à´®à´²à´¯à´¾à´³à´‚', true),
    ('bn', 'Bengali', 'à¦¬à¦¾à¦‚à¦²à¦¾', true),
    ('gu', 'Gujarati', 'àª—à«àªœàª°àª¾àª¤à«€', true),
    ('mr', 'Marathi', 'à¤®à¤°à¤¾à¤ à¥€', true),
    ('or', 'Odia', 'à¬“à¬¡à¬¼à¬¿à¬†', true),
    ('kn', 'Kannada', 'à²•à²¨à³à²¨à²¡', true)
ON CONFLICT (code) DO NOTHING;

-- =======================================================
-- 8. Email OTPs Table
-- =======================================================
CREATE TABLE IF NOT EXISTS email_otps (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    email VARCHAR(100) NOT NULL,
    otp VARCHAR(10) NOT NULL,
    expiry_time TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    attempt_count INT NOT NULL DEFAULT 0,
    is_used BOOLEAN NOT NULL DEFAULT false,
    created_at TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_email_otps_email ON email_otps(email);
CREATE INDEX IF NOT EXISTS idx_email_otps_expiry_time ON email_otps(expiry_time);
CREATE INDEX IF NOT EXISTS idx_email_otps_is_used ON email_otps(is_used);

-- =======================================================
-- 9. Session Verification Tokens Table (Mobile Verification)
-- =======================================================
CREATE TABLE IF NOT EXISTS session_verification_tokens (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    session_verification_token VARCHAR(100) UNIQUE NOT NULL,
    mobile_number VARCHAR(15) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'VERIFIED',
    verified_at TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    expires_at TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    consumed_at TIMESTAMP WITHOUT TIME ZONE,
    created_at TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_session_tokens_token ON session_verification_tokens(session_verification_token);
CREATE INDEX IF NOT EXISTS idx_session_tokens_mobile ON session_verification_tokens(mobile_number);
CREATE INDEX IF NOT EXISTS idx_session_tokens_status ON session_verification_tokens(status);

