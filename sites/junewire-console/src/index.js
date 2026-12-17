import { createRemoteJWKSet, jwtVerify } from 'jose';
import { parse } from 'csv-parse/browser/esm/sync';
import { all, count, date, HttpError, json, one, option, redirect, required, run, value, webUrl } from './http.js';
import { beginUpload, finishUpload, readMedia, removeMedia, uploadPart } from './media.js';
import { beta, builds, calendar, campaign, errorPage, home, library, post, report } from './views.js';

const CHANNELS = ['Instagram', 'TikTok', 'YouTube', 'Email', 'Website', 'Other'];
const POST_STAGES = ['Draft', 'Ready', 'Scheduled', 'Published'];
const REPORT_STAGES = ['New', 'Triaged', 'Ready to retest', 'Verified'];
const SEVERITIES = ['Normal', 'High', 'Blocker'];
const BUILD_STAGES = ['Candidate', 'Active', 'Superseded'];
const TRACKS = ['Internal testing', 'Closed testing', 'Open testing', 'Production'];
const CSV_FIELDS = ['Submitted (UTC)', 'Type', 'Report', 'Build', 'Device', 'Room or encounter', 'Tracked quest'];
const UUID = '[0-9a-f-]{36}';
const jwksCache = new Map();
const dateInNewYork = new Intl.DateTimeFormat('en-CA', {
  timeZone: 'America/New_York', year: 'numeric', month: '2-digit', day: '2-digit',
});

async function authenticate(request, env, url) {
  if (env.LOCAL_PREVIEW === '1' && ['localhost', '127.0.0.1', '[::1]'].includes(url.hostname)) return;
  const token = request.headers.get('Cf-Access-Jwt-Assertion');
  const host = env.ACCESS_TEAM_HOST;
  const audience = env.ACCESS_AUD;
  const admin = env.ADMIN_EMAIL?.trim().toLowerCase();
  if (!token || !admin || !audience || !/^[a-z0-9-]+\.cloudflareaccess\.com$/.test(host ?? '')) {
    throw new HttpError(403, 'Sign in with the approved Junewire Games account.');
  }
  const issuer = `https://${host}`;
  if (!jwksCache.has(issuer)) jwksCache.set(issuer, createRemoteJWKSet(new URL('/cdn-cgi/access/certs', issuer)));
  try {
    const { payload } = await jwtVerify(token, jwksCache.get(issuer), {
      issuer, audience, algorithms: ['RS256'], requiredClaims: ['exp', 'iat', 'email'],
    });
    if (typeof payload.email === 'string' && payload.email.toLowerCase() === admin) return;
  } catch {
    // Invalid or expired tokens get the same response as a missing token.
  }
  throw new HttpError(403, 'Sign in with the approved Junewire Games account.');
}

async function expectForm(request, limit = 32 * 1024) {
  const bytes = Number(request.headers.get('Content-Length'));
  if (!Number.isSafeInteger(bytes) || bytes < 1) throw new HttpError(400, 'The form was empty.');
  if (bytes > limit) throw new HttpError(413, 'The submission is too large.');
  return request.formData().catch(() => { throw new HttpError(400, 'That submission could not be read.'); });
}

async function find(db, table, id) {
  const row = await one(db, `SELECT * FROM ${table} WHERE id = ?`, id);
  if (!row) throw new HttpError(404, 'This record could not be found.');
  return row;
}

function filterClause(params, fields) {
  const matches = fields.map(([param, column]) => [column, params.get(param)?.trim()?.slice(0, 160)])
    .filter(([, val]) => val);
  return {
    where: matches.length ? ' WHERE ' + matches.map(([column]) => column + ' = ?').join(' AND ') : '',
    bindings: matches.map(([, val]) => val),
  };
}

function weekFrom(day) {
  const end = new Date(day + 'T12:00:00Z');
  end.setUTCDate(end.getUTCDate() + 6);
  return end.toISOString().slice(0, 10);
}

async function showHome(env, url) {
  const today = dateInNewYork.format(new Date());
  const [postRows, reportRows, counts, liveBuild] = await Promise.all([
    all(env.DB, `SELECT p.*, c.name AS campaign FROM posts p JOIN campaigns c ON c.id = p.campaign_id
      WHERE p.stage <> 'Published' AND p.publish_on <> '' AND p.publish_on <= ?
      ORDER BY p.publish_on, p.created_at LIMIT 5`, weekFrom(today)),
    all(env.DB, `SELECT * FROM reports WHERE stage <> 'Verified'
      ORDER BY CASE severity WHEN 'Blocker' THEN 0 WHEN 'High' THEN 1 ELSE 2 END, submitted_at DESC LIMIT 5`),
    one(env.DB, `SELECT
      (SELECT COUNT(*) FROM posts WHERE stage <> 'Published' AND publish_on >= ? AND publish_on <= ?) AS due,
      (SELECT COUNT(*) FROM reports WHERE stage = 'New') AS new_reports,
      (SELECT COUNT(*) FROM reports WHERE severity = 'Blocker' AND stage <> 'Verified') AS blockers`, today, weekFrom(today)),
    one(env.DB, "SELECT * FROM builds WHERE stage = 'Active' ORDER BY updated_at DESC LIMIT 1"),
  ]);
  return home({ posts: postRows, reports: reportRows, counts, liveBuild, local: env.LOCAL_PREVIEW === '1' }, url);
}

async function showMarketing(db, url) {
  const today = dateInNewYork.format(new Date());
  const [campaigns, posts] = await Promise.all([
    all(db, `SELECT c.*, COUNT(p.id) AS post_count FROM campaigns c
      LEFT JOIN posts p ON p.campaign_id = c.id GROUP BY c.id ORDER BY c.created_at DESC, c.id`),
    all(db, `SELECT p.*, c.name AS campaign, COUNT(pm.media_id) AS media_count
      FROM posts p JOIN campaigns c ON c.id = p.campaign_id LEFT JOIN post_media pm ON pm.post_id = p.id
      GROUP BY p.id ORDER BY CASE WHEN p.stage = 'Published' THEN 1 ELSE 0 END,
      CASE WHEN p.publish_on = '' THEN 1 ELSE 0 END, p.publish_on, p.created_at DESC LIMIT 120`),
  ]);
  return calendar({ campaigns, posts, today, through: weekFrom(today) }, url);
}

async function showCampaign(db, id, url) {
  const record = await find(db, 'campaigns', id);
  const posts = await all(db, `SELECT p.*, c.name AS campaign, COUNT(pm.media_id) AS media_count
    FROM posts p JOIN campaigns c ON c.id = p.campaign_id LEFT JOIN post_media pm ON pm.post_id = p.id
    WHERE p.campaign_id = ? GROUP BY p.id ORDER BY p.publish_on, p.created_at DESC`, id);
  return campaign(record, posts, CHANNELS, url);
}

async function saveCampaign(request, db, id) {
  const form = await expectForm(request);
  const fields = [required(form, 'name', 'a campaign name'), value(form, 'goal', 500),
    webUrl(form, 'destination'), date(form, 'launch_on')];
  if (!id) {
    id = crypto.randomUUID();
    await run(db, 'INSERT INTO campaigns (name, goal, destination, launch_on, id) VALUES (?, ?, ?, ?, ?)', ...fields, id);
  } else {
    await find(db, 'campaigns', id);
    await run(db, 'UPDATE campaigns SET name = ?, goal = ?, destination = ?, launch_on = ? WHERE id = ?', ...fields, id);
  }
  return redirect(`/marketing/campaign/${id}?notice=saved`);
}

async function createPost(request, db, campaignId) {
  const form = await expectForm(request);
  await find(db, 'campaigns', campaignId);
  const id = crypto.randomUUID();
  await run(db, `INSERT INTO posts (id, campaign_id, title, channel, stage, publish_on) VALUES (?, ?, ?, ?, 'Draft', ?)`,
    id, campaignId, required(form, 'title', 'a post title'), option(form, 'channel', CHANNELS), date(form, 'publish_on'));
  return redirect(`/marketing/post/${id}`);
}

async function showPost(db, id, url) {
  const row = await find(db, 'posts', id);
  const [record, attachments, available] = await Promise.all([
    find(db, 'campaigns', row.campaign_id),
    all(db, 'SELECT m.* FROM media m JOIN post_media pm ON pm.media_id = m.id WHERE pm.post_id = ? ORDER BY m.name', id),
    all(db, `SELECT id, name FROM media WHERE state = 'ready' AND id NOT IN
      (SELECT media_id FROM post_media WHERE post_id = ?) ORDER BY created_at DESC, id LIMIT 120`, id),
  ]);
  return post(row, record, attachments, available, CHANNELS, POST_STAGES, url);
}

async function savePost(request, db, id) {
  const form = await expectForm(request);
  await find(db, 'posts', id);
  const stage = option(form, 'stage', POST_STAGES);
  const publishOn = date(form, 'publish_on') || (stage === 'Published' ? dateInNewYork.format(new Date()) : '');
  const liveUrl = webUrl(form, 'live_url');
  if (stage === 'Scheduled' && !publishOn) throw new HttpError(400, 'Choose a publish date for the scheduled post.');
  if (stage === 'Published' && !liveUrl) throw new HttpError(400, 'Add the live post link to mark this post published.');
  await run(db, `UPDATE posts SET title = ?, channel = ?, stage = ?, publish_on = ?, caption = ?,
    live_url = ?, views = ?, clicks = ?, metrics_on = ? WHERE id = ?`, required(form, 'title', 'a post title'),
    option(form, 'channel', CHANNELS), stage, publishOn, value(form, 'caption', 2800), liveUrl,
    count(form, 'views'), count(form, 'clicks'), date(form, 'metrics_on'), id);
  return redirect(`/marketing/post/${id}?notice=saved`);
}

async function changeAttachment(request, db, id, detach) {
  await find(db, 'posts', id);
  const assetId = value(await expectForm(request), 'asset', 36);
  if (detach) {
    await run(db, 'DELETE FROM post_media WHERE post_id = ? AND media_id = ?', id, assetId);
  } else {
    const result = await run(db, `INSERT OR IGNORE INTO post_media (post_id, media_id)
      SELECT ?, id FROM media WHERE id = ? AND state = 'ready'`, id, assetId);
    if (!result.meta.changes && !await one(db, 'SELECT 1 FROM post_media WHERE post_id = ? AND media_id = ?', id, assetId)) {
      throw new HttpError(409, 'This asset is unavailable. Finish the upload before attaching it.');
    }
  }
  return redirect(`/marketing/post/${id}?notice=${detach ? 'detached' : 'attached'}`);
}

async function showLibrary(db, url) {
  const page = Math.max(1, Math.min(1000, parseInt(url.searchParams.get('page'), 10) || 1));
  const search = url.searchParams.get('q')?.trim().slice(0, 180) ?? '';
  const [assets, usage, draft] = await Promise.all([
    all(db, `SELECT m.*, COUNT(pm.post_id) AS attachments FROM media m
      LEFT JOIN post_media pm ON pm.media_id = m.id WHERE instr(lower(m.name), lower(?)) > 0 OR ? = ''
      GROUP BY m.id ORDER BY m.created_at DESC, m.id LIMIT 25 OFFSET ?`, search, search, (page - 1) * 24),
    one(db, 'SELECT COALESCE(SUM(bytes), 0) AS bytes FROM media'),
    url.searchParams.has('post') ? one(db, 'SELECT id, title FROM posts WHERE id = ?', url.searchParams.get('post')) : null,
  ]);
  return library(assets, usage.bytes, draft, page, search, url);
}

async function showBeta(db, url) {
  const { where, bindings } = filterClause(url.searchParams, [['build', 'build'], ['stage', 'stage']]);
  const page = Math.max(1, Math.min(1000, parseInt(url.searchParams.get('page'), 10) || 1));
  const [reports, buildFilters, currentBuild] = await Promise.all([
    all(db, `SELECT * FROM reports${where} ORDER BY CASE severity WHEN 'Blocker' THEN 0 WHEN 'High' THEN 1 ELSE 2 END,
      submitted_at DESC, id LIMIT 31 OFFSET ?`, ...bindings, (page - 1) * 30),
    all(db, "SELECT DISTINCT build FROM reports WHERE build <> '' ORDER BY build DESC LIMIT 120"),
    one(db, "SELECT * FROM builds WHERE stage = 'Active' ORDER BY updated_at DESC LIMIT 1"),
  ]);
  return beta(reports, buildFilters.map(row => row.build), REPORT_STAGES, currentBuild, page, url);
}

async function saveReport(request, db, id) {
  const form = await expectForm(request);
  await find(db, 'reports', id);
  const stage = option(form, 'stage', REPORT_STAGES);
  const retest = value(form, 'retest_build');
  if (stage === 'Ready to retest' && !retest) throw new HttpError(400, 'Enter the build to retest.');
  await run(db, `UPDATE reports SET severity = ?, stage = ?, issue_url = ?, retest_build = ?, notes = ? WHERE id = ?`,
    option(form, 'severity', SEVERITIES), stage, webUrl(form, 'issue_url'), retest, value(form, 'notes', 2400), id);
  return redirect(`/beta/report/${id}?notice=saved`);
}

async function reportId(fields) {
  const buffer = await crypto.subtle.digest('SHA-256', new TextEncoder().encode(JSON.stringify(fields)));
  return Array.from(new Uint8Array(buffer), byte => byte.toString(16).padStart(2, '0')).join('').slice(0, 36);
}

async function importReports(request, db) {
  const form = await expectForm(request, 512 * 1024 + 4096);
  const file = form.get('csv');
  if (!(file instanceof File) || !file.size || file.size > 512 * 1024) {
    throw new HttpError(400, 'Choose a feedback CSV up to 512 KB.');
  }
  let header;
  let records;
  try {
    records = parse(await file.text(), { bom: true, skip_empty_lines: true, columns: columns => {
      header = columns;
      return columns;
    } });
  } catch {
    throw new HttpError(400, 'This file could not be read as a CSV.');
  }
  if (!header || !CSV_FIELDS.slice(0, 3).every(field => header.includes(field)) || !records.length || records.length > 500) {
    throw new HttpError(400, 'Choose an inbox export containing between 1 and 500 reports.');
  }
  const maxLengths = [40, 80, 8000, 160, 160, 160, 160];
  const rows = records.map(record => CSV_FIELDS.map((field, index) => String(record[field] ?? '')
    .replace(/^'(?=\s*[=+@-]|[\t\r\n])/, '').trim().slice(0, maxLengths[index])));
  if (rows.some(row => !row[0] || !row[1] || !row[2])) throw new HttpError(400, 'Every report needs a date, type, and message.');
  let imported = 0;
  for (let offset = 0; offset < rows.length; offset += 40) {
    const statements = await Promise.all(rows.slice(offset, offset + 40).map(async fields => db.prepare(`
      INSERT OR IGNORE INTO reports
      (id, submitted_at, category, message, build, device, location, quest) VALUES (?, ?, ?, ?, ?, ?, ?, ?)`)
      .bind(await reportId(fields), ...fields)));
    const result = await db.batch(statements);
    imported += result.reduce((total, row) => total + row.meta.changes, 0);
  }
  return redirect(`/beta?notice=imported&count=${imported}`);
}

async function saveBuild(request, db) {
  const form = await expectForm(request);
  const version = required(form, 'version', 'the version and version code');
  const stage = option(form, 'stage', BUILD_STAGES);
  await run(db, `INSERT INTO builds (id, version, track, stage, notes, play_url)
    VALUES (?, ?, ?, ?, ?, ?) ON CONFLICT(version) DO UPDATE SET
    track = excluded.track, stage = excluded.stage, notes = excluded.notes, play_url = excluded.play_url,
    updated_at = CURRENT_TIMESTAMP`, crypto.randomUUID(), version, option(form, 'track', TRACKS), stage,
    value(form, 'notes', 1200), webUrl(form, 'play_url'));
  return redirect('/beta/builds?notice=saved');
}

async function dispatch(request, env, url) {
  const path = url.pathname;
  const method = request.method;
  const db = env.DB;
  let match;
  if (path.startsWith('/brand/') || ['/styles.css', '/media.js'].includes(path)) {
    if (method === 'GET' || method === 'HEAD') return env.ASSETS.fetch(request);
  }
  if (method === 'GET') {
    if (path === '/') return showHome(env, url);
    if (path === '/marketing') return showMarketing(db, url);
    if (path === '/media') return showLibrary(db, url);
    if (path === '/beta') return showBeta(db, url);
    if (path === '/beta/builds') return builds(await all(db, 'SELECT * FROM builds ORDER BY updated_at DESC LIMIT 100'), TRACKS, BUILD_STAGES, url);
    if ((match = path.match(new RegExp(`^/marketing/campaign/(${UUID})$`)))) return showCampaign(db, match[1], url);
    if ((match = path.match(new RegExp(`^/marketing/post/(${UUID})$`)))) return showPost(db, match[1], url);
    if ((match = path.match(/^\/beta\/report\/([0-9a-f]{36})$/))) {
      return report(await find(db, 'reports', match[1]), REPORT_STAGES, SEVERITIES, url);
    }
  }
  if ((method === 'GET' || method === 'HEAD') && (match = path.match(new RegExp(`^/media/file/(${UUID})$`)))) {
    return readMedia(request, env, match[1]);
  }
  if (method === 'POST' || method === 'PUT') {
    if (request.headers.get('Origin') !== url.origin) throw new HttpError(403, 'Open the console before submitting.');
    if (method === 'PUT' && (match = path.match(new RegExp(`^/api/upload/(${UUID})/part/(\\d{1,4})$`)))) {
      return uploadPart(request, env, match[1], Number(match[2]));
    }
  }
  if (method === 'POST') {
    if (path === '/marketing/campaign') return saveCampaign(request, db);
    if (path === '/beta/import') return importReports(request, db);
    if (path === '/beta/builds') return saveBuild(request, db);
    if (path === '/api/upload') {
      const length = Number(request.headers.get('Content-Length'));
      if (!Number.isSafeInteger(length) || length < 1 || length > 4096) throw new HttpError(400, 'Invalid upload request.');
      return beginUpload(request, env);
    }
    if ((match = path.match(new RegExp(`^/marketing/campaign/(${UUID})(/post)?$`)))) {
      return match[2] ? createPost(request, db, match[1]) : saveCampaign(request, db, match[1]);
    }
    if ((match = path.match(new RegExp(`^/marketing/post/(${UUID})(?:/(attach|detach))?$`)))) {
      return match[2] ? changeAttachment(request, db, match[1], match[2] === 'detach') : savePost(request, db, match[1]);
    }
    if ((match = path.match(/^\/beta\/report\/([0-9a-f]{36})$/))) return saveReport(request, db, match[1]);
    if ((match = path.match(new RegExp(`^/api/upload/(${UUID})/finish$`)))) return finishUpload(env, match[1]);
    if ((match = path.match(new RegExp(`^/media/(${UUID})/remove$`)))) return removeMedia(env, match[1]);
  }
  throw new HttpError(404, 'This page could not be found.');
}

export default {
  async fetch(request, env) {
    const url = new URL(request.url);
    let response;
    try {
      await authenticate(request, env, url);
      response = await dispatch(request, env, url);
    } catch (error) {
      const known = error instanceof HttpError;
      if (!known) console.error(error);
      const message = known ? error.message : 'Something went wrong. Try again in a moment.';
      const status = known ? error.status : 500;
      response = url.pathname.startsWith('/api/') ? json({ error: message }, status) : errorPage(status, message);
    }
    const headers = new Headers(response.headers);
    headers.set('X-Content-Type-Options', 'nosniff');
    headers.set('Referrer-Policy', 'same-origin');
    headers.set('Cache-Control', 'private, no-store');
    headers.set('Content-Security-Policy', "default-src 'self'; img-src 'self' blob:; media-src 'self' blob:; object-src 'none'; form-action 'self'; base-uri 'none'; frame-ancestors 'none'");
    return new Response(response.body, { status: response.status, statusText: response.statusText, headers });
  },
};
