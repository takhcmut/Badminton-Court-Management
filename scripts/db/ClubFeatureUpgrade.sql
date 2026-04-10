SET search_path = app, public;

ALTER TABLE IF EXISTS app.clubs
  ADD COLUMN IF NOT EXISTS city VARCHAR(120),
  ADD COLUMN IF NOT EXISTS district VARCHAR(120),
  ADD COLUMN IF NOT EXISTS skill_level VARCHAR(60),
  ADD COLUMN IF NOT EXISTS schedule_text VARCHAR(255),
  ADD COLUMN IF NOT EXISTS contact_info VARCHAR(255),
  ADD COLUMN IF NOT EXISTS club_rules TEXT,
  ADD COLUMN IF NOT EXISTS image_url TEXT;

CREATE INDEX IF NOT EXISTS idx_clubs_district ON app.clubs(district);
CREATE INDEX IF NOT EXISTS idx_clubs_skill_level ON app.clubs(skill_level);

create or replace function app.tg_clubs_add_leader_member()
returns trigger
language plpgsql
as $$
begin
    if new.leader_user_id is not null then
        insert into app.club_members (
            club_id, user_id, role, joined_at, is_active, created_at, updated_at
        )
        values (
            new.id,
            new.leader_user_id,
            'LEADER'::app.club_member_role,
            now(),
            true,
            now(),
            now()
        )
        on conflict do nothing;
    end if;

    return new;
end;
$$;
