-- Admin-only provider document review. Storage paths are never returned to the native client.
create or replace function public.admin_review_provider_document(
  p_document_id uuid,
  p_state text
)
returns jsonb
language plpgsql
security definer
set search_path = pg_catalog, public, private
as $$
declare
  v_actor uuid := auth.uid();
  v_document public.provider_documents%rowtype;
begin
  if v_actor is null or not private.has_role(v_actor, 'admin') then
    raise exception 'Only administrators can review provider documents';
  end if;
  if p_document_id is null or p_state is null or p_state not in ('approved', 'rejected') then
    raise exception 'Invalid document review state';
  end if;

  select * into v_document
  from public.provider_documents
  where id = p_document_id
  for update;
  if not found then raise exception 'Provider document not found'; end if;

  update public.provider_documents
  set verification_state = p_state,
      reviewed_by = v_actor,
      reviewed_at = now()
  where id = p_document_id;

  insert into public.audit_events(actor_id, entity_type, entity_id, action, metadata)
  values(v_actor, 'provider_document', p_document_id, 'provider_document_reviewed',
         jsonb_build_object('provider_id', v_document.provider_id,
                            'document_type', v_document.document_type,
                            'from', v_document.verification_state,
                            'to', p_state));

  return jsonb_build_object('result', 'updated', 'document_id', p_document_id, 'state', p_state);
end;
$$;

revoke all on function public.admin_review_provider_document(uuid, text) from public, anon;
grant execute on function public.admin_review_provider_document(uuid, text) to authenticated;
