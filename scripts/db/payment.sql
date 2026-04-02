begin;

-- =========================================================
-- 1) CREATE / ENSURE ENUM TYPES
-- =========================================================

-- booking_status:
-- giữ status cũ + thêm CHECKED_IN, CHECKED_OUT
do $$
begin
    if not exists (
        select 1
        from pg_type t
        join pg_namespace n on n.oid = t.typnamespace
        where t.typname = 'booking_status'
          and n.nspname = 'app'
    ) then
        create type app.booking_status as enum (
            'PENDING',
            'CONFIRMED',
            'CHECKED_IN',
            'IN_PLAY',
            'CHECKED_OUT',
            'COMPLETED',
            'REJECTED',
            'CANCELLED'
        );
    end if;
end $$;

-- nếu enum đã tồn tại từ trước thì bổ sung thêm value còn thiếu
do $$
begin
    if exists (
        select 1
        from pg_type t
        join pg_namespace n on n.oid = t.typnamespace
        where t.typname = 'booking_status'
          and n.nspname = 'app'
    ) then
        begin
            alter type app.booking_status add value if not exists 'CHECKED_IN';
        exception when duplicate_object then null;
        end;

        begin
            alter type app.booking_status add value if not exists 'CHECKED_OUT';
        exception when duplicate_object then null;
        end;

        begin
            alter type app.booking_status add value if not exists 'IN_PLAY';
        exception when duplicate_object then null;
        end;
    end if;
end $$;


-- payment_status
do $$
begin
    if not exists (
        select 1
        from pg_type t
        join pg_namespace n on n.oid = t.typnamespace
        where t.typname = 'payment_status'
          and n.nspname = 'app'
    ) then
        create type app.payment_status as enum (
            'UNPAID',
            'PENDING',
            'PAID',
            'FAILED',
            'CANCELLED'
        );
    end if;
end $$;


-- qr_purpose
do $$
begin
    if not exists (
        select 1
        from pg_type t
        join pg_namespace n on n.oid = t.typnamespace
        where t.typname = 'qr_purpose'
          and n.nspname = 'app'
    ) then
        create type app.qr_purpose as enum (
            'CHECK_IN',
            'CHECK_OUT'
        );
    end if;
end $$;


-- payment_provider
do $$
begin
    if not exists (
        select 1
        from pg_type t
        join pg_namespace n on n.oid = t.typnamespace
        where t.typname = 'payment_provider'
          and n.nspname = 'app'
    ) then
        create type app.payment_provider as enum (
            'VNPAY'
        );
    end if;
end $$;


-- payment_transaction_status
do $$
begin
    if not exists (
        select 1
        from pg_type t
        join pg_namespace n on n.oid = t.typnamespace
        where t.typname = 'payment_transaction_status'
          and n.nspname = 'app'
    ) then
        create type app.payment_transaction_status as enum (
            'PENDING',
            'PAID',
            'FAILED',
            'CANCELLED'
        );
    end if;
end $$;


-- =========================================================
-- 2) ALTER app.booking_items.status
--    convert sang app.booking_status
-- =========================================================

-- nếu cột status đang là varchar/text thì ép sang enum
do $$
declare
    current_data_type text;
    current_udt_name text;
begin
    select c.data_type, c.udt_name
    into current_data_type, current_udt_name
    from information_schema.columns c
    where c.table_schema = 'app'
      and c.table_name = 'booking_items'
      and c.column_name = 'status';

    if current_data_type is null then
        raise exception 'Column app.booking_items.status does not exist';
    end if;

    -- Nếu chưa phải booking_status enum thì convert
    if not (current_data_type = 'USER-DEFINED' and current_udt_name = 'booking_status') then
        alter table app.booking_items
            alter column status type app.booking_status
            using (
                case upper(status::text)
                    when 'PENDING' then 'PENDING'::app.booking_status
                    when 'CONFIRMED' then 'CONFIRMED'::app.booking_status
                    when 'CHECKED_IN' then 'CHECKED_IN'::app.booking_status
                    when 'IN_PLAY' then 'IN_PLAY'::app.booking_status
                    when 'CHECKED_OUT' then 'CHECKED_OUT'::app.booking_status
                    when 'COMPLETED' then 'COMPLETED'::app.booking_status
                    when 'REJECTED' then 'REJECTED'::app.booking_status
                    when 'CANCELLED' then 'CANCELLED'::app.booking_status
                    else null
                end
            );
    end if;

    alter table app.booking_items
        alter column status set not null;
end $$;


-- =========================================================
-- 3) ADD / CONVERT payment_status ON booking_items
-- =========================================================

alter table app.booking_items
    add column if not exists payment_status app.payment_status;

update app.booking_items
set payment_status = 'UNPAID'::app.payment_status
where payment_status is null;

alter table app.booking_items
    alter column payment_status set default 'UNPAID'::app.payment_status;

alter table app.booking_items
    alter column payment_status set not null;


-- =========================================================
-- 4) CREATE booking_qr_tokens
-- =========================================================

create table if not exists app.booking_qr_tokens (
    id uuid primary key,
    booking_item_id uuid not null,
    token varchar(255) not null unique,
    purpose app.qr_purpose not null,
    expired_at timestamp with time zone not null,
    used_at timestamp with time zone null,
    created_by uuid null,
    created_at timestamp with time zone not null default now(),

    constraint fk_booking_qr_tokens_booking_item
        foreign key (booking_item_id)
        references app.booking_items(id)
);

create index if not exists idx_booking_qr_tokens_booking_item
    on app.booking_qr_tokens(booking_item_id);

create index if not exists idx_booking_qr_tokens_token
    on app.booking_qr_tokens(token);


-- =========================================================
-- 5) CREATE payment_transactions
-- =========================================================

create table if not exists app.payment_transactions (
    id uuid primary key,
    booking_item_id uuid not null,
    provider app.payment_provider not null,
    txn_ref varchar(100) not null unique,
    amount bigint not null,
    status app.payment_transaction_status not null,
    payment_url text null,
    order_info varchar(255) null,
    vnp_transaction_no varchar(100) null,
    bank_code varchar(50) null,
    response_code varchar(10) null,
    transaction_status varchar(10) null,
    paid_at timestamp with time zone null,
    raw_response text null,
    created_at timestamp with time zone not null default now(),
    updated_at timestamp with time zone not null default now(),

    constraint fk_payment_transactions_booking_item
        foreign key (booking_item_id)
        references app.booking_items(id)
);

create index if not exists idx_payment_transactions_booking_item
    on app.payment_transactions(booking_item_id);

create index if not exists idx_payment_transactions_txn_ref
    on app.payment_transactions(txn_ref);

create index if not exists idx_payment_transactions_status
    on app.payment_transactions(status);


commit;


begin;

do $$
begin
    if not exists (
        select 1
        from pg_type t
        join pg_namespace n on n.oid = t.typnamespace
        where t.typname = 'payment_transaction_type'
          and n.nspname = 'app'
    ) then
        create type app.payment_transaction_type as enum (
            'DEPOSIT',
            'FINAL_CHARGE',
            'REFUND'
        );
    end if;
end $$;

alter table app.payment_transactions
    add column if not exists transaction_type app.payment_transaction_type;

update app.payment_transactions
set transaction_type = 'FINAL_CHARGE'::app.payment_transaction_type
where transaction_type is null;

alter table app.payment_transactions
    alter column transaction_type set not null;

commit;

BEGIN;

-- Xóa record duplicate (giữ lại 1 record)
DELETE FROM app.court_staff_assignments a
USING app.court_staff_assignments b
WHERE a.user_id = b.user_id
  AND a.ctid < b.ctid
  AND a.is_active = true
  AND b.is_active = true;

-- Tạo unique index
CREATE UNIQUE INDEX uq_active_staff_one_court
ON app.court_staff_assignments (user_id)
WHERE is_active = true;

COMMIT;