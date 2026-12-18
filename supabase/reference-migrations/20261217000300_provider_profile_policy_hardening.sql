-- Allow providers to update their public bio/availability without allowing self-verification.
create or replace function private.guard_provider_profile_update()
returns trigger
language plpgsql
security invoker
set search_path = pg_catalog, public, private
as $$
declare
  v_uid uuid := auth.uid();
  v_role text := coalesce(auth.jwt() ->> 'role', '');
begin
  if v_role <> 'service_role' and not private.has_role(v_uid, 'admin') then
    if new.user_id <> old.user_id then raise exception 'Provider owner cannot be changed'; end if;
    if new.approval_state is distinct from old.approval_state then raise exception 'Provider verification is controlled by administrators'; end if;
    if new.rating is distinct from old.rating or new.review_count is distinct from old.review_count
      or new.completed_jobs is distinct from old.completed_jobs then
      raise exception 'Provider reputation metrics are calculated by the system';
    end if;
    if old.approval_state <> 'verified' and new.accepting_jobs then raise exception 'Pending providers cannot accept jobs'; end if;
  end if;
  return new;
end;
$$;

create trigger provider_profile_guard_before_update
before update on public.provider_profiles
for each row execute function private.guard_provider_profile_update();

 drop policy if exists "provider_profiles_update_self_limited" on public.provider_profiles;
create policy "provider_profiles_update_self_limited" on public.provider_profiles for update to authenticated
  using (user_id = (select auth.uid()) or private.has_role((select auth.uid()), 'admin'))
  with check (
    (user_id = (select auth.uid()) and approval_state in ('pending', 'verified'))
    or private.has_role((select auth.uid()), 'admin')
  );

-- Admin/support visibility is explicit and does not grant those roles write access by itself.
create policy "profiles_select_admin" on public.profiles for select to authenticated
  using (private.has_role((select auth.uid()), 'admin') or private.has_role((select auth.uid()), 'support'));
create policy "user_roles_select_admin" on public.user_roles for select to authenticated
  using (private.has_role((select auth.uid()), 'admin'));
create policy "jobs_select_support" on public.jobs for select to authenticated
  using (private.has_role((select auth.uid()), 'admin') or private.has_role((select auth.uid()), 'support'));
create policy "bookings_select_support" on public.bookings for select to authenticated
  using (private.has_role((select auth.uid()), 'admin') or private.has_role((select auth.uid()), 'support'));
create policy "payments_select_support" on public.payments for select to authenticated
  using (private.has_role((select auth.uid()), 'admin') or private.has_role((select auth.uid()), 'support'));
create policy "provider_applications_admin_read" on public.provider_applications for select to authenticated
  using (private.has_role((select auth.uid()), 'admin') or private.has_role((select auth.uid()), 'support'));
