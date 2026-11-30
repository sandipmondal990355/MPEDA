-- =======================================================
-- Migration V6: Drop password column from users table and seed ADMIN role & Mobile Super Admin
-- =======================================================

-- 1. Seed ADMIN role in roles table
INSERT INTO roles (name, description, is_active) VALUES
    ('ADMIN', 'Mobile Administrator', true)
ON CONFLICT (name) DO NOTHING;

-- 2. Seed default Super Admin for Mobile App (MPIN: 1234) safely without conflict
INSERT INTO users (
    user_id,
    first_name,
    last_name,
    email,
    email_verified,
    mobile_number,
    mobile_verified,
    mpin,
    address,
    organization_details,
    status,
    registration_status,
    language_id
)
SELECT 
    'MPEDA-MOB-SA-2026-00001',
    'Super',
    'Admin',
    'superadmin.mobile@mpeda.gov.in',
    TRUE,
    '9717265970',
    TRUE,
    '$2a$10$hVhdOWm0sN.92rM0ex0dEO7iL60HhXIUaL7QN0z5kQ37a9Yq8LFTy', -- MPIN 1234
    'MPEDA Head Office',
    'MPEDA',
    'ACTIVE',
    'APPROVED',
    (SELECT id FROM languages WHERE code = 'en' LIMIT 1)
WHERE NOT EXISTS (
    SELECT 1 FROM users WHERE mobile_number = '9717265970'
);

-- Ensure existing Dev user has active status and MPIN if null
UPDATE users 
SET status = 'ACTIVE',
    mobile_verified = TRUE,
    registration_status = 'APPROVED',
    mpin = COALESCE(mpin, '$2a$10$hVhdOWm0sN.92rM0ex0dEO7iL60HhXIUaL7QN0z5kQ37a9Yq8LFTy')
WHERE mobile_number = '9717265970';

-- 3. Ensure SUPER_ADMIN role is assigned in user_roles safely
INSERT INTO user_roles (user_id, role_id, is_active, assigned_by)
SELECT u.user_id, r.id, TRUE, 'SYSTEM'
FROM users u, roles r
WHERE u.mobile_number = '9717265970'
  AND r.name = 'SUPER_ADMIN'
  AND NOT EXISTS (
      SELECT 1 FROM user_roles ur
      WHERE ur.user_id = u.user_id AND ur.role_id = r.id
  );

-- 4. Drop password column from users table (mobile users strictly use 4-digit numeric MPIN)
ALTER TABLE users DROP COLUMN IF EXISTS password;
