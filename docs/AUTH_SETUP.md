# WORKNOW Perú — Authentication and marketplace access

## Environment

The app is already configured for the dedicated Supabase project through `.env`:

- `EXPO_PUBLIC_SUPABASE_URL=https://ltvsccliqkflnuavpwvk.supabase.co`
- `EXPO_PUBLIC_SUPABASE_PUBLISHABLE_KEY=...`
- `EXPO_PUBLIC_ENABLE_AUTH=true`

Only the publishable key belongs in the client. Never add service-role keys or payment gateway credentials.

## Auth behavior

- Email/password sign-up and sign-in.
- Spanish, English and Hebrew selection before and after sign-in.
- Email normalization and client-side input validation.
- Authenticated sessions open the live Marketplace UI.
- The database trigger creates a profile and the `customer` role. User metadata cannot assign provider or admin permissions.

## Customer access

After sign-in, customer profiles and requests load from the real WORKNOW database. Job creation calls the `create_job` RPC. This RPC writes a public job card and a separate exact-address row in one server transaction.

## Professional access

1. A customer submits a row to `provider_applications`.
2. An authorized administrator reviews the application through `review_provider_application`.
3. On approval, the server grants the `provider` role, creates a provider profile and the selected skills. The profile remains `pending`.
4. An administrator sets the profile state to `verified` through `set_provider_approval_state` after checking required documents/credentials.
5. Only a verified provider can switch availability on, see matching work and claim priority.

The mobile client does not grant roles or verification status.

## Auth settings to review before public onboarding

1. In the WORKNOW Dashboard, verify email/password is enabled and decide whether email confirmation is required.
2. Configure Site URL and allowed redirect origins for local Web, production Web and mobile deep links.
3. Review email templates, password recovery and rate limits.
4. Register with a controlled email and test confirmation, session restore, sign-out and re-login.

## Production boundaries

Digital payments are not enabled. No card details are collected. Admin UI and the full provider-document review workflow are pending. Do not invite real providers to accept paid jobs until an admin verification process and local legal requirements are ready.
