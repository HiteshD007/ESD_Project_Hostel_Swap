-- =====================================================================
-- Hostel Room Swap: create_tables.sql
-- Run 1st. Tables with their columns, primary keys, NOT NULL and defaults.
-- Keys between tables, UNIQUE and CHECK rules are added in alter_tables.sql.
-- MySQL 8.0.16+ (expression defaults such as (UUID()) and enforced CHECK constraints).
-- IDs are UUIDs stored as CHAR(36) text; times are DATETIME(6) in UTC.
-- Re-running this script drops the tables first, so it also resets the database.
-- Run it inside the database (it names none, so the tests can run it in a throwaway one):
--   mysql -u root -p -e "CREATE DATABASE IF NOT EXISTS hostel_swap"
--   mysql -u root -p hostel_swap < db/create_tables.sql
-- =====================================================================

SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS room_change_request;
DROP TABLE IF EXISTS hostel_room_allocation;
DROP TABLE IF EXISTS refresh_tokens;
DROP TABLE IF EXISTS accounts;
DROP TABLE IF EXISTS users;
SET FOREIGN_KEY_CHECKS = 1;

-- One row per student. roll_no is the username; email is first_name.second_name@gmail.com.
CREATE TABLE users (
    id          CHAR(36)     NOT NULL DEFAULT (UUID()),
    roll_no     VARCHAR(30)  NOT NULL,
    email       VARCHAR(255) NOT NULL,
    name        VARCHAR(150) NOT NULL,
    created_at  DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at  DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_users PRIMARY KEY (id)
) ENGINE = InnoDB;

-- How a student signs in: 'credential' = password, 'google' = Google OAuth.
CREATE TABLE accounts (
    id             CHAR(36)     NOT NULL DEFAULT (UUID()),
    user_id        CHAR(36)     NOT NULL,
    provider_id    VARCHAR(50)  NOT NULL,   -- 'credential' or 'google'
    account_id     VARCHAR(255) NOT NULL,   -- roll number for 'credential', Google subject id for 'google'
    password_hash  VARCHAR(255),            -- bcrypt; only when provider_id = 'credential'
    created_at     DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at     DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_accounts PRIMARY KEY (id)
) ENGINE = InnoDB;

-- Long-lived tokens that get a new short-lived access token (JWT). Only a SHA-256 hash is stored.
CREATE TABLE refresh_tokens (
    id          CHAR(36)    NOT NULL DEFAULT (UUID()),
    user_id     CHAR(36)    NOT NULL,
    token_hash  CHAR(64)    NOT NULL,       -- hex SHA-256 of the token the client holds
    expires_at  DATETIME(6) NOT NULL,
    revoked_at  DATETIME(6),
    created_at  DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_refresh_tokens PRIMARY KEY (id)
) ENGINE = InnoDB;

-- The current room of each student. Room code B521A = Bhaskara, floor 5, room '521A'.
CREATE TABLE hostel_room_allocation (
    id       CHAR(36)    NOT NULL DEFAULT (UUID()),
    user_id  CHAR(36)    NOT NULL,
    hostel   VARCHAR(20) NOT NULL,          -- 'LILAVATI' or 'BHASKARA'
    floor    INT         NOT NULL,
    room     VARCHAR(10) NOT NULL,          -- e.g. '521A'
    CONSTRAINT pk_hostel_room_allocation PRIMARY KEY (id)
) ENGINE = InnoDB;

-- A swap request: "move me to ..."
--   to_hostel only                 = any room in that hostel
--   to_hostel + to_floor           = any room on that floor
--   to_hostel + to_floor + to_room = that room
-- When accepted, to_* holds the room actually received and from_* the room given up.
CREATE TABLE room_change_request (
    id           CHAR(36)    NOT NULL DEFAULT (UUID()),
    created_by   CHAR(36)    NOT NULL,
    to_hostel    VARCHAR(20) NOT NULL,
    to_floor     INT,                       -- NULL = any floor
    to_room      VARCHAR(10),               -- NULL = any room on to_floor
    from_hostel  VARCHAR(20) NOT NULL,      -- requester's room when the request was raised
    from_floor   INT         NOT NULL,
    from_room    VARCHAR(10) NOT NULL,
    status       VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    accepted_by  CHAR(36),                  -- student who accepted (or declined)
    created_at   DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    resolved_at  DATETIME(6),
    CONSTRAINT pk_room_change_request PRIMARY KEY (id)
) ENGINE = InnoDB;
