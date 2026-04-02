BEGIN;

-- =========================================================
-- 1. BOOKING ORDERS - SHARE SETTINGS
-- =========================================================

ALTER TABLE app.booking_orders
ADD COLUMN IF NOT EXISTS target_player_count integer,
ADD COLUMN IF NOT EXISTS player_count_locked boolean NOT NULL DEFAULT false,
ADD COLUMN IF NOT EXISTS share_amount numeric(18,0);

ALTER TABLE app.booking_orders
DROP CONSTRAINT IF EXISTS chk_booking_orders_target_player_count;

ALTER TABLE app.booking_orders
ADD CONSTRAINT chk_booking_orders_target_player_count
CHECK (
    target_player_count IS NULL
    OR target_player_count IN (2,4,6,8)
);

-- =========================================================
-- 2. BOOKING INVITE STATUS ENUM UPDATE
-- =========================================================

ALTER TYPE app.booking_invite_status
RENAME TO booking_invite_status_old;

CREATE TYPE app.booking_invite_status AS ENUM (
    'PENDING',
    'ACCEPTED',
    'DECLINED',
    'CANCELLED',
    'EXPIRED'
);

ALTER TABLE app.booking_invites
ALTER COLUMN status DROP DEFAULT;

ALTER TABLE app.booking_invites
ALTER COLUMN status TYPE app.booking_invite_status
USING (
    CASE status::text
        WHEN 'APPROVED' THEN 'ACCEPTED'
        WHEN 'REJECTED' THEN 'DECLINED'
        ELSE status::text
    END
)::app.booking_invite_status;

ALTER TABLE app.booking_invites
ALTER COLUMN status SET DEFAULT 'PENDING';

DROP TYPE app.booking_invite_status_old;

-- =========================================================
-- 3. PAYMENT TRANSACTIONS - BOOKING ORDER LINK
-- =========================================================

ALTER TABLE app.payment_transactions
ADD COLUMN IF NOT EXISTS booking_order_id uuid;

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM pg_constraint
        WHERE conname = 'fk_payment_transactions_booking_order'
    ) THEN
        ALTER TABLE app.payment_transactions
        ADD CONSTRAINT fk_payment_transactions_booking_order
        FOREIGN KEY (booking_order_id)
        REFERENCES app.booking_orders(id)
        ON DELETE SET NULL;
    END IF;
END $$;

-- =========================================================
-- 4. PAYMENT TRANSACTIONS - BOOKING INVITE LINK
-- =========================================================

ALTER TABLE app.payment_transactions
ADD COLUMN IF NOT EXISTS booking_invite_id uuid;

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM pg_constraint
        WHERE conname = 'fk_payment_transactions_booking_invite'
    ) THEN
        ALTER TABLE app.payment_transactions
        ADD CONSTRAINT fk_payment_transactions_booking_invite
        FOREIGN KEY (booking_invite_id)
        REFERENCES app.booking_invites(id)
        ON DELETE SET NULL;
    END IF;
END $$;

-- =========================================================
-- 5. ADD NEW PAYMENT TYPE
-- =========================================================

ALTER TYPE app.payment_transaction_type
ADD VALUE IF NOT EXISTS 'INVITE_SHARE';

-- =========================================================
-- 6. INDEXES
-- =========================================================

CREATE INDEX IF NOT EXISTS idx_booking_invites_booking_order_id
ON app.booking_invites(booking_order_id);

CREATE INDEX IF NOT EXISTS idx_booking_invites_invited_user_id
ON app.booking_invites(invited_user_id);

CREATE INDEX IF NOT EXISTS idx_booking_invites_status
ON app.booking_invites(status);

CREATE INDEX IF NOT EXISTS idx_payment_transactions_booking_order_id
ON app.payment_transactions(booking_order_id);

CREATE INDEX IF NOT EXISTS idx_payment_transactions_booking_invite_id
ON app.payment_transactions(booking_invite_id);

-- =========================================================
-- 7. PREVENT DOUBLE PAYMENT
-- =========================================================

CREATE UNIQUE INDEX IF NOT EXISTS uq_payment_invite
ON app.payment_transactions(booking_invite_id)
WHERE booking_invite_id IS NOT NULL;

COMMIT;

BEGIN;

-- =========================================================
-- 1. BOOKING ORDERS - SHARE SETTINGS
-- =========================================================

ALTER TABLE app.booking_orders
ADD COLUMN IF NOT EXISTS target_player_count integer,
ADD COLUMN IF NOT EXISTS player_count_locked boolean NOT NULL DEFAULT false,
ADD COLUMN IF NOT EXISTS share_amount numeric(18,0);

ALTER TABLE app.booking_orders
DROP CONSTRAINT IF EXISTS chk_booking_orders_target_player_count;

ALTER TABLE app.booking_orders
ADD CONSTRAINT chk_booking_orders_target_player_count
CHECK (
    target_player_count IS NULL
    OR target_player_count IN (2,4,6,8)
);

-- =========================================================
-- 2. BOOKING INVITE STATUS ENUM UPDATE
-- =========================================================

ALTER TYPE app.booking_invite_status
RENAME TO booking_invite_status_old;

CREATE TYPE app.booking_invite_status AS ENUM (
    'PENDING',
    'ACCEPTED',
    'DECLINED',
    'CANCELLED',
    'EXPIRED'
);

ALTER TABLE app.booking_invites
ALTER COLUMN status DROP DEFAULT;

ALTER TABLE app.booking_invites
ALTER COLUMN status TYPE app.booking_invite_status
USING (
    CASE status::text
        WHEN 'APPROVED' THEN 'ACCEPTED'
        WHEN 'REJECTED' THEN 'DECLINED'
        ELSE status::text
    END
)::app.booking_invite_status;

ALTER TABLE app.booking_invites
ALTER COLUMN status SET DEFAULT 'PENDING';

DROP TYPE app.booking_invite_status_old;

-- =========================================================
-- 3. PAYMENT TRANSACTIONS - BOOKING ORDER LINK
-- =========================================================

ALTER TABLE app.payment_transactions
ADD COLUMN IF NOT EXISTS booking_order_id uuid;

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM pg_constraint
        WHERE conname = 'fk_payment_transactions_booking_order'
    ) THEN
        ALTER TABLE app.payment_transactions
        ADD CONSTRAINT fk_payment_transactions_booking_order
        FOREIGN KEY (booking_order_id)
        REFERENCES app.booking_orders(id)
        ON DELETE SET NULL;
    END IF;
END $$;

-- =========================================================
-- 4. PAYMENT TRANSACTIONS - BOOKING INVITE LINK
-- =========================================================

ALTER TABLE app.payment_transactions
ADD COLUMN IF NOT EXISTS booking_invite_id uuid;

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM pg_constraint
        WHERE conname = 'fk_payment_transactions_booking_invite'
    ) THEN
        ALTER TABLE app.payment_transactions
        ADD CONSTRAINT fk_payment_transactions_booking_invite
        FOREIGN KEY (booking_invite_id)
        REFERENCES app.booking_invites(id)
        ON DELETE SET NULL;
    END IF;
END $$;

-- =========================================================
-- 5. ADD NEW PAYMENT TYPE
-- =========================================================

ALTER TYPE app.payment_transaction_type
ADD VALUE IF NOT EXISTS 'INVITE_SHARE';

-- =========================================================
-- 6. INDEXES
-- =========================================================

CREATE INDEX IF NOT EXISTS idx_booking_invites_booking_order_id
ON app.booking_invites(booking_order_id);

CREATE INDEX IF NOT EXISTS idx_booking_invites_invited_user_id
ON app.booking_invites(invited_user_id);

CREATE INDEX IF NOT EXISTS idx_booking_invites_status
ON app.booking_invites(status);

CREATE INDEX IF NOT EXISTS idx_payment_transactions_booking_order_id
ON app.payment_transactions(booking_order_id);

CREATE INDEX IF NOT EXISTS idx_payment_transactions_booking_invite_id
ON app.payment_transactions(booking_invite_id);

-- =========================================================
-- 7. PREVENT DOUBLE PAYMENT
-- =========================================================

CREATE UNIQUE INDEX IF NOT EXISTS uq_payment_invite
ON app.payment_transactions(booking_invite_id)
WHERE booking_invite_id IS NOT NULL;

COMMIT;

BEGIN;

-- =========================================================
-- 8. BOOKING INVITES - RESPONSE TIMESTAMPS
-- =========================================================

ALTER TABLE app.booking_invites
ADD COLUMN IF NOT EXISTS accepted_at timestamptz,
ADD COLUMN IF NOT EXISTS declined_at timestamptz;

COMMIT;

BEGIN;

-- =========================================================
-- 9. BOOKING INVITES - RESPONSE TIMESTAMP CONSISTENCY
-- =========================================================

ALTER TABLE app.booking_invites
DROP CONSTRAINT IF EXISTS chk_booking_invites_response_timestamps;

ALTER TABLE app.booking_invites
ADD CONSTRAINT chk_booking_invites_response_timestamps
CHECK (
    (status <> 'ACCEPTED' OR accepted_at IS NOT NULL)
    AND
    (status <> 'DECLINED' OR declined_at IS NOT NULL)
);

COMMIT;

BEGIN;

-- =========================================================
-- 10. PREVENT DUPLICATE ACTIVE INVITES
-- =========================================================

CREATE UNIQUE INDEX IF NOT EXISTS uq_booking_invites_active_invite
ON app.booking_invites (booking_order_id, invited_user_id)
WHERE status IN ('PENDING', 'ACCEPTED');

COMMIT;

BEGIN;

-- =========================================================
-- 11. INDEX FOR MY INVITED BOOKINGS
-- =========================================================

CREATE INDEX IF NOT EXISTS idx_booking_invites_invited_user_status
ON app.booking_invites(invited_user_id, status);

COMMIT;

BEGIN;

-- =========================================================
-- 12. INDEX FOR HOST MANAGING INVITES
-- =========================================================

CREATE INDEX IF NOT EXISTS idx_booking_invites_booking_order_status
ON app.booking_invites(booking_order_id, status);

COMMIT;

BEGIN;

-- =========================================================
-- 13. PREVENT DUPLICATE PARTICIPANTS IN SAME BOOKING
-- =========================================================

CREATE UNIQUE INDEX IF NOT EXISTS uq_booking_participants_order_user
ON app.booking_participants(booking_order_id, user_id);

COMMIT;

BEGIN;

-- =========================================================
-- 14. PAYMENT TRANSACTION REFERENCE UNIQUENESS
-- =========================================================

CREATE UNIQUE INDEX IF NOT EXISTS uq_payment_transactions_txn_ref
ON app.payment_transactions(txn_ref);

COMMIT;