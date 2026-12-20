-- Keep the provider profile's cached rating/count in sync with verified reviews.
-- This trigger runs with the migration owner; clients cannot write provider rating fields directly.

create or replace function private.refresh_provider_review_stats(p_provider_id uuid)
returns void
language sql
security definer
set search_path = pg_catalog, public
as $$
  update public.provider_profiles pp
  set
    rating = coalesce((
      select round(avg(r.rating)::numeric, 2)
      from public.reviews r
      where r.reviewed_user_id = p_provider_id
    ), 0),
    review_count = (
      select count(*)::integer
      from public.reviews r
      where r.reviewed_user_id = p_provider_id
    )
  where pp.user_id = p_provider_id;
$$;

revoke all on function private.refresh_provider_review_stats(uuid) from public, anon, authenticated;

create or replace function private.sync_provider_review_stats()
returns trigger
language plpgsql
security definer
set search_path = pg_catalog, public, private
as $$
begin
  if tg_op = 'DELETE' then
    perform private.refresh_provider_review_stats(old.reviewed_user_id);
    return old;
  end if;

  if tg_op = 'UPDATE' and old.reviewed_user_id is distinct from new.reviewed_user_id then
    perform private.refresh_provider_review_stats(old.reviewed_user_id);
  end if;

  perform private.refresh_provider_review_stats(new.reviewed_user_id);
  return new;
end;
$$;

drop trigger if exists reviews_sync_provider_stats on public.reviews;
create trigger reviews_sync_provider_stats
after insert or update or delete on public.reviews
for each row execute function private.sync_provider_review_stats();

revoke all on function private.sync_provider_review_stats() from public, anon, authenticated;

-- Backfill cached aggregates for existing providers.
update public.provider_profiles pp
set
  rating = coalesce((
    select round(avg(r.rating)::numeric, 2)
    from public.reviews r
    where r.reviewed_user_id = pp.user_id
  ), 0),
  review_count = (
    select count(*)::integer
    from public.reviews r
    where r.reviewed_user_id = pp.user_id
  );
