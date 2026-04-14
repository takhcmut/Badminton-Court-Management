DO $$
BEGIN
    IF to_regclass('app.clubs') IS NOT NULL THEN
        EXECUTE 'DROP TRIGGER IF EXISTS tg_clubs_add_leader_member ON app.clubs';
    END IF;

    IF to_regclass('clubs') IS NOT NULL THEN
        EXECUTE 'DROP TRIGGER IF EXISTS tg_clubs_add_leader_member ON clubs';
    END IF;
END $$;

DROP FUNCTION IF EXISTS app.tg_clubs_add_leader_member();
DROP FUNCTION IF EXISTS tg_clubs_add_leader_member();

INSERT INTO app.club_members (
    id,
    club_id,
    user_id,
    role,
    joined_at,
    is_active,
    created_at,
    updated_at
)
SELECT
    gen_random_uuid(),
    c.id,
    c.leader_user_id,
    cast('LEADER' as app.club_member_role),
    coalesce(c.created_at, now()),
    true,
    now(),
    now()
FROM app.clubs c
WHERE c.leader_user_id IS NOT NULL
ON CONFLICT (club_id, user_id) DO UPDATE
SET
    role = cast('LEADER' as app.club_member_role),
    is_active = true,
    joined_at = coalesce(app.club_members.joined_at, excluded.joined_at),
    updated_at = now();
