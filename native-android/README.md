# WORKNOW Perú — Native Android

This is the parallel, fully native Android implementation of WORKNOW Perú.

- Language: Kotlin
- UI: Jetpack Compose + Material 3
- Navigation: Navigation Compose
- Android application ID: `com.worknow.peru`
- Debug application ID: `com.worknow.peru.native` (keeps the current app installed alongside this prototype)

## Configure Supabase

The native app uses the same Supabase project as the existing application. Configure the public project URL and publishable key locally in `native-android/local.properties`:

```properties
SUPABASE_URL=https://YOUR_PROJECT_REF.supabase.co
SUPABASE_PUBLISHABLE_KEY=YOUR_SUPABASE_PUBLISHABLE_KEY
```

Do not put a service-role/secret key in the app. `local.properties` is ignored by Git. For CI builds, add repository Actions secrets named `SUPABASE_URL` and `SUPABASE_PUBLISHABLE_KEY`; without them the APK can compile but authentication will show a configuration error.

## Build

Requires JDK 17 and Android SDK Platform 35.

```bash
cd native-android
gradle :app:assembleDebug
```

The native sign-in, sign-up, sign-out and session restore flows use Supabase Auth. Refresh credentials are stored with Android Keystore-backed encrypted preferences. A new account receives its customer role from the existing database trigger; the mobile client never writes `user_roles` or self-assigns provider/admin access.

The home screen and job workflows are still migration scaffolding; job creation, provider applications, maps, chat, notifications and payments are not yet connected.

## Migration guardrails

- Keep the existing Expo/React Native app and backend untouched.
- Do not change Supabase schema, RLS, RPCs, payment webhooks, or production credentials during UI migration.
- Connect Supabase using the existing public client configuration only; never commit secrets or service-role keys.
- Reimplement native marketplace workflows, maps, chat, push notifications, and Mercado Pago in separately tested stages.