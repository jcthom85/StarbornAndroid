import assert from 'node:assert/strict';
import { spawn, spawnSync } from 'node:child_process';
import { once } from 'node:events';
import { mkdtemp, rm } from 'node:fs/promises';
import { createServer } from 'node:net';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import { after, before, test } from 'node:test';
import { setTimeout } from 'node:timers/promises';

const wrangler = './node_modules/.bin/wrangler';
const settings = { ...process.env, CI: 'true', WRANGLER_SEND_METRICS: 'false', WRANGLER_HIDE_BANNER: 'true' };
let state;
let worker;
let origin;

before(async () => {
  state = await mkdtemp(join(tmpdir(), 'junewire-workflows-'));
  const migration = spawnSync(wrangler, ['d1', 'migrations', 'apply', 'DB', '--local', '--persist-to', state], {
    env: settings, encoding: 'utf8',
  });
  assert.equal(migration.status, 0, migration.stdout + migration.stderr);
  const portProbe = createServer().listen(0, '127.0.0.1');
  await once(portProbe, 'listening');
  const { port } = portProbe.address();
  await new Promise((resolve, reject) => portProbe.close(error => error ? reject(error) : resolve()));
  origin = 'http://127.0.0.1:' + port;
  worker = spawn(wrangler, ['dev', '--ip', '127.0.0.1', '--port', String(port),
    '--persist-to', state, '--var', 'LOCAL_PREVIEW:1'], { env: settings, stdio: ['ignore', 'pipe', 'pipe'] });
  let logs = '';
  worker.stdout.on('data', data => { logs = (logs + data).slice(-4000); });
  worker.stderr.on('data', data => { logs = (logs + data).slice(-4000); });
  for (let attempt = 0; attempt < 80; attempt += 1) {
    const ready = await fetch(origin).catch(() => null);
    if (ready?.ok) return;
    if (worker.exitCode !== null) break;
    await setTimeout(250);
  }
  assert.fail('Worker did not start:\n' + logs);
});

after(async () => {
  if (worker && worker.exitCode === null) {
    const exited = once(worker, 'exit');
    worker.kill('SIGTERM');
    await exited;
  }
  if (state) await rm(state, { recursive: true, force: true });
});

function request(path, init = {}) {
  return fetch(origin + path, { redirect: 'manual', ...init, headers: { Origin: origin, ...init.headers } });
}

async function verify(response, status) {
  assert.equal(response.status, status, response.status === status ? undefined : await response.text());
  return response;
}

async function form(path, fields, status = 303) {
  const data = fields instanceof FormData ? fields : new URLSearchParams(fields);
  const response = await verify(await request(path, { method: 'POST', body: data }), status);
  return response.headers.get('Location');
}

function uploadInfo(meta) {
  return request('/api/upload', {
    method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(meta),
  });
}

test('a draft keeps its staged video through resumed multipart upload, preview, and publication', async () => {
  const campaign = (await form('/marketing/campaign', {
    name: 'Smoke campaign', goal: 'Test the opening clip', destination: 'https://junewiregames.com/',
  })).split('?')[0];
  const post = await form(campaign + '/post', { title: 'Stability Break smoke test', channel: 'YouTube', publish_on: '2027-01-01' });
  const length = 8 * 1024 * 1024 + 5;
  const meta = { name: 'stability-break.mp4', size: length, fingerprint: 'a'.repeat(64) };
  const first = await (await verify(await uploadInfo(meta), 200)).json();
  const upload = '/api/upload/' + first.id;
  await verify(await request(upload + '/part/1', { method: 'PUT', body: new Uint8Array(first.partBytes).fill(42) }), 200);
  const resumed = await (await verify(await uploadInfo(meta), 200)).json();
  assert.equal(resumed.id, first.id);
  assert.deepEqual(resumed.parts, [1]);
  await verify(await request(upload + '/finish', { method: 'POST' }), 409);
  await verify(await request(upload + '/part/2', { method: 'PUT', body: new Uint8Array([3, 1, 4, 1, 5]) }), 200);
  await verify(await request(upload + '/finish', { method: 'POST' }), 200);
  await verify(await request(upload + '/finish', { method: 'POST' }), 200);
  const tail = await verify(await request('/media/file/' + first.id, { headers: { Range: 'bytes=-6' } }), 206);
  assert.equal(tail.headers.get('Content-Range'), `bytes ${length - 6}-${length - 1}/${length}`);
  assert.deepEqual([...new Uint8Array(await tail.arrayBuffer())], [42, 3, 1, 4, 1, 5]);
  await form(post + '/attach', { asset: first.id });
  await form('/media/' + first.id + '/remove', {}, 409);
  await form(post, { title: 'Stability Break smoke test', channel: 'YouTube',
    stage: 'Published', publish_on: '2027-01-01', live_url: 'https://www.youtube.com/', views: '120', clicks: '4' });
  const saved = await (await request(post)).text();
  assert.match(saved, /stability-break\.mp4/);
  assert.match(saved, /utm_source=youtube/);
  assert.match(await (await request('/marketing')).text(), /120 views · 4 clicks/);
  await form(post + '/detach', { asset: first.id });
  await form('/media/' + first.id + '/remove', { confirmed: '1' });
  await verify(await request('/media/file/' + first.id), 404);
});

test('upload reservations enforce the size cap and can be discarded', async () => {
  const pending = await Promise.all(Array.from({ length: 9 }, async (_, index) => {
    const meta = { name: `reservation-${index}.mp4`, size: 1_000_000_000, fingerprint: (index + 1).toString(16).repeat(64) };
    const response = await uploadInfo(meta);
    return response.status === 409 ? null : (await verify(response, 200)).json();
  }));
  assert.equal(pending.filter(Boolean).length, 8);
  for (const asset of pending.filter(Boolean)) {
    await form('/media/' + asset.id + '/remove', { confirmed: '1' });
  }
});

test('reimporting tester feedback preserves triage and the retest build', async () => {
  const csv = 'Submitted (UTC),Type,Report,Build,Device,Room or encounter,Tracked quest,Reply email\r\n' +
    '2027-01-01 16:05:00,Bug,"Resume hangs, then I lose input.",RC-2,Pixel,Workshop,Shift Clearance,test@example.com\r\n';
  const data = new FormData();
  data.set('csv', new File([csv], 'hold-the-stars-feedback.csv', { type: 'text/csv' }));
  assert.match(await form('/beta/import', data), /count=1/);
  const queue = await (await request('/beta')).text();
  const route = queue.match(/href="(\/beta\/report\/[a-f0-9]{36})"/)?.[1];
  assert.ok(route);
  await form(route, { severity: 'Blocker', stage: 'Ready to retest', retest_build: 'RC-3', notes: 'Verify from a Workshop save.' });
  assert.match(await form('/beta/import', data), /count=0/);
  const report = await (await request(route)).text();
  assert.match(report, /Verify from a Workshop save/);
  assert.match(report, /value="RC-3"/);
  assert.doesNotMatch(report, /test@example.com/);
});

test('mutation requests require the console origin', async () => {
  await verify(await request('/marketing/campaign', {
    method: 'POST', headers: { Origin: 'https://elsewhere.example' }, body: new URLSearchParams({ name: 'Invalid' }),
  }), 403);
});
