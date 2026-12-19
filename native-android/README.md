# WORKNOW Perú — Native Android

This is the parallel, fully native Android implementation of WORKNOW Perú.

- Language: Kotlin
- UI: Jetpack Compose + Material 3
- Navigation: Navigation Compose
- Android application ID: `com.worknow.peru`
- Debug application ID: `com.worknow.peru.native` (keeps the existing app installable during migration)
- No Expo, React Native, Metro, JavaScript bundle, or WebView is used by this application.

## Configure Supabase

The native app connects to the existing Supabase project using the public publishable key only. Configure `native-android/local.properties`:

```properties
SUPABASE_URL=https://YOUR_PROJECT_REF.supabase.co
SUPABASE_PUBLISHABLE_KEY=YOUR_SUPABASE_PUBLISHABLE_KEY
```

Do not put a service-role/secret key in the app. `local.properties` is ignored by Git. CI can compile without credentials; authentication requires the two values at runtime.

## Enable Google sign-in

In Supabase Dashboard, open **Authentication → Sign In / Providers → Google**, enable the Google provider, and configure the Google OAuth Client ID and Client Secret from your Google Cloud OAuth consent setup. Add `com.worknow.peru://login-callback` to **Authentication → URL Configuration → Redirect URLs**. Keep the provider enabled and save the settings before testing the Google button. The Android app uses Supabase's browser-based OAuth + PKCE flow; no Google client secret is stored in the APK.

## Build

Requires JDK 17, Gradle 8.9 and Android SDK Platform 35:

```bash
cd native-android
gradle :app:assembleDebug
```

The standalone workflow `.github/workflows/native-android.yml` builds and uploads a debug APK for changes to this native project.

## Implemented native flows

- Supabase email/password sign-in and account registration.
- Native Google OAuth sign-in through Supabase PKCE and an Android deep-link callback (`com.worknow.peru://login-callback`).
- Encrypted Android Keystore-backed persisted session, refresh and sign-out.
- Customer category loading from the existing `categories` table.
- Native job creation through the existing `create_job` RPC, preserving RLS and server validation.
- Customer's own job list loaded through authenticated PostgREST and existing RLS.
- Native professional search against verified, available provider profiles, protected by existing RLS.
- MapLibre map using the public OpenFreeMap Liberty style, shown on the customer home and search screens (initial view: Cusco).
- Premium Modern light/dark palettes that follow Android system appearance.

- Native professional application form with category selection and application-status display; submission uses the existing RLS-protected `provider_applications` table. Approval remains admin-only and no client-side role escalation is possible.

## Migration still in progress

This is the first usable native customer slice, not yet feature parity with the current React Native application. Provider job queue/acceptance and role-aware provider dashboards, booking lifecycle, GPS-based map recentering and job-location pinning, realtime chat, push notifications, Mercado Pago checkout, disputes/admin tools, and full Spanish/English/Hebrew localization still need native implementations and device testing.

The existing Expo/React Native app, web app, Supabase schema, RLS policies, Edge Functions and production payment configuration remain untouched. Keep both app variants installable until the native parity checklist is complete.


## Premium Modern UI

The native Compose application uses the WORKNOW Premium Modern design system:

- Light and dark Material 3 color schemes follow the Android system appearance.
- Shared rounded component shapes, elevated surfaces, clear typography hierarchy, and consistent spacing.
- Welcome, sign-in/sign-up, customer home, job creation, job-published confirmation, and provider application screens use the same visual language.
- Category, job detail, settings, and main UI components share the same palette and component styling.

The design refresh is presentation-only: Supabase authentication, category loading, job submission, provider application submission, and server-controlled provider permissions remain in the existing native flows.
