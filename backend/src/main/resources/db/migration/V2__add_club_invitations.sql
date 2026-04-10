DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM pg_type
        JOIN pg_namespace ns ON ns.oid = pg_type.typnamespace
        WHERE pg_type.typname = 'club_invitation_status'
          AND ns.nspname = 'app'
    ) THEN
        CREATE TYPE app.club_invitation_status AS ENUM ('INVITED', 'ACCEPTED', 'DECLINED');
    END IF;
END $$;

CREATE TABLE IF NOT EXISTS app.club_invitations (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    club_id UUID NOT NULL REFERENCES app.clubs(id) ON DELETE CASCADE,
    invited_user_id UUID NOT NULL REFERENCES app.auth_users(id) ON DELETE CASCADE,
    invited_by_user_id UUID NOT NULL REFERENCES app.auth_users(id) ON DELETE RESTRICT,
    status app.club_invitation_status NOT NULL DEFAULT 'INVITED',
    responded_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_club_invitation_unique UNIQUE (club_id, invited_user_id)
);

CREATE INDEX IF NOT EXISTS idx_club_invitations_invited_user
    ON app.club_invitations(invited_user_id);

CREATE INDEX IF NOT EXISTS idx_club_invitations_status
    ON app.club_invitations(status);
