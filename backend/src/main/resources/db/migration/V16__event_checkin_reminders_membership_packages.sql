ALTER TABLE app.event_registrations
    ADD COLUMN IF NOT EXISTS checked_in_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS checked_in_by UUID REFERENCES app.auth_users(id) ON DELETE SET NULL;

CREATE INDEX IF NOT EXISTS idx_event_registrations_checked_in
    ON app.event_registrations(event_id, checked_in_at);

CREATE TABLE IF NOT EXISTS app.membership_packages (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    owner_user_id UUID NOT NULL REFERENCES app.auth_users(id) ON DELETE CASCADE,
    name VARCHAR(150) NOT NULL,
    description TEXT,
    price NUMERIC(12, 0) NOT NULL DEFAULT 0,
    duration_days INTEGER NOT NULL,
    discount_percent INTEGER NOT NULL DEFAULT 0,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT chk_membership_packages_duration CHECK (duration_days > 0),
    CONSTRAINT chk_membership_packages_discount CHECK (discount_percent BETWEEN 0 AND 100),
    CONSTRAINT chk_membership_packages_price CHECK (price >= 0)
);

CREATE INDEX IF NOT EXISTS idx_membership_packages_owner_created
    ON app.membership_packages(owner_user_id, created_at DESC);

CREATE INDEX IF NOT EXISTS idx_membership_packages_active
    ON app.membership_packages(active, created_at DESC);

CREATE TABLE IF NOT EXISTS app.membership_subscriptions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    package_id UUID NOT NULL REFERENCES app.membership_packages(id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES app.auth_users(id) ON DELETE CASCADE,
    status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    starts_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    expires_at TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT chk_membership_subscriptions_status CHECK (status IN ('ACTIVE', 'EXPIRED', 'CANCELLED'))
);

CREATE INDEX IF NOT EXISTS idx_membership_subscriptions_user_status
    ON app.membership_subscriptions(user_id, status, expires_at DESC);

CREATE INDEX IF NOT EXISTS idx_membership_subscriptions_package
    ON app.membership_subscriptions(package_id);
