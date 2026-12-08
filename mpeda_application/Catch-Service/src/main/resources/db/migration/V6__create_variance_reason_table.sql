-- V5__create_variance_reason_table.sql
-- MPEDA Catch Service - Variance Reasons Lookup Table

CREATE TABLE IF NOT EXISTS variance_reasons (
    id     UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    reason VARCHAR(255) NOT NULL UNIQUE
);

INSERT INTO variance_reasons (reason) VALUES
    ('Moisture / ice loss'),
    ('Water drainage'),
    ('Gutting / de-heading loss'),
    ('Weighing scale calibration difference'),
    ('Damaged / spoiled catch'),
    ('Other')
ON CONFLICT (reason) DO NOTHING;
