# WORKNOW Perú — Remote Supabase environment

The dedicated Supabase project has been created in **CHAMBA Perú** and its initial schema, security policies, server RPCs, private storage and queue-expiry schedule have been applied and verified.

| Setting | Value |
|---|---|
| Organization | CHAMBA Perú |
| Organization ID | `antsszzndzhaywlmsdnd` |
| Project | WORKNOW Perú |
| Project reference | `ltvsccliqkflnuavpwvk` |
| Region | `sa-east-1` (São Paulo) |
| Project URL | `https://ltvsccliqkflnuavpwvk.supabase.co` |
| Currency / country | PEN / PE |
| Status at last verification | `ACTIVE_HEALTHY` |

Dashboard: https://supabase.com/dashboard/project/ltvsccliqkflnuavpwvk

## Applied remote migrations

The following versions were confirmed in the remote project migration history including the 17 December Realtime publication update:

1. `20261217185158` — `worknow_foundation`
2. `20261217185252` — `worknow_security_and_workflows`
3. `20261217185309` — `worknow_private_storage`
4. `20261217185336` — `worknow_policy_performance_tuning`
5. `20261217185357` — `worknow_provider_onboarding_and_admin`
6. `20261217185439` — `worknow_foreign_key_indexes`
7. `20261217185533` — `worknow_queue_expiry_cron`
8. `20261217185740` — `worknow_provider_service_area_hardening`
9. `20261217194836` — `worknow_realtime_payment_updates` (Realtime publication includes `payments`)
10. `20261218012955` — `worknow_v080_notifications_disputes_marketplace_payments`
11. `20261218013007` — `worknow_push_delivery_idempotency`
12. `20261218014112` — `worknow_notification_delivery_retry_state`
13. `20261218014317` — `worknow_payment_chargeback_status`
14. `20261218014848` — `worknow_foreign_key_supporting_indexes`
15. `20261219015616` — `add_provider_application_reviewer_note`

These versions were confirmed with the Supabase migration-history tool after applying them.

## Verified remote contents

- 20 public application tables; all 20 have RLS enabled.
- 8 seeded categories.
- 3 private Storage buckets: `worknow-job-media`, `worknow-provider-documents`, `worknow-message-attachments`.
- Server RPCs for job creation/cancellation, candidate claims/approval/rejection/withdrawal/expiry, booking creation, professional job-status transitions, completion, cash-payment reporting/confirmation, professional application review and verification.
- A private provider service-area helper used by job read policies and the priority-claim operation.
- An active `pg_cron` job named `worknow-expire-priority-candidates`, scheduled every minute, which invokes `public.advance_expired_candidates_batch()`.
- The original 20 public application tables remain RLS-enabled. Four new public tables were added for device tokens, delivery idempotency, provider OAuth credentials and OAuth state; all four also have RLS enabled.
- `notification_delivery_events` has `sending` / `sent` / `failed` status, attempts and last-error fields. Client roles have no table privileges; only `service_role` can access it.
- `provider_payment_accounts` and `provider_oauth_states` have no grants to `anon` or `authenticated`; Edge Functions access them using `service_role`. These service-only tables intentionally have no client RLS policies (default deny).
- Supporting indexes exist for `notification_delivery_events.recipient_id` and `provider_oauth_states.provider_id`, addressing the two foreign-key index findings from the performance advisor.
- Four Edge Functions are active: `notify-booking-participant` (v2), `mercadopago-oauth` (v2), `create-marketplace-checkout` (v2), and `mercadopago-webhook` (v2).
- Latest Supabase Security/Performance/Health check: leaked-password protection remains disabled and requires an owner-level Auth setting change. Three RLS-enabled service-only tables intentionally have no policies; client grants are revoked, so access remains denied to anon/authenticated roles. The original baseline counts were 20 public tables, 20 RLS-enabled tables, 8 categories, 3 private buckets and 1 active expiry job. The live Supabase migration ledger was rechecked on 19 December 2026 and contains 15 versions (9 original + 6 additive). The four remaining Native Android roadmap migrations proposed in PR #14 are not applied. The unused document-review RPC draft was removed because the native client has no secure private document viewer.

## Migration synchronization — read before changing SQL

`supabase/reference-migrations/` contains earlier prototype SQL drafts from the UI starter archive. These are **not** the exact files recorded in the live project's migration history and must not be moved into `supabase/migrations/` or pushed to the remote project as-is.

Before the next schema change:

1. Authenticate the Supabase CLI against the same account and link to project ref `ltvsccliqkflnuavpwvk`.
2. Pull/reconcile the live schema and migration history using the current Supabase CLI workflow.
3. Review the diff and preserve all 15 already-applied remote versions, including `20261219015616`.
4. Create new local migrations only after the baseline is reconciled.
5. Never run `supabase db push` while local and remote histories disagree.

## Public client values

The included `.env` and `.env.example` contain the project URL and the Supabase **publishable** key only. They do not contain a service-role key. Publishable keys are designed for client-side use in combination with correctly configured RLS. Never place a Supabase secret/service-role key or payment gateway credentials in this app.

## Account/project billing note

The new project's creation quote was reported as $0/month at creation time. This does not guarantee that every future feature, compute tier, usage level or third-party service will remain free.


## Live application integration (v0.8.1)

The authenticated React Native screens now query this dedicated project. Customer job creation and key queue/job/payment state changes call server RPCs. The app subscribes to Realtime changes for `jobs`, `job_candidates`, `bookings` and `payments`, with a periodic refresh fallback. Provider role grants and verification remain admin-controlled; client-side role selection cannot elevate access.

The local `supabase/reference-migrations/` directory still contains historical prototype drafts and is not a mirror of the remote migrations. The four remaining Native Android migration drafts in PR #14 remain pending review and have not been applied. The document-review RPC draft was removed; document decisions remain read-only until a secure private viewer and audited review flow exist. Before applying them, reconcile using the Supabase CLI and record the exact SQL locally.
