# WORKNOW Perú — Technical implementation plan

## 1. Product and launch boundary

- First launch market: Peru, beginning with a controlled city-level pilot (recommended: Cusco, then Lima/Arequipa after marketplace liquidity is proven).
- Customer currency: PEN (S/).
- Time zone: `America/Lima`.
- Client applications: one Expo codebase for Android, iOS and Web. Admin is a role-protected Web section of the same product in MVP; separate admin deployment can be split later.
- Languages: Spanish default for Peru; Hebrew and English included in the prototype and planned across all customer/provider/admin flows.
- Payments: cash and digital. Digital collection provider must be enabled only after provider onboarding, payment method coverage, marketplace split/payout, refund and compliance details are contractually confirmed.
- Acceptance: first eligible provider takes priority; all subsequent acceptances enter a FIFO queue; customer has 120 seconds to approve/reject; rejection/expiry promotes the next provider.

## 2. Recommended stack

| Layer | Choice | Responsibility |
|---|---|---|
| Mobile | Expo + React Native + TypeScript | Shared Android/iOS client |
| Web | Expo Web / React Native Web | Responsive customer, provider and admin UI |
| Routing | Add Expo Router when screen count grows | Typed route structure and deep links |
| Identity | Supabase Auth | Email/phone/OAuth sessions |
| Database | Supabase PostgreSQL | Marketplace source of truth |
| Realtime | Supabase Realtime | Job, candidate, booking and chat updates |
| Files | Supabase Storage | Job photos, provider credentials, chat attachments |
| Server logic | Supabase Edge Functions + Postgres RPC | Payment webhooks, notifications, queue expiry, admin actions |
| Maps | Google Maps or Mapbox | Search radius, geocoding and directions |
| Push | FCM + APNs through Expo Notifications | Provider alerts and booking updates |
| Payments | Provider adapter; Mercado Pago / Izipay evaluation | Digital checkout, split or provider settlement |
| Monitoring | Sentry + Supabase logs/metrics | Crash, API and workflow visibility |

**Runtime baseline:** Expo SDK 58 stable with React Native 0.88. SDK 59 is currently Beta (December 16, 2026), so do not base the first production release on the beta. Re-check the Expo release status before upgrading.

## 3. Application structure

```text
worknow-peru/
  App.tsx                         # Interactive demo shell (replace with routed screens as MVP grows)
  src/
    components/                    # Shared UI components
    domain/acceptanceEngine.ts     # Pure queue state machine + invariants
    lib/supabase.ts                # Supabase client, optional until configured
    lib/services/marketplace.ts    # Typed RPC and realtime subscription helpers
    lib/payments/                  # Payment provider contracts/adapters
    types/database.ts              # App/DB types
  supabase/
    migrations/                    # PostgreSQL schema, RLS and RPC transitions
    functions/
      expire-pending-candidates/   # Scheduled queue-expiry worker
  docs/
    TECHNICAL_PLAN.md
    PAYMENTS_PERU.md
    SECURITY.md
```

Suggested next refactor into feature folders:

```text
src/features/
  auth/ customer/ provider/ jobs/ matching/ bookings/ chat/
  payments/ reviews/ notifications/ admin/ localization/
```

## 4. Core workflow — hybrid acceptance

### State machine

`published → searching → candidate_pending → confirmed → en_route → arrived → in_progress → awaiting_customer_approval → completed`

Exception states: `cancelled`, `disputed`, `expired`.

### Queue semantics

1. A customer posts a job with a fixed offer price in PEN.
2. Matching filters professionals by category skill, verified status, active availability, service radius and coarse location.
3. The first eligible provider who accepts is inserted as `priority` and receives a server-owned 120-second customer approval deadline.
4. All later eligible providers are appended to FIFO `queued` candidates. They do not see the private address and cannot become the assigned provider while the active priority offer is still open.
5. Customer approval creates one booking and closes the queue. Price is copied from `jobs.offered_price` into `bookings.agreed_price` and is immutable unless a separately approved extra-work change is created.
6. Customer rejection, provider withdrawal, or server-side expiry changes the active candidate's status and promotes the earliest queued candidate.
7. If the queue is empty, the job returns to `searching`. A separate matching/fan-out worker must then discover and notify additional eligible providers at wider configured radii. That worker is planned but is not part of the current prototype/backend migrations.

### Concurrency and correctness

- All claim/approve/reject/expire operations are PostgreSQL transactions.
- The job row is locked `FOR UPDATE` before each state transition.
- A partial unique index ensures at most one `priority` candidate per job.
- `(job_id, provider_id)` is unique to prevent duplicate joins.
- A server-side timestamp, not the phone clock, controls the 120-second deadline.
- An idempotency key should be added to production payment and job-creation APIs.
- A scheduled Edge Function calls `advance_expired_candidates_batch` every minute; client countdown is display-only.

## 5. Database ownership and privacy

- `profiles`: private personal profile (including phone); user-readable by self and authorized support/admin only. Public professional cards live in `provider_profiles`, which deliberately contains no phone or exact location fields.
- `user_roles`: server-managed. A new account receives `customer`. Provider access is granted only after provider application and admin review. Admin/support roles are never user-editable.
- `provider_profiles`, `provider_skills`, `provider_documents`: professional profile, verifications and skills. Precise provider GPS is stored in `provider_private_locations`, not in the public-facing professional profile.
- `jobs`: job description, price, city and coarse location. No exact street address.
- `job_private_locations`: exact address and coordinates; visible only to the customer, assigned provider and authorized support/admin after booking rules allow it.
- `job_candidates`: private FIFO queue and priority window. Direct client writes are prohibited; server-side RPCs own all candidate transitions.
- Job creation is performed by one RPC that inserts the public job row and exact private address together; direct client inserts are revoked. Cancellation is also an authorized server-side transaction.
- `bookings`, `messages`, `payments`, `reviews`, `disputes`, `audit_events`: transactional history.
- Payment OAuth tokens must be stored in a secure vault/secret store and never made readable through the public Data API.

## 6. Matching engine

Initial matching score is a filter + ranking approach, not AI:

1. Required skill/category match.
2. Professional verification state = `verified`.
3. `accepting_jobs = true`.
4. Inside service radius (use PostGIS geography + GiST index when adding real GPS matching).
5. Available now or available for the requested appointment.
6. Optional ranking by distance, reliability, completed jobs and rating.

Planned matching worker: use staged radii (example: 3 km → 5 km → 10 km → 20 km). The exact values should be configurable by city and category. The current SQL validates an individual provider's eligibility and service radius at claim time; it does not yet broadcast jobs, schedule radius expansion, or rank/distribute candidate batches. Fairness guardrails should prevent the same highly ranked providers from monopolizing every job.

## 7. Real-time events and notifications

Subscribe to the job row and relevant candidate/booking rows only after authorization. Realtime is for UI freshness, not transaction correctness. The DB remains the source of truth.

Events:
- `job.published`
- `candidate.priority_claimed`
- `candidate.queued`
- `candidate.promoted`
- `candidate.expired`
- `candidate.rejected`
- `booking.confirmed`
- `booking.provider_en_route`
- `booking.provider_arrived`
- `booking.started`
- `booking.awaiting_customer_approval`
- `booking.completed`
- `payment.updated`

A server-side notification worker maps each event to FCM/APNs/Expo push and in-app notifications. Store push tokens per device; revoke invalid tokens after provider response. Do not send a customer's exact address in push payloads.

## 8. Job status and completion

Provider can move a confirmed job through: `en_route → arrived → in_progress → awaiting_customer_approval`.
Customer then confirms completion; if not satisfied, opens a dispute rather than marking complete. The payment capture/settlement process must be consistent with the selected provider's rules. Cash completion is a record of direct payment, not an online transaction.

## 9. Digital and cash payment design

Use a provider interface, not hard-coded gateway logic in the app:

```ts
interface PaymentProvider {
  createCheckout(input: CreateCheckoutInput): Promise<CheckoutSession>;
  verifyWebhook(request: Request): Promise<VerifiedPaymentEvent>;
  refund(input: RefundInput): Promise<RefundResult>;
}
```

- First investigate Mercado Pago Split Payments 1:1 for providers connected by OAuth.
- Confirm marketplace account activation, provider onboarding, permitted payment instruments in Peru, refund behavior and settlement timing before production.
- If MP split does not cover required cards/wallet instruments or settlement needs, evaluate Izipay collection + approved provider disbursement flow. Do not assume its disbursement API is automatically equivalent to a marketplace split.
- Cash: customer pays provider directly; WORKNOW records the completed cash job and the provider's platform commission payable. Cash does not flow through the platform and cannot be represented as automatically split.

## 10. Security requirements

- Enable RLS on every exposed public table.
- Use `auth.uid()` plus ownership/participant checks. `authenticated` alone is not authorization.
- Never authorize using editable user metadata.
- Never ship Supabase service role keys, payment access tokens, client secrets or webhook secrets to the app.
- Keep exact addresses, documents and payment connections private.
- Use server-side RPC/Edge Functions for status transitions and financial operations.
- Validate webhook signatures and query the gateway for final payment status; never trust a redirect/client success page.
- Use idempotency on payment and booking mutations.
- Restrict uploads by MIME type, file size, private bucket path and ownership; malware scan where supported. Six migration files include private buckets and initial path-scoped Storage policies.
- Add rate limits for login, job creation, candidate claiming, chat and disputes.

## 11. Production readiness phases

### Phase A — Foundation
- Create Supabase project and environment separation (dev/staging/prod).
- Apply schema and RLS migration; run Supabase advisors.
- Configure Auth, email/SMS, deep links and roles.
- Build real sign-up and provider application/review.

### Phase B — Marketplace core
- Create job form, exact-address separation, image upload and category filters.
- Build matching service and spatial indexes.
- Wire atomic queue RPCs and scheduled expiry.
- Realtime subscriptions and push alerts.

### Phase C — Booking operations
- Provider arrival/status flow, chat, customer completion and cancellation/dispute policies.
- Admin queues, document review, support and audit logs.

### Phase D — Payments
- Open provider marketplace account with payment gateway.
- Verify OAuth onboarding and split/disbursement contract.
- Implement sandbox checkout + signed webhooks + refunds + reconciliation.
- Implement cash commission receivable and settlement workflow.

### Phase E — Launch hardening
- E2E tests for double-claim race, timer expiry, rejection, provider withdrawal, customer approval and cancellation.
- Security review/RLS tests for every table and RPC.
- Load test job fanout and realtime channels.
- Device QA on Android/iOS and responsive Web QA.
- Terms, privacy, provider agreement, insurance/liability and tax review for Peru.
- Pilot with one city and controlled provider cohort before expanding.

## 12. Release gates

Do not launch live payments until:
- Provider OAuth connection is validated with real Peruvian provider accounts.
- Payment methods required by target customers are supported and documented.
- Fee order, chargebacks, refunds, seller negative balance and payout timing are understood.
- Webhook signature verification and idempotent reconciliation pass test cases.
- Cash commission collection and provider offboarding are operational.

Do not launch job matching until the server-side queue is tested with simultaneous provider claims and confirms that exactly one candidate has priority and at most one booking can be created for a job.
