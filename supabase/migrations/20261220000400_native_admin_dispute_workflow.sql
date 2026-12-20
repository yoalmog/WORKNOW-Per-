-- Audited native admin dispute workflow. No client-side table updates.
create or replace function public.admin_update_dispute(
  p_dispute_id uuid,
  p_status text
)
returns jsonb
language plpgsql
security definer
set search_path = pg_catalog, public, private
as $$
declare
  v_actor uuid := auth.uid();
  v_dispute public.disputes%rowtype;
  v_resolution text;
begin
  if v_actor is null or not private.has_role(v_actor, 'admin') then
    raise exception 'Only administrators can update disputes';
  end if;

  if p_status not in ('under_review', 'resolved', 'closed') then
    raise exception 'Invalid dispute status';
  end if;

  select * into v_dispute
  from public.disputes
  where id = p_dispute_id
  for update;

  if not found then
    raise exception 'Dispute not found';
  end if;

  if v_dispute.status = 'closed' then
    raise exception 'Closed disputes cannot be changed';
  end if;

  v_resolution := case p_status
    when 'under_review' then 'Under review by WORKNOW support'
    when 'resolved' then 'Resolved by WORKNOW support'
    else 'Closed by WORKNOW support'
  end;

  update public.disputes
  set status = p_status,
      resolution = v_resolution,
      assigned_to = coalesce(assigned_to, v_actor),
      resolved_at = case when p_status = 'under_review' then null else now() end
  where id = p_dispute_id;

  insert into public.audit_events (actor_id, entity_type, entity_id, action, metadata)
  values (v_actor, 'dispute', p_dispute_id, 'dispute_status_changed',
          jsonb_build_object('from', v_dispute.status, 'to', p_status, 'booking_id', v_dispute.booking_id));

  return jsonb_build_object('result', 'updated', 'dispute_id', p_dispute_id, 'status', p_status);
end;
$$;

revoke all on function public.admin_update_dispute(uuid, text) from public, anon;
grant execute on function public.admin_update_dispute(uuid, text) to authenticated;
