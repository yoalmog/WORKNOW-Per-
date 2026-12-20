# WORKNOW Perú — Eight-Stage Product Roadmap

Base: `main` at `9b3a66fd5afbddae766026f9f192f56da2694de0`
Implementation branch: `feature/worknow-eight-stage-roadmap`

## Guardrails
- Keep the Android client fully native: Kotlin, Jetpack Compose, Navigation Compose.
- Keep Supabase Auth, PostgREST, Storage, RLS and existing database workflows.
- Preserve existing behavior; make additive, reviewable changes.
- Never expose service-role credentials or exact private addresses/coordinates in public provider search.
- Do not merge this branch into `main` without explicit user approval.
- Each stage must have a successful Android CI build and a documented manual verification checklist before it is considered complete.

## Stage 0 — Baseline and architecture audit
- [x] Confirm current main commit, Android CI result, app navigation, Supabase access patterns and existing schema.
- [x] Record gaps and privacy constraints before changing behavior.
- Exit criteria: baseline documented; feature branch created; no production schema changes.

## Stage 1 — Provider discovery: search, filters and map
- [x] Improve search across provider name, headline, bio and professional category (Spanish, English, Hebrew; accent-insensitive category matching).
- [x] Add sort options and clear empty/loading/error states already present in the native search screen.
- [x] Add an additive Supabase migration defining a separate opt-in public service-area table, owner-only writes, authenticated reads limited to verified providers accepting jobs, RLS, and server-side coordinate rounding to two decimal places.
- [x] Add native provider opt-in controls in Settings, save opt-in coarse coordinates, and render service-area markers only for providers in the active search results; marker taps and list cards open the same provider profile.
- [ ] Apply migration to the target Supabase project and verify public/owner access with real accounts.
- Public map markers must use only `provider_public_service_areas`, never `provider_private_locations`.
- Exit criteria: migration applied; opt-in UI works; map markers correspond to eligible providers; list/map selection stays synchronized; no private location data is exposed.

## Stage 2 — Customer/provider chat
- [x] Add native conversation list and booking chat read/send flow using existing participant RLS.
- [ ] Verify participant-only access against Supabase and add pagination/read state/attachments only after storage policies are verified.
- Exit criteria: only conversation participants can read/write; delivery/read states verified.

## Stage 3 — Verified ratings and reviews
- [x] Add native provider review history and customer submission from completed customer/provider bookings.
- [x] Review submission sends booking/reviewer/reviewed-user identity to the existing reviews table; Supabase RLS verifies the completed booking and participant relationship, and the unique constraint prevents duplicates.
- [x] Add a database trigger and backfill to keep provider profile rating/review-count aggregates synchronized with review inserts, updates and deletes.
- [ ] Verify successful and rejected submissions against the hosted Supabase project with real customer/provider accounts.
- Exit criteria: spoofed, duplicate and unrelated reviews are rejected by the database.

## Stage 4 — Booking and job coordination
- [x] Add a native provider view of confirmed bookings using participant-scoped booking reads and the existing job records.
- [x] Add provider progress actions through the existing `advance_job_status` RPC: confirmed → en route → arrived → in progress → awaiting customer approval.
- [x] Add customer completion confirmation through `confirm_job_completion` and cancellation with a required reason through `cancel_job`.
- [x] Add native customer approval/rejection of the active priority candidate through the existing `approve_job_candidate` and `reject_job_candidate` RPCs, with the 120-second server approval window shown in the UI.
- [x] Add a provider-facing native job feed sourced through existing RLS and queue entry through `claim_job_priority`; customer approval/rejection uses the existing queue RPCs.
- [ ] Add schedule-change UI only if a server-authorized reschedule RPC is introduced. The current schema exposes `scheduled_for` at job creation but defines no reschedule RPC; do not implement direct client-side schedule writes.
- Keep the existing job lifecycle authoritative on the server; the app does not update job or booking status directly.
- Exit criteria: invalid transitions and conflicting bookings are rejected; customer/provider views stay consistent; verify each RPC against hosted Supabase with real customer/provider accounts.

## Stage 5 — Push notifications
- [x] Audit the existing Supabase notification schema, RLS, idempotency/retry state and booking-message Edge Function.
- [x] Confirm the existing sender is Expo-token-only and the native Kotlin app has no Expo Notifications or Firebase Messaging integration; document the exact native integration contract and prerequisites in `docs/NATIVE_ANDROID_PUSH_SETUP.md`.
- [ ] Add native FCM registration, Android 13+ permission handling, token rotation/revocation and notification channels after the Firebase project and app configuration are supplied.
- [ ] Add a server-side FCM HTTP v1 sender and a token schema that distinguishes FCM tokens from Expo tokens; keep service-account credentials in Supabase Edge Function secrets only.
- [ ] Verify real-device delivery, permission-denied behavior, token rotation, logout revocation and duplicate-event idempotency.
- Exit criteria: authenticated native token lifecycle, server-authorized event delivery, invalid-token cleanup and successful two-account physical-device E2E test. Do not mark complete before these checks.

## Stage 6 — Premium visual system
- [x] Establish a centralized premium typography scale for display, headline, title, body and label styles.
- [x] Apply shared spacing, card-radius and surface tokens to the native home screen; improve hero height and breathing room without changing its actions or data.
- [x] Apply shared spacing, card-radius and surface tokens across provider search, provider profiles, jobs, chat, notifications, settings and service-area preferences; preserve existing actions and data flows.
- [ ] Finish a full visual pass for booking/detail states and any remaining secondary screens.
- [x] Confirm light/dark palettes are wired through Material 3 and the user's explicit theme choice is persisted across app restarts.
- [x] Remove prefilled Cusco coordinates from the public service-area form; load failures are surfaced and latitude/longitude ranges are validated before saving.
- [ ] Complete navigation, loading/empty/error, touch-target and accessibility review across all primary screens.
- Exit criteria: all primary screens reviewed in light/dark mode, consistent components and accessibility basics checked. Stage remains in progress.

## Stage 7 — Admin and trust operations
- [x] Add a native Compose admin dashboard entry in Settings and dedicated moderation screen.
- [x] Gate every native admin data read and moderation action with a fresh `user_roles.role = admin` check; rely on Supabase RLS and existing server RPC authorization as the final boundary.
- [x] Align the native application queue with the hosted schema (`id`, `provider_id`, `headline`, `bio`, `status`, `created_at`; pending applications use `status=pending`).
- [x] Reuse the hosted admin-guarded `review_provider_application` and typed `set_provider_approval_state(uuid, provider_approval_state)` RPCs for application review and provider verification. A branch-only wrapper draft exists for the application RPC; it is not deployed.
- [x] Add native disputes/report queue and status actions mapped to the hosted CHECK values (`investigating`, `resolved`, `rejected`); the dedicated audited RPC remains a branch-only migration draft.
- [ ] Reconcile and review `20261220000300_native_admin_moderation_rpcs.sql` against the hosted RPC definitions before considering any application; the hosted application-review routine already exists.
- [ ] Verify admin and non-admin behavior against the hosted Supabase project with real accounts, including direct REST/RPC denial for non-admin users.
- [ ] Apply the reconciled dispute RPC only after review; add secure document review, user suspension and category/commission controls only with explicit server-side authorization contracts. Document review remains read-only until a secure private viewer exists.
- Exit criteria: non-admin users cannot invoke admin operations through direct API calls; every moderation action is audited and verified end-to-end.

## Stage 8 — Payments and subscriptions
- [ ] Audit the existing Supabase payment schema/functions before connecting the Android UI.
- [ ] Design a native payment-status/checkout UX using the existing server-only checkout and webhook flow; do not write payment rows or trust client-side payment status. Keep checkout disabled until Mercado Pago onboarding, funding-method coverage, secrets and sandbox E2E are confirmed.
- [ ] Do not implement subscriptions yet: no subscription schema or billing lifecycle was found. Define plans, fees, legal terms, refund/chargeback, reconciliation and payout operations first.
- Exit criteria: server-verified payment state, idempotent webhooks, reconciliation and tested failure/refund paths.

## Delivery protocol
1. Implement one stage at a time on this branch (or a child feature branch if isolation is needed).
2. Add/update Supabase migrations only when required; include RLS and rollback notes.
3. Run Android CI and inspect the actual workflow result.
4. Open/update a draft PR with changed files, risks, tests and manual test steps.
5. Stop for user review. No merge to `main` without explicit approval.

## Stage 5 delivery note
The native push audit is recorded in `docs/NATIVE_ANDROID_PUSH_SETUP.md`. The existing Edge Function sends only Expo push tokens, while the Native Android app has no Expo Notifications module or Firebase Messaging integration. Do not write FCM tokens into the existing `expo_push_token` column. Native push implementation is blocked on a Firebase project / Android app registration and a secure `google-services.json` setup path; the FCM sender and compatible server token schema must also be added. No real device delivery is claimed.

## Current delivery note
Migration `20261220000100_provider_public_service_areas.sql` and native opt-in/map-marker code are committed on the feature branch. The migration has not been applied to the hosted Supabase project. Reads are authenticated-only; public visibility is restricted to verified providers accepting jobs. Coordinates are rounded server-side to two decimal places. Stage 6 shared design tokens are now applied to home, provider search, profiles, jobs, chat, notifications, settings and service-area preferences. The explicit light/dark theme preference is persisted. Public service-area inputs no longer default to Cusco coordinates, and numeric geographic bounds are validated before save. Final accessibility/navigation review remains pending. Android CI passed for the Stage 6 head `01cb60dcd8b866b822a183cefdb991d26a31edb9`; Stage 7 native admin work is now committed and requires a fresh build. Stage 7 hosted Supabase/admin-vs-customer verification remains pending.

## Stage 7 delivery note
The native admin screen is a moderation starter, not a full operations console. The application queue now uses the hosted schema (`id`, `provider_id`, `headline`, `bio`, `status`, `created_at`) and `status=pending`. The hosted project already has admin-guarded `private.review_provider_application(uuid, boolean)` and typed `public.set_provider_approval_state(uuid, provider_approval_state)` routines. The branch-only application wrapper and dispute workflow SQL remain unapplied drafts; do not assume they are live. The screen does not grant roles, read private profile phone numbers, preview identity documents, or process payments. Admin/non-admin E2E verification is still required.

### Stage 7 schema/RPC correction
An earlier roadmap note incorrectly described the application queue schema from the separate web client. It has been corrected to match the hosted native schema. The document-review RPC draft was removed because there is no secure private document viewer yet. The remaining four roadmap migrations are branch-only and have not been applied.

## Stage 8 audit note
The live project has Mercado Pago OAuth, checkout and webhook Edge Functions deployed, and payment rows protected by RLS. A native read-only payment-history screen is now implemented on this branch and linked from Settings; it displays participant-visible payment status and amounts. Checkout, provider OAuth connection, and subscriptions are not implemented in Android. Digital payments remain gated on marketplace onboarding and sandbox E2E. See `docs/NATIVE_ANDROID_PAYMENT_AUDIT.md`.
