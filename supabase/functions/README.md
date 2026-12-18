# Edge Functions — planned server integrations

## Candidate expiry scheduler

The current remote project already runs candidate expiry through an active `pg_cron` job named `worknow-expire-priority-candidates`. It executes `public.advance_expired_candidates_batch()` once per minute. **Do not deploy the old `expire-pending-candidates` Edge Function or add a second scheduler unless the database cron is deliberately replaced.**

The older Edge Function source, if present, is retained as a reference only. It expects a `CRON_SECRET` and must not be exposed to clients.

## Planned production functions

- `provider-oauth-start` / `provider-oauth-callback` — connect each provider's payment account.
- `create-digital-checkout` — validate booking, seller connection, amount and idempotency; create checkout server-side.
- `payment-webhook` — verify gateway signature, fetch payment status and reconcile idempotently.
- `send-push-notification` — send events to FCM/APNs/Expo and maintain device tokens.
- `admin-provider-review` — if a server API wrapper is needed for moderation. The current database has private, role-checked moderation routines already.

Payment access tokens, client secrets, webhook signing secrets and any cron credentials must remain in Supabase server-side secrets. Never expose them through the app or `EXPO_PUBLIC_*` configuration.
