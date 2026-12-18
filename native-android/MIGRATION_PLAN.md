# Native Android migration plan

Target branch: `native-provider-marketplace`

## Compatibility contract

The native app must keep the existing backend contract. The implementation must reuse the established Supabase project, RPC names, row-level security, Realtime tables, Mercado Pago server functions, and private-location rules. Do not introduce client-side service-role credentials or bypass server-owned state transitions.

## Existing app behavior to port

| Area | Existing implementation | Native target |
|---|---|---|
| Sign-in/session | Supabase Auth + persisted AsyncStorage session | Supabase Kotlin Auth + encrypted/persistent Android session storage |
| Roles | customer / provider / admin | Role-aware Compose navigation; role remains server-authorized |
| Job creation | `create_job` RPC | Native form + same RPC |
| Provider matching | `claim_job_priority`, approve/reject/withdraw RPCs | Same server-owned queue and deadline behavior |
| Job lifecycle | `advance_job_status`, `confirm_job_completion` | Same allowed transitions and server validation |
| Location | MapLibre + OpenFreeMap + foreground GPS | Native MapLibre Android SDK + Android location permissions |
| Booking chat | Supabase messages table + Realtime | Realtime subscription, booking-participant authorization unchanged |
| Notifications | Expo push dispatch | Firebase Cloud Messaging native registration + existing secure dispatch |
| Payments | Mercado Pago Edge Functions / checkout | Native checkout handoff; provider secrets remain server-side |
| Disputes/admin | Existing Supabase-backed screens and policies | Native screens with existing authorization boundaries |
| Languages | Spanish, English, Hebrew | Resource-based translations, RTL layout direction |

## Delivery stages

1. **Native foundation (implemented):** isolated Gradle project, Compose theme, navigation shell and independent CI APK build.
2. **Backend foundation (implemented for REST/Auth):** existing Supabase project configuration, public publishable key only, encrypted session persistence, token refresh, sign-out and authenticated PostgREST/RPC calls.
3. **Customer MVP (implemented):** email/password registration and sign-in, server-triggered customer role, active category loading, job creation through the existing `create_job` RPC, and the signed-in customer's own job list under existing RLS.
4. **Provider onboarding (implemented):** native professional application form, category selection, authenticated submission to the existing `provider_applications` table, status display, and server-controlled approval (no client role escalation). Provider job queue, candidate claim/approve/reject, status progression and cancellation remain next.
5. **Location:** map selection, GPS permission handling, private coordinate submission and map attribution.
6. **Booking communication:** participant-scoped chat, Realtime and native push notifications.
7. **Payments and operations:** Mercado Pago checkout handoff, cash confirmation, disputes and admin views.
8. **Release hardening:** accessibility, Spanish/English/Hebrew RTL, offline/error states, device testing and signed release.

## Acceptance criteria

- The native project builds independently and installs alongside the existing app during migration.
- No Expo, React Native, Metro, JavaScript bundle, or WebView is required by the native Android application.
- Existing production app and web code remain unchanged until native parity is verified.
- Supabase RLS and RPCs remain the source of truth for authorization, matching, payment state and private addresses.
- Every stage has a successful CI build; backend-connected stages also have tests against a non-production test account.
