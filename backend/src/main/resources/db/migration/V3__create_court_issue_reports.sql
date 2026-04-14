create table if not exists app.court_issue_reports (
    id uuid primary key default gen_random_uuid(),
    court_id uuid not null references app.courts(id),
    owner_user_id uuid not null references app.auth_users(id),
    reporter_user_id uuid not null references app.auth_users(id),
    issue_type varchar(80) not null,
    severity varchar(20) not null,
    status varchar(20) not null,
    description text not null,
    photo_urls jsonb,
    resolved_at timestamptz,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

create index if not exists idx_court_issue_reports_owner_created
    on app.court_issue_reports(owner_user_id, created_at desc);

create index if not exists idx_court_issue_reports_court_status
    on app.court_issue_reports(court_id, status);

create index if not exists idx_court_issue_reports_owner_status
    on app.court_issue_reports(owner_user_id, status);
