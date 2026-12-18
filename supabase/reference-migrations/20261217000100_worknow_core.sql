-- WORKNOW Perú — core marketplace schema
-- Apply to a fresh Supabase project. Review with the Supabase security advisor before production.

create extension if not exists pgcrypto;

create type public.app_role as enum ('customer', 'provider', 'admin', 'support');
create type public.provider_approval_state as enum ('pending', 'verified', 'rejected', 'suspended');
create type public.job_status as enum (
  'published', 'searching', 'candidate_pending', 'confirmed', 'en_route', 'arrived',
  'in_progress', 'awaiting_customer_approval', 'completed', 'cancelled', 'disputed', 'expired'
);
create type public.candidate_status as enum ('priority', 'queued', 'approved', 'rejected', 'expired', 'withdrawn');
create type public.payment_method as enum ('cash', 'digital');
create type public.payment_status as enum ('created', 'pending', 'approved', 'rejected', 'refunded', 'cash_reported', 'cash_confirmed');

create schema if not exists private;
revoke all on schema private from public, anon, authenticated;
grant usage on schema private to authenticated, service_role;

-- Role grants are server-managed. Clients cannot promote themselves to provider/admin.
create table public.profiles (
  id uuid primary key references auth.users(id) on delete cascade,
  full_name text not null default '',
  phone text,
  avatar_url text,
  preferred_language text not null default 'es' check (preferred_language in ('es', 'en', 'he')),
  city text not null default 'Cusco',
  region text not null default 'Cusco',
  country_code char(2) not null default 'PE',
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table public.user_roles (
  user_id uuid not null references auth.users(id) on delete cascade,
  role public.app_role not null default 'customer',
  granted_by uuid references auth.users(id),
  created_at timestamptz not null default now(),
  primary key (user_id, role)
);

create table public.categories (
  id uuid primary key default gen_random_uuid(),
  slug text not null unique,
  name_es text not null,
  name_en text not null,
  name_he text not null,
  icon text not null default '🛠️',
  requires_license boolean not null default false,
  is_active boolean not null default true,
  sort_order integer not null default 100,
  created_at timestamptz not null default now()
);

create table public.provider_profiles (
  user_id uuid primary key references auth.users(id) on delete cascade,
  display_name text not null default '',
  avatar_url text,
  headline text,
  bio text,
  approval_state public.provider_approval_state not null default 'pending',
  accepting_jobs boolean not null default false,
  service_radius_km integer not null default 10 check (service_radius_km between 1 and 100),
  rating numeric(3,2) not null default 0 check (rating between 0 and 5),
  review_count integer not null default 0 check (review_count >= 0),
  completed_jobs integer not null default 0 check (completed_jobs >= 0),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table public.provider_private_locations (
  provider_id uuid primary key references public.provider_profiles(user_id) on delete cascade,
  latitude double precision not null check (latitude between -90 and 90),
  longitude double precision not null check (longitude between -180 and 180),
  accuracy_meters numeric(8,2),
  updated_at timestamptz not null default now()
);

create table public.provider_skills (
  provider_id uuid not null references public.provider_profiles(user_id) on delete cascade,
  category_id uuid not null references public.categories(id) on delete restrict,
  experience_years integer not null default 0 check (experience_years between 0 and 80),
  primary key (provider_id, category_id)
);

create table public.provider_documents (
  id uuid primary key default gen_random_uuid(),
  provider_id uuid not null references public.provider_profiles(user_id) on delete cascade,
  document_type text not null,
  storage_path text not null,
  verification_state text not null default 'pending' check (verification_state in ('pending', 'approved', 'rejected')),
  reviewed_by uuid references auth.users(id),
  reviewed_at timestamptz,
  created_at timestamptz not null default now()
);

-- Exact street address and exact coordinates are deliberately stored separately from job cards.
create table public.jobs (
  id uuid primary key default gen_random_uuid(),
  customer_id uuid not null references auth.users(id) on delete restrict,
  category_id uuid not null references public.categories(id) on delete restrict,
  title text not null check (char_length(title) between 4 and 120),
  description text not null check (char_length(description) between 10 and 5000),
  offered_price numeric(12,2) not null check (offered_price > 0),
  currency char(3) not null default 'PEN' check (currency = 'PEN'),
  payment_method public.payment_method not null,
  city text not null default 'Cusco',
  region text not null default 'Cusco',
  -- Coarse/rounded coordinates only; exact coordinates live in job_private_locations.
  approximate_latitude double precision,
  approximate_longitude double precision,
  scheduled_for timestamptz,
  is_urgent boolean not null default false,
  status public.job_status not null default 'published',
  active_candidate_id uuid,
  approval_deadline timestamptz,
  assigned_provider_id uuid references auth.users(id) on delete restrict,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  check ((approximate_latitude is null) = (approximate_longitude is null)),
  check (approximate_latitude is null or approximate_latitude between -90 and 90),
  check (approximate_longitude is null or approximate_longitude between -180 and 180)
);

create table public.job_private_locations (
  job_id uuid primary key references public.jobs(id) on delete cascade,
  address_line text not null,
  district text,
  reference_note text,
  exact_latitude double precision,
  exact_longitude double precision,
  created_at timestamptz not null default now(),
  check (exact_latitude is null or exact_latitude between -90 and 90),
  check (exact_longitude is null or exact_longitude between -180 and 180)
);

create table public.job_media (
  id uuid primary key default gen_random_uuid(),
  job_id uuid not null references public.jobs(id) on delete cascade,
  storage_path text not null,
  media_type text not null check (media_type in ('image', 'video')),
  created_at timestamptz not null default now()
);

create table public.job_candidates (
  id uuid primary key default gen_random_uuid(),
  job_id uuid not null references public.jobs(id) on delete cascade,
  provider_id uuid not null references auth.users(id) on delete cascade,
  status public.candidate_status not null,
  queue_position integer not null check (queue_position > 0),
  accepted_at timestamptz not null default now(),
  expires_at timestamptz,
  updated_at timestamptz not null default now(),
  unique (job_id, provider_id)
);

create unique index job_candidates_one_priority_idx
  on public.job_candidates(job_id) where status = 'priority';
create index job_candidates_queue_idx
  on public.job_candidates(job_id, status, queue_position, accepted_at);

alter table public.jobs
  add constraint jobs_active_candidate_fk
  foreign key (active_candidate_id) references public.job_candidates(id) on delete set null;

create table public.bookings (
  id uuid primary key default gen_random_uuid(),
  job_id uuid not null unique references public.jobs(id) on delete restrict,
  customer_id uuid not null references auth.users(id) on delete restrict,
  provider_id uuid not null references auth.users(id) on delete restrict,
  agreed_price numeric(12,2) not null check (agreed_price > 0),
  currency char(3) not null default 'PEN' check (currency = 'PEN'),
  status text not null default 'confirmed' check (status in ('confirmed', 'in_progress', 'awaiting_customer_approval', 'completed', 'cancelled', 'disputed')),
  confirmed_at timestamptz not null default now(),
  completed_at timestamptz,
  created_at timestamptz not null default now()
);

create table public.messages (
  id uuid primary key default gen_random_uuid(),
  booking_id uuid not null references public.bookings(id) on delete cascade,
  sender_id uuid not null references auth.users(id) on delete restrict,
  body text not null check (char_length(body) between 1 and 4000),
  attachment_path text,
  created_at timestamptz not null default now()
);

create table public.payments (
  id uuid primary key default gen_random_uuid(),
  booking_id uuid not null references public.bookings(id) on delete restrict,
  payer_id uuid not null references auth.users(id) on delete restrict,
  provider_id uuid not null references auth.users(id) on delete restrict,
  method public.payment_method not null,
  status public.payment_status not null default 'created',
  currency char(3) not null default 'PEN' check (currency = 'PEN'),
  gross_amount numeric(12,2) not null check (gross_amount > 0),
  platform_fee numeric(12,2) not null default 0 check (platform_fee >= 0),
  provider_net_amount numeric(12,2) not null check (provider_net_amount >= 0),
  provider_name text,
  provider_payment_id text,
  external_reference text not null unique,
  cash_commission_due boolean not null default false,
  paid_at timestamptz,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table public.reviews (
  id uuid primary key default gen_random_uuid(),
  booking_id uuid not null references public.bookings(id) on delete cascade,
  reviewer_id uuid not null references auth.users(id) on delete restrict,
  reviewed_user_id uuid not null references auth.users(id) on delete restrict,
  rating integer not null check (rating between 1 and 5),
  comment text check (comment is null or char_length(comment) <= 1500),
  created_at timestamptz not null default now(),
  unique (booking_id, reviewer_id),
  check (reviewer_id <> reviewed_user_id)
);

create table public.disputes (
  id uuid primary key default gen_random_uuid(),
  booking_id uuid not null references public.bookings(id) on delete restrict,
  opened_by uuid not null references auth.users(id) on delete restrict,
  reason text not null,
  description text not null,
  status text not null default 'open' check (status in ('open', 'under_review', 'resolved', 'closed')),
  resolution text,
  assigned_to uuid references auth.users(id),
  created_at timestamptz not null default now(),
  resolved_at timestamptz
);

create table public.cancellations (
  id uuid primary key default gen_random_uuid(),
  job_id uuid not null references public.jobs(id) on delete cascade,
  cancelled_by uuid not null references auth.users(id),
  reason text not null,
  created_at timestamptz not null default now()
);

create table public.audit_events (
  id uuid primary key default gen_random_uuid(),
  actor_id uuid references auth.users(id),
  entity_type text not null,
  entity_id uuid,
  action text not null,
  metadata jsonb not null default '{}'::jsonb,
  created_at timestamptz not null default now()
);

-- A provider's OAuth tokens are stored in Supabase Vault secrets, not in a client-readable table.
create table public.provider_payment_connections (
  provider_id uuid primary key references auth.users(id) on delete cascade,
  provider_name text not null,
  external_account_id text,
  vault_secret_id uuid,
  connection_state text not null default 'not_connected' check (connection_state in ('not_connected', 'pending', 'connected', 'revoked', 'failed')),
  connected_at timestamptz,
  updated_at timestamptz not null default now()
);

create index jobs_search_idx on public.jobs(status, category_id, city, created_at desc);
create index jobs_customer_idx on public.jobs(customer_id, created_at desc);
create index jobs_provider_idx on public.jobs(assigned_provider_id, created_at desc);
create index bookings_customer_idx on public.bookings(customer_id, created_at desc);
create index bookings_provider_idx on public.bookings(provider_id, created_at desc);
create index messages_booking_idx on public.messages(booking_id, created_at);
create index payments_booking_idx on public.payments(booking_id, created_at desc);

-- Updated-at trigger.
create or replace function private.set_updated_at()
returns trigger
language plpgsql
set search_path = pg_catalog, public, private
as $$
begin
  new.updated_at := now();
  return new;
end;
$$;

create trigger profiles_updated_at before update on public.profiles
for each row execute function private.set_updated_at();
create trigger provider_profiles_updated_at before update on public.provider_profiles
for each row execute function private.set_updated_at();
create trigger jobs_updated_at before update on public.jobs
for each row execute function private.set_updated_at();
create trigger provider_private_locations_updated_at before update on public.provider_private_locations
for each row execute function private.set_updated_at();
create trigger payments_updated_at before update on public.payments
for each row execute function private.set_updated_at();

-- Do not let clients smuggle an exact address into job cards: round all public coordinates.
create or replace function private.round_job_coordinates()
returns trigger
language plpgsql
set search_path = pg_catalog, public, private
as $$
begin
  if new.approximate_latitude is not null then
    new.approximate_latitude := round(new.approximate_latitude::numeric, 3)::double precision;
  end if;
  if new.approximate_longitude is not null then
    new.approximate_longitude := round(new.approximate_longitude::numeric, 3)::double precision;
  end if;
  return new;
end;
$$;
create trigger jobs_round_coordinates_before_write
before insert or update of approximate_latitude, approximate_longitude on public.jobs
for each row execute function private.round_job_coordinates();

-- New accounts always receive the customer role. Provider/admin roles are granted through review/admin workflows.
create or replace function private.handle_new_user()
returns trigger
language plpgsql
security definer
set search_path = pg_catalog, public, private
as $$
begin
  insert into public.profiles (id, full_name, preferred_language)
  values (
    new.id,
    coalesce(new.raw_user_meta_data ->> 'full_name', ''),
    case when new.raw_user_meta_data ->> 'preferred_language' in ('es', 'en', 'he')
      then new.raw_user_meta_data ->> 'preferred_language' else 'es' end
  ) on conflict (id) do nothing;
  insert into public.user_roles (user_id, role)
  values (new.id, 'customer') on conflict do nothing;
  return new;
end;
$$;
revoke all on function private.handle_new_user() from public, anon, authenticated;
create trigger on_auth_user_created
  after insert on auth.users
  for each row execute function private.handle_new_user();

create or replace function private.has_role(p_user_id uuid, p_role public.app_role)
returns boolean
language sql
stable
security definer
set search_path = pg_catalog, public, private
as $$
  select exists (
    select 1 from public.user_roles ur
    where ur.user_id = p_user_id and ur.role = p_role
  );
$$;
revoke all on function private.has_role(uuid, public.app_role) from public, anon;
grant execute on function private.has_role(uuid, public.app_role) to authenticated, service_role;

-- Atomically offer the priority slot or append the professional to the queue.
create or replace function private.advance_job_queue(p_job_id uuid, p_previous_status public.candidate_status)
returns jsonb
language plpgsql
security definer
set search_path = pg_catalog, public, private
as $$
declare
  v_job public.jobs%rowtype;
  v_next public.job_candidates%rowtype;
  v_deadline timestamptz := now() + interval '120 seconds';
begin
  select * into v_job from public.jobs where id = p_job_id for update;
  if not found then raise exception 'Job not found'; end if;

  if v_job.active_candidate_id is not null then
    update public.job_candidates
      set status = p_previous_status, updated_at = now()
      where id = v_job.active_candidate_id and status = 'priority';
  end if;

  select * into v_next
    from public.job_candidates
    where job_id = p_job_id and status = 'queued'
    order by queue_position asc, accepted_at asc
    for update skip locked
    limit 1;

  if found then
    update public.job_candidates
      set status = 'priority', expires_at = v_deadline, updated_at = now()
      where id = v_next.id;
    update public.jobs
      set active_candidate_id = v_next.id,
          approval_deadline = v_deadline,
          status = 'candidate_pending',
          updated_at = now()
      where id = p_job_id;
    insert into public.audit_events (actor_id, entity_type, entity_id, action, metadata)
      values (auth.uid(), 'job', p_job_id, 'candidate_promoted', jsonb_build_object('candidate_id', v_next.id));
    return jsonb_build_object('result', 'promoted', 'candidate_id', v_next.id, 'approval_deadline', v_deadline);
  end if;

  update public.jobs
    set active_candidate_id = null,
        approval_deadline = null,
        status = 'searching',
        updated_at = now()
    where id = p_job_id;
  return jsonb_build_object('result', 'searching');
end;
$$;

create or replace function private.claim_job_priority(p_job_id uuid)
returns jsonb
language plpgsql
security definer
set search_path = pg_catalog, public, private
as $$
declare
  v_uid uuid := auth.uid();
  v_job public.jobs%rowtype;
  v_provider public.provider_profiles%rowtype;
  v_existing public.job_candidates%rowtype;
  v_position integer;
  v_candidate_id uuid;
  v_provider_location public.provider_private_locations%rowtype;
  v_distance_km double precision;
  v_now timestamptz := now();
begin
  if v_uid is null or not private.has_role(v_uid, 'provider') then
    raise exception 'Only provider accounts can accept jobs';
  end if;
  select * into v_job from public.jobs where id = p_job_id for update;
  if not found then raise exception 'Job not found'; end if;
  if v_job.customer_id = v_uid then
    raise exception 'Customers cannot accept their own jobs';
  end if;
  if v_job.status in ('confirmed', 'en_route', 'arrived', 'in_progress', 'awaiting_customer_approval', 'completed', 'cancelled', 'disputed', 'expired') then
    raise exception 'Job is no longer accepting providers';
  end if;
  select * into v_provider from public.provider_profiles where user_id = v_uid for update;
  if not found or v_provider.approval_state <> 'verified' or not v_provider.accepting_jobs then
    raise exception 'Provider is not verified and available';
  end if;
  if not exists (select 1 from public.provider_skills ps where ps.provider_id = v_uid and ps.category_id = v_job.category_id) then
    raise exception 'Provider does not match this category';
  end if;

  -- Match by approximate job coordinates and the provider's private GPS when available;
  -- fall back to same-city matching when the customer did not share a map pin.
  if v_job.approximate_latitude is not null and v_job.approximate_longitude is not null then
    select * into v_provider_location from public.provider_private_locations where provider_id = v_uid;
    if not found then raise exception 'Update your location before accepting nearby jobs'; end if;
    v_distance_km := 6371 * 2 * asin(sqrt(
      power(sin(radians(v_job.approximate_latitude - v_provider_location.latitude) / 2), 2)
      + cos(radians(v_provider_location.latitude)) * cos(radians(v_job.approximate_latitude))
      * power(sin(radians(v_job.approximate_longitude - v_provider_location.longitude) / 2), 2)
    ));
    if v_distance_km > v_provider.service_radius_km then
      raise exception 'This job is outside your service area';
    end if;
  elsif not exists (
    select 1 from public.profiles p
    where p.id = v_uid and lower(trim(p.city)) = lower(trim(v_job.city))
  ) then
    raise exception 'This job is outside your service city';
  end if;

  select * into v_existing from public.job_candidates
    where job_id = p_job_id and provider_id = v_uid
      and status in ('priority', 'queued', 'approved')
    limit 1;
  if found then return jsonb_build_object('result', 'already_in_queue', 'candidate_id', v_existing.id, 'status', v_existing.status); end if;

  if v_job.active_candidate_id is not null and (v_job.approval_deadline is null or v_job.approval_deadline <= v_now) then
    perform private.advance_job_queue(p_job_id, 'expired');
    select * into v_job from public.jobs where id = p_job_id for update;
  end if;

  select coalesce(max(queue_position), 0) + 1 into v_position
    from public.job_candidates where job_id = p_job_id;
  v_candidate_id := gen_random_uuid();

  if v_job.active_candidate_id is null then
    insert into public.job_candidates (id, job_id, provider_id, status, queue_position, accepted_at, expires_at)
      values (v_candidate_id, p_job_id, v_uid, 'priority', v_position, v_now, v_now + interval '120 seconds');
    update public.jobs set active_candidate_id = v_candidate_id, approval_deadline = v_now + interval '120 seconds', status = 'candidate_pending', updated_at = now()
      where id = p_job_id;
    insert into public.audit_events (actor_id, entity_type, entity_id, action, metadata)
      values (v_uid, 'job', p_job_id, 'provider_priority_claimed', jsonb_build_object('candidate_id', v_candidate_id));
    return jsonb_build_object('result', 'priority', 'candidate_id', v_candidate_id, 'approval_deadline', v_now + interval '120 seconds');
  end if;

  insert into public.job_candidates (id, job_id, provider_id, status, queue_position, accepted_at)
    values (v_candidate_id, p_job_id, v_uid, 'queued', v_position, v_now);
  insert into public.audit_events (actor_id, entity_type, entity_id, action, metadata)
    values (v_uid, 'job', p_job_id, 'provider_joined_queue', jsonb_build_object('candidate_id', v_candidate_id, 'queue_position', v_position));
  return jsonb_build_object('result', 'queued', 'candidate_id', v_candidate_id, 'queue_position', v_position);
end;
$$;

create or replace function private.approve_job_candidate(p_job_id uuid)
returns jsonb
language plpgsql
security definer
set search_path = pg_catalog, public, private
as $$
declare
  v_uid uuid := auth.uid();
  v_job public.jobs%rowtype;
  v_candidate public.job_candidates%rowtype;
  v_booking_id uuid;
begin
  select * into v_job from public.jobs where id = p_job_id for update;
  if not found then raise exception 'Job not found'; end if;
  if v_job.customer_id is distinct from v_uid then raise exception 'Only the customer can approve a provider'; end if;
  if v_job.status <> 'candidate_pending' or v_job.active_candidate_id is null then raise exception 'No provider is awaiting approval'; end if;
  if v_job.approval_deadline is null or v_job.approval_deadline <= now() then raise exception 'Approval window expired'; end if;
  select * into v_candidate from public.job_candidates where id = v_job.active_candidate_id and status = 'priority' for update;
  if not found then raise exception 'Priority candidate not found'; end if;

  update public.job_candidates set status = 'approved', expires_at = null, updated_at = now() where id = v_candidate.id;
  update public.job_candidates set status = 'withdrawn', updated_at = now()
    where job_id = p_job_id and status = 'queued';
  insert into public.bookings (job_id, customer_id, provider_id, agreed_price)
    values (p_job_id, v_uid, v_candidate.provider_id, v_job.offered_price)
    returning id into v_booking_id;
  update public.jobs set status = 'confirmed', assigned_provider_id = v_candidate.provider_id,
    active_candidate_id = null, approval_deadline = null, updated_at = now()
    where id = p_job_id;
  insert into public.audit_events (actor_id, entity_type, entity_id, action, metadata)
    values (v_uid, 'job', p_job_id, 'job_confirmed', jsonb_build_object('provider_id', v_candidate.provider_id, 'booking_id', v_booking_id));
  return jsonb_build_object('result', 'approved', 'booking_id', v_booking_id, 'provider_id', v_candidate.provider_id);
end;
$$;

create or replace function private.reject_job_candidate(p_job_id uuid)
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
  if v_job.customer_id is distinct from v_uid then raise exception 'Only the customer can reject a provider'; end if;
  if v_job.active_candidate_id is null or v_job.status <> 'candidate_pending' then raise exception 'No provider is awaiting approval'; end if;
  insert into public.audit_events (actor_id, entity_type, entity_id, action)
    values (v_uid, 'job', p_job_id, 'customer_rejected_candidate');
  return private.advance_job_queue(p_job_id, 'rejected');
end;
$$;

create or replace function private.expire_job_candidate(p_job_id uuid)
returns jsonb
language plpgsql
security definer
set search_path = pg_catalog, public, private
as $$
declare
  v_uid uuid := auth.uid();
  v_role text := coalesce(auth.jwt() ->> 'role', '');
  v_job public.jobs%rowtype;
begin
  select * into v_job from public.jobs where id = p_job_id for update;
  if not found then raise exception 'Job not found'; end if;
  if v_role <> 'service_role' and v_job.customer_id <> v_uid then raise exception 'Not authorized to expire this candidate'; end if;
  if v_job.active_candidate_id is null or (v_job.approval_deadline is not null and v_job.approval_deadline > now()) then
    return jsonb_build_object('result', 'not_expired');
  end if;
  return private.advance_job_queue(p_job_id, 'expired');
end;
$$;

create or replace function private.withdraw_job_priority(p_job_id uuid)
returns jsonb
language plpgsql
security definer
set search_path = pg_catalog, public, private
as $$
declare
  v_uid uuid := auth.uid();
  v_job public.jobs%rowtype;
  v_candidate public.job_candidates%rowtype;
begin
  select * into v_job from public.jobs where id = p_job_id for update;
  if not found then raise exception 'Job not found'; end if;
  if v_job.active_candidate_id is null then raise exception 'No active priority candidate'; end if;
  select * into v_candidate from public.job_candidates where id = v_job.active_candidate_id for update;
  if v_candidate.provider_id is distinct from v_uid then raise exception 'Only the priority provider can withdraw'; end if;
  return private.advance_job_queue(p_job_id, 'withdrawn');
end;
$$;

create or replace function private.advance_expired_candidates_batch()
returns integer
language plpgsql
security definer
set search_path = pg_catalog, public, private
as $$
declare
  v_job_id uuid;
  v_count integer := 0;
begin
  for v_job_id in
    select id from public.jobs
    where status = 'candidate_pending' and (approval_deadline is null or approval_deadline <= now())
    order by approval_deadline asc
    limit 250
    for update skip locked
  loop
    perform private.advance_job_queue(v_job_id, 'expired');
    v_count := v_count + 1;
  end loop;
  return v_count;
end;
$$;

-- Public RPC wrappers are invoker functions; privileged transitions stay in the non-exposed private schema.
create or replace function public.claim_job_priority(p_job_id uuid)
returns jsonb language sql security invoker set search_path = pg_catalog, public, private
as $$ select private.claim_job_priority(p_job_id); $$;
create or replace function public.approve_job_candidate(p_job_id uuid)
returns jsonb language sql security invoker set search_path = pg_catalog, public, private
as $$ select private.approve_job_candidate(p_job_id); $$;
create or replace function public.reject_job_candidate(p_job_id uuid)
returns jsonb language sql security invoker set search_path = pg_catalog, public, private
as $$ select private.reject_job_candidate(p_job_id); $$;
create or replace function public.expire_job_candidate(p_job_id uuid)
returns jsonb language sql security invoker set search_path = pg_catalog, public, private
as $$ select private.expire_job_candidate(p_job_id); $$;
create or replace function public.withdraw_job_priority(p_job_id uuid)
returns jsonb language sql security invoker set search_path = pg_catalog, public, private
as $$ select private.withdraw_job_priority(p_job_id); $$;
create or replace function public.advance_expired_candidates_batch()
returns integer language sql security invoker set search_path = pg_catalog, public, private
as $$ select private.advance_expired_candidates_batch(); $$;

revoke all on function private.advance_job_queue(uuid, public.candidate_status) from public, anon, authenticated;
revoke all on function private.claim_job_priority(uuid) from public, anon, authenticated;
revoke all on function private.approve_job_candidate(uuid) from public, anon, authenticated;
revoke all on function private.reject_job_candidate(uuid) from public, anon, authenticated;
revoke all on function private.expire_job_candidate(uuid) from public, anon, authenticated;
revoke all on function private.withdraw_job_priority(uuid) from public, anon, authenticated;
revoke all on function private.advance_expired_candidates_batch() from public, anon, authenticated;

-- Internal queue helper is callable only by the owning SECURITY DEFINER routines.
grant execute on function private.claim_job_priority(uuid) to authenticated;
grant execute on function private.approve_job_candidate(uuid) to authenticated;
grant execute on function private.reject_job_candidate(uuid) to authenticated;
grant execute on function private.expire_job_candidate(uuid) to authenticated, service_role;
grant execute on function private.withdraw_job_priority(uuid) to authenticated;
grant execute on function private.advance_expired_candidates_batch() to service_role;
grant execute on function public.claim_job_priority(uuid) to authenticated;
grant execute on function public.approve_job_candidate(uuid) to authenticated;
grant execute on function public.reject_job_candidate(uuid) to authenticated;
grant execute on function public.expire_job_candidate(uuid) to authenticated, service_role;
grant execute on function public.withdraw_job_priority(uuid) to authenticated;
grant execute on function public.advance_expired_candidates_batch() to service_role;

-- Enable RLS on every table in the exposed public schema.
alter table public.profiles enable row level security;
alter table public.user_roles enable row level security;
alter table public.categories enable row level security;
alter table public.provider_profiles enable row level security;
alter table public.provider_skills enable row level security;
alter table public.provider_private_locations enable row level security;
alter table public.provider_documents enable row level security;
alter table public.jobs enable row level security;
alter table public.job_private_locations enable row level security;
alter table public.job_media enable row level security;
alter table public.job_candidates enable row level security;
alter table public.bookings enable row level security;
alter table public.messages enable row level security;
alter table public.payments enable row level security;
alter table public.reviews enable row level security;
alter table public.disputes enable row level security;
alter table public.cancellations enable row level security;
alter table public.audit_events enable row level security;
alter table public.provider_payment_connections enable row level security;

-- Profiles and roles.
create policy "profiles_select_self" on public.profiles for select to authenticated using (id = (select auth.uid()));
create policy "profiles_update_self" on public.profiles for update to authenticated using (id = (select auth.uid())) with check (id = (select auth.uid()));
create policy "user_roles_select_self_or_admin" on public.user_roles for select to authenticated
  using (user_id = (select auth.uid()) or private.has_role((select auth.uid()), 'admin'));

-- Public provider cards expose only verified profiles. A provider can read and edit their own pending profile.
create policy "provider_profiles_select_verified_or_self" on public.provider_profiles for select to authenticated
  using (approval_state = 'verified' or user_id = (select auth.uid()) or private.has_role((select auth.uid()), 'admin'));
create policy "provider_profiles_insert_self" on public.provider_profiles for insert to authenticated
  with check (user_id = (select auth.uid()) and private.has_role((select auth.uid()), 'provider') and accepting_jobs = false and approval_state = 'pending');
create policy "provider_profiles_update_self_limited" on public.provider_profiles for update to authenticated
  using (user_id = (select auth.uid()))
  with check (user_id = (select auth.uid()) and (approval_state = 'pending' or private.has_role((select auth.uid()), 'admin')));
create policy "provider_skills_select_verified_or_self" on public.provider_skills for select to authenticated
  using (exists (select 1 from public.provider_profiles pp where pp.user_id = provider_id and pp.approval_state = 'verified') or provider_id = (select auth.uid()));
create policy "provider_skills_manage_self" on public.provider_skills for all to authenticated
  using (provider_id = (select auth.uid()) and private.has_role((select auth.uid()), 'provider'))
  with check (provider_id = (select auth.uid()) and private.has_role((select auth.uid()), 'provider'));
create policy "provider_private_locations_select_owner_or_active_customer" on public.provider_private_locations for select to authenticated
  using (
    provider_id = (select auth.uid())
    or exists (select 1 from public.bookings b where b.provider_id = provider_private_locations.provider_id
      and b.customer_id = (select auth.uid()) and b.status in ('confirmed', 'in_progress', 'awaiting_customer_approval'))
  );
create policy "provider_private_locations_insert_owner" on public.provider_private_locations for insert to authenticated
  with check (provider_id = (select auth.uid()) and private.has_role((select auth.uid()), 'provider'));
create policy "provider_private_locations_update_owner" on public.provider_private_locations for update to authenticated
  using (provider_id = (select auth.uid())) with check (provider_id = (select auth.uid()));
create policy "provider_documents_private" on public.provider_documents for select to authenticated
  using (provider_id = (select auth.uid()) or private.has_role((select auth.uid()), 'admin'));
create policy "provider_documents_insert_self" on public.provider_documents for insert to authenticated
  with check (provider_id = (select auth.uid()) and private.has_role((select auth.uid()), 'provider'));

-- Job cards are visible to the customer, an assigned provider, admins, or verified providers while matching is open.
create policy "categories_read_active" on public.categories for select to anon, authenticated using (is_active = true);
create policy "jobs_read_participants_or_matching_providers" on public.jobs for select to authenticated
  using (
    customer_id = (select auth.uid())
    or assigned_provider_id = (select auth.uid())
    or private.has_role((select auth.uid()), 'admin')
    or (
      status in ('published', 'searching', 'candidate_pending')
      and private.has_role((select auth.uid()), 'provider')
      and exists (select 1 from public.provider_profiles pp where pp.user_id = (select auth.uid()) and pp.approval_state = 'verified' and pp.accepting_jobs = true)
      and exists (select 1 from public.provider_skills ps where ps.provider_id = (select auth.uid()) and ps.category_id = jobs.category_id)
    )
  );
create policy "jobs_insert_customer" on public.jobs for insert to authenticated
  with check (customer_id = (select auth.uid()) and private.has_role((select auth.uid()), 'customer') and status in ('published', 'searching') and active_candidate_id is null and assigned_provider_id is null);
create policy "job_private_locations_read_participants" on public.job_private_locations for select to authenticated
  using (
    exists (select 1 from public.jobs j where j.id = job_id and (j.customer_id = (select auth.uid()) or j.assigned_provider_id = (select auth.uid()) or private.has_role((select auth.uid()), 'admin')))
  );
create policy "job_private_locations_insert_customer" on public.job_private_locations for insert to authenticated
  with check (exists (select 1 from public.jobs j where j.id = job_id and j.customer_id = (select auth.uid())));
create policy "job_media_read_participants_or_matching" on public.job_media for select to authenticated
  using (exists (select 1 from public.jobs j where j.id = job_id and (
    j.customer_id = (select auth.uid()) or j.assigned_provider_id = (select auth.uid())
    or (
      j.status in ('published', 'searching', 'candidate_pending')
      and private.has_role((select auth.uid()), 'provider')
      and exists (select 1 from public.provider_profiles pp where pp.user_id = (select auth.uid()) and pp.approval_state = 'verified' and pp.accepting_jobs = true)
      and exists (select 1 from public.provider_skills ps where ps.provider_id = (select auth.uid()) and ps.category_id = j.category_id)
    )
  )));
create policy "job_media_insert_customer" on public.job_media for insert to authenticated
  with check (exists (select 1 from public.jobs j where j.id = job_id and j.customer_id = (select auth.uid())));

create policy "candidates_read_job_customer_or_self" on public.job_candidates for select to authenticated
  using (
    provider_id = (select auth.uid())
    or exists (select 1 from public.jobs j where j.id = job_id and j.customer_id = (select auth.uid()))
    or private.has_role((select auth.uid()), 'admin')
  );

create policy "bookings_read_participants_or_admin" on public.bookings for select to authenticated
  using (customer_id = (select auth.uid()) or provider_id = (select auth.uid()) or private.has_role((select auth.uid()), 'admin'));
create policy "messages_read_booking_participants" on public.messages for select to authenticated
  using (exists (select 1 from public.bookings b where b.id = booking_id and (b.customer_id = (select auth.uid()) or b.provider_id = (select auth.uid()) or private.has_role((select auth.uid()), 'admin'))));
create policy "messages_insert_booking_participant" on public.messages for insert to authenticated
  with check (sender_id = (select auth.uid()) and exists (select 1 from public.bookings b where b.id = booking_id and (b.customer_id = (select auth.uid()) or b.provider_id = (select auth.uid()))));
create policy "payments_read_participants_or_admin" on public.payments for select to authenticated
  using (payer_id = (select auth.uid()) or provider_id = (select auth.uid()) or private.has_role((select auth.uid()), 'admin'));

create policy "reviews_read_authenticated" on public.reviews for select to authenticated using (true);
create policy "reviews_insert_completed_booking_participant" on public.reviews for insert to authenticated
  with check (
    reviewer_id = (select auth.uid())
    and exists (select 1 from public.bookings b where b.id = booking_id and b.status = 'completed'
      and ((b.customer_id = (select auth.uid()) and b.provider_id = reviewed_user_id)
        or (b.provider_id = (select auth.uid()) and b.customer_id = reviewed_user_id)))
  );
create policy "disputes_read_parties_or_admin" on public.disputes for select to authenticated
  using (opened_by = (select auth.uid()) or private.has_role((select auth.uid()), 'admin') or exists (select 1 from public.bookings b where b.id = booking_id and (b.customer_id = (select auth.uid()) or b.provider_id = (select auth.uid()))));
create policy "disputes_open_by_booking_party" on public.disputes for insert to authenticated
  with check (opened_by = (select auth.uid()) and exists (select 1 from public.bookings b where b.id = booking_id and (b.customer_id = (select auth.uid()) or b.provider_id = (select auth.uid()))));
create policy "cancellations_read_parties_or_admin" on public.cancellations for select to authenticated
  using (cancelled_by = (select auth.uid()) or exists (select 1 from public.jobs j where j.id = job_id and (j.customer_id = (select auth.uid()) or j.assigned_provider_id = (select auth.uid()))) or private.has_role((select auth.uid()), 'admin'));
create policy "audit_events_admin_read" on public.audit_events for select to authenticated
  using (private.has_role((select auth.uid()), 'admin'));
create policy "payment_connections_own_read" on public.provider_payment_connections for select to authenticated
  using (provider_id = (select auth.uid()) or private.has_role((select auth.uid()), 'admin'));

-- No client policies permit direct writes to roles, candidates, bookings, payments, audit events, or payment tokens.
-- Those transitions are controlled by the RPCs / Edge Functions and server-side payment webhooks.

insert into public.categories (slug, name_es, name_en, name_he, icon, requires_license, sort_order) values
  ('plumbing', 'Plomería', 'Plumbing', 'אינסטלציה', '🔧', false, 10),
  ('electricity', 'Electricidad', 'Electrical', 'חשמל', '⚡', true, 20),
  ('repairs', 'Reparaciones', 'Repairs', 'תיקונים', '🪛', false, 30),
  ('cleaning', 'Limpieza', 'Cleaning', 'ניקיון', '🧹', false, 40),
  ('painting', 'Pintura', 'Painting', 'צביעה', '🎨', false, 50),
  ('gardening', 'Jardinería', 'Gardening', 'גינון', '🌿', false, 60),
  ('moving', 'Mudanzas', 'Moving', 'הובלות', '📦', false, 70),
  ('appliance-repair', 'Reparación de electrodomésticos', 'Appliance repair', 'תיקון מוצרי חשמל', '🧰', false, 80)
on conflict (slug) do nothing;

-- Authenticated users may execute the helper role check only. No table grants are broadened here;
-- configure Data API table grants explicitly if your Supabase project has restricted exposure.
