CREATE SEQUENCE IF NOT EXISTS presentation_no_seq START 1;

CREATE TABLE IF NOT EXISTS presentations (
                                             id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    presentation_no   VARCHAR(20)  NOT NULL UNIQUE,
    presentation_name VARCHAR(150) NOT NULL,
    status            VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at        TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
                                    );

CREATE UNIQUE INDEX IF NOT EXISTS uq_presentations_name_lower ON presentations (LOWER(presentation_name));
CREATE INDEX IF NOT EXISTS idx_presentations_status ON presentations(status);