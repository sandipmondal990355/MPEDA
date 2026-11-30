-- Allow session verification tokens to be issued for a verified EMAIL as well as a verified MOBILE.
ALTER TABLE session_verification_tokens ALTER COLUMN mobile_number DROP NOT NULL;
ALTER TABLE session_verification_tokens ADD COLUMN IF NOT EXISTS email VARCHAR(100);

CREATE INDEX IF NOT EXISTS idx_session_tokens_email ON session_verification_tokens(email);

-- Every token must belong to a mobile number or an email
ALTER TABLE session_verification_tokens
    ADD CONSTRAINT chk_session_token_identifier CHECK (mobile_number IS NOT NULL OR email IS NOT NULL);
