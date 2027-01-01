// Local only. Use the published feedback worker checkout and Node 22.13+.
// The public form, private inbox and Junewire Console share no production data here.
import assert from 'node:assert/strict'
import { mock } from 'node:test'
import { DatabaseSync } from 'node:sqlite'
import { existsSync, readFileSync } from 'node:fs'
import { resolve } from 'node:path'
import { pathToFileURL } from 'node:url'
import triage from '../sites/junewire-console/src/index.js'

const checkout = resolve(process.argv[2] || 'sites/starborn-feedback')
assert.ok(existsSync(resolve(checkout, 'worker/index.js')),
  'Pass the feedback site source directory as the first argument. See docs/testing/ANDROID_EFFECTS_AND_BETA_FEEDBACK_2026-12-31.md.')
const uploads = !!JSON.parse(readFileSync(resolve(checkout, '.openai/hosting.json'), 'utf8')).r2
const { default: worker } = await import(pathToFileURL(resolve(checkout, 'worker/index.js')))
function database(schema) {
  const db = new DatabaseSync(':memory:')
  db.exec(readFileSync(schema, 'utf8'))
  function prepare(sql, args = []) {
    const stmt = db.prepare(sql)
    return {
      bind: (...values) => prepare(sql, values),
      all: () => ({ results: stmt.all(...args) }),
      run: () => ({ meta: stmt.run(...args) })
    }
  }
  return { db, prepare, batch: statements => statements.map(s => s.run()) }
}
const reports = database(resolve(checkout, 'drizzle/0000_feedback.sql'))
const queue = database(new URL('../sites/junewire-console/migrations/0001_console.sql', import.meta.url))
const origin = 'http://localhost'
const admin = 'owner@example.invalid'
const env = { DB: reports, FEEDBACK_OWNER_EMAIL: admin }
const request = (path, options) => worker.fetch(new Request(origin + path, options), env)
const view = path => request(path, { headers: {
  'oai-authenticated-user-id': 'local-owner', 'oai-authenticated-user-email': admin
} })
const post = values => request('/', { method: 'POST', body: new URLSearchParams(values) })
const build = '1.3.246 (330)'
const context = { build, device: 'Pixel 8a · Android 16', location: 'Pod Bay & Lift', quest: 'The Launch' }
const message = 'Pausing at “Triple Burst”, then returning.\nI saw "Weak to Shock" twice.'
const test = { ...context, source: 'combat', message, category: 'Bug',
  screenshot: 'https://example.invalid/shot.png', email: 'tester@example.invalid' }

for (const source of ['title', 'exploration', 'combat', 'link']) {
  const page = await request('/?' + new URLSearchParams({ ...context, source }))
  const html = await page.text()
  assert.equal(page.status, 200)
  assert.equal(html.includes('<details open>'), !uploads && source !== 'link')
  if (uploads) assert.match(html, /type="file" accept="image\/png,image\/jpeg,image\/webp"/)
  assert.ok(html.includes('Pod Bay &amp; Lift') && html.includes(build))
  assert.ok(html.includes('name="source" type="hidden" value="' + source + '"'))
}
for (const path of ['/inbox', '/inbox/export.csv']) {
  assert.equal((await request(path)).status, 401)
  const other = await request(path, { headers: {
    'oai-authenticated-user-id': 'other', 'oai-authenticated-user-email': 'other@example.invalid'
  } })
  assert.equal(other.status, 403)
}
for (const invalid of [{ message: ' ' }, { email: 'bad' }, { screenshot: 'http://example.invalid' }]) {
  const reply = await post({ ...test, ...invalid })
  assert.equal(reply.status, 422)
  assert.ok((await reply.text()).includes('Pod Bay &amp; Lift'))
}
assert.equal((await post({ ...test, company: 'spam' })).status, 400)
assert.equal(reports.db.prepare('SELECT COUNT(*) AS n FROM feedback').get().n, 0)
const original = env.DB
const log = mock.method(console, 'error', () => {})
try {
  env.DB = { prepare() { throw new Error('Simulated unavailable database') } }
  const failed = await post(test)
  assert.equal(failed.status, 422)
  const html = await failed.text()
  assert.ok(html.includes('Your text is still here') && html.includes('Triple Burst'))
  assert.equal(log.mock.callCount(), 1)
  assert.equal(reports.db.prepare('SELECT COUNT(*) AS n FROM feedback').get().n, 0)
} finally {
  env.DB = original
  log.mock.restore()
}

const examples = [
  test, { source: 'exploration', ...context, category: 'I got stuck', message: 'Where is the exit?' },
  { source: 'title', build, message: 'Settings' }, { message: 'I liked the music', category: 'Something I liked' },
  { source: 'link', category: 'Suggestion', message: 'More time to read.' }
]
for (const input of examples) {
  const response = await post(input)
  assert.equal(response.status, 303)
  const receipt = await request(response.headers.get('Location'))
  assert.match(await receipt.text(), /Feedback sent/)
}
const rows = reports.db.prepare('SELECT * FROM feedback ORDER BY rowid').all()
assert.equal(rows.length, examples.length)
for (const [key, value] of Object.entries(test)) assert.equal(rows[0][key], value)
assert.deepEqual(rows.map(row => row.category), examples.map(input => input.category ?? 'Uncategorized'))
assert.equal(rows[3].source, 'link')
assert.equal(rows[3].email, null)
const filter = '?' + new URLSearchParams({ build, category: 'Bug' })
const inbox = await (await view('/inbox' + filter)).text()
assert.match(inbox, /1 report</)
assert.match(inbox, /Open screenshot link/)
assert.match(inbox, /Combat pause/)
assert.doesNotMatch(inbox, /Where is the exit/)
const csv = await (await view('/inbox/export.csv')).text()
async function transfer() {
  const body = new FormData()
  body.append('csv', new File([csv], 'qa.csv', { type: 'text/csv' }))
  const req = new Request(origin + '/beta/import', { method: 'POST', headers: { origin }, body })
  req.headers.set('Content-Length', String((await req.clone().arrayBuffer()).byteLength))
  const response = await triage.fetch(req, { DB: queue, LOCAL_PREVIEW: '1' })
  assert.equal(response.status, 303)
  return new URL(response.headers.get('Location'), origin).searchParams.get('count')
}
assert.equal(await transfer(), String(examples.length))
assert.equal(await transfer(), '0')
const issue = queue.db.prepare("SELECT * FROM reports WHERE category='Bug'").get()
for (const key of ['location', 'quest', 'device', 'build', 'message']) assert.equal(issue[key], test[key])
assert.ok(!JSON.stringify(issue).includes('example.invalid'))
console.log('PASS: intake, validation, failed save, retry, receipt, private inbox, filtered results, CSV, triage import and deduplication')

// A real tiny JPEG, encoded by the browser. Test uploads only on the new site.
// Keep this check runnable against earlier, link-only versions as well.
if (uploads) {
  const jpeg = Buffer.from('/9j/4AAQSkZJRgABAQAAAQABAAD/2wBDAAMCAgICAgMCAgIDAwMDBAYEBAQEBAgGBgUGCQgKCgkICQkKDA8MCgsOCwkJDRENDg8QEBEQCgwSExIQEw8QEBD/2wBDAQMDAwQDBAgEBAgQCwkLEBAQEBAQEBAQEBAQEBAQEBAQEBAQEBAQEBAQEBAQEBAQEBAQEBAQEBAQEBAQEBAQEBD/wAARCAACAAIDASIAAhEBAxEB/8QAFQABAQAAAAAAAAAAAAAAAAAAAAn/xAAUEAEAAAAAAAAAAAAAAAAAAAAA/8QAFAEBAAAAAAAAAAAAAAAAAAAAAP/EABQRAQAAAAAAAAAAAAAAAAAAAAD/2gAMAwEAAhEDEQA/AJVAA//Z', 'base64')
  const files = new Map()
  const store = env.BUCKET = {
    async put(key, bytes) { files.set(key, bytes); return { key } },
    async get(key) { return files.has(key) ? { body: files.get(key) } : null },
    async delete(key) { files.delete(key) }
  }
  function send(files, fields = {}) {
    const body = new FormData()
    for (const [k, v] of Object.entries({ ...context, message, source: 'combat', ...fields })) body.set(k, v)
    for (const bytes of files) body.append('photo', new File([bytes], 'private-name.jpg', { type: 'image/jpeg' }))
    return request('/', { method: 'POST', headers: { Accept: 'application/json' }, body })
  }
  const count = () => reports.db.prepare("SELECT COUNT(*) AS n FROM feedback WHERE screenshot = 'upload'").get().n
  assert.equal((await send([jpeg], { company: 'spam' })).status, 400)
  assert.equal((await send([jpeg], { message: ' ' })).status, 422)
  assert.equal((await send([jpeg], { screenshot: test.screenshot })).status, 422)
  assert.equal((await send([jpeg, jpeg])).status, 422)
  assert.equal((await send(['<!DOCTYPE html>'])).status, 422)
  assert.equal((await send([jpeg.subarray(0, -5)])).status, 422)
  assert.equal((await send([Buffer.alloc(4 * 1024 * 1024)])).status, 413)
  assert.equal(files.size, 0)
  const silence = mock.method(console, 'error', () => {})
  try {
    env.BUCKET = { async put() { throw new Error('storage offline') } }
    assert.match((await (await send([jpeg])).json()).error, /screenshot/)
    assert.equal(count(), 0)
    assert.equal((await (await send([])).json()).sent, true)
    env.BUCKET = store
    env.DB = { prepare() { throw new Error('database offline') } }
    assert.match((await (await send([jpeg])).json()).error, /text is still here/)
    assert.equal(files.size, 0)
    assert.equal(count(), 0)
  } finally {
    env.DB = original
    env.BUCKET = store
    silence.mock.restore()
  }
  assert.equal((await (await send([jpeg])).json()).sent, true)
  assert.equal(files.size, 1)
  assert.equal(count(), 1)
  const html = await (await view('/inbox')).text()
  const path = html.match(/href="(\/inbox\/screenshots\/[a-f0-9-]+)"/)[1]
  assert.doesNotMatch(html, /private-name/)
  assert.equal((await request(path)).status, 401)
  assert.equal((await request(path, { headers: {
    'oai-authenticated-user-id': 'other', 'oai-authenticated-user-email': 'other@example.invalid'
  } })).status, 403)
  const attachment = await view(path)
  assert.match(attachment.headers.get('cache-control'), /no-store/)
  assert.equal(attachment.headers.get('content-type'), 'image/jpeg')
  assert.deepEqual(Buffer.from(await attachment.arrayBuffer()), jpeg)
  assert.ok((await (await view('/inbox/export.csv')).text()).includes(origin + path))
  files.clear()
  assert.equal((await view(path)).status, 404)
  console.log('PASS: multipart intake, invalid images, storage failure, cleanup, private screenshot, export and text-only fallback')
}
