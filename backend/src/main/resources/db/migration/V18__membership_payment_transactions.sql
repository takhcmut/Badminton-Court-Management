ALTER TYPE app.payment_transaction_type
    ADD VALUE IF NOT EXISTS 'MEMBERSHIP';

ALTER TABLE app.payment_transactions
    ADD COLUMN IF NOT EXISTS membership_subscription_id UUID;

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM pg_constraint
        WHERE conname = 'fk_payment_transactions_membership_subscription'
          AND conrelid = 'app.payment_transactions'::regclass
    ) THEN
        ALTER TABLE app.payment_transactions
            ADD CONSTRAINT fk_payment_transactions_membership_subscription
            FOREIGN KEY (membership_subscription_id)
            REFERENCES app.membership_subscriptions(id);
    END IF;
END $$;

CREATE INDEX IF NOT EXISTS idx_payment_transactions_membership_subscription_id
    ON app.payment_transactions(membership_subscription_id);
