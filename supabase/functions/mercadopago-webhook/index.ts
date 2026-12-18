import "jsr:@supabase/functions-js/edge-runtime.d.ts";
import { createClient } from "npm:@supabase/supabase-js@2";

Deno.serve(async (req: Request) => {
  if (req.method !== "POST" && req.method !== "GET") return new Response("Method not allowed", { status: 405 });
  const u = new URL(req.url);
  const bookingId = u.searchParams.get("booking_id");
  const paymentId = (u.searchParams.get("data.id") ?? u.searchParams.get("id") ?? "").toLowerCase();
  if (!bookingId || !paymentId) return new Response("Missing payment reference", { status: 400 });

  const secret = Deno.env.get("MP_WEBHOOK_SECRET");
  if (!secret) return new Response("Webhook secret is not configured", { status: 503 });
  const signature = req.headers.get("x-signature") ?? "";
  const requestId = req.headers.get("x-request-id") ?? "";
  const parts = Object.fromEntries(signature.split(",").map((part) => part.trim().split("=") as [string, string]));
  const ts = parts.ts;
  const received = parts.v1;
  if (!ts || !received || !requestId) return new Response("Invalid signature headers", { status: 401 });
  const manifest = `id:${paymentId};request-id:${requestId};ts:${ts};`;
  const key = await crypto.subtle.importKey("raw", new TextEncoder().encode(secret), { name: "HMAC", hash: "SHA-256" }, false, ["sign"]);
  const digest = new Uint8Array(await crypto.subtle.sign("HMAC", key, new TextEncoder().encode(manifest)));
  const expected = Array.from(digest, (b) => b.toString(16).padStart(2, "0")).join("");
  if (!constantTimeEqual(expected, received)) return new Response("Invalid signature", { status: 401 });

  const url = Deno.env.get("SUPABASE_URL")!;
  const admin = createClient(url, Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")!, { auth: { persistSession: false, autoRefreshToken: false } });
  const { data: booking } = await admin.from("bookings").select("id,provider_id,agreed_price,currency").eq("id", bookingId).maybeSingle();
  if (!booking) return new Response("Booking not found", { status: 404 });
  let { data: seller } = await admin.from("provider_payment_accounts")
    .select("access_token,refresh_token,mp_user_id,token_expires_at").eq("provider_id", booking.provider_id).maybeSingle();
  if (!seller) return new Response("Seller account not found", { status: 404 });

  if (new Date(seller.token_expires_at).getTime() < Date.now() + 300000) {
    const clientId = Deno.env.get("MP_CLIENT_ID");
    const clientSecret = Deno.env.get("MP_CLIENT_SECRET");
    if (!clientId || !clientSecret) return new Response("OAuth refresh unavailable", { status: 503 });
    const refreshResponse = await fetch("https://api.mercadopago.com/oauth/token", {
      method: "POST", headers: { "Content-Type": "application/x-www-form-urlencoded", Accept: "application/json" },
      body: new URLSearchParams({ client_id: clientId, client_secret: clientSecret, grant_type: "refresh_token", refresh_token: seller.refresh_token }),
    });
    const refreshed = await refreshResponse.json();
    if (!refreshResponse.ok || !refreshed.access_token || !refreshed.refresh_token) return new Response("Seller must reconnect Mercado Pago", { status: 503 });
    seller = { ...seller, access_token: refreshed.access_token, refresh_token: refreshed.refresh_token, token_expires_at: new Date(Date.now() + Number(refreshed.expires_in ?? 15552000) * 1000).toISOString() };
    await admin.from("provider_payment_accounts").update({
      access_token: refreshed.access_token, refresh_token: refreshed.refresh_token,
      token_expires_at: seller.token_expires_at, updated_at: new Date().toISOString(),
    }).eq("provider_id", booking.provider_id);
  }

  const response = await fetch(`https://api.mercadopago.com/v1/payments/${encodeURIComponent(paymentId)}`, {
    headers: { Authorization: `Bearer ${seller.access_token}` },
  });
  const payment = await response.json();
  if (!response.ok) return new Response("Payment verification failed", { status: 502 });
  const reference = `worknow-mp-${booking.id}`;
  if (payment.external_reference !== reference || String(payment.collector_id) !== String(seller.mp_user_id) ||
      payment.currency_id !== "PEN" || booking.currency !== "PEN" ||
      Math.abs(Number(payment.transaction_amount) - Number(booking.agreed_price)) > 0.01) {
    return new Response("Payment details do not match booking", { status: 409 });
  }
  let status: string | null = null;
  if (payment.status === "approved") status = "approved";
  else if (["rejected", "cancelled"].includes(payment.status)) status = "rejected";
  else if (payment.status === "refunded") status = "refunded";
  else if (["charged_back", "in_mediation"].includes(payment.status)) status = "charged_back";
  else if (["pending", "in_process", "authorized"].includes(payment.status)) status = "pending";

  if (status) {
    const { data: currentPayment, error: currentPaymentError } = await admin.from("payments")
      .select("status").eq("external_reference", reference).eq("method", "digital").maybeSingle();
    if (currentPaymentError) return new Response("Could not read payment state", { status: 500 });

    // Webhooks may arrive out of order. Never let a stale pending/rejected event
    // undo an approved payment, or let any later event undo a refund/chargeback.
    const currentStatus = currentPayment?.status;
    if (currentStatus === "charged_back" ||
        (currentStatus === "refunded" && status !== "charged_back") ||
        (currentStatus === "approved" && ["pending", "rejected"].includes(status))) {
      return new Response("ok", { status: 200 });
    }

    const patch: Record<string, unknown> = {
      status,
      provider_payment_id: String(payment.id),
      updated_at: new Date().toISOString(),
    };
    if (status === "approved") patch.paid_at = payment.date_approved ?? new Date().toISOString();
    const { error } = await admin.from("payments").update(patch)
      .eq("external_reference", reference).eq("method", "digital");
    if (error) {
      console.error("Payment status update failed", error.message);
      return new Response("Could not update payment", { status: 500 });
    }
  }
  return new Response("ok", { status: 200 });
});

function constantTimeEqual(a: string, b: string) {
  if (a.length !== b.length) return false;
  let diff = 0;
  for (let i = 0; i < a.length; i++) diff |= a.charCodeAt(i) ^ b.charCodeAt(i);
  return diff === 0;
}
