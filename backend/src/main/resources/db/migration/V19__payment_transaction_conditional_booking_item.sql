ALTER TABLE app.payment_transactions
    ALTER COLUMN booking_item_id DROP NOT NULL;

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM pg_constraint
        WHERE conname = 'chk_payment_transactions_booking_item_for_booking_types'
          AND conrelid = 'app.payment_transactions'::regclass
    ) THEN
        ALTER TABLE app.payment_transactions
            ADD CONSTRAINT chk_payment_transactions_booking_item_for_booking_types
            CHECK (
                transaction_type::text NOT IN ('DEPOSIT', 'INVITE_SHARE', 'FINAL_CHARGE', 'REFUND')
                OR booking_item_id IS NOT NULL
            )
            NOT VALID;
    END IF;

    IF NOT EXISTS (
        SELECT 1
        FROM pg_constraint
        WHERE conname = 'chk_payment_transactions_membership_subscription_for_membership'
          AND conrelid = 'app.payment_transactions'::regclass
    ) THEN
        ALTER TABLE app.payment_transactions
            ADD CONSTRAINT chk_payment_transactions_membership_subscription_for_membership
            CHECK (
                transaction_type::text <> 'MEMBERSHIP'
                OR membership_subscription_id IS NOT NULL
            )
            NOT VALID;
    END IF;
END $$;
