-- Users required for API Tests (get-courts)
-- Set search path to ensure triggers find tables correctly
SET search_path TO app, public;

SET client_encoding = 'UTF8';

-- Truncate booking-related tables to clear existing data
TRUNCATE TABLE app.booking_orders RESTART IDENTITY CASCADE;
TRUNCATE TABLE app.booking_items RESTART IDENTITY CASCADE;

--Truncate user-related tables to clear existing data
TRUNCATE TABLE app.auth_user_global_roles RESTART IDENTITY CASCADE;
TRUNCATE TABLE app.auth_users RESTART IDENTITY CASCADE;

INSERT INTO app.auth_users (id, created_at, deleted_at, email, full_name, last_login_at, password_hash, password_reset_code, password_reset_expired_at, phone, status, updated_at) VALUES 
('aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', '2026-03-22 10:00:00+07', null, 'owner_a@example.com', 'Owner A', null, '$2a$10$abcdefghijklmnopqrstuv', null, null, null, 'ACTIVE', '2026-03-22 10:00:00+07'),
('bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', '2026-03-22 10:00:00+07', null, 'owner_b@example.com', 'Owner B', null, '$2a$10$abcdefghijklmnopqrstuv', null, null, null, 'ACTIVE', '2026-03-22 10:00:00+07'),
('00cc8f4a-0a5a-4d1e-8977-51fae2c21c5f', '2026-03-22 10:00:00+07', null, 'owner@example.com,', 'Owner', null, '$2a$10$abcdefghijklmnopqrstuv', null, null, null, 'ACTIVE', '2026-03-22 10:00:00+07'),
('4f40055c-bc3d-455e-80f3-12bc440c201b', '2026-03-22 11:22:24.92989+07', null, 'admin@example.com', 'admin', '2026-03-22 13:54:12.074041+07', '$2a$10$VgM7819LJWuRqC6zkKtdW.K8IeMkaoZ3mE.CtHJxahRWV8AbX/y5W', null, null, null, 'ACTIVE', '2026-03-22 13:54:11.916729+07'),
('42c36886-5858-4097-9251-efc2079d0893', '2026-03-22 11:26:52.434018+07', null, 'player@example.com', 'Player', null, '$2a$10$T/6kYfrznh9bdb7l.NT.ROZaQZ4pIYkJbXB000k.JD6wPiWivhmXy', null, null, null, 'ACTIVE', '2026-03-22 11:26:52.434018+07'),
('d07a17f4-6250-4443-9a26-35cbca7119e2', '2026-03-22 11:44:42.178763+07', null, 'staff@example.com', 'Staff', null, '$2a$10$Gc6.jHl3.8aniDzD3F5Do.IK8lnaLUH.56iIyMXqOu9alyuFeoYI.', null, null, null, 'ACTIVE', '2026-03-22 11:44:42.178763+07')
ON CONFLICT (id) DO NOTHING;

INSERT INTO app.auth_user_global_roles (user_id, role) VALUES 
('4f40055c-bc3d-455e-80f3-12bc440c201b', 'ADMIN'),
('42c36886-5858-4097-9251-efc2079d0893', 'GUEST_PLAYER'),
('d07a17f4-6250-4443-9a26-35cbca7119e2', 'STAFF')
ON CONFLICT DO NOTHING;

TRUNCATE TABLE app.courts RESTART IDENTITY CASCADE;

-- Insert test data for courts

INSERT INTO app.courts (id, owner_user_id, name, address_line, ward, district, city, latitude, longitude, hourly_rate, amenities, is_public, status) VALUES 
('11111111-1111-1111-1111-111111111111', '00cc8f4a-0a5a-4d1e-8977-51fae2c21c5f', 'Sân VNB Nguyễn Hữu Cảnh', '100 Nguyễn Hữu Cảnh', 'Phường Bình Thạnh', 'Quận Bình Thạnh', 'Thành phố Hồ Chí Minh', 10.793836, 106.716124, 150000, '{"wifi": true, "Parking": true, "water": true}', true, 'ACTIVE'),
('22222222-2222-2222-2222-222222222222', '00cc8f4a-0a5a-4d1e-8977-51fae2c21c5f', 'Cầu Lông ABC', '20 Lê Văn Tâm', 'Phường Tân Bình', 'Quận Tân Bình', 'Thành phố Hồ Chí Minh', 10.820202, 106.666666, 120000, '{"wifi": true, "Parking": true, "water": false}', true, 'ACTIVE'),
('33333333-3333-3333-3333-333333333333', '00cc8f4a-0a5a-4d1e-8977-51fae2c21c5f', 'Sân 123', '34/2 Nguyễn Kiệm', 'Phường Phú Nhuận', 'Quận Phú Nhuận', 'Thành phố Hồ Chí Minh', 10.801644, 106.711867, 100000, '{"wifi": false, "Parking": true}', true, 'ACTIVE'),
('44444444-4444-4444-4444-444444444444', '00cc8f4a-0a5a-4d1e-8977-51fae2c21c5f', 'Sân Bình Phú', '302 Nơ Trang Long', 'Phường Bình Thạnh', 'Quận Bình Thạnh', 'Thành phố Hồ Chí Minh', 10.817342, 106.701140, 140000, '{"wifi": true, "Parking": true, "fans": true}', true, 'ACTIVE'),
('55555555-5555-5555-5555-555555555555', '00cc8f4a-0a5a-4d1e-8977-51fae2c21c5f', 'Cầu Lông Viettel', '789 Trường Chinh', 'Phường Tân Bình', 'Quận Tân Bình', 'Thành phố Hồ Chí Minh', 10.819020, 106.643320, 180000, '{"wifi": true, "Parking": true, "shower": true}', true, 'ACTIVE'),
('66666666-6666-6666-6666-666666666666', '00cc8f4a-0a5a-4d1e-8977-51fae2c21c5f', 'Sân Thảo An', '120 Trần Não', 'Phường An Khánh', 'Thành phố Thủ Đức', 'Thành phố Hồ Chí Minh', 10.803322, 106.732958, 110000, '{"wifi": false, "Parking": true}', true, 'MAINTENANCE'),
('77777777-7777-7777-7777-777777777777', '00cc8f4a-0a5a-4d1e-8977-51fae2c21c5f', 'Sân Gò Vấp', '55 Quang Trung', 'Phường Gò Vấp', 'Quận Gò Vấp', 'Thành phố Hồ Chí Minh', 10.816666, 106.677555, 125000, '{"wifi": true, "Parking": true, "shop": true}', true, 'ACTIVE'),
('88888888-8888-8888-8888-888888888888', '00cc8f4a-0a5a-4d1e-8977-51fae2c21c5f', 'Sân Thống Nhất', '132 Đào Duy Từ', 'Phường Chợ Lớn', 'Quận 10', 'Thành phố Hồ Chí Minh', 10.760773, 106.663185, 200000, '{"wifi": true, "Parking": true, "cafe": true}', true, 'ACTIVE'),
('99999999-9999-9999-9999-999999999999', '00cc8f4a-0a5a-4d1e-8977-51fae2c21c5f', 'Sân VNB Quận 7', '12 Nguyễn Thị Thập', 'Phường Tân Thuận', 'Quận 7', 'Thành phố Hồ Chí Minh', 10.738127, 106.716335, 160000, '{"wifi": true, "Parking": true}', true, 'ACTIVE'),
('00000000-0000-0000-0000-000000000000', '00cc8f4a-0a5a-4d1e-8977-51fae2c21c5f', 'Sân Kỳ Hòa', '120 Sư Vạn Hạnh', 'Phường Hòa Hưng', 'Quận 10', 'Thành phố Hồ Chí Minh', 10.771960, 106.666992, 175000, '{"wifi": true, "Parking": true, "ac": true}', true, 'INACTIVE'),
('11111111-2222-3333-4444-555555555555', '00cc8f4a-0a5a-4d1e-8977-51fae2c21c5f', 'Sân VNB Tân Phú', '12 Lũy Bán Bích', 'Phường Tân Phú', 'Quận Tân Phú', 'Thành phố Hồ Chí Minh', 10.768123, 106.634567, 130000, '{"wifi": true, "Parking": true, "water": true}', true, 'ACTIVE'),
('22222222-3333-4444-5555-666666666666', '00cc8f4a-0a5a-4d1e-8977-51fae2c21c5f', 'Sân Cầu Lông Q8', '45 Tạ Quang Bửu', 'Phường Chánh Hưng', 'Quận 8', 'Thành phố Hồ Chí Minh', 10.738912, 106.671234, 110000, '{"wifi": false, "Parking": true}', true, 'ACTIVE'),
('33333333-4444-5555-6666-777777777777', '00cc8f4a-0a5a-4d1e-8977-51fae2c21c5f', 'Sân Đăng Khoa', '89 Lê Trọng Tấn', 'Phường Tây Thạnh', 'Quận Tân Phú', 'Thành phố Hồ Chí Minh', 10.803456, 106.621345, 140000, '{"wifi": true, "Parking": true, "cafe": true}', true, 'ACTIVE'),
('44444444-5555-6666-7777-888888888888', '00cc8f4a-0a5a-4d1e-8977-51fae2c21c5f', 'Sân Phúc Khang', '21 Tây Thạnh', 'Phường Tây Thạnh', 'Quận Tân Phú', 'Thành phố Hồ Chí Minh', 10.812345, 106.632456, 115000, '{"wifi": true, "Parking": true}', true, 'ACTIVE'),
('55555555-6666-7777-8888-999999999999', '00cc8f4a-0a5a-4d1e-8977-51fae2c21c5f', 'Sân Nguyễn Tri Phương', '32 Nguyễn Tri Phương', 'Phường Chợ Lớn', 'Quận 10', 'Thành phố Hồ Chí Minh', 10.761234, 106.672345, 160000, '{"wifi": true, "Parking": true, "shower": true}', true, 'ACTIVE')
ON CONFLICT (id) DO NOTHING;

-- Insert test data for court photos
INSERT INTO app.court_photos (id, court_id, url, sort_order) VALUES
(gen_random_uuid(), '11111111-1111-1111-1111-111111111111', 'http://localhost:8080/uploads/495156ab3ef347400ea42bd56691ea110ec98a8b.jpg', 0),
(gen_random_uuid(), '22222222-2222-2222-2222-222222222222', 'http://localhost:8080/uploads/7e6efe8058de07ed3b67c4a661fff4a05b80b7f5.jpg', 0),
(gen_random_uuid(), '33333333-3333-3333-3333-333333333333', 'http://localhost:8080/uploads/9d357f764c18170d5a8dbe97cfa115f40d6b9bdb.jpg', 0),
(gen_random_uuid(), '44444444-4444-4444-4444-444444444444', 'http://localhost:8080/uploads/a53abfa1266c1c5755d95c8de88866da73ec6219.jpg', 0),
(gen_random_uuid(), '55555555-5555-5555-5555-555555555555', 'http://localhost:8080/uploads/cd74a04f3a6beec851d4305fae4ba17447704e63.jpg', 0),
(gen_random_uuid(), '66666666-6666-6666-6666-666666666666', 'http://localhost:8080/uploads/h24k6ds8vac3vdvf8d6vvfbsd77sd0d1v3w8.jpg', 0),
(gen_random_uuid(), '77777777-7777-7777-7777-777777777777', 'http://localhost:8080/uploads/jd2134jk32h3j3j3bc9,m8nfsk5b5n33454.jpg', 0),
(gen_random_uuid(), '88888888-8888-8888-8888-888888888888', 'http://localhost:8080/uploads/o99b0ne0w0bk80as9jn9w4bthr33gve5w7sdv9bd.jpg', 0),
(gen_random_uuid(), '99999999-9999-9999-9999-999999999999', 'http://localhost:8080/uploads/qw6v7db09erwdf3vsdvv3rsv6b99b178i84f.jpg', 0),
(gen_random_uuid(), '00000000-0000-0000-0000-000000000000', 'http://localhost:8080/uploads/s767d87d68fr4a5s33d43d65vd76f87o2i1.jpg', 0),
(gen_random_uuid(), '11111111-2222-3333-4444-555555555555', 'http://localhost:8080/uploads/495156ab3ef347400ea42bd56691ea110ec98a8b.jpg', 0),
(gen_random_uuid(), '22222222-3333-4444-5555-666666666666', 'http://localhost:8080/uploads/7e6efe8058de07ed3b67c4a661fff4a05b80b7f5.jpg', 0),
(gen_random_uuid(), '33333333-4444-5555-6666-777777777777', 'http://localhost:8080/uploads/9d357f764c18170d5a8dbe97cfa115f40d6b9bdb.jpg', 0),
(gen_random_uuid(), '44444444-5555-6666-7777-888888888888', 'http://localhost:8080/uploads/a53abfa1266c1c5755d95c8de88866da73ec6219.jpg', 0),
(gen_random_uuid(), '55555555-6666-7777-8888-999999999999', 'http://localhost:8080/uploads/cd74a04f3a6beec851d4305fae4ba17447704e63.jpg', 0)
ON CONFLICT (id) DO NOTHING;


  
  -- Insert test data for court schedules (operation hours)
INSERT INTO app.court_schedules (id, court_id, day_of_week, open_time, close_time) VALUES
(gen_random_uuid(), '11111111-1111-1111-1111-111111111111', 0, '05:00:00', '22:00:00'),
(gen_random_uuid(), '11111111-1111-1111-1111-111111111111', 1, '05:00:00', '22:00:00'),
(gen_random_uuid(), '11111111-1111-1111-1111-111111111111', 2, '05:00:00', '22:00:00'),
(gen_random_uuid(), '11111111-1111-1111-1111-111111111111', 3, '05:00:00', '22:00:00'),
(gen_random_uuid(), '11111111-1111-1111-1111-111111111111', 4, '05:00:00', '22:00:00'),
(gen_random_uuid(), '11111111-1111-1111-1111-111111111111', 5, '05:00:00', '22:00:00'),
(gen_random_uuid(), '11111111-1111-1111-1111-111111111111', 6, '05:00:00', '22:00:00'),
(gen_random_uuid(), '22222222-2222-2222-2222-222222222222', 0, '06:00:00', '23:00:00'),
(gen_random_uuid(), '22222222-2222-2222-2222-222222222222', 1, '06:00:00', '23:00:00'),
(gen_random_uuid(), '22222222-2222-2222-2222-222222222222', 2, '06:00:00', '23:00:00'),
(gen_random_uuid(), '22222222-2222-2222-2222-222222222222', 3, '06:00:00', '23:00:00'),
(gen_random_uuid(), '22222222-2222-2222-2222-222222222222', 4, '06:00:00', '23:00:00'),
(gen_random_uuid(), '22222222-2222-2222-2222-222222222222', 5, '06:00:00', '23:00:00'),
(gen_random_uuid(), '22222222-2222-2222-2222-222222222222', 6, '06:00:00', '23:00:00'),
(gen_random_uuid(), '33333333-3333-3333-3333-333333333333', 0, '07:00:00', '23:30:00'),
(gen_random_uuid(), '33333333-3333-3333-3333-333333333333', 1, '07:00:00', '23:30:00'),
(gen_random_uuid(), '33333333-3333-3333-3333-333333333333', 2, '07:00:00', '23:30:00'),
(gen_random_uuid(), '33333333-3333-3333-3333-333333333333', 3, '07:00:00', '23:30:00'),
(gen_random_uuid(), '33333333-3333-3333-3333-333333333333', 4, '07:00:00', '23:30:00'),
(gen_random_uuid(), '33333333-3333-3333-3333-333333333333', 5, '07:00:00', '23:30:00'),
(gen_random_uuid(), '33333333-3333-3333-3333-333333333333', 6, '07:00:00', '23:30:00'),
(gen_random_uuid(), '44444444-4444-4444-4444-444444444444', 0, '05:00:00', '22:00:00'),
(gen_random_uuid(), '44444444-4444-4444-4444-444444444444', 1, '05:00:00', '22:00:00'),
(gen_random_uuid(), '44444444-4444-4444-4444-444444444444', 2, '05:00:00', '22:00:00'),
(gen_random_uuid(), '44444444-4444-4444-4444-444444444444', 3, '05:00:00', '22:00:00'),
(gen_random_uuid(), '44444444-4444-4444-4444-444444444444', 4, '05:00:00', '22:00:00'),
(gen_random_uuid(), '44444444-4444-4444-4444-444444444444', 5, '05:00:00', '22:00:00'),
(gen_random_uuid(), '44444444-4444-4444-4444-444444444444', 6, '05:00:00', '22:00:00'),
(gen_random_uuid(), '55555555-5555-5555-5555-555555555555', 0, '06:00:00', '23:00:00'),
(gen_random_uuid(), '55555555-5555-5555-5555-555555555555', 1, '06:00:00', '23:00:00'),
(gen_random_uuid(), '55555555-5555-5555-5555-555555555555', 2, '06:00:00', '23:00:00'),
(gen_random_uuid(), '55555555-5555-5555-5555-555555555555', 3, '06:00:00', '23:00:00'),
(gen_random_uuid(), '55555555-5555-5555-5555-555555555555', 4, '06:00:00', '23:00:00'),
(gen_random_uuid(), '55555555-5555-5555-5555-555555555555', 5, '06:00:00', '23:00:00'),
(gen_random_uuid(), '55555555-5555-5555-5555-555555555555', 6, '06:00:00', '23:00:00'),
(gen_random_uuid(), '66666666-6666-6666-6666-666666666666', 0, '07:00:00', '23:30:00'),
(gen_random_uuid(), '66666666-6666-6666-6666-666666666666', 1, '07:00:00', '23:30:00'),
(gen_random_uuid(), '66666666-6666-6666-6666-666666666666', 2, '07:00:00', '23:30:00'),
(gen_random_uuid(), '66666666-6666-6666-6666-666666666666', 3, '07:00:00', '23:30:00'),
(gen_random_uuid(), '66666666-6666-6666-6666-666666666666', 4, '07:00:00', '23:30:00'),
(gen_random_uuid(), '66666666-6666-6666-6666-666666666666', 5, '07:00:00', '23:30:00'),
(gen_random_uuid(), '66666666-6666-6666-6666-666666666666', 6, '07:00:00', '23:30:00'),
(gen_random_uuid(), '77777777-7777-7777-7777-777777777777', 0, '05:00:00', '22:00:00'),
(gen_random_uuid(), '77777777-7777-7777-7777-777777777777', 1, '05:00:00', '22:00:00'),
(gen_random_uuid(), '77777777-7777-7777-7777-777777777777', 2, '05:00:00', '22:00:00'),
(gen_random_uuid(), '77777777-7777-7777-7777-777777777777', 3, '05:00:00', '22:00:00'),
(gen_random_uuid(), '77777777-7777-7777-7777-777777777777', 4, '05:00:00', '22:00:00'),
(gen_random_uuid(), '77777777-7777-7777-7777-777777777777', 5, '05:00:00', '22:00:00'),
(gen_random_uuid(), '77777777-7777-7777-7777-777777777777', 6, '05:00:00', '22:00:00'),
(gen_random_uuid(), '88888888-8888-8888-8888-888888888888', 0, '06:00:00', '23:00:00'),
(gen_random_uuid(), '88888888-8888-8888-8888-888888888888', 1, '06:00:00', '23:00:00'),
(gen_random_uuid(), '88888888-8888-8888-8888-888888888888', 2, '06:00:00', '23:00:00'),
(gen_random_uuid(), '88888888-8888-8888-8888-888888888888', 3, '06:00:00', '23:00:00'),
(gen_random_uuid(), '88888888-8888-8888-8888-888888888888', 4, '06:00:00', '23:00:00'),
(gen_random_uuid(), '88888888-8888-8888-8888-888888888888', 5, '06:00:00', '23:00:00'),
(gen_random_uuid(), '88888888-8888-8888-8888-888888888888', 6, '06:00:00', '23:00:00'),
(gen_random_uuid(), '99999999-9999-9999-9999-999999999999', 0, '07:00:00', '23:30:00'),
(gen_random_uuid(), '99999999-9999-9999-9999-999999999999', 1, '07:00:00', '23:30:00'),
(gen_random_uuid(), '99999999-9999-9999-9999-999999999999', 2, '07:00:00', '23:30:00'),
(gen_random_uuid(), '99999999-9999-9999-9999-999999999999', 3, '07:00:00', '23:30:00'),
(gen_random_uuid(), '99999999-9999-9999-9999-999999999999', 4, '07:00:00', '23:30:00'),
(gen_random_uuid(), '99999999-9999-9999-9999-999999999999', 5, '07:00:00', '23:30:00'),
(gen_random_uuid(), '99999999-9999-9999-9999-999999999999', 6, '07:00:00', '23:30:00'),
(gen_random_uuid(), '00000000-0000-0000-0000-000000000000', 0, '05:00:00', '22:00:00'),
(gen_random_uuid(), '00000000-0000-0000-0000-000000000000', 1, '05:00:00', '22:00:00'),
(gen_random_uuid(), '00000000-0000-0000-0000-000000000000', 2, '05:00:00', '22:00:00'),
(gen_random_uuid(), '00000000-0000-0000-0000-000000000000', 3, '05:00:00', '22:00:00'),
(gen_random_uuid(), '00000000-0000-0000-0000-000000000000', 4, '05:00:00', '22:00:00'),
(gen_random_uuid(), '00000000-0000-0000-0000-000000000000', 5, '05:00:00', '22:00:00'),
(gen_random_uuid(), '00000000-0000-0000-0000-000000000000', 6, '05:00:00', '22:00:00'),
(gen_random_uuid(), '11111111-2222-3333-4444-555555555555', 0, '06:00:00', '23:00:00'),
(gen_random_uuid(), '11111111-2222-3333-4444-555555555555', 1, '06:00:00', '23:00:00'),
(gen_random_uuid(), '11111111-2222-3333-4444-555555555555', 2, '06:00:00', '23:00:00'),
(gen_random_uuid(), '11111111-2222-3333-4444-555555555555', 3, '06:00:00', '23:00:00'),
(gen_random_uuid(), '11111111-2222-3333-4444-555555555555', 4, '06:00:00', '23:00:00'),
(gen_random_uuid(), '11111111-2222-3333-4444-555555555555', 5, '06:00:00', '23:00:00'),
(gen_random_uuid(), '11111111-2222-3333-4444-555555555555', 6, '06:00:00', '23:00:00'),
(gen_random_uuid(), '22222222-3333-4444-5555-666666666666', 0, '07:00:00', '23:30:00'),
(gen_random_uuid(), '22222222-3333-4444-5555-666666666666', 1, '07:00:00', '23:30:00'),
(gen_random_uuid(), '22222222-3333-4444-5555-666666666666', 2, '07:00:00', '23:30:00'),
(gen_random_uuid(), '22222222-3333-4444-5555-666666666666', 3, '07:00:00', '23:30:00'),
(gen_random_uuid(), '22222222-3333-4444-5555-666666666666', 4, '07:00:00', '23:30:00'),
(gen_random_uuid(), '22222222-3333-4444-5555-666666666666', 5, '07:00:00', '23:30:00'),
(gen_random_uuid(), '22222222-3333-4444-5555-666666666666', 6, '07:00:00', '23:30:00'),
(gen_random_uuid(), '33333333-4444-5555-6666-777777777777', 0, '05:00:00', '22:00:00'),
(gen_random_uuid(), '33333333-4444-5555-6666-777777777777', 1, '05:00:00', '22:00:00'),
(gen_random_uuid(), '33333333-4444-5555-6666-777777777777', 2, '05:00:00', '22:00:00'),
(gen_random_uuid(), '33333333-4444-5555-6666-777777777777', 3, '05:00:00', '22:00:00'),
(gen_random_uuid(), '33333333-4444-5555-6666-777777777777', 4, '05:00:00', '22:00:00'),
(gen_random_uuid(), '33333333-4444-5555-6666-777777777777', 5, '05:00:00', '22:00:00'),
(gen_random_uuid(), '33333333-4444-5555-6666-777777777777', 6, '05:00:00', '22:00:00'),
(gen_random_uuid(), '44444444-5555-6666-7777-888888888888', 0, '06:00:00', '23:00:00'),
(gen_random_uuid(), '44444444-5555-6666-7777-888888888888', 1, '06:00:00', '23:00:00'),
(gen_random_uuid(), '44444444-5555-6666-7777-888888888888', 2, '06:00:00', '23:00:00'),
(gen_random_uuid(), '44444444-5555-6666-7777-888888888888', 3, '06:00:00', '23:00:00'),
(gen_random_uuid(), '44444444-5555-6666-7777-888888888888', 4, '06:00:00', '23:00:00'),
(gen_random_uuid(), '44444444-5555-6666-7777-888888888888', 5, '06:00:00', '23:00:00'),
(gen_random_uuid(), '44444444-5555-6666-7777-888888888888', 6, '06:00:00', '23:00:00'),
(gen_random_uuid(), '55555555-6666-7777-8888-999999999999', 0, '07:00:00', '23:30:00'),
(gen_random_uuid(), '55555555-6666-7777-8888-999999999999', 1, '07:00:00', '23:30:00'),
(gen_random_uuid(), '55555555-6666-7777-8888-999999999999', 2, '07:00:00', '23:30:00'),
(gen_random_uuid(), '55555555-6666-7777-8888-999999999999', 3, '07:00:00', '23:30:00'),
(gen_random_uuid(), '55555555-6666-7777-8888-999999999999', 4, '07:00:00', '23:30:00'),
(gen_random_uuid(), '55555555-6666-7777-8888-999999999999', 5, '07:00:00', '23:30:00'),
(gen_random_uuid(), '55555555-6666-7777-8888-999999999999', 6, '07:00:00', '23:30:00')
ON CONFLICT (id) DO NOTHING;
