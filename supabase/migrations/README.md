# Remote migration baseline

The dedicated WORKNOW project is already live and has been migrated directly through the managed Supabase integration. The authoritative migration history is the remote Supabase migration ledger, recorded in `supabase/REMOTE-DATABASE.md`.

The 14 previously applied versions are documented in `supabase/REMOTE-DATABASE.md`; the retry-state migration filename is aligned with the actual remote version (`20261218014112`). The latest applied migration is `20261219015616` (`add_provider_application_reviewer_note`); it follows the additive index migration (`20261218014848`) and is recorded in the remote ledger. The SQL under `supabase/reference-migrations/` is older prototype material, not an exact mirror of the applied remote baseline. Do not put those drafts into this directory or run `supabase db push`. Authenticate the Supabase CLI against the `yoalmog` account, link project ref `ltvsccliqkflnuavpwvk`, pull/reconcile the live schema and migration history, review the diff, and only then author and apply new local migrations.

## Pending review-photo migration

`20261220000500_review_photos.sql` is a branch-only proposal. It adds an optional `reviews.photo_path` column and the `review-photos` Storage bucket with authenticated upload restricted to participants of completed bookings. The bucket is public-read so profile review photos can render without exposing user access tokens. This migration has **not** been applied to the live Supabase project. Reconcile it against the live schema and migration ledger, review the public-photo privacy implications, and obtain explicit approval before applying it. The native app remains compatible with the pre-migration review schema when no photo is attached.
