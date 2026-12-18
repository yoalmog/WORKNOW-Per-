# WORKNOW Perú — Native Android

This is the parallel, fully native Android implementation of WORKNOW Perú.

- Language: Kotlin
- UI: Jetpack Compose + Material 3
- Navigation: Navigation Compose
- Android application ID: `com.worknow.peru`
- Debug application ID: `com.worknow.peru.native` (keeps the current app installed alongside this prototype)

## Build

Requires JDK 17 and Android SDK Platform 35.

```bash
cd native-android
gradle :app:assembleDebug
```

The first commit establishes a native Compose shell and navigation. Sign-in and marketplace screens are scaffolding only; they do not authenticate or create real jobs yet.

## Migration guardrails

- Keep the existing Expo/React Native app and backend untouched.
- Do not change Supabase schema, RLS, RPCs, payment webhooks, or production credentials during UI migration.
- Connect Supabase using the existing public client configuration only; never commit secrets or service-role keys.
- Reimplement native authentication, marketplace workflows, maps, chat, push notifications, and Mercado Pago in separately tested stages.
