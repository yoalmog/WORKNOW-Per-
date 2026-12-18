# WORKNOW Perú — production setup checklist

This checklist separates code already deployed from credentials and account approvals that only the project owner can supply.

## 1. Local development and web

- Node.js 22.13 or newer and npm 10 or newer.
- From the project root on the first setup: `npm install` (the lockfile must be refreshed because the current workspace could not reach npm registry while adding the native Expo packages). Then run `npm test`, `npm run typecheck`, `npm run web`. After the lockfile has been refreshed and committed, use `npm ci` for reproducible installs.
- The archive intentionally excludes `node_modules`; never copy Windows `node_modules` into a Linux/macOS build or vice versa.
- `.env` contains only the public Supabase URL and publishable key. Do not add service-role keys, Mercado Pago secrets or private tokens.

## 2. EAS and remote push

1. Sign in to Expo with the account that owns WORKNOW: `npx eas-cli login`.
2. Initialize/link the project: `npx eas-cli init`; copy the real EAS project UUID to `EXPO_PUBLIC_EAS_PROJECT_ID` in `.env`.
3. Configure Android FCM v1 credentials and iOS APNs credentials in EAS project credentials.
4. Build a development client: `npx eas-cli build --profile development --platform android` (and iOS from macOS/EAS).
5. Install the development build on a physical device, allow notifications and send a real chat message between two test accounts.
6. Android remote push is not supported in Expo Go for SDK 58; use a development or production build.

## 3. Maps and location

- Android/iOS: the native location picker uses MapLibre + the public OpenFreeMap style and does not require Google Maps keys or Google Cloud Billing. Review `docs/MAP_MIGRATION_OPENFREEMAP.md` for the public-service availability caveat.
- Rebuild native binaries after changing OpenFreeMap map availabilitys. Browser geolocation requires HTTPS or localhost and user permission.
- Exact job address/coordinates remain in private tables; do not expose them in public job cards or push notifications.

## 4. Mercado Pago marketplace (server-side only)

Create an approved Marketplace Split Payments 1:1 application in Mercado Pago Peru and confirm eligibility for WORKNOW's business model. Register the exact OAuth redirect URL:
`https://ltvsccliqkflnuavpwvk.supabase.co/functions/v1/mercadopago-oauth`

Set these secrets in the Supabase project (never in `.env`):

- `MP_CLIENT_ID`
- `MP_CLIENT_SECRET`
- `MP_WEBHOOK_SECRET`
- `MP_REDIRECT_URI` (exact URL above)
- `WORKNOW_PLATFORM_FEE_PERCENT` (approved business rate, numeric percentage)
- `WORKNOW_OAUTH_RETURN_URL` (for example `worknow://payment-connected` or a verified HTTPS page)
- `WORKNOW_RETURN_URL` (verified HTTPS checkout return page)

The backend creates `marketplace: MP-MKT-<MP_CLIENT_ID>` and `marketplace_fee` on each Checkout Pro preference. Connect a test seller through OAuth, create a test booking, complete it, create the preference, pay with test accounts, and confirm the signed webhook updates the payment ledger. Test rejected, pending and duplicate webhook deliveries too.

Mercado Pago Peru's Split 1:1 has payment-source limitations (MP account balance) and refund/settlement constraints. Confirm them with Mercado Pago. Do not enable live checkout until the account is approved and all sandbox checks pass.

## 5. Admin and dispute workflow

- Create two customer/provider test accounts and one trusted admin using the existing server-managed role workflow.
- Open a booking, send chat messages both directions, submit a dispute from both parties, and change the dispute state as admin.
- Verify one customer cannot read another customer's booking, exact address, private provider location, chat or dispute.

## 6. Release gates

- [ ] `npm install` completes on a network-connected target OS and refreshes `package-lock.json`; then verify `npm ci` succeeds from the refreshed lockfile.
- [ ] `npm test` passes.
- [ ] `npm run typecheck` passes.
- [ ] `npx expo-doctor` reports no blocking compatibility issues.
- [ ] `npx expo export --platform web` succeeds.
- [ ] Android EAS development build installs and GPS/maps work on a physical device.
- [ ] iOS EAS development build installs and GPS/maps work on a physical device.
- [ ] Push works on physical Android and iOS devices.
- [ ] Two-account chat and dispute RLS tests pass.
- [ ] Mercado Pago sandbox payment and signed webhook pass.
- [ ] Refund, chargeback and settlement handling are validated before live payments.
