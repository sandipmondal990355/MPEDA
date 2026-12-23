-- =======================================================
-- Migration V15: Create exporter_agents mapping table
-- One Agent can be mapped to multiple Exporters.
-- =======================================================

CREATE TABLE IF NOT EXISTS exporter_agents (
    id               UUID                        PRIMARY KEY DEFAULT gen_random_uuid(),
    exporter_user_id VARCHAR(50)                 NOT NULL,
    agent_user_id    VARCHAR(50)                 NOT NULL,
    created_at       TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    is_deleted       BOOLEAN                     NOT NULL DEFAULT FALSE,
    CONSTRAINT uk_exporter_agent_pair UNIQUE (exporter_user_id, agent_user_id),
    CONSTRAINT fk_ea_exporter FOREIGN KEY (exporter_user_id) REFERENCES users(user_id) ON DELETE CASCADE,
    CONSTRAINT fk_ea_agent    FOREIGN KEY (agent_user_id)    REFERENCES users(user_id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_ea_exporter_user_id ON exporter_agents(exporter_user_id);
CREATE INDEX IF NOT EXISTS idx_ea_agent_user_id    ON exporter_agents(agent_user_id);
CREATE INDEX IF NOT EXISTS idx_ea_exporter_is_deleted ON exporter_agents(exporter_user_id, is_deleted);
