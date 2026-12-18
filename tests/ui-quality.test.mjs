import test from 'node:test';
import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
import { fileURLToPath } from 'node:url';
import { dirname, resolve } from 'node:path';

const root = resolve(dirname(fileURLToPath(import.meta.url)), '..');
const read = (path) => readFile(resolve(root, path), 'utf8');

function luminance(hex) {
  const rgb = [1, 3, 5].map((index) => parseInt(hex.slice(index, index + 2), 16) / 255);
  const linear = rgb.map((value) => value <= 0.04045 ? value / 12.92 : ((value + 0.055) / 1.055) ** 2.4);
  return 0.2126 * linear[0] + 0.7152 * linear[1] + 0.0722 * linear[2];
}

function contrast(first, second) {
  const a = luminance(first);
  const b = luminance(second);
  return (Math.max(a, b) + 0.05) / (Math.min(a, b) + 0.05);
}

test('UI code uses SVG icons instead of emoji iconography', async () => {
  const app = await read('App.tsx');
  const icon = await read('src/components/Icon.tsx');
  const emoji = /\p{Extended_Pictographic}/u;
  assert.equal(emoji.test(app), false, 'App.tsx should not use emoji as UI icons');
  assert.equal(emoji.test(icon), false, 'Icon component should use vector paths, not emoji');
  assert.match(app, /from '\.\/src\/components\/Icon'/);
});

test('light and dark semantic text/action colors meet WCAG AA contrast', async () => {
  const tokens = await read('src/theme/tokens.ts');
  const light = tokens.match(/color:\\s*{([\\s\\S]*?)\\n\\s*},\\s*dark:/)?.[1];
  const dark = tokens.match(/dark:\\s*{([\\s\\S]*?)\\n\\s*},\\s*radius:/)?.[1];
  assert.ok(light, 'Light semantic palette must exist');
  assert.ok(dark, 'Dark semantic palette must exist');

  for (const [label, palette, background] of [
    ['light', light, '#FFFFFF'],
    ['dark', dark, '#121C2D'],
  ]) {
    const colors = [...palette.matchAll(/(ink|inkMuted|inkSubtle|primary): '#([0-9A-Fa-f]{6})'/g)];
    assert.equal(colors.length, 4, `Expected all four semantic text/action tokens in ${label} palette`);
    for (const [, name, hex] of colors) {
      assert.ok(contrast(`#${hex}`, background) >= 4.5, `${label} ${name} must meet 4.5:1 contrast`);
    }
  }
});

test('new jobs are not pre-assigned; provider action claims priority explicitly', async () => {
  const app = await read('App.tsx');
  assert.match(app, /status: 'searching',\s*activeProvider: null/);
  assert.match(app, /const takePriority = \(\) =>/);
  assert.match(app, /status: 'candidate_pending', activeProvider: PROVIDERS\[0\]/);
  assert.match(app, /setSeconds\(120\)/);
});

test('payment demo clearly says it does not charge customers', async () => {
  const app = await read('App.tsx');
  assert.match(app, /no se realizan cargos|no se realizará ningún cargo|No charge will be made|No se realizó ningún cargo/i);
  assert.match(app, /Digital payment is a demo only|Pago digital es solo una demostración|paymentMock/);
});

test('design system includes required page-level override documents', async () => {
  const [master, home, create, acceptance] = await Promise.all([
    read('design-system/worknow-peru/MASTER.md'),
    read('design-system/worknow-peru/pages/home.md'),
    read('design-system/worknow-peru/pages/create-job.md'),
    read('design-system/worknow-peru/pages/acceptance.md'),
  ]);
  assert.match(master, /Minimal \/ Clean/);
  assert.match(home, /Hero/);
  assert.match(create, /PEN offer price/);
  assert.match(acceptance, /120-second/);
});

test('real authentication is opt-in and requires configured Supabase credentials', async () => {
  const [app, env, auth] = await Promise.all([
    read('App.tsx'), read('.env.example'), read('src/lib/supabase.ts'),
  ]);
  assert.match(env, /EXPO_PUBLIC_ENABLE_AUTH=true/);
  assert.match(env, /https:\/\/ltvsccliqkflnuavpwvk\.supabase\.co/);
  assert.match(app, /process\.env\.EXPO_PUBLIC_ENABLE_AUTH === 'true' && isSupabaseConfigured/);
  assert.match(auth, /EXPO_PUBLIC_SUPABASE_PUBLISHABLE_KEY/);
  assert.doesNotMatch(env, /^(?!#).*EXPO_PUBLIC_(?:SERVICE_ROLE|SECRET_KEY|ACCESS_TOKEN)/m);
});

test('authentication supports Spanish, English and Hebrew before sign-in', async () => {
  const screens = await read('src/features/auth/AuthScreens.tsx');
  assert.match(screens, /es: \{/);
  assert.match(screens, /en: \{/);
  assert.match(screens, /he: \{/);
  assert.match(screens, /onLocaleChange/);
  assert.match(screens, /accessibilityRole="tab"/);
});

test('sign-up does not let the client assign provider or admin roles', async () => {
  const authService = await read('src/lib/services/auth.ts');
  const migration = await read('supabase/reference-migrations/20261217000100_worknow_core.sql');
  assert.match(authService, /full_name: input\.fullName\.trim\(\)/);
  assert.match(authService, /preferred_language: input\.locale/);
  assert.doesNotMatch(authService, /role:\s*['"](provider|admin)['"]/);
  assert.match(migration, /values \(new\.id, 'customer'\)/);
});

test('authenticated users enter the live Supabase marketplace after sign-in', async () => {
  const [app, live] = await Promise.all([read('App.tsx'), read('src/features/marketplace/LiveMarketplace.tsx')]);
  assert.match(app, /import \{ LiveMarketplace \}/);
  assert.match(app, /<LiveMarketplace\s+session=\{session\}/);
  assert.match(live, /client\.from\('categories'\)/);
  assert.match(live, /client\.from\('jobs'\)/);
  assert.match(live, /createJob\(/);
});

test('live job assignment uses server priority and customer approval RPCs', async () => {
  const [live, service] = await Promise.all([
    read('src/features/marketplace/LiveMarketplace.tsx'),
    read('src/lib/services/marketplace.ts'),
  ]);
  assert.match(live, /claimJobPriority\(item\.id\)/);
  assert.match(live, /approveJobCandidate\(item\.id\)/);
  assert.match(live, /rejectJobCandidate\(item\.id\)/);
  assert.match(service, /runRpc\('claim_job_priority'/);
  assert.match(service, /runRpc\('approve_job_candidate'/);
  assert.match(service, /runRpc\('reject_job_candidate'/);
});

test('live professional access is role-gated and application review is not self-assigned', async () => {
  const [live, auth] = await Promise.all([
    read('src/features/marketplace/LiveMarketplace.tsx'),
    read('src/lib/services/auth.ts'),
  ]);
  assert.match(live, /roles\.includes\('provider'\)/);
  assert.match(live, /provider_applications'\)\.insert/);
  assert.match(live, /approval_state !== 'verified'/);
  assert.doesNotMatch(auth, /role:\s*['"](?:provider|admin)['"]/);
});

test('admin dashboard is role-gated and uses server-side moderation RPCs', async () => {
  const [live, admin] = await Promise.all([
    read('src/features/marketplace/LiveMarketplace.tsx'),
    read('src/features/marketplace/AdminDashboard.tsx'),
  ]);
  assert.match(live, /const hasAdminRole = roles\.includes\('admin'\)/);
  assert.match(live, /activeTab === 'admin' && hasAdminRole/);
  assert.match(admin, /rpc\('review_provider_application'/);
  assert.match(admin, /rpc\('set_provider_approval_state'/);
  assert.doesNotMatch(admin, /from\('user_roles'\)\.insert|role:\s*['"]admin['"]/);
});

test('admin dashboard does not bypass RLS or process real payments', async () => {
  const admin = await read('src/features/marketplace/AdminDashboard.tsx');
  assert.match(admin, /from\('provider_applications'\)/);
  assert.match(admin, /from\('provider_profiles'\)/);
  assert.match(admin, /from\('payments'\)/);
  assert.doesNotMatch(admin, /service_role|SUPABASE_SECRET_KEY|createSignedUrl|paymentIntent|chargeCustomer/i);
  assert.match(admin, /No procesa cobros ni transferencias|does not process charges or transfers/);
});

test('booking chat is scoped to confirmed booking participants and uses Supabase Realtime', async () => {
  const [live, chat, migration] = await Promise.all([
    read('src/features/marketplace/LiveMarketplace.tsx'),
    read('src/features/marketplace/BookingChat.tsx'),
    read('supabase/reference-migrations/20261217000100_worknow_core.sql'),
  ]);
  assert.match(live, /activeTab === 'chat'/);
  assert.match(live, /<BookingChat client=\{client\} bookings=\{bookings\} userId=\{userId\}/);
  assert.match(chat, /from\('messages'\)/);
  assert.match(chat, /sender_id: userId/);
  assert.match(chat, /postgres_changes/);
  assert.match(chat, /filter: `booking_id=eq\.\$\{selectedId\}`/);
  assert.match(migration, /messages_read_booking_participants/);
  assert.match(migration, /messages_insert_booking_participant/);
});
