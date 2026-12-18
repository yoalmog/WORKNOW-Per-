# WORKNOW Perú — Windows setup

## 1. Prerequisites

- Node.js 22.13+ and npm 10+.
- Visual Studio Code or Antigravity.
- Android Studio / Android SDK only if building locally for Android. iOS native builds require macOS/Xcode or Expo EAS Build.

## 2. Open and run

1. Extract the `WORKNOW-Peru-v0.8.3.zip` archive.
2. Open the `worknow-peru` folder in VS Code or Antigravity.
3. The archive includes a `.env` with the dedicated Supabase URL and public publishable key. Do not replace it with a service-role key.
4. Open Terminal → New Terminal and run:

```powershell
node --version
npm --version
npm install
npm test
npm run typecheck
npm run web
```

Open the local URL printed by Expo. A ready static web export is included in `dist/`; upload its contents to a static host to publish the web version. Rebuild it with `npm run build:web`. The first `npm install` installs the pinned native Expo packages and refreshes the lockfile. This is required because the preparation workspace could not reach npm to update the lockfile. After a successful install, use `npm ci` for clean repeatable installs.

## 3. Authentication

The included `.env` sets `EXPO_PUBLIC_ENABLE_AUTH=true`. The app should show the real email/password sign-up and sign-in screen connected to the dedicated WORKNOW Supabase project. Email confirmation behavior depends on the Auth settings in the Supabase dashboard.

After successful sign-in, the app opens the authenticated WORKNOW marketplace connected to Supabase. Provider/admin access remains controlled by server-managed roles.

## 4. Run tests

```powershell
npm test
```

Strict TypeScript validation and 33 automated tests pass. Expo Web export has been verified. Android/iOS native builds still need verification after the native packages are installed.

## 5. Supabase project

- Organization: `CHAMBA Perú`
- Project: `WORKNOW Perú`
- Dashboard: https://supabase.com/dashboard/project/ltvsccliqkflnuavpwvk
- Region: `sa-east-1` (São Paulo)

The remote database is already provisioned. Read `supabase/REMOTE-DATABASE.md` before touching SQL. The prototype drafts in `supabase/reference-migrations/` are reference-only and must not be pushed as-is.

## 6. Native builds

For an Android emulator, install Android Studio and an Android SDK, start an emulator, then run:

```powershell
npm run android
```

For store packages, configure Expo EAS, Android signing credentials, Apple Developer credentials and the required bundle identifiers. These builds are not yet configured.

## 7. Secrets

Only the Supabase project URL and publishable key belong in client-side environment variables. Never put a Supabase service-role/secret key, Mercado Pago access token, OAuth client secret, webhook signing secret or cron secret into `.env` or any `EXPO_PUBLIC_*` variable.
