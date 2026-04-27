ALTER TYPE app.global_role ADD VALUE IF NOT EXISTS 'OWNER';

ALTER TABLE app.courts
    ADD COLUMN IF NOT EXISTS ward_code VARCHAR(40),
    ADD COLUMN IF NOT EXISTS district_code VARCHAR(40),
    ADD COLUMN IF NOT EXISTS province_code VARCHAR(40);

CREATE INDEX IF NOT EXISTS idx_courts_location_codes
    ON app.courts(province_code, district_code, ward_code);
