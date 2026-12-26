import type { CheckoutSession, CreateCheckoutInput, PaymentProvider } from './types';

/** Local Peruvian digital settlement reference generator for Yape and Plin transfers. */
export const peruDigitalPaymentProvider: PaymentProvider = {
  async createCheckout(input: CreateCheckoutInput): Promise<CheckoutSession> {
    if (!Number.isFinite(input.amount) || input.amount <= 0) {
      throw new Error('Checkout amount must be greater than zero.');
    }
    const cleanRef = input.idempotencyKey.trim() || `WN-${input.bookingId}-${Date.now()}`;
    return {
      provider: 'yape',
      method: 'yape',
      externalReference: cleanRef,
      status: 'created',
      live: true,
    };
  },
};
