import type { CheckoutSession, CreateCheckoutInput, PaymentProvider } from './types';

/** Demo-only adapter. It never creates a real charge. */
export const mockPaymentProvider: PaymentProvider = {
  async createCheckout(input: CreateCheckoutInput): Promise<CheckoutSession> {
    if (!Number.isFinite(input.amount) || input.amount <= 0) {
      throw new Error('Checkout amount must be greater than zero.');
    }
    return {
      provider: 'mock',
      externalReference: input.idempotencyKey,
      status: 'pending',
      live: false,
    };
  },
};
