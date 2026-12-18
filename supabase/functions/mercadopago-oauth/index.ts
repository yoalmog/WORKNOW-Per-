import "jsr:@supabase/functions-js/edge-runtime.d.ts";
import { createClient } from "npm:@supabase/supabase-js@2";

const cors = { "Access-Control-Allow-Origin": "*", "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type", "Access-Control-Allow-Methods": "POST, GET, OPTIONS" };

Deno.serve(async (req: Request) => {
  if (req.method === "OPTIONS") return new Response("ok", { headers: cors });
  const url = Deno.env.get("SUPABASE_URL")!;
  const serviceKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")!;
  const clientId = Deno.env.get("MP_CLIENT_ID");
  const clientSecret = Deno.env.get("MP_CLIENT_SECRET");
  const redirectUri = Deno.env.get("MP_REDIRECT_URI") ?? `${url}/functions/v1/mercadopago-oauth`;
  if (!clientId || !clientSecret) return json({ error: "Mercado Pago marketplace credentials are not configured." }, 503);

  const admin = createClient(url, serviceKey, { auth: { persistSession: false, autoRefreshToken: false } });

  if (req.method === "GET") {
    const callback = new URL(req.url);
    const code = callback.searchParams.get("code");
    const state = callback.searchParams.get("state");
    if (!code || !state) return json({ error: "Missing OAuth code or state." }, 400);
    // Consume the state atomically before exchanging the authorization code.
    // A concurrent/replayed callback can therefore never use the same state twice.
    const { data: stateRow, error: stateError } = await admin.from("provider_oauth_states")
      .delete().eq("state", state).gt("expires_at", new Date().toISOString())
      .select("provider_id").maybeSingle();
    if (stateError || !stateRow) return json({ error: "OAuth state is invalid, expired, or already used." }, 400);

    const tokenResponse = await fetch("https://api.mercadopago.com/oauth/token", {
      method: "POST",
      headers: { Accept: "application/json", "Content-Type": "application/x-www-form-urlencoded" },
      body: new URLSearchParams({ client_id: clientId, client_secret: clientSecret, grant_type: "authorization_code", code, redirect_uri: redirectUri, state }),
    });
    const tokenData = await tokenResponse.json();
    if (!tokenResponse.ok || !tokenData.access_token || !tokenData.refresh_token || !tokenData.user_id) {
      console.error("Mercado Pago OAuth exchange failed", tokenData.error ?? tokenResponse.status);
      return json({ error: "Mercado Pago authorization could not be completed." }, 502);
    }
    const { error: saveError } = await admin.from("provider_payment_accounts").upsert({
      provider_id: stateRow.provider_id,
      mp_user_id: String(tokenData.user_id),
      access_token: tokenData.access_token,
      refresh_token: tokenData.refresh_token,
      token_expires_at: new Date(Date.now() + Number(tokenData.expires_in ?? 15552000) * 1000).toISOString(),
      live_mode: Boolean(tokenData.live_mode),
      updated_at: new Date().toISOString(),
    }, { onConflict: "provider_id" });
    if (saveError) throw saveError;
    return Response.redirect(Deno.env.get("WORKNOW_OAUTH_RETURN_URL") ?? "worknow://payment-connected", 302);
  }

  if (req.method !== "POST") return json({ error: "Method not allowed" }, 405);
  const authHeader = req.headers.get("Authorization");
  if (!authHeader?.startsWith("Bearer ")) return json({ error: "Unauthorized" }, 401);
  const auth = createClient(url, Deno.env.get("SUPABASE_ANON_KEY")!, { global: { headers: { Authorization: authHeader } } });
  const { data: authData, error: authError } = await auth.auth.getUser();
  if (authError || !authData.user) return json({ error: "Unauthorized" }, 401);

  const { data: role } = await admin.from("user_roles").select("role").eq("user_id", authData.user.id).eq("role", "provider").maybeSingle();
  const { data: profile } = await admin.from("provider_profiles").select("approval_state").eq("user_id", authData.user.id).maybeSingle();
  if (!role || profile?.approval_state !== "verified") return json({ error: "Only verified professionals can connect a payout account." }, 403);

  const stateBytes = crypto.getRandomValues(new Uint8Array(24));
  const state = Array.from(stateBytes, (b) => b.toString(16).padStart(2, "0")).join("");
  const { error: stateInsertError } = await admin.from("provider_oauth_states").insert({
    state, provider_id: authData.user.id, expires_at: new Date(Date.now() + 10 * 60 * 1000).toISOString(),
  });
  if (stateInsertError) throw stateInsertError;
  const authorize = new URL("https://auth.mercadopago.com.pe/authorization");
  authorize.searchParams.set("client_id", clientId);
  authorize.searchParams.set("response_type", "code");
  authorize.searchParams.set("platform_id", "mp");
  authorize.searchParams.set("redirect_uri", redirectUri);
  authorize.searchParams.set("state", state);
  return json({ authorization_url: authorize.toString() });
});

function json(data: unknown, status = 200) {
  return new Response(JSON.stringify(data), { status, headers: { ...cors, "Content-Type": "application/json" } });
}
