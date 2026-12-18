# WORKNOW security and privacy

## Current backend controls

- All original 20 application tables and the four new integration tables in the exposed `public` schema have Row Level Security enabled.
- New accounts receive the `customer` role from a database trigger. Users cannot self-assign `provider`, `admin` or `support` roles.
- Provider approval and system-managed rating/completion fields are protected by server-side routines and triggers.
- Job creation, candidate claims, approval/rejection, expiry, withdrawal, cancellation and job status transitions are executed through server-side RPCs.
- Row locks plus a partial unique index protect the single active-priority-candidate invariant.
- Job exact address and coordinates are stored separately from approximate job coordinates; exact location is restricted to participants/admins.
- Provider location is stored separately and exposed only to the provider and eligible customers with an active assigned booking.
- Provider identity documents and message/job attachments use private Storage buckets with path-scoped policies.
- Supabase Security/Performance/Health checks completed; one warning remains because leaked-password protection is disabled in Auth. Three service-only tables intentionally have no client RLS policies and no grants to `anon` or `authenticated` (default deny).

## Secrets

- `EXPO_PUBLIC_*` contains only the Supabase URL and publishable key.
- Supabase service-role/secret keys stay in trusted server runtimes only.
- Payment OAuth access/refresh tokens, client secrets, webhook signing secrets and gateway credentials stay server-side, preferably in Supabase Vault or a dedicated secrets manager.

## Identity and roles

- New accounts are customers by default.
- Provider role is granted only through a trusted application review routine.
- Admin/support roles are never editable by end users.
- Do not rely on `user_metadata` for authorization; it is user-editable.

## Data minimization

- Job cards expose city and approximate location only.
- Exact street address and exact coordinates live in `job_private_locations` and are shared only with the customer and assigned provider when operationally necessary.
- Provider identity documents live in private Storage paths and are visible only to the provider and authorized reviewers.
- Provider GPS is stored separately from public professional profiles; only the provider and a customer with an active assigned booking may read it.
- Never send exact address, identity documents or payment tokens in push notifications.

## Important remaining security work before production

- Add automated authenticated RLS tests using real customer/provider/admin test accounts. Confirm customer A cannot read customer B's private job, exact address, files or booking, and providers cannot see exact addresses before assignment.
- Create a controlled first-admin bootstrap procedure and restrict the admin Web interface by verified server-managed roles.
- Add audit logging for staff access to private data and review retention periods.
- Add upload malware/content validation and test file size/type/path policies with signed-in clients.
- Add application-level rate limiting, anti-spam, abuse reporting, account recovery and device/session management.
- Add end-to-end/concurrency tests for simultaneous provider claims, candidate expiry, customer approval and payment reconciliation.
- Complete legal review for Peru privacy, consumer protection, tax, payments, marketplace liability and provider contracts.

The authenticated UI is connected to the live Supabase marketplace. Security Advisor checks do not replace application penetration testing or the remaining access-control tests above.


## v0.8.1 additions

- `notification_devices` uses RLS so users can manage only their own Expo tokens.
- `notification_delivery_events` is inaccessible to `anon` and `authenticated`; the push Edge Function uses `sending` / `sent` / `failed` states to prevent duplicate delivery and allow retry after failures.
- Push dispatch verifies the caller is a booking participant and that the message row belongs to that caller and booking. The function never accepts arbitrary recipient IDs.
- Provider OAuth credentials and OAuth states are stored in RLS-enabled tables with all client grants revoked; only `service_role` Edge Functions can access them.
- Mercado Pago webhook verifies `x-signature` with HMAC and independently fetches the payment from Mercado Pago before updating the local ledger.
- The customer-facing app never receives provider access tokens, refresh tokens, client secrets or webhook secrets.
- Precise provider GPS remains in `provider_private_locations`; customer job GPS is stored through the existing private job-location RPC.
- Dispute updates are limited by an admin-only RLS policy.
