# WORKNOW Perú — Payment provider evaluation

**Decision:** keep payment integration behind an adapter. Digital payments are not active in the demo. No gateway credentials were supplied, and marketplace settlement must be approved by the provider before live use.

## Mercado Pago Split Payments 1:1 — first option to validate

Mercado Pago's Peru developer documentation lists Split Payments 1:1 as available in Peru and designed for marketplace transactions. Both Checkout Pro and Checkout API are supported. The split is made between a seller account and the marketplace.

Required onboarding items documented by Mercado Pago:
- A seller account with KYC level 6 for each provider who receives marketplace payments.
- An OAuth connection for each provider/seller.
- Marketplace/integrator application credentials.
- Provider access token used by the backend when creating checkout/payment operations.

Important limitations and economics to validate before selecting it:
- Mercado Pago's processor fee is deducted first from the seller's amount; the marketplace fee is deducted from the remainder.
- The Peru Split 1:1 page says that the solution accepts payments with money held in Mercado Pago accounts and does not permit transfers from external financial institutions. Confirm which exact payment instruments are available to a Peruvian payer under the intended account setup before choosing this for the main checkout.
- 1:N split is documented as available only to sellers with an advised portfolio in contact with Mercado Pago's commercial team. WORKNOW's one-provider-per-job transaction is conceptually 1:1, but onboarding and contract eligibility still need approval.
- Refunds can be split proportionally. The marketplace may be unable to issue the full refund if the provider account does not have sufficient funds; the marketplace may have to refund its share and handle the provider's share separately.

Integration shape:
1. Provider selects “Connect Mercado Pago”.
2. Backend initiates Mercado Pago OAuth; callback exchanges code server-side.
3. Encrypt/store refresh and access tokens in a secrets vault; do not return tokens to the client.
4. After a booking is confirmed and completion/payment conditions are satisfied, backend creates the checkout/preference against the provider's OAuth token and applies the marketplace fee as documented.
5. Save the local payment record with an idempotent external reference.
6. Verify webhook signature and fetch the payment from Mercado Pago before setting local payment status to approved.
7. Reconcile provider net, gateway fee, marketplace fee, refunds and chargebacks.

## Izipay — alternate provider to validate

Izipay's Peru developer documentation advertises Web and Mobile SDKs (including React Native), card payment, QR, payment link, Apple Pay, Yape, Plin Interbank and a fund-disbursement product. It requires merchant affiliation and credentials.

Izipay is a candidate if WORKNOW needs broader local payment methods or a different settlement setup. However, the public integration pages reviewed do not establish that its products provide an automatic marketplace split of a single service payment between WORKNOW and each independent provider. Obtain written confirmation of:
- marketplace/platform onboarding eligibility;
- merchant-of-record model;
- one-to-one split or submerchant capability;
- provider payouts and timing;
- commission deduction;
- refunds, chargebacks and failed payouts;
- Yape/Plin/QR availability for this business model.

## Cash payment — launch option

- Customer pays the provider directly after the work is complete and approved.
- WORKNOW creates a `payments` record with method `cash` and status `cash_reported` / `cash_confirmed`.
- The agreed platform commission is recorded as a receivable payable by the provider, not as cash held by WORKNOW.
- Provider statement shows gross cash jobs, commission due, adjustments and payment/settlement history.
- Use manual monthly settlement or provider top-up until a proper collection product is contracted.

## Recommended rollout

1. Start the pilot with cash enabled and record commission receivables.
2. In parallel, apply to Mercado Pago marketplace split and create test seller accounts meeting KYC requirements.
3. Validate payment-method coverage and seller payouts with actual Peruvian accounts.
4. If the funding-source restriction prevents acceptable checkout coverage, validate Izipay's marketplace/disbursement contract or another provider with explicit marketplace split support.
5. Only then turn on digital payment in the production app.

## Official documentation checked on 17 December 2026

- Mercado Pago Split Payments overview: https://www.mercadopago.com.pe/developers/en/docs/split-payments/split-1-1/overview
- Mercado Pago prerequisites: https://www.mercadopago.com.pe/developers/en/docs/split-payments/split-1-1/prerequisites
- Mercado Pago integrate checkout: https://www.mercadopago.com.pe/developers/en/docs/split-payments/split-1-1/integration-configuration/integrate-marketplace
- Izipay developer onboarding and products: https://developers.izipay.pe/getting-started/


## v0.8.1 implementation status

The project now includes server-side Edge Functions for seller OAuth, Checkout Pro preference creation and signed webhook verification. The app lets a verified professional start the OAuth connection and a customer open the checkout after a digital-payment booking is completed.

This is integration code, not permission to charge live customers. Before activating it:
- create and approve the Mercado Pago Marketplace Split 1:1 application;
- configure the exact static `MP_REDIRECT_URI` in Mercado Pago and Supabase secrets;
- configure `MP_CLIENT_ID`, `MP_CLIENT_SECRET`, `MP_WEBHOOK_SECRET`, `WORKNOW_PLATFORM_FEE_PERCENT`, `MP_REDIRECT_URI`, `WORKNOW_OAUTH_RETURN_URL` and `WORKNOW_RETURN_URL` as server-side secrets; the preference includes `marketplace: MP-MKT-<MP_CLIENT_ID>` as required by Mercado Pago;
- connect test seller accounts and verify OAuth, preference, webhook signature, payment status reconciliation and refund behavior;
- verify the actual payer funding methods available in Peru for the selected merchant setup.

The webhook verifies the payment against Mercado Pago and reconciles `approved`, `pending`, `rejected`, `refunded` and `charged_back` / `in_mediation` states. Initiating refunds, full settlement reconciliation and payout reporting are not yet implemented. Keep live payment enablement off until those release gates pass. Split 1:1 only supports the funding sources allowed by Mercado Pago's Peruvian marketplace product; validate the exact coverage with the merchant account before relying on it as the only payment method.
