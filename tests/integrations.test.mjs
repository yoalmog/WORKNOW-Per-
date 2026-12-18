import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';

const root = process.cwd();
const read = (file) => fs.readFileSync(path.join(root, file), 'utf8');

test('GPS location is opt-in and exact coordinates are submitted through the private job RPC', () => {
  const marketplace = read('src/features/marketplace/LiveMarketplace.tsx');
  const service = read('src/lib/services/marketplace.ts');
  assert.match(marketplace, /LocationPicker locale={locale} value={jobCoordinates}/);
  assert.match(marketplace, /latitude: jobCoordinates\?\.latitude/);
  assert.match(service, /p_exact_latitude: input\.latitude/);
  assert.match(service, /p_exact_longitude: input\.longitude/);
});

test('provider GPS is written only to the private location table', () => {
  const marketplace = read('src/features/marketplace/LiveMarketplace.tsx');
  assert.match(marketplace, /from\('provider_private_locations'\)\.upsert/);
  assert.doesNotMatch(marketplace, /from\('provider_profiles'\)\.update\(\{[^}]*latitude/s);
});

test('push notifications are registered through Expo and sent only for a participant-owned chat message', () => {
  const client = read('src/lib/services/notifications.ts');
  const edge = read('supabase/functions/notify-booking-participant/index.ts');
  assert.match(client, /getExpoPushTokenAsync/);
  assert.match(client, /notification_devices/);
  assert.match(edge, /callerId !== booking\.customer_id && callerId !== booking\.provider_id/);
  assert.match(edge, /sentMessage\.sender_id !== callerId/);
  assert.match(edge, /notification_delivery_events/);
  assert.match(edge, /status: \"failed\"/);
  assert.match(edge, /status: \"sent\"/);
});

test('dispute reporting is tied to existing bookings and admin updates are RLS protected', () => {
  const ui = read('src/features/disputes/BookingDisputes.tsx');
  const admin = read('src/features/marketplace/AdminDashboard.tsx');
  const migration = read('supabase/migrations/20261218012955_worknow_v080_notifications_disputes_marketplace_payments.sql');
  assert.match(ui, /booking_id: selected/);
  assert.match(ui, /opened_by: userId/);
  assert.match(admin, /updateDispute/);
  assert.match(migration, /private\.has_role\(\(select auth\.uid\(\)\), 'admin'::app_role\)/);
});

test('Mercado Pago secrets stay server-side and payments are only approved by verified webhooks', () => {
  const checkout = read('supabase/functions/create-marketplace-checkout/index.ts');
  const webhook = read('supabase/functions/mercadopago-webhook/index.ts');
  const migration = read('supabase/migrations/20261218012955_worknow_v080_notifications_disputes_marketplace_payments.sql');
  assert.match(checkout, /provider_payment_accounts/);
  assert.match(checkout, /marketplace_fee/);
  assert.match(checkout, /MP-MKT-\$\{Deno\.env\.get\(\"MP_CLIENT_ID\"\)\}/);
  assert.match(checkout, /already been paid/);
  assert.match(webhook, /x-signature/);
  assert.match(webhook, /payment\.status === "approved"/);
  assert.match(webhook, /payment\.status === "refunded"/);
  assert.match(webhook, /status = "charged_back"/);
  const chargebackMigration = read('supabase/migrations/20261218014317_worknow_payment_chargeback_status.sql');
  assert.match(chargebackMigration, /add value if not exists 'charged_back'/);
  assert.match(migration, /revoke all on public\.provider_payment_accounts from anon, authenticated/);
  assert.match(migration, /revoke all on public\.provider_oauth_states from anon, authenticated/);
});

test('Expo app config pins SDK 58 compatible location and notifications modules with MapLibre', () => {
  const pkg = JSON.parse(read('package.json'));
  const app = JSON.parse(read('app.json'));
  assert.equal(pkg.dependencies['expo-location'], '~58.0.24');
  assert.equal(pkg.dependencies['expo-notifications'], '~58.1.12');
  assert.equal(pkg.dependencies['@maplibre/maplibre-react-native'], '11.5.2');
  assert.equal(pkg.dependencies['react-native-maps'], undefined);
  assert.equal(app.expo.version, '0.8.3');
  assert.ok(app.expo.plugins.some((plugin) => Array.isArray(plugin) && plugin[0] === 'expo-location'));
  const dynamicConfig = read('app.config.js');
  assert.match(dynamicConfig, /@maplibre\/maplibre-react-native/);
  assert.doesNotMatch(dynamicConfig, /react-native-maps|iosGoogleMapsApiKey|com\.google\.android\.geo\.API_KEY/);
});


test('foreign-key performance findings are covered by the additive index migration', () => {
  const migration = read('supabase/migrations/20261218014848_worknow_foreign_key_supporting_indexes.sql');
  assert.match(migration, /notification_delivery_events_recipient_id_idx/);
  assert.match(migration, /on public\.notification_delivery_events\(recipient_id\)/);
  assert.match(migration, /provider_oauth_states_provider_id_idx/);
  assert.match(migration, /on public\.provider_oauth_states\(provider_id\)/);
});

test('web build uses browser-safe notification adapter and native builds retain Expo push implementation', () => {
  const web = read('src/lib/services/notifications.web.ts');
  const native = read('src/lib/services/notifications.native.ts');
  assert.match(web, /registerPushDevice/);
  assert.doesNotMatch(web, /expo-notifications/);
  assert.match(native, /getExpoPushTokenAsync/);
  assert.match(read('app.config.js'), /canResolve/);
});

test('Mercado Pago OAuth callback consumes state atomically and only once', () => {
  const oauth = read('supabase/functions/mercadopago-oauth/index.ts');
  assert.match(oauth, /\.delete\(\)\.eq\("state", state\)\.gt\("expires_at", new Date\(\)\.toISOString\(\)\)/);
  assert.match(oauth, /OAuth state is invalid, expired, or already used/);
  assert.doesNotMatch(oauth, /\.select\("state,provider_id,expires_at"\)\.eq\("state", state\)/);
});

test('Mercado Pago webhook ignores stale events that would downgrade settled payments', () => {
  const webhook = read('supabase/functions/mercadopago-webhook/index.ts');
  assert.match(webhook, /select\("status"\).*external_reference/s);
  assert.match(webhook, /currentStatus === "charged_back"/);
  assert.match(webhook, /currentStatus === "refunded" && status !== "charged_back"/);
  assert.match(webhook, /currentStatus === "approved" && \["pending", "rejected"\]\.includes\(status\)/);
});
