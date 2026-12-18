-- Provider onboarding, controlled job progress, and explicit Data API grants.

create table public.provider_applications (
  user_id uuid primary key references auth.users(id) on delete cascade,
  requested_headline text not null,
  requested_bio text,
  requested_category_ids uuid[] not null default '{}',
  experience_summary text,
  status text not null default 'submitted' check (status in ('submitted', 'under_review', 'approved', 'rejected')),
  reviewer_id uuid references auth.users(id),
  reviewer_note text,
  submitted_at timestamptz not null default now(),
  reviewed_at timestamptz
);
alter table public.provider_applications enable row level security;
create policy "provider_application_read_self_or_admin" on public.provider_applications for select to authenticated
  using (user_id = (select auth.uid()) or private.has_role((select auth.uid()), 'admin'));
create policy "provider_application_insert_self" on public.provider_applications for insert to authenticated
  with check (user_id = (select auth.uid()) and private.has_role((select auth.uid()), 'customer') and status = 'submitted' and reviewer_id is null);

create or replace function private.approve_provider_application(p_user_id uuid)
returns jsonb
language plpgsql
security definer
set search_path = pg_catalog, public, private
as $$
declare
  v_actor uuid := auth.uid();
  v_application public.provider_applications%rowtype;
  v_category uuid;
begin
  if v_actor is null or not private.has_role(v_actor, 'admin') then
    raise exception 'Only administrators can approve provider applications';
  end if;
  select * into v_application from public.provider_applications where user_id = p_user_id for update;
  if not found or v_application.status not in ('submitted', 'under_review') then
    raise exception 'Provider application is not awaiting review';
  end if;
  insert into public.user_roles (user_id, role, granted_by) values (p_user_id, 'provider', v_actor)
    on conflict (user_id, role) do nothing;
  insert into public.provider_profiles (user_id, display_name, avatar_url, headline, bio, approval_state, accepting_jobs)
    select p_user_id, coalesce(nullif(p.full_name, ''), 'WORKNOW Professional'), p.avatar_url,
      v_application.requested_headline, v_application.requested_bio, 'verified', false
    from public.profiles p where p.id = p_user_id
    on conflict (user_id) do update set
      display_name = excluded.display_name,
      avatar_url = excluded.avatar_url,
      headline = excluded.headline,
      bio = excluded.bio,
      approval_state = 'verified',
      accepting_jobs = false;
  foreach v_category in array v_application.requested_category_ids loop
    insert into public.provider_skills (provider_id, category_id)
      values (p_user_id, v_category) on conflict do nothing;
  end loop;
  update public.provider_applications set status = 'approved', reviewer_id = v_actor, reviewed_at = now()
    where user_id = p_user_id;
  insert into public.audit_events (actor_id, entity_type, entity_id, action)
    values (v_actor, 'provider_application', p_user_id, 'provider_application_approved');
  return jsonb_build_object('result', 'approved', 'provider_id', p_user_id);
end;
$$;
create or replace function public.approve_provider_application(p_user_id uuid)
returns jsonb language sql security invoker set search_path = pg_catalog, public, private
as $$ select private.approve_provider_application(p_user_id); $$;
revoke all on function private.approve_provider_application(uuid) from public, anon, authenticated;
grant execute on function private.approve_provider_application(uuid) to authenticated;
revoke all on function public.approve_provider_application(uuid) from public, anon;
grant execute on function public.approve_provider_application(uuid) to authenticated;

create or replace function private.advance_job_status(p_job_id uuid, p_next_status public.job_status)
returns jsonb
language plpgsql
security definer
set search_path = pg_catalog, public, private
as $$
declare
  v_uid uuid := auth.uid();
  v_job public.jobs%rowtype;
  v_allowed boolean := false;
begin
  select * into v_job from public.jobs where id = p_job_id for update;
  if not found then raise exception 'Job not found'; end if;
  if v_job.assigned_provider_id is distinct from v_uid then raise exception 'Only the assigned provider can update job progress'; end if;

  v_allowed := (v_job.status = 'confirmed' and p_next_status = 'en_route')
    or (v_job.status = 'en_route' and p_next_status = 'arrived')
    or (v_job.status = 'arrived' and p_next_status = 'in_progress')
    or (v_job.status = 'in_progress' and p_next_status = 'awaiting_customer_approval');
  if not v_allowed then raise exception 'Invalid job status transition'; end if;

  update public.jobs set status = p_next_status, updated_at = now() where id = p_job_id;
  update public.bookings set status = case when p_next_status in ('in_progress', 'awaiting_customer_approval') then p_next_status::text else status end
    where job_id = p_job_id;
  insert into public.audit_events (actor_id, entity_type, entity_id, action, metadata)
    values (v_uid, 'job', p_job_id, 'job_status_changed', jsonb_build_object('status', p_next_status));
  return jsonb_build_object('result', 'updated', 'status', p_next_status);
end;
$$;

create or replace function private.confirm_job_completion(p_job_id uuid)
returns jsonb
language plpgsql
security definer
set search_path = pg_catalog, public, private
as $$
declare
  v_uid uuid := auth.uid();
  v_job public.jobs%rowtype;
begin
  select * into v_job from public.jobs where id = p_job_id for update;
  if not found then raise exception 'Job not found'; end if;
  if v_job.customer_id is distinct from v_uid then raise exception 'Only the customer can confirm completion'; end if;
  if v_job.status <> 'awaiting_customer_approval' then raise exception 'Job is not awaiting customer completion approval'; end if;
  update public.jobs set status = 'completed', updated_at = now() where id = p_job_id;
  update public.bookings set status = 'completed', completed_at = now() where job_id = p_job_id;
  update public.provider_profiles set completed_jobs = completed_jobs + 1 where user_id = v_job.assigned_provider_id;
  insert into public.audit_events (actor_id, entity_type, entity_id, action)
    values (v_uid, 'job', p_job_id, 'customer_confirmed_completion');
  return jsonb_build_object('result', 'completed');
end;
$$;

create or replace function public.advance_job_status(p_job_id uuid, p_next_status public.job_status)
returns jsonb language sql security invoker set search_path = pg_catalog, public, private
as $$ select private.advance_job_status(p_job_id, p_next_status); $$;
create or replace function public.confirm_job_completion(p_job_id uuid)
returns jsonb language sql security invoker set search_path = pg_catalog, public, private
as $$ select private.confirm_job_completion(p_job_id); $$;
revoke all on function private.advance_job_status(uuid, public.job_status) from public, anon, authenticated;
revoke all on function private.confirm_job_completion(uuid) from public, anon, authenticated;
grant execute on function private.advance_job_status(uuid, public.job_status) to authenticated;
grant execute on function private.confirm_job_completion(uuid) to authenticated;
revoke all on function public.advance_job_status(uuid, public.job_status) from public, anon;
revoke all on function public.confirm_job_completion(uuid) from public, anon;
grant execute on function public.advance_job_status(uuid, public.job_status) to authenticated;
grant execute on function public.confirm_job_completion(uuid) to authenticated;

-- Explicit grants: RLS still decides which rows each caller can actually read or mutate.
grant select on public.categories to anon, authenticated;
grant select on public.provider_profiles to authenticated;
grant select on public.provider_skills to authenticated;
grant select, insert, update on public.provider_private_locations to authenticated;
grant select, update on public.profiles to authenticated;
grant select on public.user_roles to authenticated;
grant select, insert, update on public.provider_profiles to authenticated;
grant select, insert, delete on public.provider_skills to authenticated;
grant select, insert on public.provider_documents to authenticated;
grant select, insert on public.provider_applications to authenticated;
grant select, insert on public.jobs to authenticated;
grant select, insert on public.job_private_locations to authenticated;
grant select, insert on public.job_media to authenticated;
grant select on public.job_candidates to authenticated;
grant select on public.bookings to authenticated;
grant select, insert on public.messages to authenticated;
grant select on public.payments to authenticated;
grant select on public.reviews to authenticated;
grant insert on public.reviews to authenticated;
grant select, insert on public.disputes to authenticated;
grant select on public.cancellations to authenticated;
grant select on public.audit_events to authenticated;
grant select on public.provider_payment_connections to authenticated;

-- Restrict public function execution; wrappers are granted explicitly to authenticated/service_role above.
revoke all on function public.claim_job_priority(uuid) from public, anon;
revoke all on function public.approve_job_candidate(uuid) from public, anon;
revoke all on function public.reject_job_candidate(uuid) from public, anon;
revoke all on function public.expire_job_candidate(uuid) from public, anon;
revoke all on function public.withdraw_job_priority(uuid) from public, anon;
revoke all on function public.advance_expired_candidates_batch() from public, anon, authenticated;
