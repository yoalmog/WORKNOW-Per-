# WORKNOW Perú v0.8.3 — Release validation

Validation date: 2026-12-18

## Changes in this patch

- Mercado Pago OAuth callback now atomically consumes an unexpired state before exchanging the authorization code, preventing replay and concurrent reuse. If the exchange fails, the provider must restart the connection flow.
- Mercado Pago webhook now reads the current payment state and ignores stale events that would downgrade `approved`, `refunded`, or `charged_back` payments.
- Added regression tests for both protections.

Both hardened functions were deployed to the WORKNOW Supabase project and re-read from the live project to verify the deployed source. `mercadopago-oauth` and `mercadopago-webhook` are both `ACTIVE`, version 3. No database migration was applied.

## Local verification

| Check | Result | Notes |
|---|---|---|
| Automated tests | PASS | 35 tests, 0 failures |
| TypeScript | PASS | `npm run typecheck` |
| Expo config syntax | PASS | `node -c app.config.js` |
| Expo web export | PASS | Metro bundled 263 modules; web bundle ~998 KB |
| Static web smoke test | PASS | Local static server returned HTTP 200 for index and JS bundle |
| ZIP integrity | PASS | Final archive passed `unzip -t` |
| Native dependency check | BLOCKED | `expo-location`, `expo-notifications`, and `react-native-maps` are declared but absent from node_modules and package-lock records |
| npm registry | BLOCKED | Earlier DNS lookup for `registry.npmjs.org` returned `EAI_AGAIN` |
| Android/iOS build | NOT RUN | Native packages, EAS project ID and native credentials are not ready |

## Live services and release gates

- Supabase project was previously verified `ACTIVE_HEALTHY`, with 14 remote migrations and four active Edge Functions. No database migration was applied in this patch.
- The two hardened Edge Functions are now deployed (`ACTIVE`, version 3). A full Mercado Pago sandbox flow is still required to verify the OAuth provider callback and payment event lifecycle end to end.
- Auth leaked-password protection remains disabled and requires an owner-level Dashboard setting change.
- Native packages must be installed and lockfile regenerated on a machine with npm registry access.
- Configure EAS project UUID, restricted Google Maps keys, FCM/APNs and signing credentials before device builds.
- Mercado Pago requires credentials, seller onboarding and sandbox end-to-end tests before production use. No real payments were created or charged.
- Public hosting deployment remains outstanding. Do not overwrite the unrelated existing Cloudflare Pages project `you-and-line`.

## Safety

- No production payment was created or charged.
- No user/job records or database schema were changed.
- No RLS policy was weakened.
- No service-role or Mercado Pago secret was added to the client environment.

**Release status:** The web application can be built and locally smoke-tested. The app is not production-ready for native apps, push, or digital payments until the external release gates and remote function deployment are completed.
