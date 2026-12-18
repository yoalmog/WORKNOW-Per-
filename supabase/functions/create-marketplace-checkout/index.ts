import "jsr:@supabase/functions-js/edge-runtime.d.ts";
import { createClient } from "npm:@supabase/supabase-js@2";

const cors = { "Access-Control-Allow-Origin": "*", "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type", "Access-Control-Allow-Methods": "POST, OPTIONS" };

Deno.serve(async (req: Request) => {
  if (req.method === "OPTIONS") return new Response("ok", { headers: cors });
  if (req.method !== "POST") return json({ error: "Method not allowed" }, 405);
  const url = Deno.env.get("SUPABASE_URL")!;
  const serviceKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")!;
  const authHeader = req.headers.get("Authorization");
  if (!authHeader?.startsWith("Bearer ")) return json({ error: "Unauthorized" }, 401);
  const auth = createClient(url, Deno.env.get("SUPABASE_ANON_KEY")!, { global: { headers: { Authorization: authHeader } } });
  const { data: authData, error: authError } = await auth.auth.getUser();
  if (authError || !authData.user) return json({ error: "Unauthorized" }, 401);
  const body = await req.json();
  const bookingId = String(body.booking_id ?? "");
  if (!bookingId) return json({ error: "booking_id is required" }, 400);

  const admin = createClient(url, serviceKey, { auth: { persistSession: false, autoRefreshToken: false } });
  const { data: booking, error: bookingError } = await admin.from("bookings")
    .select("id,job_id,customer_id,provider_id,agreed_price,status").eq("id", bookingId).maybeSingle();
  if (bookingError || !booking) return json({ error: "Booking not found" }, 404);
  if (booking.customer_id !== authData.user.id) return json({ error: "Only the customer can start checkout." }, 403);
  if (booking.status !== "completed") return json({ error: "Payment is available after the customer confirms completion." }, 409);

  const { data: job } = await admin.from("jobs").select("title,payment_method").eq("id", booking.job_id).maybeSingle();
  if (job?.payment_method !== "digital") return json({ error: "This booking is not configured for digital payment." }, 409);

  const { data: seller, error: sellerError } = await admin.from("provider_payment_accounts")
    .select("mp_user_id,access_token,refresh_token,token_expires_at,live_mode")
    .eq("provider_id", booking.provider_id).maybeSingle();
  if (sellerError || !seller) return json({ error: "The professional has not connected a Mercado Pago marketplace account yet." }, 409);

  const feePercent = Number(Deno.env.get("WORKNOW_PLATFORM_FEE_PERCENT"));
  if (!Number.isFinite(feePercent) || feePercent < 0 || feePercent > 30) {
    return json({ error: "WORKNOW_PLATFORM_FEE_PERCENT must be configured by the administrator before digital checkout is enabled." }, 503);
  }
  const amount = Number(booking.agreed_price);
  const fee = Math.round(amount * feePercent) / 100;
  if (fee >= amount) return json({ error: "Configured marketplace fee is invalid for this booking." }, 400);

  let accessToken = seller.access_token as string;
  if (new Date(seller.token_expires_at).getTime() < Date.now() + 5 * 60 * 1000) {
    const clientId = Deno.env.get("MP_CLIENT_ID");
    const clientSecret = Deno.env.get("MP_CLIENT_SECRET");
    if (!clientId || !clientSecret) return json({ error: "Mercado Pago OAuth refresh is not configured." }, 503);
    const refresh = await fetch("https://api.mercadopago.com/oauth/token", {
      method: "POST", headers: { "Content-Type": "application/x-www-form-urlencoded", Accept: "application/json" },
      body: new URLSearchParams({ client_id: clientId, client_secret: clientSecret, grant_type: "refresh_token", refresh_token: seller.refresh_token }),
    });
    const refreshed = await refresh.json();
    if (!refresh.ok || !refreshed.access_token || !refreshed.refresh_token) return json({ error: "The professional must reconnect Mercado Pago." }, 409);
    accessToken = refreshed.access_token;
    await admin.from("provider_payment_accounts").update({
      access_token: refreshed.access_token, refresh_token: refreshed.refresh_token,
      token_expires_at: new Date(Date.now() + Number(refreshed.expires_in ?? 15552000) * 1000).toISOString(),
      updated_at: new Date().toISOString(),
    }).eq("provider_id", booking.provider_id);
  }

  const externalReference = `worknow-mp-${booking.id}`;
  const { data: existing } = await admin.from("payments").select("id,status,provider_payment_id")
    .eq("booking_id", booking.id).eq("method", "digital").maybeSingle();
  if (existing?.status === "approved") return json({ error: "This booking has already been paid." }, 409);
  if (existing?.status === "pending" && existing.provider_payment_id) {
    const previousPreference = await fetch(`https://api.mercadopago.com/checkout/preferences/${encodeURIComponent(existing.provider_payment_id)}`, {
      headers: { Authorization: `Bearer ${accessToken}` },
    });
    const previous = await previousPreference.json();
    const previousUrl = seller.live_mode ? previous.init_point : (previous.sandbox_init_point ?? previous.init_point);
    if (previousPreference.ok && previousUrl) return json({ checkout_url: previousUrl, external_reference: externalReference, status: "pending", reused: true });
  }
  const functionUrl = `${url}/functions/v1/mercadopago-webhook?booking_id=${encodeURIComponent(booking.id)}`;
  const preference: Record<string, unknown> = {
    items: [{ id: booking.job_id, title: String(job.title ?? "WORKNOW service").slice(0, 180), quantity: 1, currency_id: "PEN", unit_price: amount }],
    marketplace: `MP-MKT-${Deno.env.get("MP_CLIENT_ID")}`,
    marketplace_fee: fee,
    external_reference: externalReference,
    notification_url: functionUrl,
    metadata: { booking_id: booking.id, provider_id: booking.provider_id },
  };
  const returnUrl = Deno.env.get("WORKNOW_RETURN_URL");
  if (returnUrl?.startsWith("https://")) {
    preference.back_urls = { success: returnUrl, pending: returnUrl, failure: returnUrl };
    preference.auto_return = "approved";
  }

  const response = await fetch("https://api.mercadopago.com/checkout/preferences", {
    method: "POST",
    headers: { Authorization: `Bearer ${accessToken}`, "Content-Type": "application/json" },
    body: JSON.stringify(preference),
  });
  const result = await response.json();
  if (!response.ok || !result.id) {
    console.error("Mercado Pago preference failed", result.message ?? response.status);
    return json({ error: "Mercado Pago could not create the checkout. Verify marketplace onboarding and seller credentials." }, 502);
  }

  const paymentRow = {
    booking_id: booking.id, payer_id: booking.customer_id, provider_id: booking.provider_id,
    method: "digital", status: "pending", currency: "PEN", gross_amount: amount,
    platform_fee: fee, provider_net_amount: Math.max(0, amount - fee),
    provider_name: "mercadopago", provider_payment_id: String(result.id),
    external_reference: externalReference, cash_commission_due: false, updated_at: new Date().toISOString(),
  };
  const { error: saveError } = existing
    ? await admin.from("payments").update(paymentRow).eq("id", existing.id)
    : await admin.from("payments").insert(paymentRow);
  if (saveError) throw saveError;

  const checkoutUrl = seller.live_mode ? result.init_point : (result.sandbox_init_point ?? result.init_point);
  if (!checkoutUrl) return json({ error: "Mercado Pago did not return a checkout URL." }, 502);
  return json({ checkout_url: checkoutUrl, external_reference: externalReference, status: "pending" });
});

function json(data: unknown, status = 200) {
  return new Response(JSON.stringify(data), { status, headers: { ...cors, "Content-Type": "application/json" } });
}
