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

-- Leader membership is handled by the application service to avoid duplicate records.
