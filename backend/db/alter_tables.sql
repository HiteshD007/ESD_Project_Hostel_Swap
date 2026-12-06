-- =====================================================================
-- Hostel Room Swap: alter_tables.sql
-- Run 2nd, after create_tables.sql. Adds foreign keys, UNIQUE and CHECK
-- constraints, and indexes.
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

CREATE INDEX idx_accounts_user_id ON accounts (user_id);

-- ---------------------------------------------------------------- refresh_tokens
ALTER TABLE refresh_tokens
    ADD CONSTRAINT fk_refresh_tokens_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    ADD CONSTRAINT uq_refresh_tokens_hash UNIQUE (token_hash);

CREATE INDEX idx_refresh_tokens_user ON refresh_tokens (user_id);

-- ---------------------------------------------------------------- hostel_room_allocation
ALTER TABLE hostel_room_allocation
    ADD CONSTRAINT fk_allocation_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    -- one room per student
    ADD CONSTRAINT uq_allocation_user UNIQUE (user_id),
    ADD CONSTRAINT chk_allocation_hostel CHECK (hostel IN ('LILAVATI', 'BHASKARA')),
    -- one student per room; checked at commit, so a swap can update both rows in one transaction
    ADD CONSTRAINT uq_hostel_room UNIQUE (hostel, room) DEFERRABLE INITIALLY DEFERRED;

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

-- one open request per student; after it is answered they can raise another
CREATE UNIQUE INDEX uq_one_pending_request ON room_change_request (created_by) WHERE status = 'PENDING';
CREATE INDEX idx_request_status ON room_change_request (status);
