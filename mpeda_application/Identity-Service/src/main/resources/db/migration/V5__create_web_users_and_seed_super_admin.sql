-- =======================================================
-- Migration V5: Create Web Users, Web User Roles, Seed Super Admin, and Drop Mobile Password Column
-- =======================================================

-- 1. Create web_users table
CREATE TABLE IF NOT EXISTS web_users (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    first_name VARCHAR(100) NOT NULL,
    middle_name VARCHAR(100),
    last_name VARCHAR(100) NOT NULL,
    user_id VARCHAR(50) UNIQUE NOT NULL,
    email VARCHAR(100) UNIQUE NOT NULL,
    email_verified BOOLEAN NOT NULL DEFAULT FALSE,
    mobile_number VARCHAR(15) UNIQUE NOT NULL,
    mobile_verified BOOLEAN NOT NULL DEFAULT TRUE,
    password VARCHAR(255) NOT NULL,
    address VARCHAR(500),
    organization_details VARCHAR(255),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    language_id UUID NOT NULL,
    created_at TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_web_users_language FOREIGN KEY (language_id) REFERENCES languages(id) ON DELETE RESTRICT
);

CREATE INDEX IF NOT EXISTS idx_web_users_user_id ON web_users(user_id);
CREATE INDEX IF NOT EXISTS idx_web_users_email ON web_users(email);
CREATE INDEX IF NOT EXISTS idx_web_users_mobile_number ON web_users(mobile_number);
CREATE INDEX IF NOT EXISTS idx_web_users_status ON web_users(status);
CREATE INDEX IF NOT EXISTS idx_web_users_language_id ON web_users(language_id);

-- 2. Create web_user_roles table
CREATE TABLE IF NOT EXISTS web_user_roles (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    web_user_id UUID NOT NULL,
    role VARCHAR(50) NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    assigned_by VARCHAR(50),
    assigned_at TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_web_user_roles_web_user FOREIGN KEY (web_user_id) REFERENCES web_users(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_web_user_roles_web_user_id ON web_user_roles(web_user_id);
CREATE INDEX IF NOT EXISTS idx_web_user_roles_role ON web_user_roles(role);

-- 3. Seed roles table for OPERATOR if not present
INSERT INTO roles (name, description, is_active) VALUES
    ('OPERATOR', 'Web Data Entry and Operations Staff', true)
ON CONFLICT (name) DO NOTHING;

-- 4. Seed default Super Admin user (Password: Admin@123)
INSERT INTO web_users (
    user_id,
    first_name,
    middle_name,
    last_name,
    email,
    email_verified,
    mobile_number,
    mobile_verified,
    password,
    address,
    organization_details,
    status,
    language_id
) VALUES (
    'MPEDA-SA-2026-00001',
    'Akshay',
    NULL,
    'Kumar',
    'akshay_kumar@cms.co.in',
    FALSE,
    '9717265970',
    TRUE,
    '$2a$10$ggeqXvcVcpBwrQTMVkujZuqiRN3B7NY9dPurIhijEB5StyBY5KWk.',
    'MPEDA Head Office',
    'MPEDA',
    'ACTIVE',
    (SELECT id FROM languages WHERE code = 'en' LIMIT 1)
) ON CONFLICT (email) DO NOTHING;

-- 5. Assign SUPER_ADMIN role to default Super Admin user
INSERT INTO web_user_roles (web_user_id, role, is_active, assigned_by)
SELECT id, 'SUPER_ADMIN', TRUE, 'SYSTEM'
FROM web_users
WHERE email = 'akshay_kumar@cms.co.in'
  AND NOT EXISTS (
      SELECT 1 FROM web_user_roles vur
      WHERE vur.web_user_id = web_users.id AND vur.role = 'SUPER_ADMIN'
  );

