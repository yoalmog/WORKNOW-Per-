-- Native Android admin moderation RPCs aligned to the hosted WORKNOW schema.
-- provider_applications uses id/provider_id/headline/bio/status=pending.
create or replace function public.review_provider_application(
  p_application_id uuid,
  p_approve boolean
)
returns jsonb
language plpgsql
security definer
set search_path = pg_catalog, public, private
as $$
declare
  v_actor uuid := auth.uid();
  v_application public.provider_applications%rowtype;
  v_result jsonb;
begin
  if v_actor is null or not private.has_role(v_actor, 'admin') then
    raise exception 'Only administrators can review provider applications';
  end if;
  if p_application_id is null or p_approve is null then
    raise exception 'Application and decision are required';
  end if;

  select * into v_application
  from public.provider_applications
  where id = p_application_id
  for update;
  if not found or v_application.status <> 'pending' then
    raise exception 'Provider application is not awaiting review';
  end if;

  -- Delegate the actual role/profile/skill provisioning to the existing
  -- trusted database workflow, which is already used by hosted Supabase.
  v_result := private.review_provider_application(p_application_id, p_approve);

  insert into public.audit_events(actor_id, entity_type, entity_id, action, metadata)
  values (
    v_actor, 'provider_application', p_application_id,
    case when p_approve then 'provider_application_approved' else 'provider_application_rejected' end,
    jsonb_build_object('provider_id', v_application.provider_id, 'previous_status', v_application.status)
  );
  return v_result;
end;
$$;

-- The hosted baseline already exposes public.set_provider_approval_state(uuid, provider_approval_state)
-- as a guarded wrapper over private.set_provider_approval_state. Do not add a text overload:
-- PostgREST would have two candidates for the same JSON string argument.
revoke all on function public.review_provider_application(uuid, boolean) from public, anon;
revoke all on function public.set_provider_approval_state(uuid, text) from public, anon;
grant execute on function public.review_provider_application(uuid, boolean) to authenticated;
grant execute on function public.set_provider_approval_state(uuid, text) to authenticated;
