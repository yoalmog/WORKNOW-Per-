# WORKNOW Perú — Admin Dashboard v0.6.0

## Included

- Admin-only navigation, gated by the authenticated user's `user_roles.role = admin` row.
- Pending provider application queue aligned to the hosted schema (`id`, `provider_id`, `headline`, `bio`, `status`, `created_at`) with approve/reject actions through the admin-guarded `review_provider_application` RPC.
- Provider verification and suspension controls through `set_provider_approval_state`.
- Recent jobs and payment ledger visibility, plus simple operational counts.
- Refresh after moderation and after each successful action.
- Spanish, English and Hebrew labels; layout follows the WORKNOW token system.

## Security boundaries

- The client never inserts or updates `user_roles` and cannot grant itself admin/provider access.
- The dashboard relies on the existing authenticated Supabase client and database RLS. It does not use a service-role or secret key.
- Admin reads only fields permitted by the existing RLS policies. It intentionally does not read customer/provider private profile phone numbers because `profiles` currently allows self-read only.
- Moderation changes are performed by database RPCs that enforce admin authorization server-side and append `audit_events`. The native moderation and dispute RPC migrations are branch-only drafts and must be reconciled and applied to hosted Supabase before the corresponding native actions can work.
- The payment section is read-only. No checkout, charge, refund, payout or transfer is executed.
- Verify identity documents through the secure private document workflow before setting a provider to `verified`. A dedicated document preview/review interface is not yet included.

## Admin bootstrap

No admin account is created by this release. After the intended administrator signs up, grant the `admin` role through a trusted owner-controlled Supabase procedure / SQL session. Do not expose this operation in the public app and do not use user-editable Auth metadata as authorization.

## Native Android moderation starter

- Settings includes an Administration entry; the native Compose screen checks the signed-in user's `user_roles.role = admin` row before each read or action.
- Pending provider applications can be approved/rejected through `review_provider_application`.
- Provider verification/suspension uses `set_provider_approval_state`.
- Disputes use a dedicated audited server-side RPC; the migration must be reconciled and applied to hosted Supabase before the native controls work.
- This starter does not grant roles, access private phone numbers, preview identity documents, or process payments.

## Remaining work

- Secure document viewer using short-lived signed URLs and explicit audit events; document decisions remain read-only. The unused document-review RPC draft was removed rather than exposing approval controls without a review interface.
- User management and account suspension workflow.
- Disputes resolution history and real admin/non-admin end-to-end tests.
- Category/commission configuration and financial reconciliation.
- Separate responsive web admin deployment and end-to-end testing with a real admin account.
