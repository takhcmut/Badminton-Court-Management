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
