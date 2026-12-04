-- Students imported with a random password must choose their own on first login.
-- Until then the API only allows changing the password (see PasswordChangeInterceptor).
ALTER TABLE users ADD COLUMN must_change_password BOOLEAN NOT NULL DEFAULT FALSE;
