-- =======================================================
-- Migration V7: Sync roles table strictly with MobileRole enum
-- Allowed Mobile Roles:
-- 1. SUPER_ADMIN
-- 2. ADMIN
-- 3. VESSEL_OPERATOR
-- 4. CAPTAIN
-- 5. AGENT
-- 6. EXPORTER
-- 7. PROCESSING_UNIT
-- =======================================================

-- 1. Ensure all 7 MobileRole entries are present in roles table
INSERT INTO roles (name, description, is_active) VALUES
    ('SUPER_ADMIN', 'Super Administrator with full system access', true),
    ('ADMIN', 'Mobile Administrator', true),
    ('VESSEL_OPERATOR', 'Vessel Operator / Owner', true),
    ('CAPTAIN', 'Vessel Captain', true),
    ('AGENT', 'Harbor / Landing Center Agent', true),
    ('EXPORTER', 'Seafood Exporter', true),
    ('PROCESSING_UNIT', 'Fish Processing Facility Unit', true)
ON CONFLICT (name) DO NOTHING;

-- 2. Remove legacy/unused role mappings from user_roles if any exist
DELETE FROM user_roles 
WHERE role_id IN (
    SELECT id FROM roles 
    WHERE name IN ('MPEDA_USER', 'CMS_ADMIN', 'OPERATOR', 'MPEDA_OFFICER')
);

-- 3. Remove permissions for legacy/unused roles if any exist
DELETE FROM role_permissions 
WHERE role_id IN (
    SELECT id FROM roles 
    WHERE name IN ('MPEDA_USER', 'CMS_ADMIN', 'OPERATOR', 'MPEDA_OFFICER')
);

-- 4. Delete the 4 non-mobile roles from roles table
DELETE FROM roles 
WHERE name IN ('MPEDA_USER', 'CMS_ADMIN', 'OPERATOR', 'MPEDA_OFFICER');

