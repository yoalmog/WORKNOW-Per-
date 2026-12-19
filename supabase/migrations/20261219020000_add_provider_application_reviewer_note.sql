-- Store optional administrator feedback on provider application review.
alter table public.provider_applications
  add column if not exists reviewer_note text;
