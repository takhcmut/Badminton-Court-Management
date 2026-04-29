CREATE EXTENSION IF NOT EXISTS pgcrypto;

CREATE SCHEMA IF NOT EXISTS app;

CREATE TABLE IF NOT EXISTS app.court_reviews (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    booking_item_id UUID REFERENCES app.booking_items(id) ON DELETE SET NULL,
    court_id UUID NOT NULL REFERENCES app.courts(id) ON DELETE CASCADE,
    user_id UUID REFERENCES app.auth_users(id) ON DELETE CASCADE,
    rating SMALLINT NOT NULL,
    court_quality_rating SMALLINT,
    lighting_rating SMALLINT,
    cleanliness_rating SMALLINT,
    staff_service_rating SMALLINT,
    amenities_rating SMALLINT,
    value_for_money_rating SMALLINT,
    tags JSONB NOT NULL DEFAULT '[]'::jsonb,
    comment TEXT,
    status VARCHAR(30) NOT NULL DEFAULT 'published',
    is_pinned BOOLEAN NOT NULL DEFAULT FALSE,
    owner_reply_message TEXT,
    owner_reply_created_at TIMESTAMPTZ,
    owner_reply_updated_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT chk_court_reviews_rating CHECK (rating BETWEEN 1 AND 5),
    CONSTRAINT chk_court_reviews_status CHECK (status IN ('published', 'hidden')),
    CONSTRAINT chk_court_reviews_detail_court_quality CHECK (court_quality_rating IS NULL OR court_quality_rating BETWEEN 1 AND 5),
    CONSTRAINT chk_court_reviews_detail_lighting CHECK (lighting_rating IS NULL OR lighting_rating BETWEEN 1 AND 5),
    CONSTRAINT chk_court_reviews_detail_cleanliness CHECK (cleanliness_rating IS NULL OR cleanliness_rating BETWEEN 1 AND 5),
    CONSTRAINT chk_court_reviews_detail_staff CHECK (staff_service_rating IS NULL OR staff_service_rating BETWEEN 1 AND 5),
    CONSTRAINT chk_court_reviews_detail_amenities CHECK (amenities_rating IS NULL OR amenities_rating BETWEEN 1 AND 5),
    CONSTRAINT chk_court_reviews_detail_value CHECK (value_for_money_rating IS NULL OR value_for_money_rating BETWEEN 1 AND 5)
);

ALTER TABLE app.court_reviews
    ADD COLUMN IF NOT EXISTS booking_item_id UUID REFERENCES app.booking_items(id) ON DELETE SET NULL,
    ADD COLUMN IF NOT EXISTS user_id UUID REFERENCES app.auth_users(id) ON DELETE CASCADE,
    ADD COLUMN IF NOT EXISTS court_quality_rating SMALLINT,
    ADD COLUMN IF NOT EXISTS lighting_rating SMALLINT,
    ADD COLUMN IF NOT EXISTS cleanliness_rating SMALLINT,
    ADD COLUMN IF NOT EXISTS staff_service_rating SMALLINT,
    ADD COLUMN IF NOT EXISTS amenities_rating SMALLINT,
    ADD COLUMN IF NOT EXISTS value_for_money_rating SMALLINT,
    ADD COLUMN IF NOT EXISTS tags JSONB NOT NULL DEFAULT '[]'::jsonb,
    ADD COLUMN IF NOT EXISTS status VARCHAR(30) NOT NULL DEFAULT 'published',
    ADD COLUMN IF NOT EXISTS is_pinned BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS owner_reply_message TEXT,
    ADD COLUMN IF NOT EXISTS owner_reply_created_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS owner_reply_updated_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS updated_at TIMESTAMPTZ NOT NULL DEFAULT now();

DROP TRIGGER IF EXISTS tg_review_validate_booking ON app.court_reviews;

DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM information_schema.columns
        WHERE table_schema = 'app'
          AND table_name = 'court_reviews'
          AND column_name = 'booking_id'
    ) THEN
        ALTER TABLE app.court_reviews ALTER COLUMN booking_id DROP NOT NULL;
    END IF;
END $$;

DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM information_schema.columns
        WHERE table_schema = 'app'
          AND table_name = 'court_reviews'
          AND column_name = 'booking_id'
    ) THEN
        UPDATE app.court_reviews cr
        SET booking_item_id = cr.booking_item_id
        WHERE cr.booking_item_id IS NOT NULL;
    END IF;
END $$;

UPDATE app.court_reviews cr
SET user_id = COALESCE(
    cr.user_id,
    bo.booked_by_user_id,
    (
        SELECT u.id
        FROM app.auth_users u
        WHERE u.deleted_at IS NULL
        ORDER BY u.created_at ASC
        LIMIT 1
    )
)
FROM app.booking_items bi
LEFT JOIN app.booking_orders bo ON bo.id = bi.booking_order_id
WHERE cr.booking_item_id = bi.id
  AND cr.user_id IS NULL;

UPDATE app.court_reviews cr
SET user_id = (
    SELECT u.id
    FROM app.auth_users u
    WHERE u.deleted_at IS NULL
    ORDER BY u.created_at ASC
    LIMIT 1
)
WHERE cr.user_id IS NULL
  AND EXISTS (SELECT 1 FROM app.auth_users u WHERE u.deleted_at IS NULL);

UPDATE app.court_reviews
SET
    tags = COALESCE(tags, '[]'::jsonb),
    status = COALESCE(NULLIF(status, ''), 'published'),
    is_pinned = COALESCE(is_pinned, FALSE),
    updated_at = COALESCE(updated_at, created_at, now());

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM app.court_reviews WHERE user_id IS NULL) THEN
        ALTER TABLE app.court_reviews ALTER COLUMN user_id SET NOT NULL;
    END IF;
END $$;

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM pg_constraint
        WHERE conname = 'chk_court_reviews_status'
          AND conrelid = 'app.court_reviews'::regclass
    ) THEN
        ALTER TABLE app.court_reviews
            ADD CONSTRAINT chk_court_reviews_status CHECK (status IN ('published', 'hidden'));
    END IF;
END $$;

CREATE UNIQUE INDEX IF NOT EXISTS uq_court_reviews_booking_user
    ON app.court_reviews(booking_item_id, user_id)
    WHERE booking_item_id IS NOT NULL;

CREATE INDEX IF NOT EXISTS idx_court_reviews_court_status_created
    ON app.court_reviews(court_id, status, created_at DESC);

CREATE INDEX IF NOT EXISTS idx_court_reviews_booking_item
    ON app.court_reviews(booking_item_id);

CREATE INDEX IF NOT EXISTS idx_court_reviews_user
    ON app.court_reviews(user_id);

CREATE INDEX IF NOT EXISTS idx_court_reviews_pinned
    ON app.court_reviews(court_id, is_pinned);

CREATE TABLE IF NOT EXISTS app.review_replies (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    review_id UUID NOT NULL REFERENCES app.court_reviews(id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES app.auth_users(id) ON DELETE CASCADE,
    message TEXT NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'published',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT chk_review_replies_status CHECK (status IN ('published', 'hidden'))
);

CREATE INDEX IF NOT EXISTS idx_review_replies_review_created
    ON app.review_replies(review_id, created_at ASC);

CREATE INDEX IF NOT EXISTS idx_review_replies_user
    ON app.review_replies(user_id);

CREATE TABLE IF NOT EXISTS app.review_photos (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    review_id UUID NOT NULL REFERENCES app.court_reviews(id) ON DELETE CASCADE,
    photo_url TEXT NOT NULL,
    sort_order INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_review_photos_review_order
    ON app.review_photos(review_id, sort_order ASC);

CREATE TABLE IF NOT EXISTS app.review_helpful (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    review_id UUID NOT NULL REFERENCES app.court_reviews(id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES app.auth_users(id) ON DELETE CASCADE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_review_helpful_review_user UNIQUE (review_id, user_id)
);

CREATE INDEX IF NOT EXISTS idx_review_helpful_review
    ON app.review_helpful(review_id);

CREATE INDEX IF NOT EXISTS idx_review_helpful_user
    ON app.review_helpful(user_id);

CREATE TABLE IF NOT EXISTS app.xp_activities (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES app.auth_users(id) ON DELETE CASCADE,
    type VARCHAR(60) NOT NULL,
    xp INTEGER NOT NULL,
    description TEXT NOT NULL,
    source_entity_type VARCHAR(60),
    source_entity_id UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_xp_activities_user_created
    ON app.xp_activities(user_id, created_at DESC);

CREATE INDEX IF NOT EXISTS idx_xp_activities_source
    ON app.xp_activities(source_entity_type, source_entity_id);

CREATE TABLE IF NOT EXISTS app.event_notification_subscriptions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    event_id UUID NOT NULL REFERENCES app.events(id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES app.auth_users(id) ON DELETE CASCADE,
    one_day_before BOOLEAN NOT NULL DEFAULT TRUE,
    one_hour_before BOOLEAN NOT NULL DEFAULT TRUE,
    registration_opens BOOLEAN NOT NULL DEFAULT FALSE,
    event_changes BOOLEAN NOT NULL DEFAULT TRUE,
    slot_available BOOLEAN NOT NULL DEFAULT FALSE,
    subscribed_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_event_notification_user_event UNIQUE (event_id, user_id)
);

CREATE INDEX IF NOT EXISTS idx_event_notification_event
    ON app.event_notification_subscriptions(event_id);

CREATE INDEX IF NOT EXISTS idx_event_notification_user
    ON app.event_notification_subscriptions(user_id);

WITH demo AS (
    SELECT
        c.id AS court_id,
        c.name AS court_name,
        owner.id AS owner_id,
        reviewer.id AS reviewer_id,
        bi.id AS booking_item_id
    FROM app.courts c
    JOIN app.auth_users owner ON owner.id = c.owner_user_id
    JOIN LATERAL (
        SELECT u.id
        FROM app.auth_users u
        WHERE u.deleted_at IS NULL
        ORDER BY CASE WHEN u.id <> owner.id THEN 0 ELSE 1 END, u.created_at ASC
        LIMIT 1
    ) reviewer ON TRUE
    LEFT JOIN LATERAL (
        SELECT item.id
        FROM app.booking_items item
        LEFT JOIN app.booking_orders bo ON bo.id = item.booking_order_id
        WHERE item.court_id = c.id
          AND item.status IN ('CHECKED_OUT', 'COMPLETED')
          AND (bo.booked_by_user_id = reviewer.id OR bo.booked_by_user_id IS NULL)
        ORDER BY item.end_time DESC
        LIMIT 1
    ) bi ON TRUE
    WHERE c.deleted_at IS NULL
    ORDER BY c.created_at ASC
    LIMIT 1
)
INSERT INTO app.court_reviews (
    id,
    booking_item_id,
    court_id,
    user_id,
    rating,
    court_quality_rating,
    lighting_rating,
    cleanliness_rating,
    staff_service_rating,
    amenities_rating,
    value_for_money_rating,
    tags,
    comment,
    status,
    is_pinned,
    owner_reply_message,
    owner_reply_created_at,
    owner_reply_updated_at,
    created_at,
    updated_at
)
SELECT
    '93000000-0000-4000-8000-000000000001',
    booking_item_id,
    court_id,
    reviewer_id,
    5,
    5,
    5,
    5,
    5,
    4,
    5,
    '["Good lighting","Good surface","Clean court"]'::jsonb,
    'Perfect surface and great lighting. The court felt fast, clean, and easy to book for an evening match.',
    'published',
    TRUE,
    'Thanks for the thoughtful review. We keep checking the lighting and surface before peak sessions.',
    now() - interval '1 day',
    now() - interval '1 day',
    now() - interval '2 days',
    now() - interval '1 day'
FROM demo
WHERE NOT EXISTS (SELECT 1 FROM app.court_reviews WHERE id = '93000000-0000-4000-8000-000000000001');

WITH demo AS (
    SELECT c.id AS court_id, c.owner_user_id AS owner_id, u.id AS reviewer_id
    FROM app.courts c
    JOIN app.auth_users u ON u.deleted_at IS NULL
    WHERE c.deleted_at IS NULL
    ORDER BY CASE WHEN u.id <> c.owner_user_id THEN 0 ELSE 1 END, c.created_at ASC, u.created_at DESC
    LIMIT 1
)
INSERT INTO app.court_reviews (
    id,
    court_id,
    user_id,
    rating,
    court_quality_rating,
    lighting_rating,
    cleanliness_rating,
    staff_service_rating,
    amenities_rating,
    value_for_money_rating,
    tags,
    comment,
    status,
    is_pinned,
    created_at,
    updated_at
)
SELECT
    '93000000-0000-4000-8000-000000000002',
    court_id,
    reviewer_id,
    4,
    4,
    4,
    5,
    4,
    4,
    4,
    '["Easy check-in","Friendly staff"]'::jsonb,
    'Solid court overall. Net tension was good and the baseline clearance felt comfortable for doubles.',
    'published',
    FALSE,
    now() - interval '7 days',
    now() - interval '7 days'
FROM demo
WHERE NOT EXISTS (SELECT 1 FROM app.court_reviews WHERE id = '93000000-0000-4000-8000-000000000002');

WITH demo AS (
    SELECT c.id AS court_id, c.owner_user_id AS owner_id, u.id AS reviewer_id
    FROM app.courts c
    JOIN app.auth_users u ON u.deleted_at IS NULL
    WHERE c.deleted_at IS NULL
    ORDER BY c.created_at ASC, u.created_at ASC
    LIMIT 1
)
INSERT INTO app.court_reviews (
    id,
    court_id,
    user_id,
    rating,
    court_quality_rating,
    lighting_rating,
    cleanliness_rating,
    staff_service_rating,
    amenities_rating,
    value_for_money_rating,
    tags,
    comment,
    status,
    is_pinned,
    created_at,
    updated_at
)
SELECT
    '93000000-0000-4000-8000-000000000003',
    court_id,
    reviewer_id,
    2,
    3,
    3,
    3,
    3,
    2,
    2,
    '["Parking issue"]'::jsonb,
    'The court was fine, but parking was difficult during the morning rush.',
    'hidden',
    FALSE,
    now() - interval '28 days',
    now() - interval '28 days'
FROM demo
WHERE NOT EXISTS (SELECT 1 FROM app.court_reviews WHERE id = '93000000-0000-4000-8000-000000000003');

WITH demo_reply_user AS (
    SELECT u.id
    FROM app.auth_users u
    WHERE u.deleted_at IS NULL
    ORDER BY u.created_at DESC
    LIMIT 1
)
INSERT INTO app.review_replies (id, review_id, user_id, message, status, created_at, updated_at)
SELECT
    '93100000-0000-4000-8000-000000000001',
    '93000000-0000-4000-8000-000000000001',
    demo_reply_user.id,
    'Agreed. The evening lighting is much better than before.',
    'published',
    now() - interval '1 day',
    now() - interval '1 day'
FROM demo_reply_user
WHERE EXISTS (SELECT 1 FROM app.court_reviews WHERE id = '93000000-0000-4000-8000-000000000001')
  AND NOT EXISTS (SELECT 1 FROM app.review_replies WHERE id = '93100000-0000-4000-8000-000000000001');

WITH helpful_users AS (
    SELECT u.id
    FROM app.auth_users u
    WHERE u.deleted_at IS NULL
    ORDER BY u.created_at ASC
    LIMIT 3
)
INSERT INTO app.review_helpful (review_id, user_id, created_at)
SELECT '93000000-0000-4000-8000-000000000001', helpful_users.id, now() - interval '12 hours'
FROM helpful_users
WHERE EXISTS (SELECT 1 FROM app.court_reviews WHERE id = '93000000-0000-4000-8000-000000000001')
ON CONFLICT (review_id, user_id) DO NOTHING;

WITH demo_user AS (
    SELECT u.id
    FROM app.auth_users u
    WHERE u.deleted_at IS NULL
    ORDER BY u.created_at ASC
    LIMIT 1
)
INSERT INTO app.xp_activities (id, user_id, type, xp, description, source_entity_type, source_entity_id, created_at)
SELECT *
FROM (
    SELECT
        '93200000-0000-4000-8000-000000000001'::uuid AS id,
        demo_user.id AS user_id,
        'court_payment' AS type,
        40 AS xp,
        'Paid for court booking' AS description,
        'seed' AS source_entity_type,
        '93000000-0000-4000-8000-000000000001'::uuid AS source_entity_id,
        now() - interval '10 days' AS created_at
    FROM demo_user
    UNION ALL
    SELECT
        '93200000-0000-4000-8000-000000000002'::uuid,
        demo_user.id,
        'host_checkout_completed',
        30,
        'Hosted booking checkout completed',
        'seed',
        '93000000-0000-4000-8000-000000000002'::uuid,
        now() - interval '8 days'
    FROM demo_user
    UNION ALL
    SELECT
        '93200000-0000-4000-8000-000000000003'::uuid,
        demo_user.id,
        'event_checkin',
        35,
        'Joined club event',
        'seed',
        '93000000-0000-4000-8000-000000000003'::uuid,
        now() - interval '5 days'
    FROM demo_user
    UNION ALL
    SELECT
        '93200000-0000-4000-8000-000000000004'::uuid,
        demo_user.id,
        'review_submitted',
        15,
        'Submitted review',
        'review',
        '93000000-0000-4000-8000-000000000001'::uuid,
        now() - interval '2 days'
    FROM demo_user
) seeded
WHERE NOT EXISTS (
    SELECT 1 FROM app.xp_activities xa WHERE xa.id = seeded.id
);

WITH demo AS (
    SELECT e.id AS event_id, u.id AS user_id
    FROM app.events e
    JOIN app.auth_users u ON u.deleted_at IS NULL
    ORDER BY e.start_datetime ASC, u.created_at ASC
    LIMIT 1
)
INSERT INTO app.event_notification_subscriptions (
    event_id,
    user_id,
    one_day_before,
    one_hour_before,
    registration_opens,
    event_changes,
    slot_available,
    subscribed_at,
    updated_at
)
SELECT event_id, user_id, TRUE, TRUE, FALSE, TRUE, TRUE, now() - interval '1 day', now() - interval '1 day'
FROM demo
ON CONFLICT (event_id, user_id) DO NOTHING;
