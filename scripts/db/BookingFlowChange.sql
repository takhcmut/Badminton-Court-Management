-- =========================================================
-- 1) CREATE booking_order_representatives
-- =========================================================
CREATE TABLE IF NOT EXISTS app.booking_order_representatives (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    booking_order_id uuid NOT NULL,
    representative_user_id uuid NOT NULL,
    represented_user_id uuid NOT NULL,
    note text,
    cancelled_at timestamp with time zone,
    cancellation_reason text,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL,
    CONSTRAINT pk_booking_order_representatives PRIMARY KEY (id),
    CONSTRAINT uq_booking_order_representatives_booking_order UNIQUE (booking_order_id),
    CONSTRAINT chk_booking_order_representatives_users_diff
        CHECK (representative_user_id <> represented_user_id),
    CONSTRAINT fk_bor_booking_order
        FOREIGN KEY (booking_order_id)
        REFERENCES app.booking_orders(id)
        ON DELETE CASCADE,
    CONSTRAINT fk_bor_representative_user
        FOREIGN KEY (representative_user_id)
        REFERENCES app.auth_users(id),
    CONSTRAINT fk_bor_represented_user
        FOREIGN KEY (represented_user_id)
        REFERENCES app.auth_users(id)
);

CREATE INDEX IF NOT EXISTS idx_bor_booking_order_id
    ON app.booking_order_representatives(booking_order_id);

CREATE INDEX IF NOT EXISTS idx_bor_representative_user_id
    ON app.booking_order_representatives(representative_user_id);

CREATE INDEX IF NOT EXISTS idx_bor_represented_user_id
    ON app.booking_order_representatives(represented_user_id);


-- =========================================================
-- 2) BỔ SUNG cancel fields cho booking_participants
--    (nếu chưa có)
-- =========================================================
ALTER TABLE app.booking_participants
    ADD COLUMN IF NOT EXISTS cancelled_at timestamp with time zone,
    ADD COLUMN IF NOT EXISTS cancellation_reason text;


-- =========================================================
-- 3) BỔ SUNG cancel fields cho booking_order_representatives
--    (an toàn nếu bảng đã tồn tại từ trước chưa có 2 cột này)
-- =========================================================
ALTER TABLE app.booking_order_representatives
    ADD COLUMN IF NOT EXISTS cancelled_at timestamp with time zone,
    ADD COLUMN IF NOT EXISTS cancellation_reason text;


-- =========================================================
-- 4) OPTIONAL: đảm bảo FK booking_participants -> booking_orders
--    có ON DELETE CASCADE
--    Lưu ý: tên constraint cũ có thể khác tùy hệ thống.
--    Nếu DB bạn đã có FK đúng rồi thì có thể bỏ đoạn này.
-- =========================================================
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM pg_constraint
        WHERE conname = 'fk_booking_participants_order'
    ) THEN
        ALTER TABLE app.booking_participants
        ADD CONSTRAINT fk_booking_participants_order
        FOREIGN KEY (booking_order_id)
        REFERENCES app.booking_orders(id)
        ON DELETE CASCADE;
    END IF;
END $$;


-- =========================================================
-- 5) Trigger set_updated_at cho booking_order_representatives
-- =========================================================
DROP TRIGGER IF EXISTS trg_booking_order_representatives_set_updated_at
ON app.booking_order_representatives;

CREATE TRIGGER trg_booking_order_representatives_set_updated_at
BEFORE UPDATE ON app.booking_order_representatives
FOR EACH ROW
EXECUTE FUNCTION app.set_updated_at();


-- =========================================================
-- 6) SOFT-CASCADE khi booking_orders bị CANCELLED
--    - participant bị mark cancelled
--    - representative bị mark cancelled
--    - invite pending bị chuyển CANCELLED
-- =========================================================
CREATE OR REPLACE FUNCTION app.tg_booking_order_cancel_cascade()
RETURNS trigger
LANGUAGE plpgsql
AS $$
BEGIN
    IF TG_OP = 'UPDATE'
       AND NEW.status = 'CANCELLED'
       AND (OLD.status IS DISTINCT FROM NEW.status) THEN

        -- Cascade cho participants
        UPDATE app.booking_participants
        SET cancelled_at = COALESCE(cancelled_at, NEW.cancelled_at, now()),
            cancellation_reason = COALESCE(
                cancellation_reason,
                NEW.cancellation_reason,
                'BOOKING_ORDER_CANCELLED'
            )
        WHERE booking_order_id = NEW.id
          AND cancelled_at IS NULL;

        -- Cascade cho representatives
        UPDATE app.booking_order_representatives
        SET cancelled_at = COALESCE(cancelled_at, NEW.cancelled_at, now()),
            cancellation_reason = COALESCE(
                cancellation_reason,
                NEW.cancellation_reason,
                'BOOKING_ORDER_CANCELLED'
            )
        WHERE booking_order_id = NEW.id
          AND cancelled_at IS NULL;

        -- Cascade cho invites
        UPDATE app.booking_invites
        SET cancelled_at = COALESCE(cancelled_at, NEW.cancelled_at, now()),
            cancellation_reason = COALESCE(
                cancellation_reason,
                NEW.cancellation_reason,
                'BOOKING_ORDER_CANCELLED'
            ),
            status = CASE
                        WHEN status = 'PENDING'
                        THEN 'CANCELLED'::app.booking_invite_status
                        ELSE status
                     END
        WHERE booking_order_id = NEW.id
          AND cancelled_at IS NULL;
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


-- =========================================================
-- 7) INDEX thêm cho query/cascade nhanh hơn
-- =========================================================
CREATE INDEX IF NOT EXISTS idx_booking_participants_booking_order_cancelled
    ON app.booking_participants(booking_order_id, cancelled_at);

CREATE INDEX IF NOT EXISTS idx_booking_invites_booking_order_status_cancelled
    ON app.booking_invites(booking_order_id, status, cancelled_at);

CREATE INDEX IF NOT EXISTS idx_booking_orders_status_cancelled
    ON app.booking_orders(status, cancelled_at);