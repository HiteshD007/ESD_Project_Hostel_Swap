-- =====================================================================
-- Hostel Room Swap: schema (PostgreSQL 13+, gen_random_uuid is built in)
-- =====================================================================

-- ---------------------------------------------------------------------
-- users: one row per student. roll_no is the username; email is first_name.second_name@gmail.com.
-- ---------------------------------------------------------------------
CREATE TABLE users (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    roll_no     VARCHAR(30)  NOT NULL UNIQUE,
    email       VARCHAR(255) NOT NULL UNIQUE,
    name        VARCHAR(150) NOT NULL,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

-- ---------------------------------------------------------------------
-- accounts: how a user signs in. 'credential' = password, 'google' = Google OAuth.
-- ---------------------------------------------------------------------
CREATE TABLE accounts (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id        UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    provider_id    VARCHAR(50)  NOT NULL,   -- 'credential' or 'google'
    account_id     VARCHAR(255) NOT NULL,   -- Google subject id, or the roll number for 'credential'
    password_hash  TEXT,                    -- only when provider_id = 'credential'
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT uq_provider_account UNIQUE (provider_id, account_id),
    CONSTRAINT chk_credential_password CHECK (
        (provider_id = 'credential' AND password_hash IS NOT NULL) OR
        (provider_id <> 'credential' AND password_hash IS NULL)
    )
);
CREATE INDEX idx_accounts_user_id ON accounts(user_id);

-- ---------------------------------------------------------------------
-- refresh_tokens: long-lived tokens that get a new short-lived access token (JWT).
-- Only a SHA-256 hash is stored. Each refresh revokes the used token and issues a new one; logout revokes it.
-- ---------------------------------------------------------------------
CREATE TABLE refresh_tokens (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id     UUID        NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token_hash  CHAR(64)    NOT NULL UNIQUE,   -- hex SHA-256 of the token the client holds
    expires_at  TIMESTAMPTZ NOT NULL,
    revoked_at  TIMESTAMPTZ,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_refresh_tokens_user ON refresh_tokens(user_id);

-- ---------------------------------------------------------------------
-- hostel_room_allocation: the current room of each student.
-- Room codes: L103A / B521A: L = Lilavati, B = Bhaskara, room = "103A", floor = 1.
-- ---------------------------------------------------------------------
CREATE TABLE hostel_room_allocation (
    id       UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id  UUID        NOT NULL UNIQUE REFERENCES users(id) ON DELETE CASCADE,
    hostel   VARCHAR(20) NOT NULL CHECK (hostel IN ('LILAVATI', 'BHASKARA')),
    floor    INTEGER     NOT NULL,
    room     VARCHAR(10) NOT NULL,             -- e.g. '521A'

    -- one student per room; checked at commit so a swap can update both rows
    CONSTRAINT uq_hostel_room UNIQUE (hostel, room) DEFERRABLE INITIALLY DEFERRED
);

-- ---------------------------------------------------------------------
-- room_change_request: "move me to ..."
--   to_hostel only                 = any room in that hostel
--   to_hostel + to_floor           = any room on that floor
--   to_hostel + to_floor + to_room = that room
-- When accepted, to_floor / to_room are filled with the room actually received,
-- and from_* keeps the room given up.
-- ---------------------------------------------------------------------
CREATE TABLE room_change_request (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    created_by   UUID        NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    to_hostel    VARCHAR(20) NOT NULL CHECK (to_hostel IN ('LILAVATI', 'BHASKARA')),
    to_floor     INTEGER,                       -- NULL = any floor
    to_room      VARCHAR(10),                   -- NULL = any room on to_floor
    from_hostel  VARCHAR(20) NOT NULL,          -- requester's room when the request was raised
    from_floor   INTEGER     NOT NULL,
    from_room    VARCHAR(10) NOT NULL,
    status       VARCHAR(20) NOT NULL DEFAULT 'PENDING'
                 CHECK (status IN ('PENDING', 'ACCEPTED', 'REJECTED', 'CANCELLED', 'CLOSED')),
    accepted_by  UUID REFERENCES users(id) ON DELETE SET NULL,   -- student who accepted (or declined)
    created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    resolved_at  TIMESTAMPTZ,

    CONSTRAINT chk_room_needs_floor CHECK (to_room IS NULL OR to_floor IS NOT NULL)
);
-- one open request per student; after it is answered they can raise another
CREATE UNIQUE INDEX uq_one_pending_request ON room_change_request(created_by) WHERE status = 'PENDING';
