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
  assert.equal(html.includes('<details open>'), source !== 'link')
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
