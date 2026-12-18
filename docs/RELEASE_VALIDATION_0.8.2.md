# WORKNOW Perú v0.8.2 — Release validation

Validation date: 2026-12-18

## Local verification

| Check | Result | Notes |
|---|---|---|
| Automated tests | PASS | 33 tests, 0 failures |
| TypeScript | PASS | `node node_modules/typescript/bin/tsc --noEmit` |
| Expo config syntax | PASS | `node -c app.config.js` |
| Expo web export | PASS | `node node_modules/expo/bin/cli export --platform web` |
| Static web smoke test | PASS | `dist/index.html` and referenced JS bundle returned HTTP 200 from a local static server |
| Archive integrity | PASS | ZIP tested with `unzip -t` |
| Native dependency check | BLOCKED | `expo-location`, `expo-notifications`, and `react-native-maps` are declared but not installed and have no lockfile package records |
| npm registry | BLOCKED | DNS lookup for `registry.npmjs.org` returned `EAI_AGAIN` in the build workspace |
| Android/iOS build | NOT RUN | Native modules are unavailable; EAS project ID and native credentials are not configured |

## Live Supabase verification

- Project `WORKNOW Perú` (`ltvsccliqkflnuavpwvk`) is `ACTIVE_HEALTHY` in `sa-east-1`.
- Remote migration ledger contains 14 versions: the original nine plus five additive migrations.
- Four deployed Edge Functions are `ACTIVE`, version 2.
- Edge request log query for HTTP 4xx/5xx returned no rows in the inspected window.
- Security advisor: one warning remains — Auth leaked-password protection is disabled.
- Three informational RLS/no-policy findings concern service-only tables: `notification_delivery_events`, `provider_oauth_states`, and `provider_payment_accounts`. These tables intentionally have no client policies and no `anon`/`authenticated` grants (default deny).
- Performance advisor reports unused indexes while the project is new and has little production traffic. Do not drop indexes based only on this early signal.

## External release gates

1. On a network-connected development machine, run `npm install` to install the three native packages and refresh `package-lock.json`; then run `npm ci`, `npx expo install --check`, and `npx expo-doctor`.
2. Configure a real EAS project UUID and Android/iOS signing credentials. Configure FCM/APNs before testing remote push.
3. Configure restricted Google Maps keys before native map builds.
4. Enable leaked-password protection in Supabase Auth settings.
5. Configure Mercado Pago Marketplace credentials and seller onboarding in Supabase Edge Function secrets; run sandbox tests for connect, checkout, webhook, refund and settlement before enabling real payments.
6. Deploy the built `dist/` folder to a dedicated public hosting project after confirming the intended domain and deployment target. The Cloudflare account inspection found a separate existing Pages project (`you-and-line`); it was not modified, and no WORKNOW Pages project was created in this validation run.
7. Run two-account customer/provider end-to-end tests on actual devices before production release.

## Safety

- No production payment was created or charged.
- No user or job records were deleted or modified as part of this validation.
- No RLS policy was weakened to silence advisor findings.
- No service-role or Mercado Pago secret was added to the client environment.

**Release status:** Web bundle is built and locally smoke-tested. The project is not yet production-ready for native apps, push, or digital payments until the external release gates above are completed.
