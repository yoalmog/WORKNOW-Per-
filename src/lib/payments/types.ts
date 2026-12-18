export type Currency = 'PEN';
export type CheckoutMethod = 'cash' | 'digital';

export type CreateCheckoutInput = {
  bookingId: string;
  amount: number;
  currency: Currency;
  customerId: string;
  providerId: string;
  idempotencyKey: string;
};

export type CheckoutSession = {
  provider: 'mercadopago' | 'izipay' | 'mock';
  checkoutUrl?: string;
  externalReference: string;
  status: 'created' | 'pending' | 'approved' | 'failed';
  live: boolean;
};

export interface PaymentProvider {
  createCheckout(input: CreateCheckoutInput): Promise<CheckoutSession>;
}
