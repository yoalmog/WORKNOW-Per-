# WORKNOW Perú — implementation audit

Audit date: 2026-12-20
Target client: `native-android/` (Kotlin + Jetpack Compose)
Backend: Supabase

## Repository shape
- The repository contains a separate Expo/web client and a dedicated `native-android/` Kotlin app.
- This roadmap targets the dedicated Kotlin app. Do not port screens by switching the app to React Native or Expo.
- Android CI builds `native-android/app` with `:app:assembleDebug`.

## Current native app baseline
- Authentication: Supabase session restoration and Google OAuth PKCE callback handling are present.
- Main flows: welcome/sign-in, home, job creation, provider application, provider search, categories, own jobs, provider profile, settings and notifications.
- Provider search: verified + accepting-jobs filter, text matching, rating/jobs/reviews sort, and map/list presentation toggle.
- Map: MapLibre/OpenFreeMap is present, but the map is currently centered on Cusco and does not render provider result markers. It is a city reference map, not a real provider map.
- Provider profiles: profile editing and portfolio management were added in the previous release.
- Notifications: native notifications screen exists; verify whether it is backed by delivered user-specific events before expanding push UX.

## Backend capabilities found
- `provider_profiles`, `provider_skills`, `provider_private_locations`, `categories`, `jobs`, `bookings`, `messages`, `reviews`, `payments`, `disputes`, and `cancellations` exist in the core reference migration.
- Booking-participant RLS protects booking reads.
- Message RLS restricts reads to booking participants/admin and inserts to the authenticated booking participant as sender.
- Review insert policy requires a completed booking and that the reviewer is one of its participants; unique(booking_id, reviewer_id) prevents duplicate reviews for that booking.
- Provider exact coordinates are in `provider_private_locations`. RLS permits the provider themselves and customers with certain active bookings; it does not permit public marketplace map reads. Never query this table to populate public search markers.
- Payment Edge Functions, webhook reconciliation and related migrations exist. Project documentation says live digital payments must remain disabled until Mercado Pago onboarding, secrets, test sellers, funding methods, refunds and reconciliation are validated.
- An admin dashboard and chat/booking functionality exist in the web client, but the native app does not yet expose equivalent complete workflows.

## Stage 1 — search and map findings
- Category-aware provider search is now added in this branch in addition to profile text matching.
- Search still needs manual Supabase verification for Spanish/English/Hebrew category terms and verified/unverified accounts.
- The current map is not connected to provider results. A real public provider map requires a separate, opt-in, coarse public service-area location contract. Existing exact-location RLS is intentionally private.
- Do not derive public provider map markers from customer job coordinates or exact private provider coordinates.
- The current UI already has map/list and sorting controls; keep them and synchronize them with real provider data only after the privacy-safe contract exists.

## Delivery and release gates
- Keep all work in the feature branch until the user explicitly approves a merge.
- Every database feature needs RLS and server-side constraints; UI-only authorization is insufficient.
- Do not enable real payment collection or claim live OAuth/push delivery without real provider credentials and end-to-end verification.
- Run Android CI for the exact head SHA after each meaningful code change.
- Manual verification is required for Supabase policies, Google OAuth, map permission/opt-in and device behavior.
