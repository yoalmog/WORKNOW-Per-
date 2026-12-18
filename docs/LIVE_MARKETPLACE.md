# Live Marketplace integration — v0.5.0

## Connected customer flow

1. The user signs in with Supabase Auth. The database Auth trigger creates a `profiles` row and the `customer` role.
2. `LiveMarketplace` loads the user's profile, roles, active categories and their recent jobs.
3. The customer fills title, category, description, city, district, exact address, offered PEN price and payment method.
4. The app invokes `create_job`. The server stores the public job card separately from the private exact address, and records an audit event.
5. The customer sees the job status. If a professional receives priority, the app loads that candidate's verified professional profile and uses the server `expires_at` deadline for its countdown.
6. The customer can approve or reject. Approval creates the booking and payment ledger row; rejection advances the FIFO queue.
7. When the provider marks the job awaiting customer approval, the customer confirms completion through `confirm_job_completion`.
8. For cash, the provider reports receipt and the customer confirms. For digital, the ledger remains pending until a gateway is activated.

## Connected professional flow

1. A customer submits a professional application through `provider_applications`.
2. An admin reviews it through `review_provider_application`. Approval grants the `provider` role, creates a `provider_profiles` row and writes the requested `provider_skills`.
3. The profile remains `pending` until an admin checks the identity/credentials and calls `set_provider_approval_state(..., 'verified')`.
4. Verified providers may switch `accepting_jobs` on/off. RLS restricts visible jobs to verified, available professionals with a matching category and service area.
5. `claim_job_priority` atomically gives the first claimant a 120-second priority window. Later providers join the queue. The client displays whether the provider has priority or is queued.
6. Providers can withdraw their priority claim, moving the next candidate forward. After customer approval, assigned providers can advance the job through en-route, arrived, in-progress and awaiting-customer-approval states.
7. For cash, the provider reports receipt after completion; the customer confirms it.

## Realtime and refresh behavior

The client subscribes to changes in `jobs`, `job_candidates`, `bookings` and `payments`. The database publication contains these plus `messages`. A 30-second reload is also enabled as recovery if a Realtime event is missed.

## Important limitations

- Provider application moderation is backend-ready, but the admin dashboard to operate those RPCs has not been built yet. Do not onboard real providers without an authorized reviewer.
- Digital payment selection can be stored for a job, but the app explicitly warns that no gateway is connected. There is no card form or charge operation.
- Job photos, private provider documents, real-time chat UI, push notifications, map/GPS and staged radius expansion are not yet connected in this UI.
- This source-level integration has not yet passed an end-to-end test with two real user accounts. Validate using a customer account and a separately approved/verified provider account before pilot use.


## Booking chat (v0.7.0)

The Messages tab lists the authenticated user's bookings. A selected booking loads its message history and subscribes to new `messages` INSERT events filtered by `booking_id`. Inserts include the current authenticated user as `sender_id`; Supabase RLS policies enforce that the sender is a booking participant. The existing `messages` table and Realtime publication are reused; no migration is required.
