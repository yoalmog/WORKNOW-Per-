create table if not exists public.notification_delivery_events (
  message_id uuid primary key references public.messages(id) on delete cascade,
  recipient_id uuid not null references auth.users(id) on delete cascade,
  created_at timestamptz not null default now()
);
alter table public.notification_delivery_events enable row level security;
revoke all on public.notification_delivery_events from anon, authenticated;
grant all on public.notification_delivery_events to service_role;
