# WORKNOW Perú — Implementation status v0.8.3

## Delivered

- Booking chat from v0.7.0 retained, with authenticated push notification dispatch for new messages.
- Browser GPS capture and native location/map picker for Android/iOS.
- Customer job coordinates submitted via the existing `create_job` RPC; exact coordinates remain in private location storage.
- Verified providers can update private GPS location through the existing RLS-controlled `provider_private_locations` table.
- Expo push token registration with user-owned token rows; server function verifies booking participant and exact message ownership; delivery is idempotent and failed pushes can be retried.
- Web-specific notification adapter prevents browser builds from loading the native Expo Notifications module; native builds keep the Expo push implementation.
- Expo config now includes native plugins only when their packages are installed. This allows web export in a workspace that lacks native modules while retaining native plugin configuration after dependency installation.
- Booking dispute UI for customers/providers, plus admin dashboard review and status transitions.
- Mercado Pago Split 1:1 server-side OAuth, seller token storage, checkout preference creation, marketplace identifier + fee, duplicate-checkout protection and signed webhook reconciliation for approved, rejected, pending, refunded and chargeback states.
- Five additive database migrations deployed without changing the original nine migration versions. The remote ledger contains 14 migrations total.
- Two supporting foreign-key indexes were added after the live performance scan identified missing indexes on `notification_delivery_events.recipient_id` and `provider_oauth_states.provider_id`.
- Four Edge Functions deployed and ACTIVE: `notify-booking-participant`, `mercadopago-oauth`, `create-marketplace-checkout`, `mercadopago-webhook`.

## Database changes and safety

- `notification_devices`: user-owned Expo tokens, RLS enabled.
- `notification_delivery_events`: service-role-only idempotency records with `sending` / `sent` / `failed` states, attempt counter and bounded error text.
- `provider_payment_accounts`: service-role-only seller OAuth tokens.
- `provider_oauth_states`: service-role-only, expiring OAuth state records.
- Added admin-only UPDATE policy on `disputes`.
- Remote SQL verification confirmed no `anon` or `authenticated` SELECT privileges on the three service-only tables.
- No existing records or original tables were deleted.

## Verification completed in this workspace

- `npm test`: 33 tests passed.
- `node node_modules/typescript/bin/tsc --noEmit`: passed with strict TypeScript settings.
- `node -c app.config.js`: passed.
- `node node_modules/expo/bin/cli export --platform web`: passed; Metro bundled 263 modules and exported `dist` successfully.
- Supabase migration history: original nine migrations plus five additive migrations (14 total).
- All four maintained Edge Functions are ACTIVE (version 2).
- Supabase Security/Performance/Health checks completed. One security warning remains: Auth leaked-password protection is disabled. Three RLS-enabled service-only tables intentionally have no client policies and no `anon`/`authenticated` grants (default deny). Unused-index notices remain informational until the app has production traffic.

## Not yet verified / external release gates

- The current `package-lock.json` does not yet contain install records for `expo-location`, `expo-notifications` and `@maplibre/maplibre-react-native`. npm registry DNS was unavailable in this workspace, so the lockfile could not be regenerated here. On a network-connected Windows machine run `npm install` first; this installs the pinned packages and refreshes the lockfile. Then run `npm ci`, `npx expo install --check`, `npx expo-doctor`, and native builds.
- Expo Web export is verified with the browser-safe notification adapter. Android/iOS native builds are not yet verified because the native packages are not installed in this workspace.
- Native map picker migrated to MapLibre + OpenFreeMap; Google Maps API key/Billing is not required. A native binary rebuild is still required.
- Remote push requires a real EAS project ID and FCM/APNs credentials; remote push is not supported in Android Expo Go.
- Payment Edge Functions require Mercado Pago Marketplace application credentials, exact redirect URL, webhook secret, fee configuration and a test seller account.
- No real two-account, device, payment, refund or settlement E2E tests have been performed.
- Production digital payments must remain disabled until the Peru Split 1:1 funding-source limitation, merchant onboarding, refunds and settlement are accepted.

## Existing production safety

- Supabase project: `ltvsccliqkflnuavpwvk`, region `sa-east-1`.
- Original nine migrations retained.
- All existing RLS policies retained; new policies are additive.
- Service-role credentials are not present in client `.env`.
