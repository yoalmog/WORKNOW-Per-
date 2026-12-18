import "jsr:@supabase/functions-js/edge-runtime.d.ts";
import { createClient } from "npm:@supabase/supabase-js@2";

const cors = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type",
  "Access-Control-Allow-Methods": "POST, OPTIONS",
};

Deno.serve(async (req: Request) => {
  if (req.method === "OPTIONS") return new Response("ok", { headers: cors });
  if (req.method !== "POST") return json({ error: "Method not allowed" }, 405);

  try {
    const authHeader = req.headers.get("Authorization");
    if (!authHeader?.startsWith("Bearer ")) return json({ error: "Unauthorized" }, 401);
    const url = Deno.env.get("SUPABASE_URL");
    const anonKey = Deno.env.get("SUPABASE_ANON_KEY");
    const serviceKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY");
    if (!url || !anonKey || !serviceKey) return json({ error: "Server is not configured" }, 500);

    const authClient = createClient(url, anonKey, { global: { headers: { Authorization: authHeader } } });
    const { data: authData, error: authError } = await authClient.auth.getUser();
    if (authError || !authData.user) return json({ error: "Unauthorized" }, 401);
    const callerId = authData.user.id;
    const body = await req.json();
    const bookingId = String(body.booking_id ?? "");
    const title = String(body.title ?? "").slice(0, 90);
    const message = String(body.body ?? "").slice(0, 220);
    const messageId = String(body.message_id ?? "");
    if (!bookingId || !title || !message || !messageId) return json({ error: "Invalid request" }, 400);

    const admin = createClient(url, serviceKey, { auth: { persistSession: false, autoRefreshToken: false } });
    const { data: booking, error: bookingError } = await admin.from("bookings")
      .select("id,customer_id,provider_id").eq("id", bookingId).maybeSingle();
    if (bookingError || !booking) return json({ error: "Booking not found" }, 404);
    if (callerId !== booking.customer_id && callerId !== booking.provider_id) return json({ error: "Forbidden" }, 403);

    const recipientId = callerId === booking.customer_id ? booking.provider_id : booking.customer_id;
    const { data: sentMessage, error: messageError } = await admin.from("messages")
      .select("id,sender_id,booking_id").eq("id", messageId).eq("booking_id", bookingId).maybeSingle();
    if (messageError || !sentMessage || sentMessage.sender_id !== callerId) return json({ error: "Message not found or not owned by caller" }, 403);

    const { data: devices, error: devicesError } = await admin.from("notification_devices")
      .select("expo_push_token").eq("user_id", recipientId);
    if (devicesError) throw devicesError;
    const tokens = [...new Set((devices ?? []).map((row: { expo_push_token: string }) => row.expo_push_token)
      .filter((token: string) => token.startsWith("ExponentPushToken[") || token.startsWith("ExpoPushToken[")))];
    if (!tokens.length) return json({ sent: 0, reason: "No registered devices" }, 200);

    const { error: insertError } = await admin.from("notification_delivery_events").insert({
      message_id: messageId, recipient_id: recipientId, status: "sending", attempts: 1,
    });
    if (insertError?.code === "23505") {
      const { data: prior } = await admin.from("notification_delivery_events")
        .select("status,attempts").eq("message_id", messageId).maybeSingle();
      if (!prior || prior.status === "sent" || prior.status === "sending") {
        return json({ sent: 0, reason: prior?.status === "sent" ? "Already delivered" : "Delivery already in progress" }, 200);
      }
      const { data: claimed, error: claimError } = await admin.from("notification_delivery_events")
        .update({ status: "sending", attempts: Number(prior.attempts ?? 0) + 1, last_error: null })
        .eq("message_id", messageId).eq("status", "failed").select("message_id").maybeSingle();
      if (claimError) throw claimError;
      if (!claimed) return json({ sent: 0, reason: "Delivery already in progress" }, 200);
    } else if (insertError) throw insertError;

    const headers: Record<string, string> = { "Content-Type": "application/json", Accept: "application/json" };
    const expoAccessToken = Deno.env.get("EXPO_ACCESS_TOKEN");
    if (expoAccessToken) headers.Authorization = `Bearer ${expoAccessToken}`;
    const payload = tokens.map((to: string) => ({
      to, sound: "default", title, body: message, channelId: "worknow-updates",
      data: { bookingId, kind: "message" },
    }));
    const response = await fetch("https://exp.host/--/api/v2/push/send", { method: "POST", headers, body: JSON.stringify(payload) });
    const result = await response.json();
    const tickets = Array.isArray(result?.data) ? result.data : [];
    const ticketErrors = tickets.filter((ticket: { status?: string }) => ticket.status !== "ok");
    if (!response.ok || ticketErrors.length) {
      const reason = JSON.stringify(ticketErrors.length ? ticketErrors : result).slice(0, 1000);
      await admin.from("notification_delivery_events").update({ status: "failed", last_error: reason })
        .eq("message_id", messageId);
      return json({ error: "Push provider rejected one or more notifications", sent: tickets.length - ticketErrors.length }, 502);
    }
    await admin.from("notification_delivery_events").update({ status: "sent", last_error: null })
      .eq("message_id", messageId);
    return json({ sent: tokens.length, result }, 200);
  } catch (error) {
    console.error("notify-booking-participant failed", error);
    return json({ error: "Notification could not be sent" }, 500);
  }
});

function json(data: unknown, status = 200) {
  return new Response(JSON.stringify(data), { status, headers: { ...cors, "Content-Type": "application/json" } });
}
