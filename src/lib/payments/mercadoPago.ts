import type { SupabaseClient } from '@supabase/supabase-js';

export async function startMercadoPagoConnection(client: SupabaseClient): Promise<string> {
  const { data, error } = await client.functions.invoke('mercadopago-oauth', { body: { action: 'start' } });
  if (error) throw new Error(error.message || 'Could not start Mercado Pago connection.');
  const url = data?.authorization_url;
  if (typeof url !== 'string' || !url.startsWith('https://auth.mercadopago.com.pe/')) {
    throw new Error(data?.error || 'Mercado Pago did not return a valid authorization URL.');
  }
  return url;
}

export async function createMercadoPagoCheckout(client: SupabaseClient, bookingId: string): Promise<string> {
  const { data, error } = await client.functions.invoke('create-marketplace-checkout', {
    body: { booking_id: bookingId },
  });
  if (error) throw new Error(error.message || 'Could not start digital payment.');
  const url = data?.checkout_url;
  if (typeof url !== 'string' || !/^https:\/\//.test(url)) {
    throw new Error(data?.error || 'Mercado Pago did not return a valid checkout URL.');
  }
  return url;
}
