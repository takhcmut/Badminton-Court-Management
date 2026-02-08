/* =========================================================
   Badminton Club - PostgreSQL init
   DB: "badminton-club"
   Schema: app
   ========================================================= */

-- 0) Create database (run as postgres/superuser)
-- Nếu bạn dùng psql, có thể chạy:
--   psql -U postgres -f init.sql
-- và đảm bảo đoạn CREATE DATABASE chạy ở kết nối "postgres" (không phải DB đang dùng)

DO $$
BEGIN
  IF NOT EXISTS (SELECT 1 FROM pg_database WHERE datname = 'badminton-club') THEN
    EXECUTE 'CREATE DATABASE "badminton-club" WITH ENCODING ''UTF8'' TEMPLATE template0';
  END IF;
END $$;

-- =========================================================
-- Từ đây trở xuống: chạy trong DB "badminton-club"
-- =========================================================

-- Extensions
CREATE EXTENSION IF NOT EXISTS pgcrypto;   -- gen_random_uuid()
CREATE EXTENSION IF NOT EXISTS citext;     -- case-insensitive text (email)
CREATE EXTENSION IF NOT EXISTS btree_gist; -- exclusion constraint (no overlap booking)

-- Schema
CREATE SCHEMA IF NOT EXISTS app;
SET search_path = app, public;

-- =========================================================
-- 1) ENUMs
-- =========================================================
DO $$
BEGIN
  IF NOT EXISTS (SELECT 1 FROM pg_type WHERE typname = 'user_status') THEN
    CREATE TYPE user_status AS ENUM ('ACTIVE','INACTIVE','LOCKED');
  END IF;

  IF NOT EXISTS (SELECT 1 FROM pg_type WHERE typname = 'club_member_role') THEN
    CREATE TYPE club_member_role AS ENUM ('OWNER','ADMIN','MEMBER');
  END IF;

  IF NOT EXISTS (SELECT 1 FROM pg_type WHERE typname = 'join_request_status') THEN
    CREATE TYPE join_request_status AS ENUM ('PENDING','APPROVED','REJECTED','CANCELLED');
  END IF;

  IF NOT EXISTS (SELECT 1 FROM pg_type WHERE typname = 'court_status') THEN
    CREATE TYPE court_status AS ENUM ('ACTIVE','INACTIVE','MAINTENANCE');
  END IF;

  IF NOT EXISTS (SELECT 1 FROM pg_type WHERE typname = 'booking_status') THEN
    CREATE TYPE booking_status AS ENUM ('PENDING','CONFIRMED','REJECTED','CANCELLED','COMPLETED');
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
END $$;

-- =========================================================
-- 2) Common audit columns guideline
-- (Không tạo type riêng để giữ SQL đơn giản)
-- created_at, updated_at, deleted_at (soft delete)
-- =========================================================

-- =========================================================
-- 3) AUTH & RBAC
-- =========================================================

CREATE TABLE IF NOT EXISTS auth_users (
  id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  email             CITEXT NOT NULL UNIQUE,
  phone             VARCHAR(20) UNIQUE,
  full_name         VARCHAR(150),
  password_hash     TEXT NOT NULL,
  status            user_status NOT NULL DEFAULT 'ACTIVE',
  last_login_at     TIMESTAMPTZ,
  created_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
  deleted_at        TIMESTAMPTZ
);

CREATE INDEX IF NOT EXISTS idx_auth_users_status ON auth_users(status);
CREATE INDEX IF NOT EXISTS idx_auth_users_deleted ON auth_users(deleted_at);

CREATE TABLE IF NOT EXISTS auth_roles (
  id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  code        VARCHAR(50) NOT NULL UNIQUE, -- e.g. SUPER_ADMIN, CLUB_OWNER, COURT_OWNER
  name        VARCHAR(120) NOT NULL,
  description TEXT,
  created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS auth_permissions (
  id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  code        VARCHAR(80) NOT NULL UNIQUE, -- e.g. SB01_CREATE_COURT
  name        VARCHAR(150) NOT NULL,
  description TEXT,
  created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS auth_role_permissions (
  role_id       UUID NOT NULL REFERENCES auth_roles(id) ON DELETE CASCADE,
  permission_id UUID NOT NULL REFERENCES auth_permissions(id) ON DELETE CASCADE,
  PRIMARY KEY (role_id, permission_id)
);

CREATE TABLE IF NOT EXISTS auth_user_roles (
  user_id UUID NOT NULL REFERENCES auth_users(id) ON DELETE CASCADE,
  role_id UUID NOT NULL REFERENCES auth_roles(id) ON DELETE CASCADE,
  PRIMARY KEY (user_id, role_id)
);

-- Tokens
CREATE TABLE IF NOT EXISTS auth_refresh_tokens (
  id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id     UUID NOT NULL REFERENCES auth_users(id) ON DELETE CASCADE,
  token_hash  TEXT NOT NULL, -- store hashed token
  issued_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
  expires_at  TIMESTAMPTZ NOT NULL,
  revoked_at  TIMESTAMPTZ,
  user_agent  TEXT,
  ip_address  INET
);

CREATE INDEX IF NOT EXISTS idx_refresh_tokens_user ON auth_refresh_tokens(user_id);
CREATE INDEX IF NOT EXISTS idx_refresh_tokens_expires ON auth_refresh_tokens(expires_at);

CREATE TABLE IF NOT EXISTS auth_password_reset_tokens (
  id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id     UUID NOT NULL REFERENCES auth_users(id) ON DELETE CASCADE,
  token_hash  TEXT NOT NULL,
  issued_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
  expires_at  TIMESTAMPTZ NOT NULL,
  used_at     TIMESTAMPTZ
);

CREATE INDEX IF NOT EXISTS idx_pwd_reset_user ON auth_password_reset_tokens(user_id);
CREATE INDEX IF NOT EXISTS idx_pwd_reset_expires ON auth_password_reset_tokens(expires_at);

-- =========================================================
-- 4) CLUB
-- =========================================================

CREATE TABLE IF NOT EXISTS clubs (
  id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  name         VARCHAR(200) NOT NULL,
  description  TEXT,
  owner_user_id UUID NOT NULL REFERENCES auth_users(id),
  is_active    BOOLEAN NOT NULL DEFAULT TRUE,
  created_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
  deleted_at   TIMESTAMPTZ
);

CREATE INDEX IF NOT EXISTS idx_clubs_owner ON clubs(owner_user_id);
CREATE INDEX IF NOT EXISTS idx_clubs_active ON clubs(is_active);

CREATE TABLE IF NOT EXISTS club_members (
  id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  club_id     UUID NOT NULL REFERENCES clubs(id) ON DELETE CASCADE,
  user_id     UUID NOT NULL REFERENCES auth_users(id) ON DELETE CASCADE,
  role        club_member_role NOT NULL DEFAULT 'MEMBER',
  joined_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
  is_active   BOOLEAN NOT NULL DEFAULT TRUE,
  created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
  UNIQUE (club_id, user_id)
);

CREATE INDEX IF NOT EXISTS idx_club_members_user ON club_members(user_id);
CREATE INDEX IF NOT EXISTS idx_club_members_role ON club_members(role);

CREATE TABLE IF NOT EXISTS club_join_requests (
  id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  club_id       UUID NOT NULL REFERENCES clubs(id) ON DELETE CASCADE,
  user_id       UUID NOT NULL REFERENCES auth_users(id) ON DELETE CASCADE,
  message       TEXT,
  status        join_request_status NOT NULL DEFAULT 'PENDING',
  reviewed_by   UUID REFERENCES auth_users(id),
  reviewed_at   TIMESTAMPTZ,
  created_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
  UNIQUE (club_id, user_id)
);

CREATE INDEX IF NOT EXISTS idx_join_requests_status ON club_join_requests(status);

-- =========================================================
-- 5) COURTS (Sân)
-- =========================================================

CREATE TABLE IF NOT EXISTS courts (
  id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  owner_user_id  UUID NOT NULL REFERENCES auth_users(id),   -- "sân của mình"
  club_id        UUID REFERENCES clubs(id),                  -- nếu sân thuộc CLB (optional)
  name           VARCHAR(200) NOT NULL,
  address_line   VARCHAR(255) NOT NULL,
  ward           VARCHAR(120),
  district       VARCHAR(120),
  city           VARCHAR(120),
  latitude       NUMERIC(10,7),
  longitude      NUMERIC(10,7),
  court_count    INT NOT NULL DEFAULT 1 CHECK (court_count > 0),
  hourly_rate    NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (hourly_rate >= 0),
  open_time      TIME,   -- giờ mở cửa
  close_time     TIME,   -- giờ đóng cửa
  amenities      JSONB NOT NULL DEFAULT '{}'::jsonb,
  is_public      BOOLEAN NOT NULL DEFAULT TRUE,
  status         court_status NOT NULL DEFAULT 'ACTIVE',
  created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
  deleted_at     TIMESTAMPTZ
);

CREATE INDEX IF NOT EXISTS idx_courts_owner ON courts(owner_user_id);
CREATE INDEX IF NOT EXISTS idx_courts_club ON courts(club_id);
CREATE INDEX IF NOT EXISTS idx_courts_status ON courts(status);
CREATE INDEX IF NOT EXISTS idx_courts_deleted ON courts(deleted_at);

CREATE TABLE IF NOT EXISTS court_photos (
  id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  court_id    UUID NOT NULL REFERENCES courts(id) ON DELETE CASCADE,
  url         TEXT NOT NULL,
  sort_order  INT NOT NULL DEFAULT 0,
  created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_court_photos_court ON court_photos(court_id);

-- =========================================================
-- 6) BOOKING (Đặt sân)
-- =========================================================

CREATE TABLE IF NOT EXISTS bookings (
  id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  court_id           UUID NOT NULL REFERENCES courts(id) ON DELETE RESTRICT,
  booked_by_user_id  UUID NOT NULL REFERENCES auth_users(id) ON DELETE RESTRICT,

  -- Đặt hộ / khách vãng lai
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

CREATE INDEX IF NOT EXISTS idx_bookings_court ON bookings(court_id);
CREATE INDEX IF NOT EXISTS idx_bookings_user ON bookings(booked_by_user_id);
CREATE INDEX IF NOT EXISTS idx_bookings_status ON bookings(status);
CREATE INDEX IF NOT EXISTS idx_bookings_time ON bookings(start_time, end_time);

-- Không cho đặt trùng giờ trên cùng 1 sân với status PENDING/CONFIRMED
-- (có thể chỉnh rule theo nghiệp vụ)
DO $$
BEGIN
  IF NOT EXISTS (
    SELECT 1 FROM pg_constraint WHERE conname = 'no_overlapping_bookings'
  ) THEN
    ALTER TABLE bookings
      ADD CONSTRAINT no_overlapping_bookings
      EXCLUDE USING gist
      (
        court_id WITH =,
        tstzrange(start_time, end_time, '[)') WITH &&
      )
      WHERE (status IN ('PENDING','CONFIRMED'));
  END IF;
END $$;

-- Lịch sử trạng thái booking (audit trail)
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

-- =========================================================
-- 7) REVIEW (Đánh giá sân)
-- =========================================================

CREATE TABLE IF NOT EXISTS court_reviews (
  id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  court_id    UUID NOT NULL REFERENCES courts(id) ON DELETE CASCADE,
  user_id     UUID NOT NULL REFERENCES auth_users(id) ON DELETE CASCADE,
  booking_id  UUID REFERENCES bookings(id) ON DELETE SET NULL,
  rating      SMALLINT NOT NULL CHECK (rating BETWEEN 1 AND 5),
  comment     TEXT,
  created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
  UNIQUE (court_id, user_id)
);

CREATE INDEX IF NOT EXISTS idx_reviews_court ON court_reviews(court_id);

-- =========================================================
-- 8) MEMBERSHIP (Gói hội viên)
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

CREATE INDEX IF NOT EXISTS idx_membership_plans_club ON membership_plans(club_id);
CREATE INDEX IF NOT EXISTS idx_membership_plans_active ON membership_plans(is_active);

CREATE TABLE IF NOT EXISTS club_memberships (
  id         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  club_id    UUID NOT NULL REFERENCES clubs(id) ON DELETE CASCADE,
  user_id    UUID NOT NULL REFERENCES auth_users(id) ON DELETE CASCADE,
  plan_id    UUID NOT NULL REFERENCES membership_plans(id) ON DELETE RESTRICT,
  status     membership_status NOT NULL DEFAULT 'ACTIVE',
  start_date DATE NOT NULL DEFAULT CURRENT_DATE,
  end_date   DATE NOT NULL,
  payment_ref VARCHAR(120),
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  CONSTRAINT chk_membership_dates CHECK (start_date <= end_date)
);

CREATE INDEX IF NOT EXISTS idx_club_memberships_user ON club_memberships(user_id);
CREATE INDEX IF NOT EXISTS idx_club_memberships_club ON club_memberships(club_id);
CREATE INDEX IF NOT EXISTS idx_club_memberships_status ON club_memberships(status);

-- =========================================================
-- 9) MAINTENANCE (Bảo trì sân)
-- =========================================================

CREATE TABLE IF NOT EXISTS maintenance_tickets (
  id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  court_id        UUID NOT NULL REFERENCES courts(id) ON DELETE CASCADE,
  reported_by     UUID NOT NULL REFERENCES auth_users(id) ON DELETE RESTRICT,
  title          VARCHAR(200) NOT NULL,
  description    TEXT,
  severity       maintenance_severity NOT NULL DEFAULT 'LOW',
  status         maintenance_status NOT NULL DEFAULT 'OPEN',
  resolved_at    TIMESTAMPTZ,
  created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at     TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_maint_court ON maintenance_tickets(court_id);
CREATE INDEX IF NOT EXISTS idx_maint_status ON maintenance_tickets(status);

CREATE TABLE IF NOT EXISTS maintenance_updates (
  id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  ticket_id     UUID NOT NULL REFERENCES maintenance_tickets(id) ON DELETE CASCADE,
  updated_by    UUID NOT NULL REFERENCES auth_users(id) ON DELETE RESTRICT,
  new_status    maintenance_status,
  note          TEXT,
  created_at    TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_maint_updates_ticket ON maintenance_updates(ticket_id);

-- =========================================================
-- 10) UPDATED_AT trigger (optional nhưng “enterprise”)
-- =========================================================
CREATE OR REPLACE FUNCTION set_updated_at()
RETURNS TRIGGER AS $$
BEGIN
  NEW.updated_at = now();
  RETURN NEW;
END;
$$ LANGUAGE plpgsql;

DO $$
BEGIN
  -- attach triggers only if not exists
  IF NOT EXISTS (SELECT 1 FROM pg_trigger WHERE tgname = 'tg_auth_users_updated_at') THEN
    CREATE TRIGGER tg_auth_users_updated_at BEFORE UPDATE ON auth_users
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();
  END IF;

  IF NOT EXISTS (SELECT 1 FROM pg_trigger WHERE tgname = 'tg_clubs_updated_at') THEN
    CREATE TRIGGER tg_clubs_updated_at BEFORE UPDATE ON clubs
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();
  END IF;

  IF NOT EXISTS (SELECT 1 FROM pg_trigger WHERE tgname = 'tg_courts_updated_at') THEN
    CREATE TRIGGER tg_courts_updated_at BEFORE UPDATE ON courts
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();
  END IF;

  IF NOT EXISTS (SELECT 1 FROM pg_trigger WHERE tgname = 'tg_bookings_updated_at') THEN
    CREATE TRIGGER tg_bookings_updated_at BEFORE UPDATE ON bookings
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();
  END IF;

  IF NOT EXISTS (SELECT 1 FROM pg_trigger WHERE tgname = 'tg_reviews_updated_at') THEN
    CREATE TRIGGER tg_reviews_updated_at BEFORE UPDATE ON court_reviews
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();
  END IF;

  IF NOT EXISTS (SELECT 1 FROM pg_trigger WHERE tgname = 'tg_membership_plans_updated_at') THEN
    CREATE TRIGGER tg_membership_plans_updated_at BEFORE UPDATE ON membership_plans
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();
  END IF;

  IF NOT EXISTS (SELECT 1 FROM pg_trigger WHERE tgname = 'tg_club_memberships_updated_at') THEN
    CREATE TRIGGER tg_club_memberships_updated_at BEFORE UPDATE ON club_memberships
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();
  END IF;

  IF NOT EXISTS (SELECT 1 FROM pg_trigger WHERE tgname = 'tg_maintenance_tickets_updated_at') THEN
    CREATE TRIGGER tg_maintenance_tickets_updated_at BEFORE UPDATE ON maintenance_tickets
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();
  END IF;
END $$;

-- =========================================================
-- End
-- =========================================================
