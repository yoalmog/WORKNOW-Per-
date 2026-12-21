# WORKNOW Perú — Native Android payment and subscription audit

Audit date: 2026-12-20  
Target client: `native-android/` (Kotlin + Jetpack Compose)  
Hosted backend: Supabase project `ltvsccliqkflnuavpwvk`

## Executive result

The hosted project already contains a Mercado Pago Split 1:1 integration backend. It is not yet a complete Native Android payment product. The Kotlin app has no payment/checkout screen or subscription lifecycle. Do not enable live checkout or claim subscriptions are supported.

This was a read-only audit. No Supabase tables, policies, secrets, Edge Functions or migration history were changed.

## Hosted schema and access controls verified

- `payments` exists with booking/payer/provider IDs, method/status enums, PEN amounts, platform fee, provider net, provider payment ID, external reference, cash commission flag and paid/created/updated timestamps.
- Hosted payment methods: `cash`, `digital`.
- Hosted statuses: `created`, `pending`, `approved`, `rejected`, `refunded`, `cash_reported`, `cash_confirmed`, `charged_back`.
- Payment constraints enforce positive gross amount, non-negative fee/net, PEN currency, foreign keys and unique external reference.
- RLS is enabled on `payments`. Its only client policy is participant/admin SELECT. There are no client INSERT/UPDATE/DELETE policies, so client writes are denied by RLS.
- **Hardening item:** `anon` and `authenticated` currently have broad SQL table grants on `payments` (including write privileges), even though RLS denies those writes. Revoke unnecessary client write grants in a separately reviewed, reconciled migration; do not change the hosted DB ad hoc.
- `provider_payment_accounts` and `provider_oauth_states` have RLS enabled and no `anon`/`authenticated` table grants; access is service-role-only.

## Deployed Edge Functions

The hosted project reports these active versions:

| Function | Version | JWT gateway setting | Purpose |
|---|---:|---|---|
| `mercadopago-oauth` | 3 | Off | Provider OAuth initiation and callback; callback validates one-time state |
| `create-marketplace-checkout` | 2 | On | Authenticated customer checkout preference creation |
| `mercadopago-webhook` | 3 | Off | Mercado Pago signed webhook; fetches payment from Mercado Pago before updating local status |

The OAuth and webhook functions have JWT gateway verification disabled because they receive external callbacks; the function code performs its own state/signature validation. The checkout function requires JWT and independently validates the user and booking.

The checkout flow checks that the caller is the booking customer, the booking is completed, the job uses digital payment, a provider seller account exists, the fee configuration is valid and the booking has not already been approved. It refreshes seller OAuth credentials and reuses an existing pending preference where possible.

The webhook validates the Mercado Pago HMAC signature, fetches the payment from Mercado Pago using the seller token, and compares external reference, collector, currency and amount against the booking before changing local status. It protects approved/refunded/charged-back states from selected stale webhook transitions.

## Important release gaps and risks

1. **Partial native payment-method selection only:** job creation lets the customer select `cash` or `digital` and explicitly warns that online payments are not enabled. No native seller connection entry point, checkout launch/return handling or payment status history was found in the Kotlin app.
2. **No subscription model:** no subscription/plan schema or lifecycle was found in the hosted tables reviewed. Do not add recurring billing UI until product terms, entitlements, renewals, cancellation, failed-payment handling and server-side enforcement are designed.
3. **Mercado Pago onboarding:** live marketplace approval, seller KYC/OAuth, production credentials, fee percentage and redirect/webhook configuration must be verified by the account owner.
4. **Peru funding-method coverage:** Split 1:1 may restrict payer funding sources. Confirm the actual methods available to intended Peruvian customers with Mercado Pago before relying on it as the only digital method.
5. **Refunds and reconciliation:** webhook status reconciliation exists, but refund initiation, full settlement reconciliation, payout reporting and operational exception handling are not complete.
6. **Least privilege:** remove unnecessary `anon`/`authenticated` write grants from `payments` after migration-history reconciliation and a reviewed migration. RLS currently blocks client writes, but the grants are broader than required.
7. **No live test evidence:** no sandbox seller/payer two-account E2E, refund, chargeback, duplicate/out-of-order webhook, expired OAuth refresh or real-device return-flow test was performed in this audit.

## Native implementation plan

1. Preserve the existing job-creation choice and its clear warning that digital payment is not enabled. **Implemented on the feature branch:** a read-only native payment-history screen queries only the current participant's rows through the existing RLS policy, showing amount, method, status, date and booking reference. It does not create or update payments.
2. Add a provider "Connect Mercado Pago" flow that calls the authenticated OAuth initiation function and opens only its returned authorization URL. Never handle provider tokens in Android.
3. Add a customer checkout action only for an eligible completed digital-payment booking. Call the authenticated checkout Edge Function; open the returned checkout URL with Android Custom Tabs/browser.
4. Handle the configured HTTPS/deep-link return as a navigation hint only. Refresh payment status from Supabase; never trust query parameters or client redirects as proof of payment.
5. Add clear pending/approved/rejected/refunded/charged-back states and retry/error handling.
6. Add no subscription UI until server-side plan entitlements and billing lifecycle are specified.
7. Keep live payments disabled until all onboarding and sandbox release gates pass.

## Manual verification checklist

- [ ] Verify RLS blocks direct payment writes for anon and authenticated users.
- [ ] Remove excess payment table grants through an approved, reconciled migration.
- [ ] Test provider OAuth state expiry, replay rejection and reconnect/refresh.
- [ ] Test checkout as booking customer, provider, unrelated user and unauthenticated caller.
- [ ] Test completed vs non-completed bookings and cash vs digital payment methods.
- [ ] Test webhook invalid signature, wrong seller, wrong amount/currency/reference, duplicate and out-of-order events.
- [ ] Test approved, rejected, refunded and charged-back transitions in Mercado Pago sandbox.
- [ ] Verify refund, payout and settlement reporting procedures with the marketplace account owner.
- [ ] Verify Android browser return/deep link on physical devices and re-fetch server status after return.
- [ ] Confirm production credentials/secrets and Peru payer funding coverage before enabling live mode.

## Decision

Stage 8 is **partially implemented and not release-ready**: the read-only native payment history is committed on the feature branch, while checkout, provider OAuth connection, subscriptions and sandbox verification remain pending. No schema migration or live payment setting was changed.
