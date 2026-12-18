-- Private Storage buckets and path-scoped policies for Worknow uploads.
-- Object path conventions:
--   worknow-job-media/{customer_id}/{job_id}/{filename}
--   worknow-provider-documents/{provider_id}/{filename}
--   worknow-message-attachments/{sender_id}/{booking_id}/{filename}

insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values
  ('worknow-job-media', 'worknow-job-media', false, 15728640, array['image/jpeg','image/png','image/webp','video/mp4']),
  ('worknow-provider-documents', 'worknow-provider-documents', false, 10485760, array['application/pdf','image/jpeg','image/png']),
  ('worknow-message-attachments', 'worknow-message-attachments', false, 15728640, array['image/jpeg','image/png','image/webp','application/pdf'])
on conflict (id) do update set
  public = excluded.public,
  file_size_limit = excluded.file_size_limit,
  allowed_mime_types = excluded.allowed_mime_types;

-- Job photos: customers can upload to their own job; relevant verified providers and
-- booking participants can read them. File access follows the same job visibility model.
create policy "worknow_job_media_insert_owner"
on storage.objects for insert to authenticated
with check (
  bucket_id = 'worknow-job-media'
  and (storage.foldername(name))[1] = (select auth.uid())::text
  and exists (
    select 1 from public.jobs j
    where j.id::text = (storage.foldername(name))[2]
      and j.customer_id = (select auth.uid())
  )
);

create policy "worknow_job_media_read_visible_job"
on storage.objects for select to authenticated
using (
  bucket_id = 'worknow-job-media'
  and exists (
    select 1 from public.jobs j
    where j.id::text = (storage.foldername(name))[2]
      and (
        j.customer_id = (select auth.uid())
        or j.assigned_provider_id = (select auth.uid())
        or (
          j.status in ('published', 'searching', 'candidate_pending')
          and private.has_role((select auth.uid()), 'provider')
          and exists (
            select 1 from public.provider_profiles pp
            where pp.user_id = (select auth.uid()) and pp.approval_state = 'verified' and pp.accepting_jobs = true
          )
          and exists (
            select 1 from public.provider_skills ps
            where ps.provider_id = (select auth.uid()) and ps.category_id = j.category_id
          )
        )
      )
  )
);

-- Provider documents are private to their owner and administrators.
create policy "worknow_provider_documents_insert_owner"
on storage.objects for insert to authenticated
with check (
  bucket_id = 'worknow-provider-documents'
  and (storage.foldername(name))[1] = (select auth.uid())::text
  and private.has_role((select auth.uid()), 'provider')
);

create policy "worknow_provider_documents_read_owner_admin"
on storage.objects for select to authenticated
using (
  bucket_id = 'worknow-provider-documents'
  and (
    (storage.foldername(name))[1] = (select auth.uid())::text
    or private.has_role((select auth.uid()), 'admin')
  )
);

-- Message attachments are readable and writable only by the two booking parties.
create policy "worknow_message_attachments_insert_participant"
on storage.objects for insert to authenticated
with check (
  bucket_id = 'worknow-message-attachments'
  and (storage.foldername(name))[1] = (select auth.uid())::text
  and exists (
    select 1 from public.bookings b
    where b.id::text = (storage.foldername(name))[2]
      and ((b.customer_id = (select auth.uid())) or (b.provider_id = (select auth.uid())))
  )
);

create policy "worknow_message_attachments_read_participant"
on storage.objects for select to authenticated
using (
  bucket_id = 'worknow-message-attachments'
  and exists (
    select 1 from public.bookings b
    where b.id::text = (storage.foldername(name))[2]
      and ((b.customer_id = (select auth.uid())) or (b.provider_id = (select auth.uid())))
  )
);
