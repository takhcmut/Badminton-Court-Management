SET search_path = app, public;

DO $$
BEGIN
  IF NOT EXISTS (
    SELECT 1 FROM pg_type WHERE typname = 'club_join_approval_mode'
  ) THEN
    CREATE TYPE club_join_approval_mode AS ENUM ('MANUAL', 'AUTO_APPROVE_ALL', 'AUTO_APPROVE_BY_SKILL');
  END IF;

  IF NOT EXISTS (
    SELECT 1 FROM pg_type WHERE typname = 'club_invitation_status'
  ) THEN
    CREATE TYPE club_invitation_status AS ENUM ('INVITED', 'ACCEPTED', 'DECLINED');
  END IF;
END $$;

ALTER TABLE IF EXISTS app.auth_users
  ADD COLUMN IF NOT EXISTS in_app_notifications_enabled BOOLEAN NOT NULL DEFAULT TRUE,
  ADD COLUMN IF NOT EXISTS email_notifications_enabled BOOLEAN NOT NULL DEFAULT TRUE,
  ADD COLUMN IF NOT EXISTS booking_updates_enabled BOOLEAN NOT NULL DEFAULT TRUE,
  ADD COLUMN IF NOT EXISTS club_updates_enabled BOOLEAN NOT NULL DEFAULT TRUE;

ALTER TABLE IF EXISTS app.clubs
  ADD COLUMN IF NOT EXISTS city VARCHAR(120),
  ADD COLUMN IF NOT EXISTS district VARCHAR(120),
  ADD COLUMN IF NOT EXISTS skill_level VARCHAR(60),
  ADD COLUMN IF NOT EXISTS join_approval_mode club_join_approval_mode NOT NULL DEFAULT 'MANUAL',
  ADD COLUMN IF NOT EXISTS schedule_text VARCHAR(255),
  ADD COLUMN IF NOT EXISTS contact_info VARCHAR(255),
  ADD COLUMN IF NOT EXISTS club_rules TEXT,
  ADD COLUMN IF NOT EXISTS image_url TEXT;

CREATE TABLE IF NOT EXISTS app.club_invitations (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  club_id UUID NOT NULL REFERENCES app.clubs(id) ON DELETE CASCADE,
  invited_user_id UUID NOT NULL REFERENCES app.auth_users(id) ON DELETE CASCADE,
  invited_by_user_id UUID NOT NULL REFERENCES app.auth_users(id) ON DELETE RESTRICT,
  status club_invitation_status NOT NULL DEFAULT 'INVITED',
  responded_at TIMESTAMPTZ,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  CONSTRAINT uq_club_invitation_unique UNIQUE (club_id, invited_user_id)
);

CREATE INDEX IF NOT EXISTS idx_club_invitations_invited_user
  ON app.club_invitations(invited_user_id);

CREATE INDEX IF NOT EXISTS idx_club_invitations_status
  ON app.club_invitations(status);

DO $$
BEGIN
  IF NOT EXISTS (
    SELECT 1 FROM pg_trigger WHERE tgname = 'tg_club_invitations_updated_at'
  ) THEN
    CREATE TRIGGER tg_club_invitations_updated_at
      BEFORE UPDATE ON app.club_invitations
      FOR EACH ROW EXECUTE FUNCTION app.set_updated_at();
  END IF;
END $$;
