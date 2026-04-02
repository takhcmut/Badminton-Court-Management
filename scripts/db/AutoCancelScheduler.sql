BEGIN;

-- =========================================================
-- 1) ENSURE CANCEL FIELDS / INDEXES NEEDED BY SOFT-CASCADE
-- =========================================================

ALTER TABLE app.booking_participants
    ADD COLUMN IF NOT EXISTS cancelled_at timestamptz,
    ADD COLUMN IF NOT EXISTS cancellation_reason text;

ALTER TABLE app.booking_item_representatives
    ADD COLUMN IF NOT EXISTS cancelled_at timestamptz,
    ADD COLUMN IF NOT EXISTS cancellation_reason text;

ALTER TABLE app.booking_invites
    ADD COLUMN IF NOT EXISTS cancelled_at timestamptz,
    ADD COLUMN IF NOT EXISTS cancellation_reason text;

CREATE INDEX IF NOT EXISTS idx_booking_participants_booking_item_cancelled
    ON app.booking_participants(booking_item_id, cancelled_at);

CREATE INDEX IF NOT EXISTS idx_booking_item_representatives_item_cancelled
    ON app.booking_item_representatives(booking_item_id, cancelled_at);

CREATE INDEX IF NOT EXISTS idx_booking_invites_booking_item_status_cancelled
    ON app.booking_invites(booking_item_id, status, cancelled_at);

CREATE INDEX IF NOT EXISTS idx_booking_items_order_id
    ON app.booking_items(booking_order_id);

CREATE INDEX IF NOT EXISTS idx_booking_orders_status_cancelled
    ON app.booking_orders(status, cancelled_at);

-- =========================================================
-- 2) UPDATED_AT TRIGGER FOR booking_item_representatives
-- =========================================================

DROP TRIGGER IF EXISTS trg_booking_item_representatives_set_updated_at
ON app.booking_item_representatives;

CREATE TRIGGER trg_booking_item_representatives_set_updated_at
BEFORE UPDATE ON app.booking_item_representatives
FOR EACH ROW
EXECUTE FUNCTION app.set_updated_at();

-- =========================================================
-- 3) SOFT-CASCADE WHEN booking_items BECOME CANCELLED
--    - participants of item -> mark cancelled
--    - item representatives -> mark cancelled
--    - pending invites of item -> CANCELLED
-- =========================================================

CREATE OR REPLACE FUNCTION app.tg_booking_item_cancel_cascade()
RETURNS trigger
LANGUAGE plpgsql
AS $$
BEGIN
    IF TG_OP = 'UPDATE'
       AND NEW.status = 'CANCELLED'
       AND (OLD.status IS DISTINCT FROM NEW.status) THEN

        -- Cascade participants by booking_item_id
        UPDATE app.booking_participants bp
        SET cancelled_at = COALESCE(bp.cancelled_at, NEW.cancelled_at, now()),
            cancellation_reason = COALESCE(
                bp.cancellation_reason,
                NEW.cancellation_reason,
                'BOOKING_ITEM_CANCELLED'
            )
        WHERE bp.booking_item_id = NEW.id
          AND bp.cancelled_at IS NULL;

        -- Cascade item representatives
        UPDATE app.booking_item_representatives bir
        SET cancelled_at = COALESCE(bir.cancelled_at, NEW.cancelled_at, now()),
            cancellation_reason = COALESCE(
                bir.cancellation_reason,
                NEW.cancellation_reason,
                'BOOKING_ITEM_CANCELLED'
            )
        WHERE bir.booking_item_id = NEW.id
          AND bir.cancelled_at IS NULL;

        -- Cascade invites of item
        UPDATE app.booking_invites bi
        SET cancelled_at = COALESCE(bi.cancelled_at, NEW.cancelled_at, now()),
            cancellation_reason = COALESCE(
                bi.cancellation_reason,
                NEW.cancellation_reason,
                'BOOKING_ITEM_CANCELLED'
            ),
            status = CASE
                        WHEN bi.status = 'PENDING'
                        THEN 'CANCELLED'::app.booking_invite_status
                        ELSE bi.status
                     END
        WHERE bi.booking_item_id = NEW.id
          AND bi.cancelled_at IS NULL;
    END IF;

    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_booking_item_cancel_cascade
ON app.booking_items;

CREATE TRIGGER trg_booking_item_cancel_cascade
AFTER UPDATE ON app.booking_items
FOR EACH ROW
EXECUTE FUNCTION app.tg_booking_item_cancel_cascade();

-- =========================================================
-- 4) SOFT-CASCADE WHEN booking_orders BECOME CANCELLED
--    NOTE:
--    - This supports full-order cancel
--    - Item-level cancel is handled separately by trigger above
--    - We do not force booking_items.status here; we only cleanup
--      dependents tied to items in the order
-- =========================================================

CREATE OR REPLACE FUNCTION app.tg_booking_order_cancel_cascade()
RETURNS trigger
LANGUAGE plpgsql
AS $$
BEGIN
    IF TG_OP = 'UPDATE'
       AND NEW.status = 'CANCELLED'
       AND (OLD.status IS DISTINCT FROM NEW.status) THEN

        -- Cascade participants through items of the order
        UPDATE app.booking_participants bp
        SET cancelled_at = COALESCE(bp.cancelled_at, NEW.cancelled_at, now()),
            cancellation_reason = COALESCE(
                bp.cancellation_reason,
                NEW.cancellation_reason,
                'BOOKING_ORDER_CANCELLED'
            )
        WHERE bp.cancelled_at IS NULL
          AND bp.booking_item_id IN (
              SELECT i.id
              FROM app.booking_items i
              WHERE i.booking_order_id = NEW.id
          );

        -- Cascade item representatives through items of the order
        UPDATE app.booking_item_representatives bir
        SET cancelled_at = COALESCE(bir.cancelled_at, NEW.cancelled_at, now()),
            cancellation_reason = COALESCE(
                bir.cancellation_reason,
                NEW.cancellation_reason,
                'BOOKING_ORDER_CANCELLED'
            )
        WHERE bir.cancelled_at IS NULL
          AND bir.booking_item_id IN (
              SELECT i.id
              FROM app.booking_items i
              WHERE i.booking_order_id = NEW.id
          );

        -- Cascade invites through items of the order
        UPDATE app.booking_invites inv
        SET cancelled_at = COALESCE(inv.cancelled_at, NEW.cancelled_at, now()),
            cancellation_reason = COALESCE(
                inv.cancellation_reason,
                NEW.cancellation_reason,
                'BOOKING_ORDER_CANCELLED'
            ),
            status = CASE
                        WHEN inv.status = 'PENDING'
                        THEN 'CANCELLED'::app.booking_invite_status
                        ELSE inv.status
                     END
        WHERE inv.cancelled_at IS NULL
          AND inv.booking_item_id IN (
              SELECT i.id
              FROM app.booking_items i
              WHERE i.booking_order_id = NEW.id
          );
    END IF;

    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_booking_order_cancel_cascade
ON app.booking_orders;

CREATE TRIGGER trg_booking_order_cancel_cascade
AFTER UPDATE ON app.booking_orders
FOR EACH ROW
EXECUTE FUNCTION app.tg_booking_order_cancel_cascade();

COMMIT;