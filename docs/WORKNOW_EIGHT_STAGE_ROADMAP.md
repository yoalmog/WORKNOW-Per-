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
- Confirm the current main commit, Android CI result, app navigation, Supabase access patterns and existing schema.
- Record gaps and privacy constraints before changing behavior.
- Exit criteria: baseline documented; feature branch created; no production schema changes.

## Stage 1 — Provider discovery: search, filters and map
- Improve search across provider name, headline, bio and professional category.
- Add useful filters and sort options with clear empty/loading/error states.
- Replace the current decorative Cusco map with provider-aware map results only after a privacy-safe location contract is implemented.
- Reuse MapLibre already installed in the Android app.
- Public map markers must use coarse/rounded service-area coordinates, never rows from `provider_private_locations`.
- Exit criteria: search/filter behavior verified against Supabase; map markers correspond to actual eligible providers; list/map selection stays synchronized; no private location data is exposed.

## Stage 2 — Customer/provider chat
- Define conversations, participants, messages, read state and attachment storage using RLS.
- Add native conversation list and chat UI; support pagination and safe image attachments.
- Exit criteria: only conversation participants can read/write; delivery/read states verified.

## Stage 3 — Verified ratings and reviews
- Allow reviews only for completed, eligible jobs and enforce one review per job/customer.
- Add provider review summaries and report/moderation path.
- Exit criteria: spoofed, duplicate and unrelated reviews are rejected by the database.

## Stage 4 — Booking and job coordination
- Add availability, booking requests, acceptance/decline, schedule changes and lifecycle transitions.
- Keep the existing job lifecycle authoritative on the server.
- Exit criteria: invalid transitions and conflicting bookings are rejected; customer/provider views stay consistent.

## Stage 5 — Push notifications
- Add device-token registration, secure token lifecycle and event-driven delivery.
- Cover messages, booking changes, job status and reminders; use idempotent delivery.
- Exit criteria: permission-denied and token-rotation cases handled; no duplicate event notifications.

## Stage 6 — Premium visual system
- Unify typography, spacing, surfaces, navigation, loading/empty/error states and light/dark themes.
- Polish home, search, profiles, jobs, chat, booking and settings without changing business rules.
- Exit criteria: all primary screens reviewed in light/dark mode and accessibility basics checked.

## Stage 7 — Admin and trust operations
- Build role-protected moderation workflows for provider verification, reports, disputes and content.
- Enforce admin access in Supabase RLS/server functions, not only in UI.
- Exit criteria: non-admin users cannot invoke admin operations through direct API calls.

## Stage 8 — Payments and subscriptions
- Audit the existing Supabase payment schema/functions before connecting the Android UI.
- Integrate the existing payment provider/webhook flow; never trust client-side payment status.
- Add provider plans/fees only after legal, refund, reconciliation and failure paths are defined.
- Exit criteria: server-verified payment state, idempotent webhooks, reconciliation and tested failure/refund paths.

## Delivery protocol
1. Implement one stage at a time on this branch (or a child feature branch if isolation is needed).
2. Add/update Supabase migrations only when required; include RLS and rollback notes.
3. Run Android CI and inspect the actual workflow result.
4. Open/update a draft PR with changed files, risks, tests and manual test steps.
5. Stop for user review. No merge to `main` without explicit approval.
