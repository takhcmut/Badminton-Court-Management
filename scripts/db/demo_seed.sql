BEGIN;

SET search_path TO app, public;
SET client_encoding = 'UTF8';

-- Demo credentials
-- Password for every seeded account: password123
-- Note: this codebase uses role ADMIN for both platform admin and court owner accounts.

-- ---------------------------------------------------------------------------
-- Clean up only the deterministic demo rows below so the script stays rerunnable.
-- ---------------------------------------------------------------------------

DELETE FROM app.user_notifications
WHERE id IN (
    '60000000-0000-4000-8000-000000000001',
    '60000000-0000-4000-8000-000000000002',
    '60000000-0000-4000-8000-000000000003',
    '60000000-0000-4000-8000-000000000004'
);

DELETE FROM app.court_issue_reports
WHERE id IN (
    '50000000-0000-4000-8000-000000000001',
    '50000000-0000-4000-8000-000000000002',
    '50000000-0000-4000-8000-000000000003',
    '50000000-0000-4000-8000-000000000004'
);

DELETE FROM app.booking_orders
WHERE id IN (
    '40000000-0000-4000-8000-000000000001',
    '40000000-0000-4000-8000-000000000002',
    '40000000-0000-4000-8000-000000000003',
    '40000000-0000-4000-8000-000000000004',
    '40000000-0000-4000-8000-000000000005'
);

DELETE FROM app.clubs
WHERE id IN (
    '30000000-0000-4000-8000-000000000001',
    '30000000-0000-4000-8000-000000000002'
);

DELETE FROM app.courts
WHERE id IN (
    '20000000-0000-4000-8000-000000000001',
    '20000000-0000-4000-8000-000000000002',
    '20000000-0000-4000-8000-000000000003',
    '20000000-0000-4000-8000-000000000004'
);

DELETE FROM app.auth_user_global_roles
WHERE user_id IN (
    '10000000-0000-4000-8000-000000000001',
    '10000000-0000-4000-8000-000000000002',
    '10000000-0000-4000-8000-000000000003',
    '10000000-0000-4000-8000-000000000004',
    '10000000-0000-4000-8000-000000000005',
    '10000000-0000-4000-8000-000000000006',
    '10000000-0000-4000-8000-000000000007',
    '10000000-0000-4000-8000-000000000008',
    '10000000-0000-4000-8000-000000000009'
);

DELETE FROM app.auth_users
WHERE id IN (
    '10000000-0000-4000-8000-000000000001',
    '10000000-0000-4000-8000-000000000002',
    '10000000-0000-4000-8000-000000000003',
    '10000000-0000-4000-8000-000000000004',
    '10000000-0000-4000-8000-000000000005',
    '10000000-0000-4000-8000-000000000006',
    '10000000-0000-4000-8000-000000000007',
    '10000000-0000-4000-8000-000000000008',
    '10000000-0000-4000-8000-000000000009'
);

-- ---------------------------------------------------------------------------
-- Users and roles
-- ---------------------------------------------------------------------------

INSERT INTO app.auth_users (
    id,
    email,
    phone,
    full_name,
    password_hash,
    status,
    created_at,
    updated_at
) VALUES
    ('10000000-0000-4000-8000-000000000001', 'admin.demo@courtbook.local',  '0900000001', 'Demo Admin',        '$2a$10$VjwelR2EjktfZrgCesMvEOKlQnJhsW8QM0P9q7gVrxwXzxxrsbVka', 'ACTIVE', now() - interval '90 day', now() - interval '1 day'),
    ('10000000-0000-4000-8000-000000000002', 'owner.alpha@courtbook.local', '0900000002', 'Owner Alpha',       '$2a$10$VjwelR2EjktfZrgCesMvEOKlQnJhsW8QM0P9q7gVrxwXzxxrsbVka', 'ACTIVE', now() - interval '60 day', now() - interval '1 day'),
    ('10000000-0000-4000-8000-000000000003', 'owner.bravo@courtbook.local', '0900000003', 'Owner Bravo',       '$2a$10$VjwelR2EjktfZrgCesMvEOKlQnJhsW8QM0P9q7gVrxwXzxxrsbVka', 'ACTIVE', now() - interval '60 day', now() - interval '1 day'),
    ('10000000-0000-4000-8000-000000000004', 'staff.lan@courtbook.local',   '0900000004', 'Staff Lan',         '$2a$10$VjwelR2EjktfZrgCesMvEOKlQnJhsW8QM0P9q7gVrxwXzxxrsbVka', 'ACTIVE', now() - interval '45 day', now() - interval '1 day'),
    ('10000000-0000-4000-8000-000000000005', 'staff.minh@courtbook.local',  '0900000005', 'Staff Minh',        '$2a$10$VjwelR2EjktfZrgCesMvEOKlQnJhsW8QM0P9q7gVrxwXzxxrsbVka', 'ACTIVE', now() - interval '45 day', now() - interval '1 day'),
    ('10000000-0000-4000-8000-000000000006', 'player.an@courtbook.local',   '0900000006', 'Player An',         '$2a$10$VjwelR2EjktfZrgCesMvEOKlQnJhsW8QM0P9q7gVrxwXzxxrsbVka', 'ACTIVE', now() - interval '30 day', now() - interval '1 day'),
    ('10000000-0000-4000-8000-000000000007', 'player.binh@courtbook.local', '0900000007', 'Player Binh',       '$2a$10$VjwelR2EjktfZrgCesMvEOKlQnJhsW8QM0P9q7gVrxwXzxxrsbVka', 'ACTIVE', now() - interval '30 day', now() - interval '1 day'),
    ('10000000-0000-4000-8000-000000000008', 'player.chi@courtbook.local',  '0900000008', 'Player Chi',        '$2a$10$VjwelR2EjktfZrgCesMvEOKlQnJhsW8QM0P9q7gVrxwXzxxrsbVka', 'ACTIVE', now() - interval '30 day', now() - interval '1 day'),
    ('10000000-0000-4000-8000-000000000009', 'player.duong@courtbook.local','0900000009', 'Player Duong',      '$2a$10$VjwelR2EjktfZrgCesMvEOKlQnJhsW8QM0P9q7gVrxwXzxxrsbVka', 'ACTIVE', now() - interval '30 day', now() - interval '1 day');

INSERT INTO app.auth_user_global_roles (user_id, role, created_at) VALUES
    ('10000000-0000-4000-8000-000000000001', 'ADMIN',        now() - interval '90 day'),
    ('10000000-0000-4000-8000-000000000002', 'ADMIN',        now() - interval '60 day'),
    ('10000000-0000-4000-8000-000000000003', 'ADMIN',        now() - interval '60 day'),
    ('10000000-0000-4000-8000-000000000004', 'STAFF',        now() - interval '45 day'),
    ('10000000-0000-4000-8000-000000000005', 'STAFF',        now() - interval '45 day'),
    ('10000000-0000-4000-8000-000000000006', 'GUEST_PLAYER', now() - interval '30 day'),
    ('10000000-0000-4000-8000-000000000006', 'CLUB_LEADER',  now() - interval '30 day'),
    ('10000000-0000-4000-8000-000000000007', 'GUEST_PLAYER', now() - interval '30 day'),
    ('10000000-0000-4000-8000-000000000007', 'CLUB_MEMBER',  now() - interval '20 day'),
    ('10000000-0000-4000-8000-000000000008', 'GUEST_PLAYER', now() - interval '30 day'),
    ('10000000-0000-4000-8000-000000000008', 'CLUB_MEMBER',  now() - interval '20 day'),
    ('10000000-0000-4000-8000-000000000009', 'GUEST_PLAYER', now() - interval '30 day'),
    ('10000000-0000-4000-8000-000000000009', 'CLUB_MEMBER',  now() - interval '15 day'),
    ('10000000-0000-4000-8000-000000000003', 'CLUB_LEADER',  now() - interval '20 day');

-- ---------------------------------------------------------------------------
-- Courts, media, schedules, and staff assignments
-- ---------------------------------------------------------------------------

INSERT INTO app.courts (
    id,
    owner_user_id,
    name,
    address_line,
    ward,
    district,
    city,
    latitude,
    longitude,
    hourly_rate,
    amenities,
    is_public,
    status,
    created_at,
    updated_at
) VALUES
    ('20000000-0000-4000-8000-000000000001', '10000000-0000-4000-8000-000000000002', 'Riverside Smash Arena',     '12 Nguyen Thi Thap',   'Tan Phu',          'District 7',   'Ho Chi Minh City', 10.7318000, 106.7181000, 180000, '{"Parking": true, "WiFi": true, "Shower": true, "Locker Room": true}'::jsonb, true, 'ACTIVE',      now() - interval '40 day', now() - interval '1 day'),
    ('20000000-0000-4000-8000-000000000002', '10000000-0000-4000-8000-000000000002', 'Saigon Skyline Hub',       '88 Dien Bien Phu',     'Ward 25',          'Binh Thanh',   'Ho Chi Minh City', 10.8023000, 106.7196000, 160000, '{"Parking": true, "WiFi": true, "Air Conditioned": true, "Cafeteria": true}'::jsonb, true, 'ACTIVE',      now() - interval '35 day', now() - interval '1 day'),
    ('20000000-0000-4000-8000-000000000003', '10000000-0000-4000-8000-000000000003', 'Capital Net House',        '21 Duy Tan',           'Dich Vong Hau',     'Cau Giay',     'Ha Noi',           21.0362000, 105.7828000, 220000, '{"Parking": true, "WiFi": true, "Coaching": true, "Equipment Rental": true}'::jsonb, true, 'ACTIVE',      now() - interval '32 day', now() - interval '1 day'),
    ('20000000-0000-4000-8000-000000000004', '10000000-0000-4000-8000-000000000003', 'Dragon Bridge Courts',     '5 Nguyen Van Linh',    'Hoa Thuan Dong',    'Hai Chau',     'Da Nang',          16.0473000, 108.2216000, 190000, '{"Parking": true, "WiFi": true, "Shower": true, "Pro Shop": true}'::jsonb, true, 'MAINTENANCE', now() - interval '28 day', now() - interval '1 day');

INSERT INTO app.court_photos (id, court_id, url, sort_order, created_at) VALUES
    ('70000000-0000-4000-8000-000000000001', '20000000-0000-4000-8000-000000000001', 'https://images.unsplash.com/photo-1517649763962-0c623066013b?auto=format&fit=crop&w=1600&q=80', 0, now() - interval '20 day'),
    ('70000000-0000-4000-8000-000000000002', '20000000-0000-4000-8000-000000000002', 'https://images.unsplash.com/photo-1521412644187-c49fa049e84d?auto=format&fit=crop&w=1600&q=80', 0, now() - interval '20 day'),
    ('70000000-0000-4000-8000-000000000003', '20000000-0000-4000-8000-000000000003', 'https://images.unsplash.com/photo-1546519638-68e109498ffc?auto=format&fit=crop&w=1600&q=80', 0, now() - interval '20 day'),
    ('70000000-0000-4000-8000-000000000004', '20000000-0000-4000-8000-000000000004', 'https://images.unsplash.com/photo-1505253216365-0db8c7f2768b?auto=format&fit=crop&w=1600&q=80', 0, now() - interval '20 day');

INSERT INTO app.court_schedules (
    court_id,
    day_of_week,
    open_time,
    close_time,
    created_at,
    updated_at
)
SELECT
    seed.court_id,
    series.day_of_week,
    seed.open_time,
    seed.close_time,
    now() - interval '20 day',
    now() - interval '1 day'
FROM (
    VALUES
        ('20000000-0000-4000-8000-000000000001'::uuid, '06:00'::time, '22:00'::time),
        ('20000000-0000-4000-8000-000000000002'::uuid, '06:00'::time, '23:00'::time),
        ('20000000-0000-4000-8000-000000000003'::uuid, '05:30'::time, '22:30'::time),
        ('20000000-0000-4000-8000-000000000004'::uuid, '07:00'::time, '22:00'::time)
) AS seed(court_id, open_time, close_time)
CROSS JOIN generate_series(0, 6) AS series(day_of_week);

INSERT INTO app.court_staff_assignments (
    court_id,
    user_id,
    assigned_by,
    assigned_at,
    is_active,
    note
) VALUES
    ('20000000-0000-4000-8000-000000000001', '10000000-0000-4000-8000-000000000004', '10000000-0000-4000-8000-000000000002', now() - interval '12 day', true, 'Primary evening shift'),
    ('20000000-0000-4000-8000-000000000002', '10000000-0000-4000-8000-000000000004', '10000000-0000-4000-8000-000000000002', now() - interval '12 day', true, 'Backup cashier'),
    ('20000000-0000-4000-8000-000000000003', '10000000-0000-4000-8000-000000000005', '10000000-0000-4000-8000-000000000003', now() - interval '10 day', true, 'Morning operations'),
    ('20000000-0000-4000-8000-000000000004', '10000000-0000-4000-8000-000000000005', '10000000-0000-4000-8000-000000000003', now() - interval '10 day', true, 'Maintenance support');

-- ---------------------------------------------------------------------------
-- Clubs, members, invitations, and join requests
-- ---------------------------------------------------------------------------

INSERT INTO app.clubs (
    id,
    name,
    description,
    leader_user_id,
    city,
    district,
    skill_level,
    schedule_text,
    contact_info,
    club_rules,
    image_url,
    is_active,
    created_at,
    updated_at
) VALUES
    ('30000000-0000-4000-8000-000000000001', 'Morning Smashers', 'Open community club for weekday training and social matches.', '10000000-0000-4000-8000-000000000006', 'Ho Chi Minh City', 'District 7', 'Intermediate', 'Tue / Thu 19:00 - 21:30', 'zalo.me/morningsmashers', 'Respect court time and confirm attendance early.', NULL, true, now() - interval '25 day', now() - interval '1 day'),
    ('30000000-0000-4000-8000-000000000002', 'Capital Net Rush', 'Competitive weekend group focused on match play and rotation drills.', '10000000-0000-4000-8000-000000000003', 'Ha Noi', 'Cau Giay', 'Advanced', 'Sat / Sun 08:00 - 11:00', 'capitalnetrush@example.com', 'Members must keep payments up to date.', 'https://images.unsplash.com/photo-1517649763962-0c623066013b?auto=format&fit=crop&w=1400&q=80', true, now() - interval '18 day', now() - interval '1 day');

INSERT INTO app.club_members (
    club_id,
    user_id,
    role,
    joined_at,
    is_active,
    created_at,
    updated_at
) VALUES
    ('30000000-0000-4000-8000-000000000001', '10000000-0000-4000-8000-000000000006', 'LEADER', now() - interval '25 day', true, now() - interval '25 day', now() - interval '1 day'),
    ('30000000-0000-4000-8000-000000000001', '10000000-0000-4000-8000-000000000007', 'MEMBER', now() - interval '20 day', true, now() - interval '20 day', now() - interval '1 day'),
    ('30000000-0000-4000-8000-000000000001', '10000000-0000-4000-8000-000000000002', 'MEMBER', now() - interval '12 day', true, now() - interval '12 day', now() - interval '1 day'),
    ('30000000-0000-4000-8000-000000000002', '10000000-0000-4000-8000-000000000003', 'LEADER', now() - interval '18 day', true, now() - interval '18 day', now() - interval '1 day'),
    ('30000000-0000-4000-8000-000000000002', '10000000-0000-4000-8000-000000000008', 'MEMBER', now() - interval '14 day', true, now() - interval '14 day', now() - interval '1 day'),
    ('30000000-0000-4000-8000-000000000002', '10000000-0000-4000-8000-000000000009', 'MEMBER', now() - interval '7 day',  true, now() - interval '7 day',  now() - interval '1 day');

INSERT INTO app.club_invitations (
    id,
    club_id,
    invited_user_id,
    invited_by_user_id,
    status,
    responded_at,
    created_at,
    updated_at
) VALUES
    ('31000000-0000-4000-8000-000000000001', '30000000-0000-4000-8000-000000000001', '10000000-0000-4000-8000-000000000008', '10000000-0000-4000-8000-000000000006', 'INVITED',  NULL,                     now() - interval '1 day', now() - interval '1 day'),
    ('31000000-0000-4000-8000-000000000002', '30000000-0000-4000-8000-000000000002', '10000000-0000-4000-8000-000000000009', '10000000-0000-4000-8000-000000000003', 'ACCEPTED', now() - interval '7 day', now() - interval '9 day', now() - interval '7 day');

INSERT INTO app.club_join_requests (
    id,
    club_id,
    user_id,
    message,
    status,
    created_at,
    updated_at
) VALUES
    ('32000000-0000-4000-8000-000000000001', '30000000-0000-4000-8000-000000000001', '10000000-0000-4000-8000-000000000009', 'Can I join the weekday rotation group?', 'PENDING', now() - interval '2 day', now() - interval '2 day');

-- ---------------------------------------------------------------------------
-- Booking and payment demo states
-- ---------------------------------------------------------------------------

INSERT INTO app.booking_orders (
    id,
    booked_by_user_id,
    is_guest,
    total_price,
    status,
    note,
    approved_at,
    cancelled_at,
    cancellation_reason,
    created_at,
    updated_at
) VALUES
    ('40000000-0000-4000-8000-000000000001', '10000000-0000-4000-8000-000000000006', false, 360000, 'PENDING',   'Waiting for deposit payment',                 NULL,                    NULL,                    NULL,                               now() - interval '5 minute', now() - interval '5 minute'),
    ('40000000-0000-4000-8000-000000000002', '10000000-0000-4000-8000-000000000007', false, 320000, 'CONFIRMED', 'Ready for friendly match and player search',  now() - interval '1 day', NULL,                    NULL,                               now() - interval '2 day',    now() - interval '1 day'),
    ('40000000-0000-4000-8000-000000000003', '10000000-0000-4000-8000-000000000008', false, 400000, 'CONFIRMED', 'Checked out and waiting for final settlement',now() - interval '1 day', NULL,                    NULL,                               now() - interval '1 day',    now() - interval '30 minute'),
    ('40000000-0000-4000-8000-000000000004', '10000000-0000-4000-8000-000000000009', false, 300000, 'COMPLETED', 'Completed session with no extra payment due', now() - interval '3 day', NULL,                    NULL,                               now() - interval '4 day',    now() - interval '2 day'),
    ('40000000-0000-4000-8000-000000000005', '10000000-0000-4000-8000-000000000007', false, 280000, 'CANCELLED', 'Cancelled after payment issue',               now() - interval '1 day', now() - interval '3 hour', 'User cancelled after payment error', now() - interval '1 day',    now() - interval '3 hour');

INSERT INTO app.booking_items (
    id,
    booking_order_id,
    court_id,
    start_time,
    end_time,
    price,
    target_player_count,
    player_count_locked,
    share_amount,
    find_player_published,
    find_player_published_at,
    find_player_published_by,
    status,
    payment_status,
    note,
    approved_at,
    cancelled_at,
    cancellation_reason,
    created_at,
    updated_at
) VALUES
    (
        '41000000-0000-4000-8000-000000000001',
        '40000000-0000-4000-8000-000000000001',
        '20000000-0000-4000-8000-000000000001',
        ((date_trunc('day', now() AT TIME ZONE 'Asia/Bangkok') + interval '2 day 18 hour') AT TIME ZONE 'Asia/Bangkok'),
        ((date_trunc('day', now() AT TIME ZONE 'Asia/Bangkok') + interval '2 day 20 hour') AT TIME ZONE 'Asia/Bangkok'),
        360000,
        2,
        false,
        NULL,
        false,
        NULL,
        NULL,
        'PENDING',
        'PENDING',
        'Deposit payment link has been generated.',
        NULL,
        NULL,
        NULL,
        now() - interval '5 minute',
        now() - interval '5 minute'
    ),
    (
        '41000000-0000-4000-8000-000000000002',
        '40000000-0000-4000-8000-000000000002',
        '20000000-0000-4000-8000-000000000002',
        ((date_trunc('day', now() AT TIME ZONE 'Asia/Bangkok') + interval '3 day 19 hour') AT TIME ZONE 'Asia/Bangkok'),
        ((date_trunc('day', now() AT TIME ZONE 'Asia/Bangkok') + interval '3 day 21 hour') AT TIME ZONE 'Asia/Bangkok'),
        320000,
        4,
        true,
        80000,
        true,
        now() - interval '1 day',
        '10000000-0000-4000-8000-000000000007',
        'CONFIRMED',
        'PAID',
        'Published session with open player slots.',
        now() - interval '1 day',
        NULL,
        NULL,
        now() - interval '2 day',
        now() - interval '1 day'
    ),
    (
        '41000000-0000-4000-8000-000000000003',
        '40000000-0000-4000-8000-000000000003',
        '20000000-0000-4000-8000-000000000003',
        now() - interval '1 hour',
        now() + interval '1 hour',
        400000,
        2,
        false,
        NULL,
        false,
        NULL,
        NULL,
        'CHECKED_OUT',
        'PENDING',
        'Final charge payment link already issued.',
        now() - interval '1 day',
        NULL,
        NULL,
        now() - interval '1 day',
        now() - interval '30 minute'
    ),
    (
        '41000000-0000-4000-8000-000000000004',
        '40000000-0000-4000-8000-000000000004',
        '20000000-0000-4000-8000-000000000004',
        ((date_trunc('day', now() AT TIME ZONE 'Asia/Bangkok') - interval '2 day' + interval '18 hour') AT TIME ZONE 'Asia/Bangkok'),
        ((date_trunc('day', now() AT TIME ZONE 'Asia/Bangkok') - interval '2 day' + interval '20 hour') AT TIME ZONE 'Asia/Bangkok'),
        300000,
        2,
        true,
        150000,
        false,
        NULL,
        NULL,
        'COMPLETED',
        'PAID',
        'Settlement completed without extra charge.',
        now() - interval '3 day',
        NULL,
        NULL,
        now() - interval '4 day',
        now() - interval '2 day'
    ),
    (
        '41000000-0000-4000-8000-000000000005',
        '40000000-0000-4000-8000-000000000005',
        '20000000-0000-4000-8000-000000000001',
        ((date_trunc('day', now() AT TIME ZONE 'Asia/Bangkok') + interval '4 day 17 hour') AT TIME ZONE 'Asia/Bangkok'),
        ((date_trunc('day', now() AT TIME ZONE 'Asia/Bangkok') + interval '4 day 19 hour') AT TIME ZONE 'Asia/Bangkok'),
        280000,
        2,
        false,
        NULL,
        false,
        NULL,
        NULL,
        'CANCELLED',
        'FAILED',
        'Booking cancelled after payment failure.',
        now() - interval '1 day',
        now() - interval '3 hour',
        'User cancelled after payment error',
        now() - interval '1 day',
        now() - interval '3 hour'
    );

INSERT INTO app.booking_item_representatives (
    booking_item_id,
    representative_user_id,
    note,
    created_at,
    updated_at
) VALUES
    ('41000000-0000-4000-8000-000000000001', '10000000-0000-4000-8000-000000000006', 'Auto seeded representative', now() - interval '5 minute', now() - interval '5 minute'),
    ('41000000-0000-4000-8000-000000000002', '10000000-0000-4000-8000-000000000007', 'Auto seeded representative', now() - interval '2 day',    now() - interval '1 day'),
    ('41000000-0000-4000-8000-000000000003', '10000000-0000-4000-8000-000000000008', 'Auto seeded representative', now() - interval '1 day',    now() - interval '30 minute'),
    ('41000000-0000-4000-8000-000000000004', '10000000-0000-4000-8000-000000000009', 'Auto seeded representative', now() - interval '4 day',    now() - interval '2 day'),
    ('41000000-0000-4000-8000-000000000005', '10000000-0000-4000-8000-000000000007', 'Auto seeded representative', now() - interval '1 day',    now() - interval '3 hour');

INSERT INTO app.booking_participants (
    booking_item_id,
    user_id,
    joined_by_invite_id,
    is_host,
    created_at,
    updated_at
) VALUES
    ('41000000-0000-4000-8000-000000000001', '10000000-0000-4000-8000-000000000006', NULL, true,  now() - interval '5 minute', now() - interval '5 minute'),
    ('41000000-0000-4000-8000-000000000002', '10000000-0000-4000-8000-000000000007', NULL, true,  now() - interval '2 day',    now() - interval '1 day'),
    ('41000000-0000-4000-8000-000000000002', '10000000-0000-4000-8000-000000000008', NULL, false, now() - interval '1 day',    now() - interval '1 day'),
    ('41000000-0000-4000-8000-000000000003', '10000000-0000-4000-8000-000000000008', NULL, true,  now() - interval '1 day',    now() - interval '30 minute'),
    ('41000000-0000-4000-8000-000000000004', '10000000-0000-4000-8000-000000000009', NULL, true,  now() - interval '4 day',    now() - interval '2 day'),
    ('41000000-0000-4000-8000-000000000005', '10000000-0000-4000-8000-000000000007', NULL, true,  now() - interval '1 day',    now() - interval '3 hour');

INSERT INTO app.payment_transactions (
    id,
    booking_item_id,
    booking_invite_id,
    provider,
    txn_ref,
    amount,
    status,
    payment_url,
    order_info,
    vnp_transaction_no,
    bank_code,
    response_code,
    transaction_status,
    transaction_type,
    paid_at,
    raw_response,
    created_at,
    updated_at
) VALUES
    (
        '42000000-0000-4000-8000-000000000001',
        '41000000-0000-4000-8000-000000000001',
        NULL,
        'VNPAY',
        'DP-DEMO-0001',
        180000,
        'PENDING',
        'https://sandbox.vnpayment.vn/paymentv2/vpcpay.html?vnp_TxnRef=DP-DEMO-0001',
        '50 percent deposit for Riverside Smash Arena',
        NULL,
        NULL,
        NULL,
        NULL,
        'DEPOSIT',
        NULL,
        NULL,
        now() - interval '5 minute',
        now() - interval '5 minute'
    ),
    (
        '42000000-0000-4000-8000-000000000002',
        '41000000-0000-4000-8000-000000000002',
        NULL,
        'VNPAY',
        'DP-DEMO-0002',
        160000,
        'PAID',
        NULL,
        '50 percent deposit for Saigon Skyline Hub',
        'VNP-PAID-0002',
        'NCB',
        '00',
        '00',
        'DEPOSIT',
        now() - interval '1 day',
        '{"status":"paid"}',
        now() - interval '2 day',
        now() - interval '1 day'
    ),
    (
        '42000000-0000-4000-8000-000000000003',
        '41000000-0000-4000-8000-000000000003',
        NULL,
        'VNPAY',
        'DP-DEMO-0003',
        200000,
        'PAID',
        NULL,
        '50 percent deposit for Capital Net House',
        'VNP-PAID-0003',
        'NCB',
        '00',
        '00',
        'DEPOSIT',
        now() - interval '1 day',
        '{"status":"paid"}',
        now() - interval '1 day',
        now() - interval '1 day'
    ),
    (
        '42000000-0000-4000-8000-000000000004',
        '41000000-0000-4000-8000-000000000003',
        NULL,
        'VNPAY',
        'FC-DEMO-0001',
        200000,
        'PENDING',
        'https://sandbox.vnpayment.vn/paymentv2/vpcpay.html?vnp_TxnRef=FC-DEMO-0001',
        'Final charge for Capital Net House',
        NULL,
        NULL,
        NULL,
        NULL,
        'FINAL_CHARGE',
        NULL,
        NULL,
        now() - interval '2 minute',
        now() - interval '2 minute'
    ),
    (
        '42000000-0000-4000-8000-000000000005',
        '41000000-0000-4000-8000-000000000004',
        NULL,
        'VNPAY',
        'DP-DEMO-0004',
        150000,
        'PAID',
        NULL,
        '50 percent deposit for Dragon Bridge Courts',
        'VNP-PAID-0004',
        'VCB',
        '00',
        '00',
        'DEPOSIT',
        now() - interval '3 day',
        '{"status":"paid"}',
        now() - interval '4 day',
        now() - interval '3 day'
    ),
    (
        '42000000-0000-4000-8000-000000000006',
        '41000000-0000-4000-8000-000000000005',
        NULL,
        'VNPAY',
        'DP-DEMO-0005',
        140000,
        'FAILED',
        NULL,
        'Failed deposit for cancelled booking',
        NULL,
        'NCB',
        '24',
        '02',
        'DEPOSIT',
        NULL,
        '{"status":"failed"}',
        now() - interval '4 hour',
        now() - interval '3 hour'
    );

-- ---------------------------------------------------------------------------
-- Reports and notifications
-- ---------------------------------------------------------------------------

INSERT INTO app.court_issue_reports (
    id,
    court_id,
    owner_user_id,
    reporter_user_id,
    issue_type,
    severity,
    status,
    description,
    photo_urls,
    resolved_at,
    created_at,
    updated_at
) VALUES
    (
        '50000000-0000-4000-8000-000000000001',
        '20000000-0000-4000-8000-000000000001',
        '10000000-0000-4000-8000-000000000002',
        '10000000-0000-4000-8000-000000000006',
        'LIGHTING',
        'HIGH',
        'PENDING',
        'One side of the court is too dark during evening sessions.',
        '["https://images.unsplash.com/photo-1517649763962-0c623066013b?auto=format&fit=crop&w=1200&q=80"]'::jsonb,
        NULL,
        now() - interval '1 day',
        now() - interval '1 day'
    ),
    (
        '50000000-0000-4000-8000-000000000002',
        '20000000-0000-4000-8000-000000000002',
        '10000000-0000-4000-8000-000000000002',
        '10000000-0000-4000-8000-000000000007',
        'FLOOR',
        'MEDIUM',
        'IN_REVIEW',
        'The back corner floor feels slippery after cleaning.',
        '[]'::jsonb,
        NULL,
        now() - interval '2 day',
        now() - interval '12 hour'
    ),
    (
        '50000000-0000-4000-8000-000000000003',
        '20000000-0000-4000-8000-000000000003',
        '10000000-0000-4000-8000-000000000003',
        '10000000-0000-4000-8000-000000000009',
        'NET',
        'LOW',
        'RESOLVED',
        'The center net strap was loose before the morning session.',
        '[]'::jsonb,
        now() - interval '1 day',
        now() - interval '4 day',
        now() - interval '1 day'
    ),
    (
        '50000000-0000-4000-8000-000000000004',
        '20000000-0000-4000-8000-000000000004',
        '10000000-0000-4000-8000-000000000003',
        '10000000-0000-4000-8000-000000000008',
        'LOCKER_ROOM',
        'MEDIUM',
        'PENDING',
        'Locker room ventilation is weak and needs inspection.',
        '[]'::jsonb,
        NULL,
        now() - interval '8 hour',
        now() - interval '8 hour'
    );

INSERT INTO app.user_notifications (
    id,
    recipient_user_id,
    channel,
    type,
    title,
    message,
    action_url,
    source_event_type,
    source_aggregate_id,
    read_at,
    created_at
) VALUES
    (
        '60000000-0000-4000-8000-000000000001',
        '10000000-0000-4000-8000-000000000008',
        'IN_APP',
        'club_invitation',
        'New club invitation',
        'You have been invited to join Morning Smashers.',
        '/my-clubs',
        'CLUB_INVITATION_CREATED',
        '31000000-0000-4000-8000-000000000001',
        NULL,
        now() - interval '1 day'
    ),
    (
        '60000000-0000-4000-8000-000000000002',
        '10000000-0000-4000-8000-000000000002',
        'IN_APP',
        'court_issue_report',
        'New court issue report',
        'A new HIGH severity issue was reported for Riverside Smash Arena.',
        '/owner/reports?courtId=20000000-0000-4000-8000-000000000001',
        'COURT_ISSUE_REPORT_CREATED',
        '50000000-0000-4000-8000-000000000001',
        NULL,
        now() - interval '1 day'
    ),
    (
        '60000000-0000-4000-8000-000000000003',
        '10000000-0000-4000-8000-000000000006',
        'IN_APP',
        'payment',
        'Deposit payment pending',
        'Your VNPay deposit link for Riverside Smash Arena is still active.',
        '/my-bookings',
        'PAYMENT_PENDING',
        '41000000-0000-4000-8000-000000000001',
        now() - interval '2 hour',
        now() - interval '5 minute'
    ),
    (
        '60000000-0000-4000-8000-000000000004',
        '10000000-0000-4000-8000-000000000003',
        'IN_APP',
        'court_issue_report',
        'Court issue resolved',
        'The NET issue at Capital Net House has been marked resolved.',
        '/owner/reports?courtId=20000000-0000-4000-8000-000000000003',
        'COURT_ISSUE_REPORT_RESOLVED',
        '50000000-0000-4000-8000-000000000003',
        now() - interval '6 hour',
        now() - interval '6 hour'
    );

COMMIT;
