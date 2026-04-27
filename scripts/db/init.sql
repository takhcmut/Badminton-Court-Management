/* =========================================================
   BDM-2026 — Badminton Management (Aligned with BA doc v1.2)
   DB: badminton-club
   Schema: app
   Student-friendly / idempotent (CREATE IF NOT EXISTS)
   ========================================================= */

/* =========================================================
   0) CREATE DATABASE (run as postgres/superuser) — run manually
   =========================================================
   CREATE DATABASE "badminton-club" WITH ENCODING 'UTF8' TEMPLATE template0;
*/

/* =========================================================
   From here: run INSIDE DB "badminton-club"
   ========================================================= */

-- Encoding error handling: ensure all text columns are UTF-8
SET client_encoding = 'UTF8';

CREATE EXTENSION IF NOT EXISTS pgcrypto;   -- gen_random_uuid()
CREATE EXTENSION IF NOT EXISTS citext;     -- case-insensitive text (email)
CREATE EXTENSION IF NOT EXISTS btree_gist; -- exclusion constraint for booking overlap

CREATE SCHEMA IF NOT EXISTS app;
SET search_path = app, public;

-- Encoding error handling: ensure all text columns are UTF-8
SET client_encoding = 'UTF8';

-- =========================================================
-- 1) ENUMs (Aligned with business doc)
-- =========================================================
DO $$
BEGIN
  IF NOT EXISTS (SELECT 1 FROM pg_type WHERE typname = 'user_status') THEN
    CREATE TYPE user_status AS ENUM ('ACTIVE','INACTIVE','LOCKED');
  END IF;

  /*
    Global roles per business doc:
    - ADMIN        : System owner / court owner (manages courts, configuration, revenue)
    - CLUB_LEADER  : Club leader
    - CLUB_MEMBER  : Club member
    - GUEST_PLAYER : Free player
    - STAFF        : Court staff
  */
  IF NOT EXISTS (SELECT 1 FROM pg_type WHERE typname = 'global_role') THEN
    CREATE TYPE global_role AS ENUM ('ADMIN','OWNER','CLUB_LEADER','CLUB_MEMBER','GUEST_PLAYER','STAFF');
  END IF;

  /*
    Club member role in scope:
    - LEADER: Club leader
    - MEMBER: Club member
  */
  IF NOT EXISTS (SELECT 1 FROM pg_type WHERE typname = 'club_member_role') THEN
    CREATE TYPE club_member_role AS ENUM ('LEADER','MEMBER');
  END IF;

  IF NOT EXISTS (SELECT 1 FROM pg_type WHERE typname = 'join_request_status') THEN
    CREATE TYPE join_request_status AS ENUM ('PENDING','APPROVED','REJECTED','CANCELLED');
  END IF;

  IF NOT EXISTS (SELECT 1 FROM pg_type WHERE typname = 'club_join_approval_mode') THEN
    CREATE TYPE club_join_approval_mode AS ENUM ('MANUAL','AUTO_APPROVE_ALL','AUTO_APPROVE_BY_SKILL');
  END IF;

  IF NOT EXISTS (SELECT 1 FROM pg_type WHERE typname = 'club_invitation_status') THEN
    CREATE TYPE club_invitation_status AS ENUM ('INVITED','ACCEPTED','DECLINED');
  END IF;

  /*
    court_status here is the operational status of the VENUE (not status by time slot).
    - ACTIVE/INACTIVE/MAINTENANCE
  */
  IF NOT EXISTS (SELECT 1 FROM pg_type WHERE typname = 'court_status') THEN
    CREATE TYPE court_status AS ENUM ('ACTIVE','INACTIVE','MAINTENANCE');
  END IF;

  /*
    booking_status mapped per business logic:
    - PENDING: "Booked" 
    - CONFIRMED : "Approved"
    - IN_PLAY          : "In play" (Admin/Staff updates when arriving at court)
    - COMPLETED        : Session completed
    - CANCELLED/REJECTED
  */
  IF NOT EXISTS (SELECT 1 FROM pg_type WHERE typname = 'booking_status') THEN
    CREATE TYPE booking_status AS ENUM ('PENDING','CONFIRMED','IN_PLAY','REJECTED','CANCELLED','COMPLETED');
  END IF;

  IF NOT EXISTS (SELECT 1 FROM pg_type WHERE typname = 'membership_status') THEN
    CREATE TYPE membership_status AS ENUM ('ACTIVE','EXPIRED','CANCELLED');
  END IF;

  IF NOT EXISTS (SELECT 1 FROM pg_type WHERE typname = 'maintenance_status') THEN
    CREATE TYPE maintenance_status AS ENUM ('OPEN','IN_PROGRESS','RESOLVED','CLOSED');
  END IF;

  IF NOT EXISTS (SELECT 1 FROM pg_type WHERE typname = 'maintenance_severity') THEN
    CREATE TYPE maintenance_severity AS ENUM ('LOW','MEDIUM','HIGH');
  END IF;

  -- Events (aligned with doc: mở đăng ký -> khóa -> đang diễn ra -> hoàn tất)
  IF NOT EXISTS (SELECT 1 FROM pg_type WHERE typname = 'event_status') THEN
    CREATE TYPE event_status AS ENUM ('OPEN_REGISTRATION','LOCKED','IN_PROGRESS','COMPLETED','CANCELLED');
  END IF;

  IF NOT EXISTS (SELECT 1 FROM pg_type WHERE typname = 'event_participant_status') THEN
    CREATE TYPE event_participant_status AS ENUM ('REGISTERED','CANCELLED');
  END IF;

  IF NOT EXISTS (SELECT 1 FROM pg_type WHERE typname = 'settlement_status') THEN
    CREATE TYPE settlement_status AS ENUM ('PAID','DEBT');
  END IF;

END $$;

-- =========================================================
-- 2) Helpers
-- =========================================================
CREATE OR REPLACE FUNCTION set_updated_at()
RETURNS TRIGGER AS $$
BEGIN
  NEW.updated_at = now();
  RETURN NEW;
END;
$$ LANGUAGE plpgsql;

-- optional: allow app set current user id for audit
-- usage: SET LOCAL app.current_user_id = '...uuid...';
CREATE OR REPLACE FUNCTION current_app_user_id()
RETURNS UUID AS $$
DECLARE
  v TEXT;
BEGIN
  v := current_setting('app.current_user_id', true);
  IF v IS NULL OR v = '' THEN
    RETURN NULL;
  END IF;
  RETURN v::uuid;
EXCEPTION WHEN others THEN
  RETURN NULL;
END;
$$ LANGUAGE plpgsql STABLE;

-- =========================================================
-- 3) AUTH (Simplified)
-- =========================================================
CREATE TABLE IF NOT EXISTS auth_users (
  id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  email          CITEXT NOT NULL UNIQUE,
  phone          VARCHAR(20) UNIQUE,
  full_name      VARCHAR(150),
  password_hash  TEXT NOT NULL,
  status         user_status NOT NULL DEFAULT 'ACTIVE',
  last_login_at  TIMESTAMPTZ,
  in_app_notifications_enabled BOOLEAN NOT NULL DEFAULT TRUE,
  email_notifications_enabled  BOOLEAN NOT NULL DEFAULT TRUE,
  booking_updates_enabled      BOOLEAN NOT NULL DEFAULT TRUE,
  club_updates_enabled         BOOLEAN NOT NULL DEFAULT TRUE,
  created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
  deleted_at     TIMESTAMPTZ
);

ALTER TABLE auth_users
  ADD COLUMN IF NOT EXISTS in_app_notifications_enabled BOOLEAN NOT NULL DEFAULT TRUE,
  ADD COLUMN IF NOT EXISTS email_notifications_enabled  BOOLEAN NOT NULL DEFAULT TRUE,
  ADD COLUMN IF NOT EXISTS booking_updates_enabled      BOOLEAN NOT NULL DEFAULT TRUE,
  ADD COLUMN IF NOT EXISTS club_updates_enabled         BOOLEAN NOT NULL DEFAULT TRUE;

CREATE INDEX IF NOT EXISTS idx_auth_users_status  ON auth_users(status);
CREATE INDEX IF NOT EXISTS idx_auth_users_deleted ON auth_users(deleted_at);

-- Multi-role (simple, aligned with BA roles)
CREATE TABLE IF NOT EXISTS app.auth_user_global_roles (
  user_id    UUID NOT NULL REFERENCES auth_users(id) ON DELETE CASCADE,
  role       global_role NOT NULL,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  PRIMARY KEY (user_id, role)
);

CREATE INDEX IF NOT EXISTS idx_user_roles_role ON app.auth_user_global_roles(role);

-- Default role for new user: GUEST_PLAYER (handled in application code, no trigger needed)

DO $$
BEGIN
  IF NOT EXISTS (SELECT 1 FROM pg_trigger WHERE tgname = 'tg_auth_users_updated_at') THEN
    CREATE TRIGGER tg_auth_users_updated_at
      BEFORE UPDATE ON auth_users
      FOR EACH ROW EXECUTE FUNCTION set_updated_at();
  END IF;

  -- Removed: tg_auth_users_default_role trigger since roles are handled in application code
END $$;

-- (Optional) Refresh tokens (keep if you use JWT refresh)
CREATE TABLE IF NOT EXISTS auth_refresh_tokens (
  id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id     UUID NOT NULL REFERENCES auth_users(id) ON DELETE CASCADE,
  token_hash  TEXT NOT NULL,
  issued_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
  expires_at  TIMESTAMPTZ NOT NULL,
  revoked_at  TIMESTAMPTZ,
  user_agent  TEXT,
  ip_address  INET
);

CREATE INDEX IF NOT EXISTS idx_refresh_tokens_user    ON auth_refresh_tokens(user_id);
CREATE INDEX IF NOT EXISTS idx_refresh_tokens_expires ON auth_refresh_tokens(expires_at);

-- =========================================================
-- 4) CLUB
-- =========================================================
CREATE TABLE IF NOT EXISTS clubs (
  id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  name           VARCHAR(200) NOT NULL,
  description    TEXT,
  leader_user_id UUID NOT NULL REFERENCES auth_users(id), -- Club leader
  city           VARCHAR(120),
  district       VARCHAR(120),
  skill_level    VARCHAR(60),
  join_approval_mode club_join_approval_mode NOT NULL DEFAULT 'MANUAL',
  schedule_text  VARCHAR(255),
  contact_info   VARCHAR(255),
  club_rules     TEXT,
  image_url      TEXT,
  is_active      BOOLEAN NOT NULL DEFAULT TRUE,
  created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
  deleted_at     TIMESTAMPTZ
);

ALTER TABLE clubs
  ADD COLUMN IF NOT EXISTS city VARCHAR(120),
  ADD COLUMN IF NOT EXISTS district VARCHAR(120),
  ADD COLUMN IF NOT EXISTS skill_level VARCHAR(60),
  ADD COLUMN IF NOT EXISTS join_approval_mode club_join_approval_mode NOT NULL DEFAULT 'MANUAL',
  ADD COLUMN IF NOT EXISTS schedule_text VARCHAR(255),
  ADD COLUMN IF NOT EXISTS contact_info VARCHAR(255),
  ADD COLUMN IF NOT EXISTS club_rules TEXT,
  ADD COLUMN IF NOT EXISTS image_url TEXT;

CREATE INDEX IF NOT EXISTS idx_clubs_leader ON clubs(leader_user_id);
CREATE INDEX IF NOT EXISTS idx_clubs_active ON clubs(is_active);
CREATE INDEX IF NOT EXISTS idx_clubs_district ON clubs(district);
CREATE INDEX IF NOT EXISTS idx_clubs_skill_level ON clubs(skill_level);

CREATE TABLE IF NOT EXISTS club_members (
  id         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  club_id    UUID NOT NULL REFERENCES clubs(id) ON DELETE CASCADE,
  user_id    UUID NOT NULL REFERENCES auth_users(id) ON DELETE CASCADE,
  role       club_member_role NOT NULL DEFAULT 'MEMBER',
  joined_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
  is_active  BOOLEAN NOT NULL DEFAULT TRUE,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  UNIQUE (club_id, user_id)
);

CREATE INDEX IF NOT EXISTS idx_club_members_user ON club_members(user_id);
CREATE INDEX IF NOT EXISTS idx_club_members_role ON club_members(role);

CREATE TABLE IF NOT EXISTS club_join_requests (
  id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  club_id      UUID NOT NULL REFERENCES clubs(id) ON DELETE CASCADE,
  user_id      UUID NOT NULL REFERENCES auth_users(id) ON DELETE CASCADE,
  message      TEXT,
  status       join_request_status NOT NULL DEFAULT 'PENDING',
  reviewed_by  UUID REFERENCES auth_users(id),
  reviewed_at  TIMESTAMPTZ,
  created_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
  UNIQUE (club_id, user_id)
);

CREATE INDEX IF NOT EXISTS idx_join_requests_status ON club_join_requests(status);

CREATE TABLE IF NOT EXISTS club_invitations (
  id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  club_id            UUID NOT NULL REFERENCES clubs(id) ON DELETE CASCADE,
  invited_user_id    UUID NOT NULL REFERENCES auth_users(id) ON DELETE CASCADE,
  invited_by_user_id UUID NOT NULL REFERENCES auth_users(id) ON DELETE RESTRICT,
  status             club_invitation_status NOT NULL DEFAULT 'INVITED',
  responded_at       TIMESTAMPTZ,
  created_at         TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at         TIMESTAMPTZ NOT NULL DEFAULT now(),
  UNIQUE (club_id, invited_user_id)
);

CREATE INDEX IF NOT EXISTS idx_club_invitations_invited_user
  ON club_invitations(invited_user_id);

CREATE INDEX IF NOT EXISTS idx_club_invitations_status
  ON club_invitations(status);

-- Ensure: Club leader exists as member with role LEADER
CREATE OR REPLACE FUNCTION tg_clubs_add_leader_member()
RETURNS TRIGGER AS $$
BEGIN
  INSERT INTO club_members(club_id, user_id, role, is_active)
  VALUES (NEW.id, NEW.leader_user_id, 'LEADER', TRUE)
  ON CONFLICT (club_id, user_id) DO UPDATE
    SET role = 'LEADER', is_active = TRUE, updated_at = now();
  RETURN NEW;
END;
$$ LANGUAGE plpgsql;

DO $$
BEGIN
  IF NOT EXISTS (SELECT 1 FROM pg_trigger WHERE tgname = 'tg_clubs_updated_at') THEN
    CREATE TRIGGER tg_clubs_updated_at
      BEFORE UPDATE ON clubs
      FOR EACH ROW EXECUTE FUNCTION set_updated_at();
  END IF;

  IF NOT EXISTS (SELECT 1 FROM pg_trigger WHERE tgname = 'tg_club_members_updated_at') THEN
    CREATE TRIGGER tg_club_members_updated_at
      BEFORE UPDATE ON club_members
      FOR EACH ROW EXECUTE FUNCTION set_updated_at();
  END IF;

  IF NOT EXISTS (SELECT 1 FROM pg_trigger WHERE tgname = 'tg_club_join_requests_updated_at') THEN
    CREATE TRIGGER tg_club_join_requests_updated_at
      BEFORE UPDATE ON club_join_requests
      FOR EACH ROW EXECUTE FUNCTION set_updated_at();
  END IF;

  IF NOT EXISTS (SELECT 1 FROM pg_trigger WHERE tgname = 'tg_club_invitations_updated_at') THEN
    CREATE TRIGGER tg_club_invitations_updated_at
      BEFORE UPDATE ON club_invitations
      FOR EACH ROW EXECUTE FUNCTION set_updated_at();
  END IF;

  IF NOT EXISTS (SELECT 1 FROM pg_trigger WHERE tgname = 'tg_clubs_add_leader_member') THEN
    CREATE TRIGGER tg_clubs_add_leader_member
      AFTER INSERT ON clubs
      FOR EACH ROW EXECUTE FUNCTION tg_clubs_add_leader_member();
  END IF;
END $$;

-- =========================================================
-- 5) COURTS (Each row = 1 court venue)
-- Business logic: courts belong to Admin/court owner. Club only books / creates events.
-- =========================================================
CREATE TABLE IF NOT EXISTS courts (
  id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),

  owner_user_id UUID NOT NULL REFERENCES auth_users(id), -- Admin/court owner managing venue

  name          VARCHAR(200) NOT NULL,
  address_line  VARCHAR(255) NOT NULL,
  ward          VARCHAR(120),
  ward_code     VARCHAR(40),
  district      VARCHAR(120),
  district_code VARCHAR(40),
  city          VARCHAR(120),
  province_code VARCHAR(40),

  latitude      NUMERIC(10,7),
  longitude     NUMERIC(10,7),

  hourly_rate   NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (hourly_rate >= 0),

  amenities     JSONB NOT NULL DEFAULT '{}'::jsonb,
  is_public     BOOLEAN NOT NULL DEFAULT TRUE,
  status        court_status NOT NULL DEFAULT 'ACTIVE',

  created_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
  deleted_at    TIMESTAMPTZ
);

CREATE INDEX IF NOT EXISTS idx_courts_owner    ON courts(owner_user_id);
CREATE INDEX IF NOT EXISTS idx_courts_public   ON courts(is_public);
CREATE INDEX IF NOT EXISTS idx_courts_status   ON courts(status);
CREATE INDEX IF NOT EXISTS idx_courts_location ON courts(city, district);
CREATE INDEX IF NOT EXISTS idx_courts_location_codes ON courts(province_code, district_code, ward_code);
CREATE INDEX IF NOT EXISTS idx_courts_deleted  ON courts(deleted_at);

DO $$
BEGIN
  IF NOT EXISTS (SELECT 1 FROM pg_trigger WHERE tgname = 'tg_courts_updated_at') THEN
    CREATE TRIGGER tg_courts_updated_at
      BEFORE UPDATE ON courts
      FOR EACH ROW EXECUTE FUNCTION set_updated_at();
  END IF;
END $$;

CREATE TABLE IF NOT EXISTS court_photos (
  id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  court_id    UUID NOT NULL REFERENCES courts(id) ON DELETE CASCADE,
  url         TEXT NOT NULL,
  sort_order  INT NOT NULL DEFAULT 0,
  created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_court_photos_court ON court_photos(court_id);

-- Assign STAFF to a court (for permission scope)
CREATE TABLE IF NOT EXISTS court_staff_assignments (
  court_id    UUID NOT NULL REFERENCES courts(id) ON DELETE CASCADE,
  user_id     UUID NOT NULL REFERENCES auth_users(id) ON DELETE CASCADE,
  assigned_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  is_active   BOOLEAN NOT NULL DEFAULT TRUE,
  PRIMARY KEY (court_id, user_id)
);

CREATE INDEX IF NOT EXISTS idx_court_staff_user ON court_staff_assignments(user_id);

-- =========================================================
-- 6) Manage Slots & Pricing
-- =========================================================

-- day_of_week: 0=Sun ... 6=Sat
CREATE TABLE IF NOT EXISTS court_schedules (
  id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  court_id    UUID NOT NULL REFERENCES courts(id) ON DELETE CASCADE,
  day_of_week SMALLINT NOT NULL CHECK (day_of_week BETWEEN 0 AND 6),
  open_time   TIME NOT NULL,
  close_time  TIME NOT NULL,
  created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
  CONSTRAINT chk_schedule_time CHECK (open_time < close_time),
  UNIQUE (court_id, day_of_week)
);

CREATE INDEX IF NOT EXISTS idx_court_schedules_court ON court_schedules(court_id);

DO $$
BEGIN
  IF NOT EXISTS (SELECT 1 FROM pg_trigger WHERE tgname = 'tg_court_schedules_updated_at') THEN
    CREATE TRIGGER tg_court_schedules_updated_at
      BEFORE UPDATE ON court_schedules
      FOR EACH ROW EXECUTE FUNCTION set_updated_at();
  END IF;
END $$;

CREATE TABLE IF NOT EXISTS court_pricing_rules (
  id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  court_id       UUID NOT NULL REFERENCES courts(id) ON DELETE CASCADE,
  day_of_week    SMALLINT NOT NULL CHECK (day_of_week BETWEEN 0 AND 6),
  start_time     TIME NOT NULL,
  end_time       TIME NOT NULL,
  price_per_hour NUMERIC(12,2) NOT NULL CHECK (price_per_hour >= 0),
  created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
  CONSTRAINT chk_pricing_time CHECK (start_time < end_time)
);

CREATE INDEX IF NOT EXISTS idx_pricing_rules_court_dow ON court_pricing_rules(court_id, day_of_week);

DO $$
BEGIN
  IF NOT EXISTS (SELECT 1 FROM pg_trigger WHERE tgname = 'tg_pricing_rules_updated_at') THEN
    CREATE TRIGGER tg_pricing_rules_updated_at
      BEFORE UPDATE ON court_pricing_rules
      FOR EACH ROW EXECUTE FUNCTION set_updated_at();
  END IF;
END $$;

CREATE TABLE IF NOT EXISTS court_blackouts (
  id         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  court_id   UUID NOT NULL REFERENCES courts(id) ON DELETE CASCADE,
  starts_at  TIMESTAMPTZ NOT NULL,
  ends_at    TIMESTAMPTZ NOT NULL,
  reason     TEXT,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  CONSTRAINT chk_blackout_time CHECK (starts_at < ends_at)
);

CREATE INDEX IF NOT EXISTS idx_blackouts_court ON court_blackouts(court_id);
CREATE INDEX IF NOT EXISTS idx_blackouts_time  ON court_blackouts(starts_at, ends_at);

-- =========================================================
-- 7) BOOKING
-- =========================================================
CREATE TABLE IF NOT EXISTS bookings (
  id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  court_id           UUID NOT NULL REFERENCES courts(id) ON DELETE RESTRICT,
  booked_by_user_id  UUID NOT NULL REFERENCES auth_users(id) ON DELETE RESTRICT,

  is_guest           BOOLEAN NOT NULL DEFAULT FALSE,
  guest_name         VARCHAR(150),
  guest_phone        VARCHAR(20),

  start_time         TIMESTAMPTZ NOT NULL,
  end_time           TIMESTAMPTZ NOT NULL,

  price              NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (price >= 0),

  status             booking_status NOT NULL DEFAULT 'PENDING',
  note               TEXT,

  approved_by        UUID REFERENCES auth_users(id),
  approved_at        TIMESTAMPTZ,

  cancelled_at       TIMESTAMPTZ,
  cancellation_reason TEXT,

  created_at         TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at         TIMESTAMPTZ NOT NULL DEFAULT now(),

  CONSTRAINT chk_booking_time CHECK (start_time < end_time),
  CONSTRAINT chk_guest_fields CHECK (
    (is_guest = FALSE AND guest_name IS NULL AND guest_phone IS NULL)
    OR
    (is_guest = TRUE AND guest_name IS NOT NULL)
  )
);

CREATE INDEX IF NOT EXISTS idx_bookings_court  ON bookings(court_id);
CREATE INDEX IF NOT EXISTS idx_bookings_user   ON bookings(booked_by_user_id);
CREATE INDEX IF NOT EXISTS idx_bookings_status ON bookings(status);
CREATE INDEX IF NOT EXISTS idx_bookings_time   ON bookings(start_time, end_time);

-- Avoid overlapping bookings on same court for "active blocking" statuses
DO $$
BEGIN
  IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'no_overlapping_bookings') THEN
    ALTER TABLE bookings
      ADD CONSTRAINT no_overlapping_bookings
      EXCLUDE USING gist
      (
        court_id WITH =,
        tstzrange(start_time, end_time, '[)') WITH &&
      )
      WHERE (status IN ('PENDING','CONFIRMED','IN_PLAY'));
  END IF;
END $$;

CREATE TABLE IF NOT EXISTS booking_status_history (
  id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  booking_id   UUID NOT NULL REFERENCES bookings(id) ON DELETE CASCADE,
  old_status   booking_status,
  new_status   booking_status NOT NULL,
  changed_by   UUID REFERENCES auth_users(id),
  changed_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
  note         TEXT
);

CREATE INDEX IF NOT EXISTS idx_booking_hist_booking ON booking_status_history(booking_id);

CREATE OR REPLACE FUNCTION tg_bookings_status_history()
RETURNS TRIGGER AS $$
BEGIN
  IF (TG_OP = 'UPDATE') AND (OLD.status IS DISTINCT FROM NEW.status) THEN
    INSERT INTO booking_status_history(booking_id, old_status, new_status, changed_by, note)
    VALUES (NEW.id, OLD.status, NEW.status, current_app_user_id(), NULL);
  END IF;
  RETURN NEW;
END;
$$ LANGUAGE plpgsql;

DO $$
BEGIN
  IF NOT EXISTS (SELECT 1 FROM pg_trigger WHERE tgname = 'tg_bookings_updated_at') THEN
    CREATE TRIGGER tg_bookings_updated_at
      BEFORE UPDATE ON bookings
      FOR EACH ROW EXECUTE FUNCTION set_updated_at();
  END IF;

  IF NOT EXISTS (SELECT 1 FROM pg_trigger WHERE tgname = 'tg_bookings_status_history') THEN
    CREATE TRIGGER tg_bookings_status_history
      AFTER UPDATE OF status ON bookings
      FOR EACH ROW EXECUTE FUNCTION tg_bookings_status_history();
  END IF;
END $$;

-- =========================================================
-- 8) REVIEW (1 booking => 1 review)
-- =========================================================
CREATE TABLE IF NOT EXISTS court_reviews (
  id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  booking_id  UUID NOT NULL REFERENCES bookings(id) ON DELETE CASCADE,
  court_id    UUID NOT NULL REFERENCES courts(id) ON DELETE CASCADE,
  user_id     UUID NOT NULL REFERENCES auth_users(id) ON DELETE CASCADE,

  rating      SMALLINT NOT NULL CHECK (rating BETWEEN 1 AND 5),
  comment     TEXT,

  created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at  TIMESTAMPTZ NOT NULL DEFAULT now(),

  UNIQUE (booking_id)
);

CREATE INDEX IF NOT EXISTS idx_reviews_court ON court_reviews(court_id);
CREATE INDEX IF NOT EXISTS idx_reviews_user  ON court_reviews(user_id);

DO $$
BEGIN
  IF NOT EXISTS (SELECT 1 FROM pg_trigger WHERE tgname = 'tg_reviews_updated_at') THEN
    CREATE TRIGGER tg_reviews_updated_at
      BEFORE UPDATE ON court_reviews
      FOR EACH ROW EXECUTE FUNCTION set_updated_at();
  END IF;
END $$;

CREATE OR REPLACE FUNCTION validate_review_matches_booking()
RETURNS TRIGGER AS $$
DECLARE
  b_court UUID;
  b_user  UUID;
BEGIN
  SELECT court_id, booked_by_user_id
    INTO b_court, b_user
  FROM bookings
  WHERE id = NEW.booking_id;

  IF b_court IS NULL THEN
    RAISE EXCEPTION 'Booking % not found', NEW.booking_id;
  END IF;

  IF NEW.court_id <> b_court THEN
    RAISE EXCEPTION 'Review court_id (%) does not match booking court_id (%)', NEW.court_id, b_court;
  END IF;

  IF NEW.user_id <> b_user THEN
    RAISE EXCEPTION 'Review user_id (%) does not match booking user_id (%)', NEW.user_id, b_user;
  END IF;

  RETURN NEW;
END;
$$ LANGUAGE plpgsql;

DO $$
BEGIN
  IF NOT EXISTS (SELECT 1 FROM pg_trigger WHERE tgname = 'tg_review_validate_booking') THEN
    CREATE TRIGGER tg_review_validate_booking
      BEFORE INSERT OR UPDATE ON court_reviews
      FOR EACH ROW EXECUTE FUNCTION validate_review_matches_booking();
  END IF;
END $$;

-- =========================================================
-- 9) EVENTS (Core feature per BA doc)
-- =========================================================
CREATE TABLE IF NOT EXISTS events (
  id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  club_id          UUID REFERENCES clubs(id) ON DELETE SET NULL,          -- club event 
  court_id         UUID NOT NULL REFERENCES courts(id) ON DELETE RESTRICT,
  created_by       UUID NOT NULL REFERENCES auth_users(id) ON DELETE RESTRICT,

  title            VARCHAR(200) NOT NULL,
  description      TEXT,

  start_time       TIMESTAMPTZ NOT NULL,
  end_time         TIMESTAMPTZ NOT NULL,

  is_public        BOOLEAN NOT NULL DEFAULT TRUE, -- cho người chơi tự do tham gia
  status           event_status NOT NULL DEFAULT 'OPEN_REGISTRATION',

  locked_at        TIMESTAMPTZ,
  completed_at     TIMESTAMPTZ,

  created_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at       TIMESTAMPTZ NOT NULL DEFAULT now(),

  CONSTRAINT chk_event_time CHECK (start_time < end_time)
);

CREATE INDEX IF NOT EXISTS idx_events_club   ON events(club_id);
CREATE INDEX IF NOT EXISTS idx_events_court  ON events(court_id);
CREATE INDEX IF NOT EXISTS idx_events_status ON events(status);
CREATE INDEX IF NOT EXISTS idx_events_time   ON events(start_time, end_time);

DO $$
BEGIN
  IF NOT EXISTS (SELECT 1 FROM pg_trigger WHERE tgname = 'tg_events_updated_at') THEN
    CREATE TRIGGER tg_events_updated_at
      BEFORE UPDATE ON events
      FOR EACH ROW EXECUTE FUNCTION set_updated_at();
  END IF;
END $$;

CREATE TABLE IF NOT EXISTS event_participants (
  id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  event_id    UUID NOT NULL REFERENCES events(id) ON DELETE CASCADE,
  user_id     UUID NOT NULL REFERENCES auth_users(id) ON DELETE CASCADE,
  status      event_participant_status NOT NULL DEFAULT 'REGISTERED',
  joined_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
  created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
  UNIQUE (event_id, user_id)
);

CREATE INDEX IF NOT EXISTS idx_event_participants_event ON event_participants(event_id);
CREATE INDEX IF NOT EXISTS idx_event_participants_user  ON event_participants(user_id);

DO $$
BEGIN
  IF NOT EXISTS (SELECT 1 FROM pg_trigger WHERE tgname = 'tg_event_participants_updated_at') THEN
    CREATE TRIGGER tg_event_participants_updated_at
      BEFORE UPDATE ON event_participants
      FOR EACH ROW EXECUTE FUNCTION set_updated_at();
  END IF;
END $$;

-- Prevent join/cancel after event locked/in progress/completed
CREATE OR REPLACE FUNCTION tg_block_participant_change_after_lock()
RETURNS TRIGGER AS $$
DECLARE
  st event_status;
BEGIN
  SELECT status INTO st FROM events WHERE id = COALESCE(NEW.event_id, OLD.event_id);

  IF st IN ('LOCKED','IN_PROGRESS','COMPLETED') THEN
    RAISE EXCEPTION 'Event is locked/in progress/completed; participant changes are not allowed';
  END IF;

  RETURN COALESCE(NEW, OLD);
END;
$$ LANGUAGE plpgsql;

DO $$
BEGIN
  IF NOT EXISTS (SELECT 1 FROM pg_trigger WHERE tgname = 'tg_block_event_participants_after_lock_ins') THEN
    CREATE TRIGGER tg_block_event_participants_after_lock_ins
      BEFORE INSERT ON event_participants
      FOR EACH ROW EXECUTE FUNCTION tg_block_participant_change_after_lock();
  END IF;

  IF NOT EXISTS (SELECT 1 FROM pg_trigger WHERE tgname = 'tg_block_event_participants_after_lock_upd') THEN
    CREATE TRIGGER tg_block_event_participants_after_lock_upd
      BEFORE UPDATE ON event_participants
      FOR EACH ROW EXECUTE FUNCTION tg_block_participant_change_after_lock();
  END IF;

  IF NOT EXISTS (SELECT 1 FROM pg_trigger WHERE tgname = 'tg_block_event_participants_after_lock_del') THEN
    CREATE TRIGGER tg_block_event_participants_after_lock_del
      BEFORE DELETE ON event_participants
      FOR EACH ROW EXECUTE FUNCTION tg_block_participant_change_after_lock();
  END IF;
END $$;

-- Expenses per event (tiền cầu, nước,...)
CREATE TABLE IF NOT EXISTS event_expenses (
  id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  event_id    UUID NOT NULL REFERENCES events(id) ON DELETE CASCADE,
  name        VARCHAR(200) NOT NULL,
  amount      NUMERIC(12,2) NOT NULL CHECK (amount >= 0),
  created_by  UUID REFERENCES auth_users(id),
  created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_event_expenses_event ON event_expenses(event_id);

-- Settlement snapshot (Sau khi chốt buổi)
CREATE TABLE IF NOT EXISTS event_settlements (
  id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  event_id           UUID NOT NULL REFERENCES events(id) ON DELETE CASCADE,
  user_id            UUID NOT NULL REFERENCES auth_users(id) ON DELETE CASCADE,

  amount_before_round NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (amount_before_round >= 0),
  amount_after_round  NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (amount_after_round >= 0),
  rounding_diff       NUMERIC(12,2) NOT NULL DEFAULT 0, -- phần dư đưa vào quỹ/ghi nhận

  status             settlement_status NOT NULL DEFAULT 'DEBT',
  paid_amount        NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (paid_amount >= 0),

  created_at         TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at         TIMESTAMPTZ NOT NULL DEFAULT now(),

  UNIQUE (event_id, user_id)
);

CREATE INDEX IF NOT EXISTS idx_event_settlements_event ON event_settlements(event_id);
CREATE INDEX IF NOT EXISTS idx_event_settlements_user  ON event_settlements(user_id);
CREATE INDEX IF NOT EXISTS idx_event_settlements_status ON event_settlements(status);

DO $$
BEGIN
  IF NOT EXISTS (SELECT 1 FROM pg_trigger WHERE tgname = 'tg_event_settlements_updated_at') THEN
    CREATE TRIGGER tg_event_settlements_updated_at
      BEFORE UPDATE ON event_settlements
      FOR EACH ROW EXECUTE FUNCTION set_updated_at();
  END IF;
END $$;

-- =========================================================
-- 10) MEMBERSHIP
-- =========================================================
CREATE TABLE IF NOT EXISTS membership_plans (
  id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  club_id       UUID NOT NULL REFERENCES clubs(id) ON DELETE CASCADE,
  name          VARCHAR(200) NOT NULL,
  description   TEXT,
  price         NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (price >= 0),
  duration_days INT NOT NULL CHECK (duration_days > 0),
  benefits      JSONB NOT NULL DEFAULT '{}'::jsonb,
  is_active     BOOLEAN NOT NULL DEFAULT TRUE,
  created_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at    TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_membership_plans_club   ON membership_plans(club_id);
CREATE INDEX IF NOT EXISTS idx_membership_plans_active ON membership_plans(is_active);

CREATE TABLE IF NOT EXISTS club_memberships (
  id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  club_id     UUID NOT NULL REFERENCES clubs(id) ON DELETE CASCADE,
  user_id     UUID NOT NULL REFERENCES auth_users(id) ON DELETE CASCADE,
  plan_id     UUID NOT NULL REFERENCES membership_plans(id) ON DELETE RESTRICT,
  status      membership_status NOT NULL DEFAULT 'ACTIVE',
  start_date  DATE NOT NULL DEFAULT CURRENT_DATE,
  end_date    DATE NOT NULL,
  payment_ref VARCHAR(120),
  created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
  CONSTRAINT chk_membership_dates CHECK (start_date <= end_date)
);

CREATE INDEX IF NOT EXISTS idx_club_memberships_user   ON club_memberships(user_id);
CREATE INDEX IF NOT EXISTS idx_club_memberships_club   ON club_memberships(club_id);
CREATE INDEX IF NOT EXISTS idx_club_memberships_status ON club_memberships(status);

DO $$
BEGIN
  IF NOT EXISTS (SELECT 1 FROM pg_trigger WHERE tgname = 'tg_membership_plans_updated_at') THEN
    CREATE TRIGGER tg_membership_plans_updated_at
      BEFORE UPDATE ON membership_plans
      FOR EACH ROW EXECUTE FUNCTION set_updated_at();
  END IF;

  IF NOT EXISTS (SELECT 1 FROM pg_trigger WHERE tgname = 'tg_club_memberships_updated_at') THEN
    CREATE TRIGGER tg_club_memberships_updated_at
      BEFORE UPDATE ON club_memberships
      FOR EACH ROW EXECUTE FUNCTION set_updated_at();
  END IF;
END $$;

-- =========================================================
-- 11) MAINTENANCE
-- =========================================================
CREATE TABLE IF NOT EXISTS maintenance_tickets (
  id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  court_id     UUID NOT NULL REFERENCES courts(id) ON DELETE CASCADE,
  reported_by  UUID NOT NULL REFERENCES auth_users(id) ON DELETE RESTRICT,
  title       VARCHAR(200) NOT NULL,
  description TEXT,
  severity    maintenance_severity NOT NULL DEFAULT 'LOW',
  status      maintenance_status NOT NULL DEFAULT 'OPEN',
  resolved_at TIMESTAMPTZ,
  created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_maint_court  ON maintenance_tickets(court_id);
CREATE INDEX IF NOT EXISTS idx_maint_status ON maintenance_tickets(status);

CREATE TABLE IF NOT EXISTS maintenance_updates (
  id         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  ticket_id   UUID NOT NULL REFERENCES maintenance_tickets(id) ON DELETE CASCADE,
  updated_by  UUID NOT NULL REFERENCES auth_users(id) ON DELETE RESTRICT,
  new_status  maintenance_status,
  note       TEXT,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_maint_updates_ticket ON maintenance_updates(ticket_id);

DO $$
BEGIN
  IF NOT EXISTS (SELECT 1 FROM pg_trigger WHERE tgname = 'tg_maintenance_tickets_updated_at') THEN
    CREATE TRIGGER tg_maintenance_tickets_updated_at
      BEFORE UPDATE ON maintenance_tickets
      FOR EACH ROW EXECUTE FUNCTION set_updated_at();
  END IF;
END $$;

-- =========================================================
-- Add booking order header
-- =========================================================
CREATE TABLE IF NOT EXISTS booking_orders (
  id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  booked_by_user_id   UUID NOT NULL REFERENCES auth_users(id) ON DELETE RESTRICT,

  is_guest            BOOLEAN NOT NULL DEFAULT FALSE,
  guest_name          VARCHAR(150),
  guest_phone         VARCHAR(20),

  total_price         NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (total_price >= 0),
  status              booking_status NOT NULL DEFAULT 'PENDING',
  note                TEXT,

  approved_by         UUID REFERENCES auth_users(id),
  approved_at         TIMESTAMPTZ,

  cancelled_at        TIMESTAMPTZ,
  cancellation_reason TEXT,

  created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at          TIMESTAMPTZ NOT NULL DEFAULT now(),

  CONSTRAINT chk_booking_order_guest_fields CHECK (
    (is_guest = FALSE AND guest_name IS NULL AND guest_phone IS NULL)
    OR
    (is_guest = TRUE AND guest_name IS NOT NULL)
  )
);

CREATE INDEX IF NOT EXISTS idx_booking_orders_user   ON booking_orders(booked_by_user_id);
CREATE INDEX IF NOT EXISTS idx_booking_orders_status ON booking_orders(status);
CREATE INDEX IF NOT EXISTS idx_booking_orders_created ON booking_orders(created_at);

DO $$
BEGIN
  IF NOT EXISTS (SELECT 1 FROM pg_trigger WHERE tgname = 'tg_booking_orders_updated_at') THEN
    CREATE TRIGGER tg_booking_orders_updated_at
      BEFORE UPDATE ON booking_orders
      FOR EACH ROW EXECUTE FUNCTION set_updated_at();
  END IF;
END $$;

ALTER TABLE bookings
ADD COLUMN IF NOT EXISTS booking_order_id UUID REFERENCES booking_orders(id) ON DELETE CASCADE;

CREATE INDEX IF NOT EXISTS idx_bookings_order ON bookings(booking_order_id);


SET search_path = app, public;

CREATE EXTENSION IF NOT EXISTS btree_gist;

-- =========================================================
-- 1) DROP OLD BOOKING STRUCTURE
-- =========================================================

DROP TRIGGER IF EXISTS tg_bookings_status_history ON bookings;
DROP TRIGGER IF EXISTS tg_bookings_updated_at ON bookings;
DROP TRIGGER IF EXISTS tg_booking_orders_updated_at ON booking_orders;

DROP FUNCTION IF EXISTS tg_bookings_status_history();

DROP TABLE IF EXISTS booking_status_history CASCADE;
DROP TABLE IF EXISTS bookings CASCADE;
DROP TABLE IF EXISTS booking_orders CASCADE;

-- =========================================================
-- 2) OPTIONAL: NEW ORDER STATUS ENUM
-- =========================================================
DO $$
BEGIN
  IF NOT EXISTS (
    SELECT 1
    FROM pg_type
    WHERE typname = 'booking_order_status'
  ) THEN
    CREATE TYPE booking_order_status AS ENUM (
      'PENDING',
      'CONFIRMED',
      'PARTIAL',
      'CANCELLED',
      'COMPLETED'
    );
  END IF;
END $$;

-- =========================================================
-- 3) NEW BOOKING ORDER HEADER
-- =========================================================
CREATE TABLE IF NOT EXISTS booking_orders (
  id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  booked_by_user_id   UUID NOT NULL REFERENCES auth_users(id) ON DELETE RESTRICT,

  is_guest            BOOLEAN NOT NULL DEFAULT FALSE,
  guest_name          VARCHAR(150),
  guest_phone         VARCHAR(20),

  total_price         NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (total_price >= 0),

  status              booking_order_status NOT NULL DEFAULT 'PENDING',
  note                TEXT,

  approved_by         UUID REFERENCES auth_users(id),
  approved_at         TIMESTAMPTZ,

  cancelled_at        TIMESTAMPTZ,
  cancellation_reason TEXT,

  created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at          TIMESTAMPTZ NOT NULL DEFAULT now(),

  CONSTRAINT chk_booking_order_guest_fields CHECK (
    (is_guest = FALSE AND guest_name IS NULL AND guest_phone IS NULL)
    OR
    (is_guest = TRUE AND guest_name IS NOT NULL)
  )
);

CREATE INDEX IF NOT EXISTS idx_booking_orders_user
  ON booking_orders(booked_by_user_id);

CREATE INDEX IF NOT EXISTS idx_booking_orders_status
  ON booking_orders(status);

CREATE INDEX IF NOT EXISTS idx_booking_orders_created
  ON booking_orders(created_at);

-- =========================================================
-- 4) NEW BOOKING ITEMS
--    Each row = 1 booked time range
-- =========================================================
CREATE TABLE IF NOT EXISTS booking_items (
  id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  booking_order_id    UUID NOT NULL REFERENCES booking_orders(id) ON DELETE CASCADE,

  court_id            UUID NOT NULL REFERENCES courts(id) ON DELETE RESTRICT,

  start_time          TIMESTAMPTZ NOT NULL,
  end_time            TIMESTAMPTZ NOT NULL,

  price               NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (price >= 0),

  status              booking_status NOT NULL DEFAULT 'PENDING',
  note                TEXT,

  approved_by         UUID REFERENCES auth_users(id),
  approved_at         TIMESTAMPTZ,

  cancelled_at        TIMESTAMPTZ,
  cancellation_reason TEXT,

  created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at          TIMESTAMPTZ NOT NULL DEFAULT now(),

  CONSTRAINT chk_booking_item_time CHECK (start_time < end_time)
);

CREATE INDEX IF NOT EXISTS idx_booking_items_order
  ON booking_items(booking_order_id);

CREATE INDEX IF NOT EXISTS idx_booking_items_court
  ON booking_items(court_id);

CREATE INDEX IF NOT EXISTS idx_booking_items_status
  ON booking_items(status);

CREATE INDEX IF NOT EXISTS idx_booking_items_time
  ON booking_items(start_time, end_time);

CREATE INDEX IF NOT EXISTS idx_booking_items_court_time
  ON booking_items(court_id, start_time, end_time);

-- =========================================================
-- 5) NO OVERLAP ON SAME COURT FOR ACTIVE STATUSES
-- =========================================================
DO $$
BEGIN
  IF NOT EXISTS (
    SELECT 1
    FROM pg_constraint
    WHERE conname = 'no_overlapping_booking_items'
  ) THEN
    ALTER TABLE booking_items
      ADD CONSTRAINT no_overlapping_booking_items
      EXCLUDE USING gist
      (
        court_id WITH =,
        tstzrange(start_time, end_time, '[)') WITH &&
      )
      WHERE (status IN ('PENDING','CONFIRMED','IN_PLAY'));
  END IF;
END $$;

-- =========================================================
-- 6) ITEM STATUS HISTORY
-- =========================================================
CREATE TABLE IF NOT EXISTS booking_item_status_history (
  id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  booking_item_id UUID NOT NULL REFERENCES booking_items(id) ON DELETE CASCADE,
  old_status   booking_status,
  new_status   booking_status NOT NULL,
  changed_by   UUID REFERENCES auth_users(id),
  changed_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
  note         TEXT
);

CREATE INDEX IF NOT EXISTS idx_booking_item_hist_item
  ON booking_item_status_history(booking_item_id);

-- =========================================================
-- 7) ORDER STATUS HISTORY
-- =========================================================
CREATE TABLE IF NOT EXISTS booking_order_status_history (
  id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  booking_order_id UUID NOT NULL REFERENCES booking_orders(id) ON DELETE CASCADE,
  old_status   booking_order_status,
  new_status   booking_order_status NOT NULL,
  changed_by   UUID REFERENCES auth_users(id),
  changed_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
  note         TEXT
);

CREATE INDEX IF NOT EXISTS idx_booking_order_hist_order
  ON booking_order_status_history(booking_order_id);

-- =========================================================
-- 8) TRIGGERS UPDATED_AT
-- =========================================================
DO $$
BEGIN
  IF NOT EXISTS (
    SELECT 1 FROM pg_trigger WHERE tgname = 'tg_booking_orders_updated_at'
  ) THEN
    CREATE TRIGGER tg_booking_orders_updated_at
      BEFORE UPDATE ON booking_orders
      FOR EACH ROW
      EXECUTE FUNCTION set_updated_at();
  END IF;

  IF NOT EXISTS (
    SELECT 1 FROM pg_trigger WHERE tgname = 'tg_booking_items_updated_at'
  ) THEN
    CREATE TRIGGER tg_booking_items_updated_at
      BEFORE UPDATE ON booking_items
      FOR EACH ROW
      EXECUTE FUNCTION set_updated_at();
  END IF;
END $$;

-- =========================================================
-- 9) STATUS HISTORY FUNCTIONS
-- =========================================================
CREATE OR REPLACE FUNCTION app.tg_booking_items_status_history()
RETURNS TRIGGER AS $$
BEGIN
  IF (TG_OP = 'UPDATE') AND (OLD.status IS DISTINCT FROM NEW.status) THEN
    INSERT INTO app.booking_item_status_history (
      booking_item_id,
      old_status,
      new_status,
      changed_by,
      note
    )
    VALUES (
      NEW.id,
      OLD.status,
      NEW.status,
      app.current_app_user_id(),
      NULL
    );
  END IF;

  RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE OR REPLACE FUNCTION app.tg_booking_orders_status_history()
RETURNS TRIGGER AS $$
BEGIN
  IF (TG_OP = 'UPDATE') AND (OLD.status IS DISTINCT FROM NEW.status) THEN
    INSERT INTO app.booking_order_status_history (
      booking_order_id,
      old_status,
      new_status,
      changed_by,
      note
    )
    VALUES (
      NEW.id,
      OLD.status,
      NEW.status,
      app.current_app_user_id(),
      NULL
    );
  END IF;

  RETURN NEW;
END;
$$ LANGUAGE plpgsql;

-- =========================================================
-- 10) STATUS HISTORY TRIGGERS
-- =========================================================
DO $$
BEGIN
  IF NOT EXISTS (
    SELECT 1 FROM pg_trigger WHERE tgname = 'tg_booking_items_status_history'
  ) THEN
    CREATE TRIGGER tg_booking_items_status_history
      AFTER UPDATE OF status ON booking_items
      FOR EACH ROW
      EXECUTE FUNCTION tg_booking_items_status_history();
  END IF;

  IF NOT EXISTS (
    SELECT 1 FROM pg_trigger WHERE tgname = 'tg_booking_orders_status_history'
  ) THEN
    CREATE TRIGGER tg_booking_orders_status_history
      AFTER UPDATE OF status ON booking_orders
      FOR EACH ROW
      EXECUTE FUNCTION tg_booking_orders_status_history();
  END IF;
END $$;

ALTER TABLE app.booking_orders
ALTER COLUMN booked_by_user_id DROP NOT NULL;
ALTER TABLE app.booking_orders
ADD CONSTRAINT ck_booking_orders_booker
CHECK (
    (is_guest = true AND booked_by_user_id IS NULL AND guest_name IS NOT NULL AND guest_phone IS NOT NULL)
    OR
    (is_guest = false AND booked_by_user_id IS NOT NULL)
);

DO $$
BEGIN
  IF NOT EXISTS (
    SELECT 1 FROM pg_type WHERE typname = 'booking_invite_status'
  ) THEN
    CREATE TYPE booking_invite_status AS ENUM (
      'PENDING',
      'APPROVED',
      'REJECTED',
      'CANCELLED'
    );
  END IF;
END $$;

CREATE TABLE IF NOT EXISTS app.booking_participants (
  id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  booking_order_id   UUID NOT NULL REFERENCES app.booking_orders(id) ON DELETE CASCADE,
  user_id            UUID NOT NULL REFERENCES app.auth_users(id) ON DELETE CASCADE,
  joined_by_invite_id UUID,
  is_host            BOOLEAN NOT NULL DEFAULT FALSE,
  created_at         TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at         TIMESTAMPTZ NOT NULL DEFAULT now(),
  UNIQUE (booking_order_id, user_id)
);

CREATE INDEX IF NOT EXISTS idx_booking_participants_order
  ON app.booking_participants(booking_order_id);

CREATE INDEX IF NOT EXISTS idx_booking_participants_user
  ON app.booking_participants(user_id);

CREATE TABLE IF NOT EXISTS app.booking_invites (
  id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  booking_order_id    UUID NOT NULL REFERENCES app.booking_orders(id) ON DELETE CASCADE,
  invited_user_id     UUID NOT NULL REFERENCES app.auth_users(id) ON DELETE CASCADE,
  invited_by_user_id  UUID NOT NULL REFERENCES app.auth_users(id) ON DELETE RESTRICT,

  status              booking_invite_status NOT NULL DEFAULT 'PENDING',
  message             TEXT,

  reviewed_by         UUID REFERENCES app.auth_users(id),
  reviewed_at         TIMESTAMPTZ,

  rejection_reason    TEXT,
  cancelled_at        TIMESTAMPTZ,
  cancellation_reason TEXT,

  created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at          TIMESTAMPTZ NOT NULL DEFAULT now(),

  CONSTRAINT uq_booking_invite_unique UNIQUE (booking_order_id, invited_user_id)
);

CREATE INDEX IF NOT EXISTS idx_booking_invites_order
  ON app.booking_invites(booking_order_id);

CREATE INDEX IF NOT EXISTS idx_booking_invites_invited_user
  ON app.booking_invites(invited_user_id);

CREATE INDEX IF NOT EXISTS idx_booking_invites_status
  ON app.booking_invites(status);

DO $$
BEGIN
  IF NOT EXISTS (
    SELECT 1 FROM pg_trigger WHERE tgname = 'tg_booking_participants_updated_at'
  ) THEN
    CREATE TRIGGER tg_booking_participants_updated_at
      BEFORE UPDATE ON app.booking_participants
      FOR EACH ROW
      EXECUTE FUNCTION app.set_updated_at();
  END IF;

  IF NOT EXISTS (
    SELECT 1 FROM pg_trigger WHERE tgname = 'tg_booking_invites_updated_at'
  ) THEN
    CREATE TRIGGER tg_booking_invites_updated_at
      BEFORE UPDATE ON app.booking_invites
      FOR EACH ROW
      EXECUTE FUNCTION app.set_updated_at();
  END IF;
END $$;

-- =========================================================
-- Drop old simple assignment table and recreate
-- =========================================================

DROP TABLE IF EXISTS court_staff_assignment_tags CASCADE;
DROP TABLE IF EXISTS court_staff_tags CASCADE;
DROP TABLE IF EXISTS court_staff_assignments CASCADE;

SET search_path = app, public;

-- =========================================================
-- STAFF UPGRADE (simple version: assignment + tags only)
-- Drop old simple assignment table and recreate
-- =========================================================

DROP TABLE IF EXISTS app.court_staff_assignment_tags CASCADE;
DROP TABLE IF EXISTS app.court_staff_tags CASCADE;
DROP TABLE IF EXISTS app.court_staff_assignments CASCADE;

-- =========================================================
-- 1) COURT STAFF ASSIGNMENTS
--    Mỗi dòng = 1 user là staff của 1 sân
-- =========================================================
CREATE TABLE IF NOT EXISTS app.court_staff_assignments (
  id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  court_id       UUID NOT NULL REFERENCES app.courts(id) ON DELETE CASCADE,
  user_id        UUID NOT NULL REFERENCES app.auth_users(id) ON DELETE CASCADE,

  assigned_by    UUID REFERENCES app.auth_users(id),
  assigned_at    TIMESTAMPTZ NOT NULL DEFAULT now(),

  is_active      BOOLEAN NOT NULL DEFAULT TRUE,
  deactivated_at TIMESTAMPTZ,
  deactivated_by UUID REFERENCES app.auth_users(id),

  note           TEXT,

  created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at     TIMESTAMPTZ NOT NULL DEFAULT now(),

  CONSTRAINT uq_court_staff_assignment UNIQUE (court_id, user_id)
);

CREATE INDEX IF NOT EXISTS idx_court_staff_assignments_court
  ON app.court_staff_assignments(court_id);

CREATE INDEX IF NOT EXISTS idx_court_staff_assignments_user
  ON app.court_staff_assignments(user_id);

CREATE INDEX IF NOT EXISTS idx_court_staff_assignments_active
  ON app.court_staff_assignments(is_active);

-- updated_at trigger
DO $$
BEGIN
  IF NOT EXISTS (
    SELECT 1 FROM pg_trigger WHERE tgname = 'tg_court_staff_assignments_updated_at'
  ) THEN
    CREATE TRIGGER tg_court_staff_assignments_updated_at
      BEFORE UPDATE ON app.court_staff_assignments
      FOR EACH ROW
      EXECUTE FUNCTION app.set_updated_at();
  END IF;
END $$;

-- =========================================================
-- 2) STAFF TAG DEFINITIONS BY COURT
--    Tag nội bộ của từng sân
-- =========================================================
CREATE TABLE IF NOT EXISTS app.court_staff_tags (
  id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  court_id    UUID NOT NULL REFERENCES app.courts(id) ON DELETE CASCADE,

  code        VARCHAR(50) NOT NULL,
  name        VARCHAR(100) NOT NULL,
  color       VARCHAR(20),
  description TEXT,

  is_active   BOOLEAN NOT NULL DEFAULT TRUE,

  created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at  TIMESTAMPTZ NOT NULL DEFAULT now(),

  CONSTRAINT uq_court_staff_tag_code UNIQUE (court_id, code)
);

CREATE INDEX IF NOT EXISTS idx_court_staff_tags_court
  ON app.court_staff_tags(court_id);

CREATE INDEX IF NOT EXISTS idx_court_staff_tags_active
  ON app.court_staff_tags(is_active);

DO $$
BEGIN
  IF NOT EXISTS (
    SELECT 1 FROM pg_trigger WHERE tgname = 'tg_court_staff_tags_updated_at'
  ) THEN
    CREATE TRIGGER tg_court_staff_tags_updated_at
      BEFORE UPDATE ON app.court_staff_tags
      FOR EACH ROW
      EXECUTE FUNCTION app.set_updated_at();
  END IF;
END $$;

-- =========================================================
-- 3) ASSIGN TAGS TO STAFF ASSIGNMENT
--    Mỗi staff trong sân có thể có nhiều tag
-- =========================================================
CREATE TABLE IF NOT EXISTS app.court_staff_assignment_tags (
  assignment_id UUID NOT NULL REFERENCES app.court_staff_assignments(id) ON DELETE CASCADE,
  tag_id        UUID NOT NULL REFERENCES app.court_staff_tags(id) ON DELETE CASCADE,

  assigned_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
  assigned_by   UUID REFERENCES app.auth_users(id),

  PRIMARY KEY (assignment_id, tag_id)
);

CREATE INDEX IF NOT EXISTS idx_court_staff_assignment_tags_tag
  ON app.court_staff_assignment_tags(tag_id);

ALTER TABLE app.auth_users
ADD COLUMN IF NOT EXISTS password_reset_code VARCHAR(20),
ADD COLUMN IF NOT EXISTS password_reset_expired_at TIMESTAMPTZ;

-- =========================================================
-- End
-- =========================================================
