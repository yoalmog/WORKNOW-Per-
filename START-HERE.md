# WORKNOW Perú — Start here (v0.8.3)

## Open and run

1. Extract the ZIP.
2. Open the `worknow-peru` folder in VS Code or Antigravity.
3. Use Node.js 22.13+ and npm 10+.
4. The private `.env` file is intentionally not included. Copy `.env.example` to `.env` and fill in your own public Supabase URL and publishable key.
5. In PowerShell, run:

```powershell
npm install
npm test
npm run typecheck
npm run web
```

Build the static web output with `npm run build:web`, then publish the generated `dist/` folder to a dedicated static-hosting project. See `docs/RELEASE_VALIDATION_0.8.3.md` for the latest checks and remaining release gates.

The native packages `expo-location`, `expo-notifications`, and `@maplibre/maplibre-react-native` must be installed on a network-connected machine. Run `npm install` first so it reconciles and updates `package-lock.json`. After saving the updated lockfile, use `npm ci` for reproducible installs. Do not claim native builds are ready until `npm ls --depth=0`, `npx expo install --check`, and `npx expo-doctor` pass.

## Native device builds

```powershell
npx expo install --check
npx expo-doctor
npx expo run:android
```

For iOS, use macOS/Xcode or Expo EAS Build. Configure the EAS project ID, FCM/APNs credentials and signing before native release. The map picker uses MapLibre + OpenFreeMap and does not require Google Maps keys or Google Cloud Billing. See `docs/LOCAL_SETUP_WINDOWS.md` and `docs/PRODUCTION_SETUP_CHECKLIST.md`.

## Supabase project

- Organization: `CHAMBA Perú`
- Project: `WORKNOW Perú`
- Region: `sa-east-1`
- Project ref: `ltvsccliqkflnuavpwvk`
- URL: `https://ltvsccliqkflnuavpwvk.supabase.co`

## Features

- Supabase Auth and live marketplace workflow.
- Booking chat with Realtime.
- Browser GPS capture and native GPS/map picker.
- Private provider location updates.
- Expo push token registration and authenticated chat push delivery.
- Booking dispute reporting and admin resolution.
- Mercado Pago Split 1:1 OAuth, Checkout Pro preference and signed webhook functions (server-side; configuration and sandbox validation required).

## Database and deployment safety

The remote migration ledger contains 14 versions. Do not move files from `supabase/reference-migrations/` into `supabase/migrations/` or run `supabase db push` until the baseline is reconciled.

Never put a service-role key or Mercado Pago secrets in `.env` or the mobile app. The v0.8.3 OAuth/Webhook hardening is deployed to Supabase (both functions ACTIVE, version 3); Mercado Pago sandbox end-to-end verification remains outstanding.
