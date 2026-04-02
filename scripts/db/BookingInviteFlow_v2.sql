BEGIN;

-- =========================================================
-- 0) ENSURE payment type INVITE_SHARE
-- =========================================================
DO $$
BEGIN
    BEGIN
        ALTER TYPE app.payment_transaction_type ADD VALUE IF NOT EXISTS 'INVITE_SHARE';
    EXCEPTION
        WHEN duplicate_object THEN NULL;
    END;
END $$;

-- =========================================================
-- 1) MOVE SHARE CONFIG FROM booking_orders -> booking_items
-- =========================================================
ALTER TABLE app.booking_items
    ADD COLUMN IF NOT EXISTS target_player_count integer,
    ADD COLUMN IF NOT EXISTS player_count_locked boolean NOT NULL DEFAULT false,
    ADD COLUMN IF NOT EXISTS share_amount numeric(18,0);

ALTER TABLE app.booking_items
    DROP CONSTRAINT IF EXISTS chk_booking_items_target_player_count;

ALTER TABLE app.booking_items
    ADD CONSTRAINT chk_booking_items_target_player_count
    CHECK (
        target_player_count IS NULL
        OR target_player_count IN (1,2,4,6,8)
    );

UPDATE app.booking_items bi
SET
    target_player_count = COALESCE(bi.target_player_count, bo.target_player_count),
    player_count_locked = COALESCE(bi.player_count_locked, bo.player_count_locked, false),
    share_amount = COALESCE(bi.share_amount, bo.share_amount)
FROM app.booking_orders bo
WHERE bi.booking_order_id = bo.id;

-- =========================================================
-- 2) CREATE booking_item_representatives
-- =========================================================
CREATE TABLE IF NOT EXISTS app.booking_item_representatives (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    booking_item_id uuid NOT NULL,
    representative_user_id uuid NOT NULL,
    note text,
    cancelled_at timestamptz,
    cancellation_reason text,
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT pk_booking_item_representatives PRIMARY KEY (id),
    CONSTRAINT uq_booking_item_representatives_item UNIQUE (booking_item_id),
    CONSTRAINT fk_bir_booking_item
        FOREIGN KEY (booking_item_id)
        REFERENCES app.booking_items(id)
        ON DELETE CASCADE,
    CONSTRAINT fk_bir_representative_user
        FOREIGN KEY (representative_user_id)
        REFERENCES app.auth_users(id)
);

CREATE INDEX IF NOT EXISTS idx_bir_booking_item_id
ON app.booking_item_representatives(booking_item_id);

CREATE INDEX IF NOT EXISTS idx_bir_representative_user_id
ON app.booking_item_representatives(representative_user_id);

-- =========================================================
-- 3) MIGRATE booking_order_representatives
-- =========================================================
INSERT INTO app.booking_item_representatives (
    id,
    booking_item_id,
    representative_user_id,
    note,
    cancelled_at,
    cancellation_reason,
    created_at,
    updated_at
)
SELECT
    gen_random_uuid(),
    bi.id,
    bor.representative_user_id,
    bor.note,
    bor.cancelled_at,
    bor.cancellation_reason,
    COALESCE(bor.created_at, now()),
    COALESCE(bor.updated_at, now())
FROM app.booking_order_representatives bor
JOIN app.booking_items bi
    ON bi.booking_order_id = bor.booking_order_id
LEFT JOIN app.booking_item_representatives bir
    ON bir.booking_item_id = bi.id
WHERE bir.id IS NULL;

-- =========================================================
-- 4) NORMALIZE booking_invites -> booking_item
-- =========================================================
ALTER TABLE app.booking_invites
    ADD COLUMN IF NOT EXISTS booking_item_id uuid;

INSERT INTO app.booking_invites (
    id,
    booking_item_id,
    invited_user_id,
    invited_by_user_id,
    status,
    message,
    accepted_at,
    declined_at,
    cancelled_at,
    cancellation_reason,
    created_at,
    updated_at
)
SELECT
    gen_random_uuid(),
    bi.id,
    inv.invited_user_id,
    inv.invited_by_user_id,
    inv.status,
    inv.message,
    inv.accepted_at,
    inv.declined_at,
    inv.cancelled_at,
    inv.cancellation_reason,
    inv.created_at,
    inv.updated_at
FROM app.booking_invites inv
JOIN app.booking_items bi
    ON bi.booking_order_id = inv.booking_order_id
LEFT JOIN app.booking_invites x
    ON x.booking_item_id = bi.id
   AND x.invited_user_id = inv.invited_user_id
WHERE inv.booking_item_id IS NULL
  AND inv.booking_order_id IS NOT NULL
  AND x.id IS NULL;

UPDATE app.booking_invites inv
SET booking_item_id = bi.id
FROM app.booking_items bi
WHERE inv.booking_item_id IS NULL
  AND inv.booking_order_id = bi.booking_order_id
  AND (
      SELECT COUNT(*)
      FROM app.booking_items bi2
      WHERE bi2.booking_order_id = inv.booking_order_id
  ) = 1;

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint
        WHERE conname = 'fk_booking_invites_booking_item'
    ) THEN
        ALTER TABLE app.booking_invites
        ADD CONSTRAINT fk_booking_invites_booking_item
        FOREIGN KEY (booking_item_id)
        REFERENCES app.booking_items(id)
        ON DELETE CASCADE;
    END IF;
END $$;

-- Drop unique cũ gây lỗi re-invite
ALTER TABLE app.booking_invites
    DROP CONSTRAINT IF EXISTS uq_booking_invite_unique;

DROP INDEX IF EXISTS app.uq_booking_invite_unique;
DROP INDEX IF EXISTS app.uq_booking_invites_active_invite;
DROP INDEX IF EXISTS app.uq_booking_invites_order_user;
DROP INDEX IF EXISTS app.uq_booking_invites_booking_order_id_invited_user_id;
DROP INDEX IF EXISTS app.uq_booking_invites_active_item_invite;

-- Dọn dữ liệu trùng active invite nếu có
WITH ranked AS (
    SELECT
        id,
        booking_item_id,
        invited_user_id,
        ROW_NUMBER() OVER (
            PARTITION BY booking_item_id, invited_user_id
            ORDER BY created_at DESC, id DESC
        ) AS rn
    FROM app.booking_invites
    WHERE cancelled_at IS NULL
      AND status IN ('PENDING', 'ACCEPTED')
      AND booking_item_id IS NOT NULL
)
DELETE FROM app.booking_invites bi
WHERE bi.id IN (
    SELECT id
    FROM ranked
    WHERE rn > 1
);

CREATE INDEX IF NOT EXISTS idx_booking_invites_booking_item_id
ON app.booking_invites(booking_item_id);

CREATE INDEX IF NOT EXISTS idx_booking_invites_invited_user_id
ON app.booking_invites(invited_user_id);

CREATE UNIQUE INDEX IF NOT EXISTS uq_booking_invite_active
ON app.booking_invites (booking_item_id, invited_user_id)
WHERE booking_item_id IS NOT NULL
  AND cancelled_at IS NULL
  AND status IN ('PENDING', 'ACCEPTED');

-- =========================================================
-- 5) NORMALIZE booking_participants -> booking_item
-- =========================================================
ALTER TABLE app.booking_participants
    ADD COLUMN IF NOT EXISTS booking_item_id uuid;

DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM information_schema.columns
        WHERE table_schema = 'app'
          AND table_name = 'booking_participants'
          AND column_name = 'booking_order_id'
    ) THEN
        UPDATE app.booking_participants bp
        SET booking_item_id = bi.id
        FROM app.booking_items bi
        WHERE bp.booking_item_id IS NULL
          AND bp.booking_order_id = bi.booking_order_id
          AND (
              SELECT COUNT(*)
              FROM app.booking_items bi2
              WHERE bi2.booking_order_id = bp.booking_order_id
          ) = 1;
    END IF;
END $$;

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint
        WHERE conname = 'fk_booking_participants_booking_item'
    ) THEN
        ALTER TABLE app.booking_participants
        ADD CONSTRAINT fk_booking_participants_booking_item
        FOREIGN KEY (booking_item_id)
        REFERENCES app.booking_items(id)
        ON DELETE CASCADE;
    END IF;
END $$;

DROP INDEX IF EXISTS app.uq_booking_participants_order_user;

CREATE UNIQUE INDEX IF NOT EXISTS uq_booking_participants_item_user_v2
ON app.booking_participants(booking_item_id, user_id);

CREATE INDEX IF NOT EXISTS idx_booking_participants_booking_item_cancelled
ON app.booking_participants(booking_item_id, cancelled_at);

DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM information_schema.columns
        WHERE table_schema = 'app'
          AND table_name = 'booking_participants'
          AND column_name = 'booking_order_id'
    ) THEN
        ALTER TABLE app.booking_participants
        DROP CONSTRAINT IF EXISTS booking_participants_booking_order_id_fkey;

        ALTER TABLE app.booking_participants
        DROP COLUMN IF EXISTS booking_order_id;
    END IF;
END $$;

-- =========================================================
-- 6) NORMALIZE payment_transactions -> booking_item
-- =========================================================
ALTER TABLE app.payment_transactions
    ADD COLUMN IF NOT EXISTS booking_item_id uuid;

INSERT INTO app.payment_transactions (
    id,
    booking_item_id,
    booking_invite_id,
    provider,
    txn_ref,
    amount,
    status,
    payment_url,
    order_info,
    vnp_transaction_no,
    bank_code,
    response_code,
    transaction_status,
    transaction_type,
    paid_at,
    raw_response,
    created_at,
    updated_at
)
SELECT
    gen_random_uuid(),
    bi.id,
    pt.booking_invite_id,
    pt.provider,
    pt.txn_ref || '_' || substr(replace(bi.id::text, '-', ''), 1, 8),
    pt.amount,
    pt.status,
    pt.payment_url,
    pt.order_info,
    pt.vnp_transaction_no,
    pt.bank_code,
    pt.response_code,
    pt.transaction_status,
    pt.transaction_type,
    pt.paid_at,
    pt.raw_response,
    pt.created_at,
    pt.updated_at
FROM app.payment_transactions pt
JOIN app.booking_items bi
    ON bi.booking_order_id = pt.booking_order_id
LEFT JOIN app.payment_transactions x
    ON x.booking_item_id = bi.id
   AND x.transaction_type = pt.transaction_type
   AND x.txn_ref = pt.txn_ref || '_' || substr(replace(bi.id::text, '-', ''), 1, 8)
WHERE pt.booking_item_id IS NULL
  AND pt.booking_order_id IS NOT NULL
  AND x.id IS NULL;

UPDATE app.payment_transactions pt
SET booking_item_id = bi.id
FROM app.booking_items bi
WHERE pt.booking_item_id IS NULL
  AND pt.booking_order_id = bi.booking_order_id
  AND (
      SELECT COUNT(*)
      FROM app.booking_items bi2
      WHERE bi2.booking_order_id = pt.booking_order_id
  ) = 1;

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint
        WHERE conname = 'fk_payment_transactions_booking_item'
    ) THEN
        ALTER TABLE app.payment_transactions
        ADD CONSTRAINT fk_payment_transactions_booking_item
        FOREIGN KEY (booking_item_id)
        REFERENCES app.booking_items(id)
        ON DELETE CASCADE;
    END IF;
END $$;

CREATE INDEX IF NOT EXISTS idx_payment_transactions_booking_item_id
ON app.payment_transactions(booking_item_id);

DROP INDEX IF EXISTS app.idx_payment_transactions_booking_order_id;
DROP INDEX IF EXISTS app.uq_payment_invite;

CREATE UNIQUE INDEX IF NOT EXISTS uq_payment_invite_once
ON app.payment_transactions(booking_invite_id, transaction_type)
WHERE booking_invite_id IS NOT NULL
  AND transaction_type = 'INVITE_SHARE';

ALTER TABLE app.booking_participants
DROP CONSTRAINT IF EXISTS booking_participants_booking_order_id_fkey;

ALTER TABLE app.booking_participants
DROP COLUMN IF EXISTS booking_order_id;

COMMIT;