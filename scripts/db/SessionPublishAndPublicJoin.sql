BEGIN;

DO $$
BEGIN
    BEGIN
        ALTER TYPE app.payment_transaction_type ADD VALUE IF NOT EXISTS 'INVITE_SHARE';
    EXCEPTION
        WHEN duplicate_object THEN NULL;
    END;
END $$;

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM pg_type t
        JOIN pg_namespace n ON n.oid = t.typnamespace
        WHERE t.typname = 'booking_participant_source'
          AND n.nspname = 'app'
    ) THEN
        CREATE TYPE app.booking_participant_source AS ENUM ('HOST_INVITED', 'PUBLIC_JOIN');
    END IF;
END $$;

ALTER TABLE app.booking_items
    ADD COLUMN IF NOT EXISTS find_player_published boolean NOT NULL DEFAULT false,
    ADD COLUMN IF NOT EXISTS find_player_published_at timestamptz,
    ADD COLUMN IF NOT EXISTS find_player_published_by uuid;

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint
        WHERE conname = 'fk_booking_items_find_player_published_by'
    ) THEN
        ALTER TABLE app.booking_items
        ADD CONSTRAINT fk_booking_items_find_player_published_by
        FOREIGN KEY (find_player_published_by)
        REFERENCES app.auth_users(id)
        ON DELETE SET NULL;
    END IF;
END $$;

ALTER TABLE app.booking_invites
    ADD COLUMN IF NOT EXISTS source app.booking_participant_source,
    ADD COLUMN IF NOT EXISTS share_payment_status app.payment_status NOT NULL DEFAULT 'UNPAID',
    ADD COLUMN IF NOT EXISTS payment_due_at timestamptz,
    ADD COLUMN IF NOT EXISTS confirmed_by_user_id uuid,
    ADD COLUMN IF NOT EXISTS rejected_by_user_id uuid,
    ADD COLUMN IF NOT EXISTS cancelled_by_user_id uuid,
    ADD COLUMN IF NOT EXISTS rejection_reason text;

UPDATE app.booking_invites
SET source = COALESCE(source, 'HOST_INVITED'::app.booking_participant_source)
WHERE source IS NULL;

ALTER TABLE app.booking_invites
    ALTER COLUMN source SET NOT NULL;

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'fk_booking_invites_confirmed_by_user') THEN
        ALTER TABLE app.booking_invites
        ADD CONSTRAINT fk_booking_invites_confirmed_by_user
        FOREIGN KEY (confirmed_by_user_id) REFERENCES app.auth_users(id) ON DELETE SET NULL;
    END IF;

    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'fk_booking_invites_rejected_by_user') THEN
        ALTER TABLE app.booking_invites
        ADD CONSTRAINT fk_booking_invites_rejected_by_user
        FOREIGN KEY (rejected_by_user_id) REFERENCES app.auth_users(id) ON DELETE SET NULL;
    END IF;

    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'fk_booking_invites_cancelled_by_user') THEN
        ALTER TABLE app.booking_invites
        ADD CONSTRAINT fk_booking_invites_cancelled_by_user
        FOREIGN KEY (cancelled_by_user_id) REFERENCES app.auth_users(id) ON DELETE SET NULL;
    END IF;
END $$;

WITH invite_share_rollup AS (
    SELECT
        pt.booking_invite_id,
        CASE
            WHEN bool_or(pt.status = 'PAID') THEN 'PAID'
            WHEN bool_or(pt.status = 'PENDING') THEN 'PENDING'
            WHEN bool_or(pt.status = 'FAILED') THEN 'FAILED'
            WHEN bool_or(pt.status = 'CANCELLED') THEN 'CANCELLED'
            ELSE 'UNPAID'
        END AS derived_status
    FROM app.payment_transactions pt
    WHERE pt.booking_invite_id IS NOT NULL
      AND pt.transaction_type = 'INVITE_SHARE'
    GROUP BY pt.booking_invite_id
)
UPDATE app.booking_invites bi
SET share_payment_status = r.derived_status::app.payment_status
FROM invite_share_rollup r
WHERE bi.id = r.booking_invite_id;

UPDATE app.booking_invites
SET share_payment_status = 'PAID'::app.payment_status
WHERE status = 'ACCEPTED'
  AND cancelled_at IS NULL
  AND share_payment_status = 'UNPAID'::app.payment_status;

DROP INDEX IF EXISTS app.uq_booking_invite_unique;
DROP INDEX IF EXISTS app.uq_booking_invite_active;

CREATE UNIQUE INDEX IF NOT EXISTS uq_booking_invite_active
    ON app.booking_invites(booking_item_id, invited_user_id)
    WHERE booking_item_id IS NOT NULL
      AND cancelled_at IS NULL
      AND status IN ('PENDING', 'ACCEPTED');

CREATE INDEX IF NOT EXISTS idx_booking_items_find_player_visible
    ON app.booking_items(find_player_published, start_time)
    WHERE cancelled_at IS NULL;

CREATE INDEX IF NOT EXISTS idx_booking_invites_item_source_status
    ON app.booking_invites(booking_item_id, source, status, cancelled_at);

CREATE INDEX IF NOT EXISTS idx_booking_invites_item_payment_status
    ON app.booking_invites(booking_item_id, share_payment_status, status, cancelled_at);

CREATE INDEX IF NOT EXISTS idx_booking_invites_user_source_status
    ON app.booking_invites(invited_user_id, source, status, cancelled_at);

CREATE INDEX IF NOT EXISTS idx_booking_invites_confirmed_due_at
    ON app.booking_invites(payment_due_at)
    WHERE cancelled_at IS NULL
      AND status = 'ACCEPTED';

COMMIT;
