-- =====================================================================
-- Hostel Room Swap: schema (PostgreSQL 13+, gen_random_uuid is built in)
-- =====================================================================

-- ---------------------------------------------------------------------
-- users: one row per person. Login identity lives in accounts.
-- roll_no is the username for students; role separates students from the hostel office.
-- email may be NULL: the college sheet only has room, name and roll number.
-- ---------------------------------------------------------------------
CREATE TABLE users (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    roll_no         VARCHAR(30)  NOT NULL UNIQUE,
    email           VARCHAR(255) UNIQUE,
    name            VARCHAR(150) NOT NULL,
    email_verified  BOOLEAN      NOT NULL DEFAULT FALSE,
    role            VARCHAR(20)  NOT NULL DEFAULT 'STUDENT' CHECK (role IN ('STUDENT', 'ADMIN')),
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

-- ---------------------------------------------------------------------
-- accounts: how a user signs in. 'credential' = password, 'microsoft' = Azure AD OAuth.
-- ---------------------------------------------------------------------
CREATE TABLE accounts (
    id                        UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id                   UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    provider_id               VARCHAR(50)  NOT NULL,   -- 'credential' or 'microsoft'
    account_id                VARCHAR(255) NOT NULL,   -- Microsoft object id, or the roll number for 'credential'
    password_hash             TEXT,                    -- only when provider_id = 'credential'
    access_token              TEXT,
    refresh_token             TEXT,
    id_token                  TEXT,
    access_token_expires_at   TIMESTAMPTZ,
    refresh_token_expires_at  TIMESTAMPTZ,
    scope                     TEXT,
    created_at                TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at                TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT uq_provider_account UNIQUE (provider_id, account_id),
    CONSTRAINT chk_credential_password CHECK (
        (provider_id = 'credential' AND password_hash IS NOT NULL) OR
        (provider_id <> 'credential' AND password_hash IS NULL)
    )
);
CREATE INDEX idx_accounts_user_id ON accounts(user_id);

-- ---------------------------------------------------------------------
-- hostel_room_allocation: the current room of each student.
-- The college writes rooms as L103A / B521A: L = Lilavati, B = Bhaskara, room = "103A", floor = 1.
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
-- and from_* keeps the room given up, so accepted rows are the swap history.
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
    accepted_by  UUID REFERENCES users(id) ON DELETE SET NULL,   -- student who accepted (or rejected)
    created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    resolved_at  TIMESTAMPTZ,

    CONSTRAINT chk_room_needs_floor CHECK (to_room IS NULL OR to_floor IS NOT NULL)
);
-- one open request per student; after it is answered they can raise another
CREATE UNIQUE INDEX uq_one_pending_request ON room_change_request(created_by) WHERE status = 'PENDING';

-- ---------------------------------------------------------------------
-- app_settings: single row with the end date set by the college. After it, no requests or acceptances.
-- ---------------------------------------------------------------------
CREATE TABLE app_settings (
    id                SMALLINT PRIMARY KEY DEFAULT 1 CHECK (id = 1),
    request_deadline  TIMESTAMPTZ,
    announcement      VARCHAR(500),
    updated_by        VARCHAR(30),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
INSERT INTO app_settings (id) VALUES (1);
