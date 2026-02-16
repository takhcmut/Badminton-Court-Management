-- Users required for API Tests (get-courts)
-- Set search path to ensure triggers find tables correctly
SET search_path TO app, public;

INSERT INTO app.auth_users (id, email, password_hash, full_name, status) VALUES 
('aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 'owner_a@example.com', '$2a$10$abcdefghijklmnopqrstuv', 'Owner A', 'ACTIVE'),
('bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', 'owner_b@example.com', '$2a$10$abcdefghijklmnopqrstuv', 'Owner B', 'ACTIVE')
ON CONFLICT (id) DO NOTHING;

-- Optionally, verify courts table is clean or truncated? No, manual clean is safer.
