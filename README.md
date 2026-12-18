# WORKNOW Perú — v0.8.3

Marketplace for local services in Peru. One Expo / React Native + TypeScript codebase targets Android, iOS and Web. Spanish is the launch language; English and Hebrew are supported.

## Live Supabase project

- Organization: CHAMBA Perú
- Project: WORKNOW Perú
- Ref: `ltvsccliqkflnuavpwvk`
- Region: `sa-east-1` (São Paulo)
- URL: `https://ltvsccliqkflnuavpwvk.supabase.co`
- Currency: PEN

The private `.env` file is intentionally not included in this source ZIP. Create it from `.env.example` and add your own public Supabase URL and publishable key. Never put service-role keys, Mercado Pago credentials or webhook secrets in the client app.

## v0.8.3 feature work

### Chat
- Private chat for participants in confirmed bookings.
- Supabase Realtime message updates.
- Expo push notification dispatch for newly sent booking messages (requires EAS/device credentials).

### GPS and maps
- Web uses browser geolocation; native Android/iOS uses Expo Location and a native map picker.
- Customers can pin the job location. Exact coordinates are submitted through the existing `create_job` RPC and stored with the private job location.
- Verified providers can update their private GPS record; the existing database policies restrict reads to the provider and eligible active-booking customers.
- The native map centers on Cusco until a user chooses a coordinate.
- Native Android/iOS map picker uses MapLibre + OpenFreeMap; no Google Maps API key or Google Cloud Billing is required.

### Push notifications
- Device tokens are saved in `notification_devices`, with RLS restricting each user's tokens.
- `notify-booking-participant` checks the authenticated booking participant and the exact message sender before sending; delivery is idempotent per message.
- Remote push requires an EAS project ID, FCM/APNs credentials and a development/production build. Expo Go is not sufficient for remote push on Android SDK 58.

### Digital payments
- Mercado Pago Split Payments 1:1 server-side integration scaffolding is deployed:
  - verified professional OAuth connection;
  - seller tokens stored in a service-role-only table;
  - checkout preference created with seller OAuth token and marketplace fee;
  - signed webhook verifies the payment with Mercado Pago before marking it approved.
- Digital payment is not production-enabled until the marketplace app is approved/onboarded, seller KYC/OAuth is completed, webhook secrets and fee settings are configured, and sandbox end-to-end tests pass.
- Mercado Pago Peru Split 1:1 has restrictions on payer funding sources and refunds; review `docs/PAYMENTS_PERU.md` before enabling. It does not represent all payment methods in Peru.

### Disputes
- Customers/providers can report an issue against an existing booking.
- Reports are visible to the participants and admins under existing RLS.
- Admins can mark reports investigating, resolved or rejected; an additive RLS policy restricts updates to admins.

## Run on Windows

Requirements: Node.js 22.13+ and npm 10+.

```powershell
# Extract the ZIP, open the worknow-peru folder, then:
npm install
npm test
npm run typecheck
npm run web
```

The static web export is generated in `dist/` after running `npm run build:web`. Upload the contents of that folder to a static host such as Cloudflare Pages or another static hosting provider.

For Expo QR/device preview:

```powershell
npm start
```

Checks and production web export:

```powershell
npm test
npm run typecheck
npx expo install --check
npx expo-doctor
npm run build:web
```

The first `npm install` on a network-connected machine must reconcile `package-lock.json` and install the MapLibre native package. After it succeeds and the updated lockfile is saved, use `npm ci` for subsequent clean installs. Native Android/iOS builds require a native rebuild and device/build credentials.

For native builds, use an EAS development build after adding the real EAS project ID and credentials. Expo remote notifications require a development/production build on Android.

## Required setup before full integration tests

1. Add `EXPO_PUBLIC_EAS_PROJECT_ID` to `.env` using the actual EAS project UUID. Do not invent one.
2. No Google Maps key or Google Cloud Billing setup is required. The native picker uses the public OpenFreeMap style through MapLibre; review `docs/MAP_MIGRATION_OPENFREEMAP.md` for its availability caveat.
3. Set these server-side Supabase Function secrets:
   - `MP_CLIENT_ID`
   - `MP_CLIENT_SECRET`
   - `MP_REDIRECT_URI` (must exactly match the redirect URI configured in Mercado Pago)
   - `MP_WEBHOOK_SECRET`
   - `WORKNOW_PLATFORM_FEE_PERCENT` (business-approved percentage; do not assume the development placeholder)
   - `WORKNOW_RETURN_URL` (HTTPS return URL for successful checkout)
   - `WORKNOW_OAUTH_RETURN_URL` (registered app deep link or HTTPS page after seller OAuth)
   - `EXPO_ACCESS_TOKEN` (recommended when using Expo Push access-token security)
4. Configure FCM v1 / APNs credentials in EAS for the app.
5. In Mercado Pago, create a Marketplace Split 1:1 application, configure the exact OAuth redirect URI and webhook URL, then use test seller accounts and sandbox payment credentials.
6. Validate refunds, reconciliation, failed payments and seller settlement before live charges.

## Supabase migration safety

The original nine production migrations were preserved. Five additive migrations are now recorded in the remote project (14 total). The newest migration adds supporting indexes for two foreign keys identified by the live performance scan. The local SQL files include the five additive migrations; the authoritative list and the original nine remote versions are recorded in `supabase/REMOTE-DATABASE.md`.

The `supabase/reference-migrations/` files are historical prototype drafts and are not a safe remote baseline. Do not run `supabase db push` until the full local migration history has been reconciled with the live project.

## Current verification boundary

- Automated tests (33) and strict TypeScript typecheck pass in the build workspace.
- Edge Functions and database migrations are deployed to the dedicated WORKNOW project.
- Expo Web export is verified. Android/iOS builds still need to run after a network-connected machine runs `npm install` to refresh `package-lock.json` and install the SDK 58 native packages.
- Real two-account chat, real device push, OpenFreeMap availability, Mercado Pago sandbox, webhook, refund and settlement E2E tests remain release gates.

## Maps
See [docs/MAP_MIGRATION_OPENFREEMAP.md](docs/MAP_MIGRATION_OPENFREEMAP.md) for the MapLibre + OpenFreeMap migration and Android rebuild steps.
