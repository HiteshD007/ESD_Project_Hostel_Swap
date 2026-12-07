-- =====================================================================
-- Hostel Room Swap: alter_tables.sql
-- Run 2nd, after create_tables.sql. Adds foreign keys, UNIQUE and CHECK
-- constraints, and indexes. (MySQL 8.0.16+)
-- =====================================================================

-- ---------------------------------------------------------------- users
ALTER TABLE users
    ADD CONSTRAINT uq_users_roll_no UNIQUE (roll_no),
    ADD CONSTRAINT uq_users_email   UNIQUE (email);

-- ---------------------------------------------------------------- accounts
ALTER TABLE accounts
    ADD CONSTRAINT fk_accounts_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    ADD CONSTRAINT uq_provider_account UNIQUE (provider_id, account_id),
    -- a password hash on password accounts only
    ADD CONSTRAINT chk_credential_password CHECK (
        (provider_id = 'credential' AND password_hash IS NOT NULL) OR
        (provider_id <> 'credential' AND password_hash IS NULL));

-- (MySQL already indexes accounts.user_id for fk_accounts_user)

-- ---------------------------------------------------------------- refresh_tokens
ALTER TABLE refresh_tokens
    ADD CONSTRAINT fk_refresh_tokens_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    ADD CONSTRAINT uq_refresh_tokens_hash UNIQUE (token_hash);

-- ---------------------------------------------------------------- hostel_room_allocation
ALTER TABLE hostel_room_allocation
    ADD CONSTRAINT fk_allocation_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    -- one room per student
    ADD CONSTRAINT uq_allocation_user UNIQUE (user_id),
    ADD CONSTRAINT chk_allocation_hostel CHECK (hostel IN ('LILAVATI', 'BHASKARA')),
    -- one student per room. MySQL checks this on every row (it has no deferred constraints),
    -- so the app swaps two rooms in three steps through a temporary room name.
    ADD CONSTRAINT uq_hostel_room UNIQUE (hostel, room);

-- ---------------------------------------------------------------- room_change_request
ALTER TABLE room_change_request
    ADD CONSTRAINT fk_request_created_by  FOREIGN KEY (created_by)  REFERENCES users (id) ON DELETE CASCADE,
    ADD CONSTRAINT fk_request_accepted_by FOREIGN KEY (accepted_by) REFERENCES users (id) ON DELETE SET NULL,
    ADD CONSTRAINT chk_request_to_hostel   CHECK (to_hostel IN ('LILAVATI', 'BHASKARA')),
    ADD CONSTRAINT chk_request_from_hostel CHECK (from_hostel IN ('LILAVATI', 'BHASKARA')),
    ADD CONSTRAINT chk_request_status
        CHECK (status IN ('PENDING', 'ACCEPTED', 'REJECTED', 'CANCELLED', 'CLOSED')),
    -- a room is always on a floor
    ADD CONSTRAINT chk_room_needs_floor CHECK (to_room IS NULL OR to_floor IS NOT NULL);

-- one open request per student; after it is answered they can raise another.
-- MySQL has no partial index (... WHERE status = 'PENDING'), so a generated column holds
-- created_by only while the request is PENDING (NULL otherwise) and gets a UNIQUE index:
-- many NULLs are allowed, two PENDING rows for the same student are not.
ALTER TABLE room_change_request
    ADD COLUMN pending_creator CHAR(36)
        GENERATED ALWAYS AS (CASE WHEN status = 'PENDING' THEN created_by END) VIRTUAL,
    ADD CONSTRAINT uq_one_pending_request UNIQUE (pending_creator);

CREATE INDEX idx_request_status ON room_change_request (status);
