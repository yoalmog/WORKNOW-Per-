alter table public.notification_delivery_events
  add column if not exists status text not null default 'sent',
  add column if not exists attempts integer not null default 1,
  add column if not exists last_error text;

alter table public.notification_delivery_events
  drop constraint if exists notification_delivery_events_status_check;
alter table public.notification_delivery_events
  add constraint notification_delivery_events_status_check
  check (status in ('sending', 'sent', 'failed'));

alter table public.notification_delivery_events
  drop constraint if exists notification_delivery_events_attempts_check;
alter table public.notification_delivery_events
  add constraint notification_delivery_events_attempts_check
  check (attempts >= 1);
