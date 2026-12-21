-- Optional customer review photos. This migration is branch-only until explicitly applied.
alter table public.reviews
  add column if not exists photo_path text;

alter table public.reviews
  drop constraint if exists reviews_photo_path_matches_reviewer_booking;

alter table public.reviews
  add constraint reviews_photo_path_matches_reviewer_booking
  check (
    photo_path is null
    or photo_path like reviewer_id::text || '/' || booking_id::text || '/%'
  );

insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values (
  'review-photos',
  'review-photos',
  true,
  5242880,
  array['image/jpeg', 'image/png', 'image/webp']
)
on conflict (id) do update set
  public = excluded.public,
  file_size_limit = excluded.file_size_limit,
  allowed_mime_types = excluded.allowed_mime_types;

-- Only the authenticated customer/provider who completed the booking may upload
-- into their own folder for that booking. Public read is intentional so review
-- photos can render in provider profiles without exposing access tokens.
drop policy if exists review_photos_insert_completed_booking_participant on storage.objects;
create policy review_photos_insert_completed_booking_participant
on storage.objects for insert to authenticated
with check (
  bucket_id = 'review-photos'
  and (storage.foldername(name))[1] = (select auth.uid())::text
  and exists (
    select 1
    from public.bookings b
    where b.id::text = (storage.foldername(name))[2]
      and b.status = 'completed'
      and (b.customer_id = (select auth.uid()) or b.provider_id = (select auth.uid()))
  )
);
