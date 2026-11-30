-- =======================================================
-- Migration V10: Unified Users and Roles Architecture
-- 1. Add password and is_first_login columns to users table
-- 2. Make mpin nullable in users table (since Web users use password)
-- 3. Upgrade user_roles foreign key to ON UPDATE CASCADE ON DELETE CASCADE
-- 4. Sync roles table with exactly 7 roles (4 Mobile, 3 Web)
-- 5. Seed single Super Admin into users table (Password: Admin@123)
-- 6. Drop redundant web_users and web_user_roles tables safely
-- =======================================================

-- 1. Alter users table: add password and is_first_login columns if not exists, make mpin nullable
ALTER TABLE users ADD COLUMN IF NOT EXISTS password VARCHAR(255);
ALTER TABLE users ADD COLUMN IF NOT EXISTS is_first_login BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE users ALTER COLUMN mpin DROP NOT NULL;

-- 2. Upgrade user_roles foreign key to support cascading updates on user_id
ALTER TABLE user_roles DROP CONSTRAINT IF EXISTS fk_user_roles_user;
ALTER TABLE user_roles ADD CONSTRAINT fk_user_roles_user 
    FOREIGN KEY (user_id) REFERENCES users(user_id) ON UPDATE CASCADE ON DELETE CASCADE;

-- 3. Ensure all 7 active roles exist in roles table
-- Mobile: VESSEL_OPERATOR, CAPTAIN, AGENT, PROCESSING_UNIT
-- Web: SUPER_ADMIN, MPEDA_OFFICER, OPERATOR
INSERT INTO roles (name, description, is_active) VALUES
    ('VESSEL_OPERATOR', 'Vessel Operator / Owner', true),
    ('CAPTAIN', 'Vessel Captain', true),
    ('AGENT', 'Harbor / Landing Center Agent', true),
    ('PROCESSING_UNIT', 'Fish Processing Facility Unit', true),
    ('SUPER_ADMIN', 'Super Administrator with full portal access', true),
    ('MPEDA_OFFICER', 'MPEDA Government Officer / Reviewer', true),
    ('OPERATOR', 'Web Data Entry and Operations Staff', true)
ON CONFLICT (name) DO NOTHING;

-- Clean up non-active roles from user_roles and role_permissions if any exist
DELETE FROM user_roles 
WHERE role_id IN (
    SELECT id FROM roles 
    WHERE name NOT IN (
        'VESSEL_OPERATOR', 'CAPTAIN', 'AGENT', 'PROCESSING_UNIT',
        'SUPER_ADMIN', 'MPEDA_OFFICER', 'OPERATOR'
    )
);

DELETE FROM role_permissions 
WHERE role_id IN (
    SELECT id FROM roles 
    WHERE name NOT IN (
        'VESSEL_OPERATOR', 'CAPTAIN', 'AGENT', 'PROCESSING_UNIT',
        'SUPER_ADMIN', 'MPEDA_OFFICER', 'OPERATOR'
    )
);

-- Delete non-active roles from roles table
DELETE FROM roles 
WHERE name NOT IN (
    'VESSEL_OPERATOR', 'CAPTAIN', 'AGENT', 'PROCESSING_UNIT',
    'SUPER_ADMIN', 'MPEDA_OFFICER', 'OPERATOR'
);

-- 4. Remove mobile super admin placeholder if exists
DELETE FROM user_roles WHERE user_id = 'MPEDA-MOB-SA-2026-00001';
DELETE FROM users WHERE user_id = 'MPEDA-MOB-SA-2026-00001' OR email = 'superadmin.mobile@mpeda.gov.in';

-- 5. Seed Single Super Admin into users table (Password: Admin@123)
-- Clean any previous records matching Super Admin identity to prevent unique collisions
DELETE FROM user_roles 
WHERE user_id IN (
    SELECT user_id FROM users 
    WHERE email = 'akshay_kumar@cms.co.in' OR mobile_number = '9717265970' OR user_id = 'MPEDA-WEB-SA-2026-00001'
);

DELETE FROM users 
WHERE email = 'akshay_kumar@cms.co.in' OR mobile_number = '9717265970' OR user_id = 'MPEDA-WEB-SA-2026-00001';

INSERT INTO users (
    user_id,
    first_name,
    middle_name,
    last_name,
    email,
    email_verified,
    mobile_number,
    mobile_verified,
    password,
    mpin,
    address,
    organization_details,
    status,
    registration_status,
    is_first_login,
    language_id
) VALUES (
    'MPEDA-WEB-SA-2026-00001',
    'Super',
    NULL,
    'Admin',
    'akshay_kumar@cms.co.in',
    TRUE,
    '9717265970',
    TRUE,
    '$2a$10$ggeqXvcVcpBwrQTMVkujZuqiRN3B7NY9dPurIhijEB5StyBY5KWk.', -- Admin@123
    NULL,
    'MPEDA Head Office, Kochi',
    'MPEDA',
    'ACTIVE',
    'APPROVED',
    FALSE,
    (SELECT id FROM languages WHERE code = 'en' LIMIT 1)
);

-- Ensure SUPER_ADMIN role is assigned in user_roles
INSERT INTO user_roles (user_id, role_id, is_active, assigned_by)
SELECT 'MPEDA-WEB-SA-2026-00001', r.id, TRUE, 'SYSTEM'
FROM roles r
WHERE r.name = 'SUPER_ADMIN'
  AND NOT EXISTS (
      SELECT 1 FROM user_roles ur
      WHERE ur.user_id = 'MPEDA-WEB-SA-2026-00001' AND ur.role_id = r.id
  );

-- 6. Drop redundant web_users and web_user_roles tables safely if they exist
DROP TABLE IF EXISTS web_user_roles;
DROP TABLE IF EXISTS web_users;
