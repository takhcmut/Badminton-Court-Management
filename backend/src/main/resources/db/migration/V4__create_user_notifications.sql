create table if not exists app.user_notifications (
    id uuid primary key,
    recipient_user_id uuid not null references app.auth_users(id),
    channel varchar(50) not null,
    type varchar(80),
    title varchar(200) not null,
    message text not null,
    action_url text,
    source_event_type varchar(100),
    source_aggregate_id uuid,
    read_at timestamptz,
    created_at timestamptz not null default now()
);

create index if not exists idx_user_notifications_recipient_created
    on app.user_notifications(recipient_user_id, created_at desc);

create index if not exists idx_user_notifications_recipient_read
    on app.user_notifications(recipient_user_id, read_at);
