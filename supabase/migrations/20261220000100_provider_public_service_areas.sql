-- Public marketplace locations are deliberately separate from exact provider_private_locations.
-- Providers explicitly opt in by creating/updating a coarse service-area point.
create table if not exists public.provider_public_service_areas (
  provider_id uuid primary key references public.provider_profiles(user_id) on delete cascade,
  approximate_latitude double precision not null check (approximate_latitude between -90 and 90),
  approximate_longitude double precision not null check (approximate_longitude between -180 and 180),
  is_visible boolean not null default true,
  updated_at timestamptz not null default now()
);

comment on table public.provider_public_service_areas is
  'Opt-in, coarse public marketplace map points. Never store exact home/work coordinates here.';
comment on column public.provider_public_service_areas.approximate_latitude is
  'Rounded to two decimal places (roughly kilometer-scale), not an exact location.';
comment on column public.provider_public_service_areas.approximate_longitude is
  'Rounded to two decimal places (roughly kilometer-scale), not an exact location.';

create or replace function private.normalize_provider_public_service_area()
returns trigger
language plpgsql
security invoker
set search_path = pg_catalog, public, private
as $$
begin
  if new.is_visible then
    new.approximate_latitude := round(new.approximate_latitude::numeric, 2)::double precision;
    new.approximate_longitude := round(new.approximate_longitude::numeric, 2)::double precision;
  end if;
  new.updated_at := now();
  return new;
end;
$$;

drop trigger if exists provider_public_service_area_normalize on public.provider_public_service_areas;
create trigger provider_public_service_area_normalize
before insert or update on public.provider_public_service_areas
for each row execute function private.normalize_provider_public_service_area();

alter table public.provider_public_service_areas enable row level security;

drop policy if exists provider_public_service_areas_public_read on public.provider_public_service_areas;
create policy provider_public_service_areas_public_read
on public.provider_public_service_areas for select to authenticated
using (
  is_visible = true
  and exists (
    select 1 from public.provider_profiles pp
    where pp.user_id = provider_id
      and pp.approval_state = 'verified'
      and pp.accepting_jobs = true
  )
);

drop policy if exists provider_public_service_areas_owner_read on public.provider_public_service_areas;
create policy provider_public_service_areas_owner_read
on public.provider_public_service_areas for select to authenticated
using (provider_id = (select auth.uid()));

drop policy if exists provider_public_service_areas_owner_insert on public.provider_public_service_areas;
create policy provider_public_service_areas_owner_insert
on public.provider_public_service_areas for insert to authenticated
with check (
  provider_id = (select auth.uid())
  and private.has_role((select auth.uid()), 'provider')
  and exists (
    select 1 from public.provider_profiles pp
    where pp.user_id = (select auth.uid())
      and pp.approval_state = 'verified'
  )
);

drop policy if exists provider_public_service_areas_owner_update on public.provider_public_service_areas;
create policy provider_public_service_areas_owner_update
on public.provider_public_service_areas for update to authenticated
using (provider_id = (select auth.uid()))
with check (
  provider_id = (select auth.uid())
  and private.has_role((select auth.uid()), 'provider')
);

drop policy if exists provider_public_service_areas_owner_delete on public.provider_public_service_areas;
create policy provider_public_service_areas_owner_delete
on public.provider_public_service_areas for delete to authenticated
using (provider_id = (select auth.uid()));

grant select, insert, update, delete on public.provider_public_service_areas to authenticated;
