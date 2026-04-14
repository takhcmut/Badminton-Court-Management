ALTER TABLE app.auth_users
    ADD COLUMN IF NOT EXISTS skill_level VARCHAR(60);

UPDATE app.auth_users u
SET skill_level = 'Beginner'
WHERE skill_level IS NULL
  AND EXISTS (
      SELECT 1
      FROM app.auth_user_global_roles gr
      WHERE gr.user_id = u.id
        AND gr.role IN ('GUEST_PLAYER', 'CLUB_MEMBER', 'CLUB_LEADER')
  );

DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM pg_type
        JOIN pg_namespace ns ON ns.oid = pg_type.typnamespace
        WHERE pg_type.typname = 'club_join_approval_mode'
          AND ns.nspname = 'app'
    ) AND NOT EXISTS (
        SELECT 1
        FROM pg_enum e
        JOIN pg_type t ON t.oid = e.enumtypid
        JOIN pg_namespace ns ON ns.oid = t.typnamespace
        WHERE t.typname = 'club_join_approval_mode'
          AND ns.nspname = 'app'
          AND e.enumlabel = 'AUTO_APPROVE_BY_SKILL'
    ) THEN
        ALTER TYPE app.club_join_approval_mode ADD VALUE 'AUTO_APPROVE_BY_SKILL';
    END IF;
END $$;
