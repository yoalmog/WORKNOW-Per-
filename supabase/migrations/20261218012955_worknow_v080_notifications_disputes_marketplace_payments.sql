-- Additive release migration for WORKNOW Perú v0.8.0.
-- Existing tables, policies, data, and nine applied migrations are preserved.

create table if not exists public.notification_devices (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  expo_push_token text not null unique,
  platform text not null check (platform in ('ios', 'android')),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create index if not exists notification_devices_user_id_idx
  on public.notification_devices(user_id);

alter table public.notification_devices enable row level security;

drop policy if exists notification_devices_read_own on public.notification_devices;
create policy notification_devices_read_own
  on public.notification_devices for select
  to authenticated
  using ((select auth.uid()) = user_id);

drop policy if exists notification_devices_insert_own on public.notification_devices;
create policy notification_devices_insert_own
  on public.notification_devices for insert
  to authenticated
  with check ((select auth.uid()) = user_id);

drop policy if exists notification_devices_update_own on public.notification_devices;
create policy notification_devices_update_own
  on public.notification_devices for update
  to authenticated
  using ((select auth.uid()) = user_id)
  with check ((select auth.uid()) = user_id);

drop policy if exists notification_devices_delete_own on public.notification_devices;
create policy notification_devices_delete_own
  on public.notification_devices for delete
  to authenticated
  using ((select auth.uid()) = user_id);

grant select, insert, update, delete on public.notification_devices to authenticated;

drop policy if exists disputes_update_admin on public.disputes;
create policy disputes_update_admin
  on public.disputes for update
  to authenticated
  using (private.has_role((select auth.uid()), 'admin'::app_role))
  with check (private.has_role((select auth.uid()), 'admin'::app_role));

-- Server-only Mercado Pago OAuth credentials. No client role receives table grants.
create table if not exists public.provider_payment_accounts (
  provider_id uuid primary key references auth.users(id) on delete cascade,
  mp_user_id text not null,
  access_token text not null,
  refresh_token text not null,
  token_expires_at timestamptz not null,
  live_mode boolean not null default false,
  updated_at timestamptz not null default now()
);
alter table public.provider_payment_accounts enable row level security;
revoke all on public.provider_payment_accounts from anon, authenticated;
grant all on public.provider_payment_accounts to service_role;

create table if not exists public.provider_oauth_states (
  state text primary key,
  provider_id uuid not null references auth.users(id) on delete cascade,
  expires_at timestamptz not null
);
alter table public.provider_oauth_states enable row level security;
revoke all on public.provider_oauth_states from anon, authenticated;
grant all on public.provider_oauth_states to service_role;
