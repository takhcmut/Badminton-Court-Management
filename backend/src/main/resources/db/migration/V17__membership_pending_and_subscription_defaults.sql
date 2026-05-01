ALTER TABLE app.event_notification_subscriptions
    ALTER COLUMN subscribed SET DEFAULT FALSE;

DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM pg_constraint
        WHERE conname = 'chk_membership_subscriptions_status'
          AND conrelid = 'app.membership_subscriptions'::regclass
    ) THEN
        ALTER TABLE app.membership_subscriptions
            DROP CONSTRAINT chk_membership_subscriptions_status;
    END IF;

    ALTER TABLE app.membership_subscriptions
        ADD CONSTRAINT chk_membership_subscriptions_status
        CHECK (status IN ('PENDING', 'ACTIVE', 'EXPIRED', 'CANCELLED'));
END $$;
