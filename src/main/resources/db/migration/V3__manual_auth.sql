-- =====================================================================
-- V3 — Login manual (email + senha), alem do Google
-- =====================================================================

ALTER TABLE users
    ADD COLUMN password_hash     TEXT,
    ADD COLUMN email_verified_at TIMESTAMPTZ;

CREATE TYPE verification_purpose AS ENUM ('EMAIL_VERIFICATION', 'PASSWORD_RESET');

CREATE TABLE user_verification_tokens (
    id         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id    UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    purpose    verification_purpose NOT NULL,
    token_hash BYTEA NOT NULL UNIQUE,      -- SHA-256, mesmo padrao de refresh_tokens/team_invites
    expires_at TIMESTAMPTZ NOT NULL,
    used_at    TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_verification_tokens_active ON user_verification_tokens (user_id, purpose)
    WHERE used_at IS NULL;

-- anonymize_user (V1) precisa tambem apagar o rastro de login manual.
CREATE OR REPLACE FUNCTION anonymize_user(p_user_id UUID) RETURNS VOID AS $$
BEGIN
    UPDATE users SET
        google_sub = NULL, email = NULL, photo_url = NULL, birth_date = NULL,
        password_hash = NULL, email_verified_at = NULL,
        display_name = 'Atleta #' || substr(p_user_id::text, 1, 8),
        profile_visibility = 'PRIVATE',
        anonymized_at = now()
    WHERE id = p_user_id;

    UPDATE performance_votes SET comment = NULL WHERE voter_user_id = p_user_id;
    UPDATE match_rating_summary SET coach_comment = NULL WHERE user_id = p_user_id;
    DELETE FROM refresh_tokens WHERE user_id = p_user_id;
    DELETE FROM devices        WHERE user_id = p_user_id;
    DELETE FROM user_verification_tokens WHERE user_id = p_user_id;
    UPDATE team_members SET status = 'REMOVED', left_at = now() WHERE user_id = p_user_id;
END; $$ LANGUAGE plpgsql;
