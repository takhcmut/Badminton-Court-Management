CREATE EXTENSION IF NOT EXISTS pgcrypto;

CREATE SCHEMA IF NOT EXISTS app;

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM pg_type t
        JOIN pg_namespace n ON n.oid = t.typnamespace
        WHERE t.typname = 'event_status'
          AND n.nspname = 'app'
    ) THEN
        CREATE TYPE app.event_status AS ENUM (
            'OPEN_REGISTRATION',
            'LOCKED',
            'IN_PROGRESS',
            'COMPLETED',
            'CANCELLED'
        );
    END IF;
END $$;

CREATE TABLE IF NOT EXISTS app.events (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    title VARCHAR(200) NOT NULL,
    description TEXT NOT NULL DEFAULT '',
    event_type VARCHAR(40) NOT NULL DEFAULT 'TOURNAMENT',
    organizer_type VARCHAR(40) NOT NULL DEFAULT 'COURT',
    organizer_user_id UUID REFERENCES app.auth_users(id) ON DELETE RESTRICT,
    created_by UUID REFERENCES app.auth_users(id) ON DELETE RESTRICT,
    club_id UUID REFERENCES app.clubs(id) ON DELETE SET NULL,
    court_id UUID REFERENCES app.courts(id) ON DELETE SET NULL,
    location VARCHAR(255) NOT NULL DEFAULT '',
    start_datetime TIMESTAMPTZ NOT NULL DEFAULT now(),
    end_datetime TIMESTAMPTZ NOT NULL DEFAULT (now() + interval '2 hours'),
    start_time TIMESTAMPTZ NOT NULL DEFAULT now(),
    end_time TIMESTAMPTZ NOT NULL DEFAULT (now() + interval '2 hours'),
    capacity INTEGER NOT NULL DEFAULT 20,
    registration_deadline TIMESTAMPTZ NOT NULL DEFAULT now(),
    visibility VARCHAR(30) NOT NULL DEFAULT 'PUBLIC',
    rules_notes TEXT,
    is_public BOOLEAN NOT NULL DEFAULT TRUE,
    status app.event_status NOT NULL DEFAULT 'OPEN_REGISTRATION',
    locked_at TIMESTAMPTZ,
    completed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT chk_events_capacity_positive CHECK (capacity > 0),
    CONSTRAINT chk_events_time_range CHECK (start_datetime < end_datetime)
);

ALTER TABLE app.events
    ADD COLUMN IF NOT EXISTS event_type VARCHAR(40) NOT NULL DEFAULT 'TOURNAMENT',
    ADD COLUMN IF NOT EXISTS organizer_type VARCHAR(40) NOT NULL DEFAULT 'COURT',
    ADD COLUMN IF NOT EXISTS organizer_user_id UUID REFERENCES app.auth_users(id) ON DELETE RESTRICT,
    ADD COLUMN IF NOT EXISTS location VARCHAR(255) NOT NULL DEFAULT '',
    ADD COLUMN IF NOT EXISTS start_datetime TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS end_datetime TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS capacity INTEGER NOT NULL DEFAULT 20,
    ADD COLUMN IF NOT EXISTS registration_deadline TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS visibility VARCHAR(30) NOT NULL DEFAULT 'PUBLIC',
    ADD COLUMN IF NOT EXISTS rules_notes TEXT;

ALTER TABLE app.events
    ALTER COLUMN court_id DROP NOT NULL;

UPDATE app.events
SET
    organizer_user_id = COALESCE(organizer_user_id, created_by),
    start_datetime = COALESCE(start_datetime, start_time, now()),
    end_datetime = COALESCE(end_datetime, end_time, COALESCE(start_time, now()) + interval '2 hours'),
    registration_deadline = COALESCE(registration_deadline, COALESCE(start_time, now()) - interval '1 day'),
    location = COALESCE(NULLIF(location, ''), 'District 1, Ho Chi Minh City'),
    visibility = COALESCE(NULLIF(visibility, ''), CASE WHEN is_public THEN 'PUBLIC' ELSE 'PRIVATE' END),
    event_type = COALESCE(NULLIF(event_type, ''), 'TOURNAMENT'),
    organizer_type = COALESCE(NULLIF(organizer_type, ''), 'COURT')
WHERE start_datetime IS NULL
   OR end_datetime IS NULL
   OR registration_deadline IS NULL
   OR organizer_user_id IS NULL
   OR location IS NULL
   OR visibility IS NULL
   OR event_type IS NULL
   OR organizer_type IS NULL;

ALTER TABLE app.events
    ALTER COLUMN start_datetime SET NOT NULL,
    ALTER COLUMN end_datetime SET NOT NULL,
    ALTER COLUMN registration_deadline SET NOT NULL;

CREATE TABLE IF NOT EXISTS app.event_registrations (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    event_id UUID NOT NULL REFERENCES app.events(id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES app.auth_users(id) ON DELETE CASCADE,
    status VARCHAR(30) NOT NULL DEFAULT 'REGISTERED',
    registered_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    cancelled_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

DO $$
BEGIN
    IF to_regclass('app.event_participants') IS NOT NULL THEN
        INSERT INTO app.event_registrations (event_id, user_id, status, registered_at, cancelled_at, created_at, updated_at)
        SELECT ep.event_id, ep.user_id, ep.status::text, ep.joined_at, NULL, ep.created_at, ep.updated_at
        FROM app.event_participants ep
        WHERE NOT EXISTS (
            SELECT 1
            FROM app.event_registrations er
            WHERE er.event_id = ep.event_id
              AND er.user_id = ep.user_id
        );
    END IF;
END $$;

CREATE UNIQUE INDEX IF NOT EXISTS uq_event_registrations_active_event_user
    ON app.event_registrations(event_id, user_id)
    WHERE status = 'REGISTERED';

CREATE INDEX IF NOT EXISTS idx_events_organizer_user
    ON app.events(organizer_user_id);

CREATE INDEX IF NOT EXISTS idx_events_court
    ON app.events(court_id);

CREATE INDEX IF NOT EXISTS idx_events_status
    ON app.events(status);

CREATE INDEX IF NOT EXISTS idx_events_start_datetime
    ON app.events(start_datetime);

CREATE INDEX IF NOT EXISTS idx_event_registrations_event
    ON app.event_registrations(event_id);

CREATE INDEX IF NOT EXISTS idx_event_registrations_user
    ON app.event_registrations(user_id);

CREATE INDEX IF NOT EXISTS idx_event_registrations_status
    ON app.event_registrations(status);

WITH seed_owner AS (
    SELECT u.id
    FROM app.auth_users u
    LEFT JOIN app.auth_user_global_roles r ON r.user_id = u.id
    WHERE u.deleted_at IS NULL
    ORDER BY CASE WHEN r.role::text = 'ADMIN' THEN 0 ELSE 1 END, u.created_at ASC
    LIMIT 1
),
seed_court AS (
    SELECT c.id, c.name
    FROM app.courts c
    WHERE c.deleted_at IS NULL
    ORDER BY c.created_at ASC
    LIMIT 1
)
INSERT INTO app.events (
    id,
    title,
    description,
    event_type,
    organizer_type,
    organizer_user_id,
    created_by,
    court_id,
    location,
    start_datetime,
    end_datetime,
    start_time,
    end_time,
    capacity,
    registration_deadline,
    visibility,
    rules_notes,
    is_public,
    status
)
SELECT
    '91000000-0000-4000-8000-000000000001',
    'District 1 Badminton Tournament',
    'Join our annual badminton tournament! Open to all skill levels. Prizes for winners in each category.',
    'TOURNAMENT',
    'COURT',
    seed_owner.id,
    seed_owner.id,
    seed_court.id,
    'District 1, Ho Chi Minh City',
    TIMESTAMPTZ '2026-05-15 08:00:00+07',
    TIMESTAMPTZ '2026-05-15 18:00:00+07',
    TIMESTAMPTZ '2026-05-15 08:00:00+07',
    TIMESTAMPTZ '2026-05-15 18:00:00+07',
    32,
    TIMESTAMPTZ '2026-05-10 23:59:00+07',
    'PUBLIC',
    'All participants must bring their own rackets. Age groups: U18, U25, Open.',
    TRUE,
    'OPEN_REGISTRATION'
FROM seed_owner, seed_court
WHERE NOT EXISTS (
    SELECT 1 FROM app.events WHERE title = 'District 1 Badminton Tournament'
);

WITH seed_owner AS (
    SELECT u.id
    FROM app.auth_users u
    LEFT JOIN app.auth_user_global_roles r ON r.user_id = u.id
    WHERE u.deleted_at IS NULL
    ORDER BY CASE WHEN r.role::text = 'ADMIN' THEN 0 ELSE 1 END, u.created_at ASC
    LIMIT 1
),
seed_court AS (
    SELECT c.id, c.name
    FROM app.courts c
    WHERE c.deleted_at IS NULL
    ORDER BY c.created_at ASC
    LIMIT 1
)
INSERT INTO app.events (
    id,
    title,
    description,
    event_type,
    organizer_type,
    organizer_user_id,
    created_by,
    court_id,
    location,
    start_datetime,
    end_datetime,
    start_time,
    end_time,
    capacity,
    registration_deadline,
    visibility,
    rules_notes,
    is_public,
    status
)
SELECT
    '91000000-0000-4000-8000-000000000002',
    'Beginner Training Session',
    'A friendly training session for new players who want to learn positioning, footwork, and match basics.',
    'TRAINING',
    'COURT',
    seed_owner.id,
    seed_owner.id,
    seed_court.id,
    'District 3, Ho Chi Minh City',
    TIMESTAMPTZ '2026-05-08 14:00:00+07',
    TIMESTAMPTZ '2026-05-08 16:00:00+07',
    TIMESTAMPTZ '2026-05-08 14:00:00+07',
    TIMESTAMPTZ '2026-05-08 16:00:00+07',
    15,
    TIMESTAMPTZ '2026-05-07 23:59:00+07',
    'PUBLIC',
    'Wear indoor shoes and arrive 15 minutes early for warm-up.',
    TRUE,
    'OPEN_REGISTRATION'
FROM seed_owner, seed_court
WHERE NOT EXISTS (
    SELECT 1 FROM app.events WHERE title = 'Beginner Training Session'
);

WITH demo_user AS (
    SELECT u.id
    FROM app.auth_users u
    WHERE u.deleted_at IS NULL
      AND NOT EXISTS (
          SELECT 1
          FROM app.events e
          WHERE e.title = 'District 1 Badminton Tournament'
            AND e.organizer_user_id = u.id
      )
    ORDER BY u.created_at ASC
    LIMIT 1
),
demo_event AS (
    SELECT id
    FROM app.events
    WHERE title = 'District 1 Badminton Tournament'
    LIMIT 1
)
INSERT INTO app.event_registrations (event_id, user_id, status, registered_at)
SELECT demo_event.id, demo_user.id, 'REGISTERED', TIMESTAMPTZ '2026-04-18 17:47:00+07'
FROM demo_event, demo_user
WHERE NOT EXISTS (
    SELECT 1
    FROM app.event_registrations er
    WHERE er.event_id = demo_event.id
      AND er.user_id = demo_user.id
      AND er.status = 'REGISTERED'
);
