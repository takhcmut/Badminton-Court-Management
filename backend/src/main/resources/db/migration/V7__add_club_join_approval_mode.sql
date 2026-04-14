DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM pg_type
        JOIN pg_namespace ns ON ns.oid = pg_type.typnamespace
        WHERE pg_type.typname = 'club_join_approval_mode'
          AND ns.nspname = 'app'
    ) THEN
        CREATE TYPE app.club_join_approval_mode AS ENUM ('MANUAL', 'AUTO_APPROVE_ALL');
    END IF;
END $$;

ALTER TABLE app.clubs
    ADD COLUMN IF NOT EXISTS join_approval_mode app.club_join_approval_mode NOT NULL DEFAULT 'MANUAL';
