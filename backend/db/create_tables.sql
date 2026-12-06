-- =====================================================================
-- Hostel Room Swap: create_tables.sql
-- Run 1st. Tables with their columns, primary keys, NOT NULL and defaults.
-- Keys between tables, UNIQUE and CHECK rules are added in alter_tables.sql.
-- PostgreSQL 13+ (gen_random_uuid() is built in).
-- Re-running this script drops the tables first, so it also resets the database.
-- =====================================================================

DROP TABLE IF EXISTS room_change_request    CASCADE;
DROP TABLE IF EXISTS hostel_room_allocation CASCADE;
DROP TABLE IF EXISTS refresh_tokens         CASCADE;
DROP TABLE IF EXISTS accounts               CASCADE;
DROP TABLE IF EXISTS users                  CASCADE;

-- One row per student. roll_no is the username; email is first_name.second_name@gmail.com.
CREATE TABLE users (
    id          UUID         NOT NULL DEFAULT gen_random_uuid(),
    roll_no     VARCHAR(30)  NOT NULL,
    email       VARCHAR(255) NOT NULL,
    name        VARCHAR(150) NOT NULL,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT pk_users PRIMARY KEY (id)
);

-- How a student signs in: 'credential' = password, 'google' = Google OAuth.
CREATE TABLE accounts (
    id             UUID         NOT NULL DEFAULT gen_random_uuid(),
    user_id        UUID         NOT NULL,
    provider_id    VARCHAR(50)  NOT NULL,   -- 'credential' or 'google'
    account_id     VARCHAR(255) NOT NULL,   -- roll number for 'credential', Google subject id for 'google'
    password_hash  TEXT,                    -- bcrypt; only when provider_id = 'credential'
    created_at     TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT pk_accounts PRIMARY KEY (id)
);

-- Long-lived tokens that get a new short-lived access token (JWT). Only a SHA-256 hash is stored.
CREATE TABLE refresh_tokens (
    id          UUID        NOT NULL DEFAULT gen_random_uuid(),
    user_id     UUID        NOT NULL,
    token_hash  CHAR(64)    NOT NULL,       -- hex SHA-256 of the token the client holds
    expires_at  TIMESTAMPTZ NOT NULL,
    revoked_at  TIMESTAMPTZ,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT pk_refresh_tokens PRIMARY KEY (id)
);

-- The current room of each student. Room code B521A = Bhaskara, floor 5, room '521A'.
CREATE TABLE hostel_room_allocation (
    id       UUID        NOT NULL DEFAULT gen_random_uuid(),
    user_id  UUID        NOT NULL,
    hostel   VARCHAR(20) NOT NULL,          -- 'LILAVATI' or 'BHASKARA'
    floor    INTEGER     NOT NULL,
    room     VARCHAR(10) NOT NULL,          -- e.g. '521A'
    CONSTRAINT pk_hostel_room_allocation PRIMARY KEY (id)
);

-- A swap request: "move me to ..."
--   to_hostel only                 = any room in that hostel
--   to_hostel + to_floor           = any room on that floor
--   to_hostel + to_floor + to_room = that room
-- When accepted, to_* holds the room actually received and from_* the room given up.
CREATE TABLE room_change_request (
    id           UUID        NOT NULL DEFAULT gen_random_uuid(),
    created_by   UUID        NOT NULL,
    to_hostel    VARCHAR(20) NOT NULL,
    to_floor     INTEGER,                   -- NULL = any floor
    to_room      VARCHAR(10),               -- NULL = any room on to_floor
    from_hostel  VARCHAR(20) NOT NULL,      -- requester's room when the request was raised
    from_floor   INTEGER     NOT NULL,
    from_room    VARCHAR(10) NOT NULL,
    status       VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    accepted_by  UUID,                      -- student who accepted (or declined)
    created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    resolved_at  TIMESTAMPTZ,
    CONSTRAINT pk_room_change_request PRIMARY KEY (id)
);
