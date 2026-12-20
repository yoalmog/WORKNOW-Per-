# Native Android push notifications — integration contract

## Current implementation facts

- The production-facing Android target in this repository is a fully native Kotlin/Jetpack Compose app. It does not load the Expo Notifications native module.
- The existing Supabase `notification_devices` table stores Expo push tokens in `expo_push_token`.
- The existing `notify-booking-participant` Edge Function accepts only `ExponentPushToken[` / `ExpoPushToken[` values and sends through Expo Push Service.
- The native Android Gradle module currently has no Firebase Messaging dependency, Firebase Gradle plugin, Firebase messaging service, or Firebase project configuration.
- Therefore, the existing Expo-token pipeline cannot receive tokens from this native-only app as it stands. Do not write an FCM token into `expo_push_token` or claim native push works.

## Required native integration

1. Create/select the Firebase project for WORKNOW Perú and register Android application ID `com.worknow.peru` (also account for the debug application ID suffix `.native` if debug delivery is required).
2. Provide the matching `google-services.json` through a secure project setup path. Do not commit private service-account credentials or server keys.
3. Add the Google Services Gradle plugin and Firebase BoM / Firebase Messaging dependency to the native Android module.
4. Add a native `FirebaseMessagingService` that handles token refresh and incoming messages, plus an Android notification channel and notification permission request on Android 13+.
5. Register the FCM token with Supabase using the authenticated user's access token. Use a distinct token column/type (for example `push_token` + `provider`) or a dedicated table; do not overload `expo_push_token`.
6. Add a server-side FCM HTTP v1 sender using Firebase service-account credentials stored only in Supabase Edge Function secrets. Verify booking participation and message ownership server-side; preserve idempotency and retry state.
7. Handle token rotation, logout/device revocation, permission denial, invalid-token cleanup, duplicate delivery and deep-link navigation.
8. Test with two real accounts on a physical Android device and verify both allowed and rejected authorization cases.

## Existing backend assets

- `notification_devices` RLS policies scope device-token reads/writes to the authenticated owner.
- `notification_delivery_events` is service-role-only and keyed by `message_id` for idempotency.
- `notify-booking-participant` authenticates the caller, checks booking participation and confirms that the supplied message belongs to that caller before sending.

## Current blockers / acceptance

- Blocked pending Firebase project configuration and a secure `google-services.json` delivery path.
- The current Edge Function is Expo-only; an FCM HTTP v1 sender and compatible token schema are required before native registration can be enabled.
- No push delivery is considered complete until Android CI passes and a real-device end-to-end test succeeds.
- Never put Firebase service-account JSON, FCM server keys, Supabase service-role keys or other secrets in the Android app or Git repository.
