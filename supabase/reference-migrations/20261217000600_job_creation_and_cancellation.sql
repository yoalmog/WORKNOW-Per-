-- Atomic customer job creation and participant-authorized cancellation.

create or replace function private.create_job(
  p_category_id uuid,
  p_title text,
  p_description text,
  p_offered_price numeric,
  p_payment_method public.payment_method,
  p_city text,
  p_region text,
  p_address_line text,
  p_district text default null,
  p_reference_note text default null,
  p_exact_latitude double precision default null,
  p_exact_longitude double precision default null,
  p_scheduled_for timestamptz default null,
  p_is_urgent boolean default false
)
returns jsonb
language plpgsql
security definer
set search_path = pg_catalog, public, private
as $$
declare
  v_uid uuid := auth.uid();
  v_job_id uuid;
begin
  if v_uid is null or not private.has_role(v_uid, 'customer') then
    raise exception 'Only customer accounts can publish jobs';
  end if;
  if p_title is null or char_length(trim(p_title)) not between 4 and 120 then
    raise exception 'Job title must contain between 4 and 120 characters';
  end if;
  if p_description is null or char_length(trim(p_description)) not between 10 and 5000 then
    raise exception 'Job description must contain between 10 and 5000 characters';
  end if;
  if p_offered_price is null or p_offered_price <= 0 or p_offered_price > 100000 then
    raise exception 'The offered price is outside the allowed range';
  end if;
  if p_city is null or char_length(trim(p_city)) not between 2 and 100 then
    raise exception 'A valid city is required';
  end if;
  if p_address_line is null or char_length(trim(p_address_line)) not between 4 and 300 then
    raise exception 'A street address is required';
  end if;
  if (p_exact_latitude is null) <> (p_exact_longitude is null) then
    raise exception 'Latitude and longitude must be provided together';
  end if;
  if p_exact_latitude is not null and (p_exact_latitude not between -90 and 90 or p_exact_longitude not between -180 and 180) then
    raise exception 'Invalid coordinates';
  end if;
  if not exists (select 1 from public.categories c where c.id = p_category_id and c.is_active) then
    raise exception 'The selected category is not active';
  end if;
  if p_scheduled_for is not null and p_scheduled_for < now() - interval '5 minutes' then
    raise exception 'The requested time cannot be in the past';
  end if;

  insert into public.jobs (
    customer_id, category_id, title, description, offered_price, payment_method,
    city, region, approximate_latitude, approximate_longitude, scheduled_for, is_urgent, status
  ) values (
    v_uid, p_category_id, trim(p_title), trim(p_description), p_offered_price, p_payment_method,
    trim(p_city), coalesce(nullif(trim(p_region), ''), trim(p_city)),
    p_exact_latitude, p_exact_longitude, p_scheduled_for, coalesce(p_is_urgent, false), 'published'
  ) returning id into v_job_id;

  insert into public.job_private_locations (
    job_id, address_line, district, reference_note, exact_latitude, exact_longitude
  ) values (
    v_job_id, trim(p_address_line), nullif(trim(p_district), ''), nullif(trim(p_reference_note), ''),
    p_exact_latitude, p_exact_longitude
  );

  insert into public.audit_events (actor_id, entity_type, entity_id, action)
    values (v_uid, 'job', v_job_id, 'job_published');

  return jsonb_build_object('result', 'created', 'job_id', v_job_id);
end;
$$;

create or replace function public.create_job(
  p_category_id uuid,
  p_title text,
  p_description text,
  p_offered_price numeric,
  p_payment_method public.payment_method,
  p_city text,
  p_region text,
  p_address_line text,
  p_district text default null,
  p_reference_note text default null,
  p_exact_latitude double precision default null,
  p_exact_longitude double precision default null,
  p_scheduled_for timestamptz default null,
  p_is_urgent boolean default false
)
returns jsonb
language sql
security invoker
set search_path = pg_catalog, public, private
as $$
  select private.create_job(
    p_category_id, p_title, p_description, p_offered_price, p_payment_method,
    p_city, p_region, p_address_line, p_district, p_reference_note,
    p_exact_latitude, p_exact_longitude, p_scheduled_for, p_is_urgent
  );
$$;

create or replace function private.cancel_job(p_job_id uuid, p_reason text)
returns jsonb
language plpgsql
security definer
set search_path = pg_catalog, public, private
as $$
declare
  v_uid uuid := auth.uid();
  v_job public.jobs%rowtype;
begin
  if v_uid is null then raise exception 'Authentication required'; end if;
  if p_reason is null or char_length(trim(p_reason)) not between 3 and 1000 then
    raise exception 'A cancellation reason is required';
  end if;

  select * into v_job from public.jobs where id = p_job_id for update;
  if not found then raise exception 'Job not found'; end if;
  if v_job.customer_id is distinct from v_uid and v_job.assigned_provider_id is distinct from v_uid then
    raise exception 'Only the customer or assigned provider can cancel this job';
  end if;
  if v_job.status in ('completed', 'cancelled', 'disputed', 'expired') then
    raise exception 'This job can no longer be cancelled';
  end if;

  update public.job_candidates
    set status = 'withdrawn', expires_at = null, updated_at = now()
    where job_id = p_job_id and status in ('priority', 'queued');
  update public.jobs
    set status = 'cancelled', active_candidate_id = null, approval_deadline = null, updated_at = now()
    where id = p_job_id;
  update public.bookings set status = 'cancelled'
    where job_id = p_job_id and status not in ('completed', 'disputed');
  insert into public.cancellations (job_id, cancelled_by, reason)
    values (p_job_id, v_uid, trim(p_reason));
  insert into public.audit_events (actor_id, entity_type, entity_id, action, metadata)
    values (v_uid, 'job', p_job_id, 'job_cancelled', jsonb_build_object('reason', trim(p_reason)));

  return jsonb_build_object('result', 'cancelled', 'job_id', p_job_id);
end;
$$;

create or replace function public.cancel_job(p_job_id uuid, p_reason text)
returns jsonb
language sql
security invoker
set search_path = pg_catalog, public, private
as $$ select private.cancel_job(p_job_id, p_reason); $$;

revoke all on function private.create_job(uuid, text, text, numeric, public.payment_method, text, text, text, text, text, double precision, double precision, timestamptz, boolean) from public, anon, authenticated;
revoke all on function private.cancel_job(uuid, text) from public, anon, authenticated;
grant execute on function private.create_job(uuid, text, text, numeric, public.payment_method, text, text, text, text, text, double precision, double precision, timestamptz, boolean) to authenticated;
grant execute on function private.cancel_job(uuid, text) to authenticated;
revoke all on function public.create_job(uuid, text, text, numeric, public.payment_method, text, text, text, text, text, double precision, double precision, timestamptz, boolean) from public, anon;
revoke all on function public.cancel_job(uuid, text) from public, anon;
grant execute on function public.create_job(uuid, text, text, numeric, public.payment_method, text, text, text, text, text, double precision, double precision, timestamptz, boolean) to authenticated;
grant execute on function public.cancel_job(uuid, text) to authenticated;

-- New job records and private addresses must be created together by the RPC above.
revoke insert on public.jobs from authenticated;
revoke insert on public.job_private_locations from authenticated;
