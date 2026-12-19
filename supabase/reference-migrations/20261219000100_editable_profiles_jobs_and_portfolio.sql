-- Editable provider profile, portfolio and safe customer job edits.
-- Apply this migration to the Supabase project before using these screens.

create table if not exists public.provider_portfolio_items (
  id uuid primary key default gen_random_uuid(),
  provider_id uuid not null references public.provider_profiles(user_id) on delete cascade,
  title text not null check (char_length(title) between 2 and 120),
  description text not null default '' check (char_length(description) <= 2000),
  image_url text,
  sort_order integer not null default 0,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

alter table public.provider_portfolio_items enable row level security;

drop policy if exists "portfolio_read_verified_or_owner" on public.provider_portfolio_items;
create policy "portfolio_read_verified_or_owner"
on public.provider_portfolio_items for select to authenticated
using (
  provider_id = (select auth.uid())
  or exists (
    select 1 from public.provider_profiles pp
    where pp.user_id = provider_portfolio_items.provider_id
      and pp.approval_state = 'verified'
  )
  or private.has_role((select auth.uid()), 'admin')
);

drop policy if exists "portfolio_insert_owner" on public.provider_portfolio_items;
create policy "portfolio_insert_owner"
on public.provider_portfolio_items for insert to authenticated
with check (
  provider_id = (select auth.uid())
  and private.has_role((select auth.uid()), 'provider')
);

drop policy if exists "portfolio_update_owner" on public.provider_portfolio_items;
create policy "portfolio_update_owner"
on public.provider_portfolio_items for update to authenticated
using (provider_id = (select auth.uid()) and private.has_role((select auth.uid()), 'provider'))
with check (provider_id = (select auth.uid()) and private.has_role((select auth.uid()), 'provider'));

drop policy if exists "portfolio_delete_owner" on public.provider_portfolio_items;
create policy "portfolio_delete_owner"
on public.provider_portfolio_items for delete to authenticated
using (provider_id = (select auth.uid()) and private.has_role((select auth.uid()), 'provider'));

create index if not exists provider_portfolio_items_owner_sort_idx
on public.provider_portfolio_items(provider_id, sort_order, created_at desc);

drop policy if exists "jobs_update_customer_before_assignment" on public.jobs;
create policy "jobs_update_customer_before_assignment"
on public.jobs for update to authenticated
using (
  customer_id = (select auth.uid())
  and status in ('published', 'searching')
  and active_candidate_id is null
  and assigned_provider_id is null
)
with check (
  customer_id = (select auth.uid())
  and status in ('published', 'searching')
  and active_candidate_id is null
  and assigned_provider_id is null
);

create or replace function private.guard_customer_job_edit()
returns trigger
language plpgsql
security invoker
set search_path = pg_catalog, public, private
as $$
begin
  if auth.role() <> 'service_role' and not private.has_role(auth.uid(), 'admin') then
    if new.id is distinct from old.id
      or new.customer_id is distinct from old.customer_id
      or new.category_id is distinct from old.category_id
      or new.status is distinct from old.status
      or new.active_candidate_id is distinct from old.active_candidate_id
      or new.approval_deadline is distinct from old.approval_deadline
      or new.assigned_provider_id is distinct from old.assigned_provider_id
      or new.created_at is distinct from old.created_at then
      raise exception 'Only editable job details may be changed by the customer';
    end if;
    if old.status not in ('published', 'searching')
      or old.active_candidate_id is not null
      or old.assigned_provider_id is not null then
      raise exception 'This job can no longer be edited';
    end if;
  end if;
  return new;
end;
$$;

drop trigger if exists jobs_guard_customer_edit_before_update on public.jobs;
create trigger jobs_guard_customer_edit_before_update
before update on public.jobs
for each row execute function private.guard_customer_job_edit();

drop trigger if exists provider_portfolio_items_updated_at on public.provider_portfolio_items;
create trigger provider_portfolio_items_updated_at
before update on public.provider_portfolio_items
for each row execute function private.set_updated_at();

grant select, insert, update, delete on public.provider_portfolio_items to authenticated;
