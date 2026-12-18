-- Supporting indexes for foreign keys identified by the Supabase performance advisor.
-- Additive only; no rows or existing constraints are changed.
create index if not exists notification_delivery_events_recipient_id_idx
  on public.notification_delivery_events(recipient_id);

create index if not exists provider_oauth_states_provider_id_idx
  on public.provider_oauth_states(provider_id);
