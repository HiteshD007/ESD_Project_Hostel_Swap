-- =====================================================================
-- refresh_tokens: long-lived tokens that get a new short-lived access token (JWT).
-- Only a SHA-256 hash is stored, so a leaked database cannot be used to log in.
-- Each refresh revokes the used token and issues a new one (rotation); logout revokes it.
-- =====================================================================
CREATE TABLE refresh_tokens (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id     UUID        NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token_hash  CHAR(64)    NOT NULL UNIQUE,   -- hex SHA-256 of the token the client holds
    expires_at  TIMESTAMPTZ NOT NULL,
    revoked_at  TIMESTAMPTZ,                   -- set on refresh (rotated), logout or password change
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_refresh_tokens_user ON refresh_tokens(user_id);
