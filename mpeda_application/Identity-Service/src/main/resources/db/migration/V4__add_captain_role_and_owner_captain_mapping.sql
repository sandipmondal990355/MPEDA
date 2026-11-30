-- =======================================================
-- Migration V4: Add CAPTAIN role and vessel_owner_captains mapping table
-- =======================================================

-- 1. Seed CAPTAIN role in roles table
INSERT INTO roles (name, description, is_active) VALUES
    ('CAPTAIN', 'Vessel Captain registered by Vessel Operator', true)
ON CONFLICT (name) DO NOTHING;

-- 2. Create vessel_owner_captains mapping table
CREATE TABLE IF NOT EXISTS vessel_owner_captains (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    owner_user_id VARCHAR(50) NOT NULL,
    captain_user_id VARCHAR(50) NOT NULL,
    created_at TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_captain_user_id UNIQUE (captain_user_id),
    CONSTRAINT fk_voc_owner FOREIGN KEY (owner_user_id) REFERENCES users(user_id) ON DELETE CASCADE,
    CONSTRAINT fk_voc_captain FOREIGN KEY (captain_user_id) REFERENCES users(user_id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_voc_owner_user_id ON vessel_owner_captains(owner_user_id);
CREATE INDEX IF NOT EXISTS idx_voc_captain_user_id ON vessel_owner_captains(captain_user_id);
