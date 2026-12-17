import { MEDIA_CAPACITY } from './media.js';

const INBOX = 'https://starborn-beta-feedback.jasonthomas-dev.chatgpt.site/inbox';
const NAV = [
  ['/', 'Overview'], ['/marketing', 'Marketing'], ['/media', 'Media library'], ['/beta', 'Beta'],
];
const DATE = new Intl.DateTimeFormat('en-US', { month: 'short', day: 'numeric', timeZone: 'UTC' });
const NUMBER = new Intl.NumberFormat('en-US');
const NOTES = {
  saved: 'Changes saved.', attached: 'Asset attached.', detached: 'Asset detached.',
  removed: 'Asset removed.', uploaded: 'Files staged.',
};
const STAGE_STYLES = {
  Blocker: 'red', High: 'gold', Published: 'green', Verified: 'green', Ready: 'cyan',
  'Ready to retest': 'cyan', Active: 'green', New: 'cyan', Scheduled: 'gold',
};

function h(value) {
  return String(value ?? '').replace(/[&<>"']/g, c => ({
    '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;',
  })[c]);
}

function day(value) {
  if (!value) return '';
  const parsed = new Date(value.slice(0, 10) + 'T12:00:00Z');
  return Number.isNaN(parsed.getTime()) ? h(value) : DATE.format(parsed);
}

function bytes(value) {
  if (value >= 1e9) return `${(value / 1e9).toFixed(2)} GB`;
  if (value >= 1e6) return `${(value / 1e6).toFixed(1)} MB`;
  if (value >= 1e3) return `${Math.round(value / 1e3)} KB`;
  return `${value} B`;
}

function notice(url) {
  if (!url) return '';
  const kind = url.searchParams.get('notice');
  if (kind === 'imported') {
    const count = Number(url.searchParams.get('count')) || 0;
    return `<p class="notice" role="status">${count} new ${count === 1 ? 'report' : 'reports'} imported.</p>`;
  }
  return Object.hasOwn(NOTES, kind) ? `<p class="notice" role="status">${NOTES[kind]}</p>` : '';
}

function layout(title, active, body, url, script = false, status = 200) {
  return new Response(`<!doctype html>
<html lang="en">
<head>
  <meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1">
  <title>${h(title)} | Junewire Studio Console</title><link rel="stylesheet" href="/styles.css">
  ${script ? '<script src="/media.js" type="module"></script>' : ''}
</head>
<body>
  <a class="skip" href="#main">Skip to content</a>
  <header class="topbar"><a href="/" aria-label="Junewire Studio Console home"><img src="/brand/junewire.png" width="140" alt="Junewire Games"></a><span>Studio Console</span></header>
  <div class="shell">
    <aside class="sidebar"><nav aria-label="Studio workspaces">
      ${NAV.map(([path, label]) => `<a href="${path}"${active === path ? ' aria-current="page"' : ''}>${label}</a>`).join('')}
    </nav><span class="sidebar-footer">Hold the Stars</span></aside>
    <main id="main">${notice(url)}${body}</main>
  </div>
</body>
</html>`, { status, headers: { 'Content-Type': 'text/html; charset=utf-8' } });
}

function title(name, subtitle = '', action = '') {
  return `<header class="page-title"><div><h1>${h(name)}</h1>${subtitle ? `<p>${h(subtitle)}</p>` : ''}</div>${action}</header>`;
}

function badge(label) {
  return `<span class="pill ${STAGE_STYLES[label] ?? ''}">${h(label)}</span>`;
}

function empty(message) {
  return `<p class="empty">${h(message)}</p>`;
}

function external(url, label) {
  return url ? `<a href="${h(url)}" target="_blank" rel="noopener noreferrer">${h(label)} <span aria-hidden="true">↗</span></a>` : '';
}

function input(label, name, current = '', attributes = '') {
  return `<label>${h(label)}<input name="${name}" value="${h(current)}" ${attributes}></label>`;
}

function select(label, name, options, selected, placeholder = '') {
  return `<label>${h(label)}<select name="${name}">
    ${placeholder ? `<option value="">${h(placeholder)}</option>` : ''}
    ${options.map(option => {
      const [value, text] = Array.isArray(option) ? option : [option, option];
      return `<option value="${h(value)}"${value === selected ? ' selected' : ''}>${h(text)}</option>`;
    }).join('')}</select></label>`;
}

function textarea(label, name, current = '', attributes = '') {
  return `<label>${h(label)}<textarea name="${name}" ${attributes}>${h(current)}</textarea></label>`;
}

function panel(heading, contents, action = '') {
  return `<section class="panel"><header class="panel-heading"><h2>${h(heading)}</h2>${action}</header>${contents}</section>`;
}

function postList(posts, emptyText) {
  if (!posts.length) return empty(emptyText);
  return `<ul class="rows">${posts.map(item => `<li><div>
    <a class="row-title" href="/marketing/post/${h(item.id)}">${h(item.title)}</a>
    <small>${h(item.channel)} · ${h(item.campaign)}${item.publish_on ? ` · ${day(item.publish_on)}` : ''}</small>
    ${item.stage === 'Published' && (item.views !== null || item.clicks !== null)
      ? `<small>${item.views === null ? '' : NUMBER.format(item.views) + ' views'}${item.views !== null && item.clicks !== null ? ' · ' : ''}${item.clicks === null ? '' : NUMBER.format(item.clicks) + ' clicks'}${item.metrics_on ? ' · ' + day(item.metrics_on) : ''}</small>` : ''}
    </div>${badge(item.stage)}</li>`).join('')}</ul>`;
}

function reportList(reports, emptyText) {
  if (!reports.length) return empty(emptyText);
  return `<ul class="rows">${reports.map(item => `<li><div>
    <a class="row-title report-title" href="/beta/report/${h(item.id)}">${h(item.message)}</a>
    <small>${h([item.category, item.build, item.location].filter(Boolean).join(' · '))}</small>
    </div><div class="badges">${item.severity !== 'Normal' ? badge(item.severity) : ''}${badge(item.stage)}</div></li>`).join('')}</ul>`;
}

export function home({ posts, reports, counts, liveBuild, local }, url) {
  return layout('Overview', '/', `
    <section class="hero">
      <div class="hero-copy"><p class="eyebrow">${local ? 'Local workspace' : 'Studio workspace'}</p>
        <h1>Studio overview</h1>
        <p>${liveBuild ? `${h(liveBuild.track)} · ${h(liveBuild.version)}` : 'Hold the Stars · Android private beta'}</p>
        <div class="actions"><a class="button primary" href="/marketing">Plan a post</a><a class="button secondary" href="/beta">Review feedback</a></div>
      </div>
      <img src="/brand/nova.jpg" alt="Hold the Stars artwork featuring Nova" width="1024" height="500">
    </section>
    <dl class="stats">
      <div><dt>Posts in the next 7 days</dt><dd>${counts.due}</dd></div>
      <div><dt>New beta reports</dt><dd>${counts.new_reports}</dd></div>
      <div><dt>Open release blockers</dt><dd>${counts.blockers}</dd></div>
    </dl>
    <div class="two-columns">${panel('Publishing queue', postList(posts, 'Schedule a draft to see it here.'), '<a href="/marketing">Marketing calendar</a>')}
    ${panel('Beta review queue', reportList(reports, 'Import feedback from the beta inbox to start triage.'), '<a href="/beta">Beta workspace</a>')}</div>
  `, url);
}

function campaignFields(record = {}) {
  return `<div class="field-grid">
    ${input('Campaign name', 'name', record.name, 'required maxlength="200"')}
    ${input('Milestone date', 'launch_on', record.launch_on, 'type="date"')}
  </div>
  ${input('Destination URL', 'destination', record.destination, 'type="url" placeholder="https://…"')}
  ${textarea('Goal', 'goal', record.goal, 'rows="2" maxlength="500"')}`;
}

export function calendar({ campaigns, posts, today, through }, url) {
  const upcoming = posts.filter(item => item.stage !== 'Published');
  const current = upcoming.filter(item => item.publish_on && item.publish_on <= through);
  const later = upcoming.filter(item => !item.publish_on || item.publish_on > through);
  const published = posts.filter(item => item.stage === 'Published')
    .sort((a, b) => (b.publish_on || b.created_at).localeCompare(a.publish_on || a.created_at));
  const campaignList = campaigns.length ? `<ul class="rows">${campaigns.map(item => `<li><div>
    <a class="row-title" href="/marketing/campaign/${h(item.id)}">${h(item.name)}</a>
    <small>${item.launch_on ? day(item.launch_on) + ' · ' : ''}${item.post_count} ${item.post_count === 1 ? 'post' : 'posts'}</small>
    </div></li>`).join('')}</ul>` : empty('Create a campaign for your next milestone.');
  return layout('Marketing', '/marketing', `
    ${title('Marketing', 'Campaigns, publishing dates, and results.')}
    <div class="work-grid"><div class="stack">
      ${panel(`Publishing calendar · ${day(today)}–${day(through)}`, postList(current, 'No posts due in this window.'))}
      ${panel('Later and unscheduled', postList(later, 'No later drafts.'))}
      ${panel('Published posts', postList(published, 'Published posts and their results appear here.'))}
    </div><div class="stack">
      ${panel('Campaigns', campaignList)}
      ${panel('New campaign', `<form method="post" action="/marketing/campaign">${campaignFields()}
        <button class="primary">Create campaign</button></form>`)}
    </div></div>`, url);
}

export function campaign(record, posts, channels, url) {
  return layout(record.name, '/marketing', `
    <a class="back" href="/marketing">← Marketing</a>
    ${title(record.name, record.goal)}
    <div class="work-grid"><div class="stack">
      ${panel('Campaign posts', postList(posts, 'Add a draft to start planning this campaign.'))}
      ${panel('New post', `<form method="post" action="/marketing/campaign/${h(record.id)}/post">
        ${input('Post title', 'title', '', 'required maxlength="200"')}
        <div class="field-grid">${select('Channel', 'channel', channels)}${input('Publish date', 'publish_on', '', 'type="date"')}</div>
        <button class="primary">Create draft</button></form>`)}
    </div><div>${panel('Campaign details', `<form method="post" action="/marketing/campaign/${h(record.id)}">
      ${campaignFields(record)}<button class="primary">Save campaign</button></form>`)}</div></div>`, url);
}

function mediaPreview(asset) {
  const src = `/media/file/${h(asset.id)}`;
  return asset.mime.startsWith('video/')
    ? `<video controls preload="none" playsinline aria-label="${h(asset.name)}"><source src="${src}" type="${h(asset.mime)}"></video>`
    : `<img src="${src}" alt="${h(asset.name)}" loading="lazy">`;
}

function taggedLink(record, row) {
  if (!record.destination) return '';
  const result = new URL(record.destination);
  const campaignSlug = record.name.toLowerCase().replace(/[^a-z0-9]+/g, '-').replace(/^-|-$/g, '');
  result.searchParams.set('utm_campaign', campaignSlug ? `${campaignSlug}-${record.id.slice(0, 8)}` : record.id);
  result.searchParams.set('utm_source', row.channel.toLowerCase());
  result.searchParams.set('utm_medium', ['Email', 'Website'].includes(row.channel) ? row.channel.toLowerCase() : 'social');
  result.searchParams.set('utm_content', row.id.slice(0, 8));
  return result.href;
}

export function post(row, record, attachments, available, channels, stages, url) {
  const tracked = taggedLink(record, row);
  const id = h(row.id);
  const attachForm = available.length ? `<form method="post" action="/marketing/post/${id}/attach" class="inline-form">
    ${select('Staged asset', 'asset', available.map(asset => [asset.id, asset.name]))}<button class="secondary">Attach</button></form>` : '';
  const linked = attachments.length ? `<div class="attachment-grid">${attachments.map(asset => `<article class="attachment">
    <div class="preview">${mediaPreview(asset)}</div><strong>${h(asset.name)}</strong>
    <div class="actions"><a href="/media/file/${h(asset.id)}?download=1">Download</a>
    <form method="post" action="/marketing/post/${id}/detach"><input type="hidden" name="asset" value="${h(asset.id)}"><button class="text-button">Detach</button></form></div>
    </article>`).join('')}</div>` : empty('Attach a staged image or video to this draft.');
  return layout(row.title, '/marketing', `
    <a class="back" href="/marketing/campaign/${h(record.id)}">← ${h(record.name)}</a>
    ${title(row.title, row.channel, badge(row.stage))}
    <div class="work-grid"><div class="stack">
    ${panel('Post details', `<form method="post" action="/marketing/post/${id}">
      ${input('Post title', 'title', row.title, 'required maxlength="200"')}
      <div class="field-grid">${select('Channel', 'channel', channels, row.channel)}${select('Status', 'stage', stages, row.stage)}</div>
      ${input('Publish date', 'publish_on', row.publish_on, 'type="date"')}
      ${textarea('Caption', 'caption', row.caption, 'rows="5" maxlength="2800"')}
      ${input('Live post URL', 'live_url', row.live_url, 'type="url" placeholder="https://…"')}
      ${row.live_url ? external(row.live_url, 'Open published post') : ''}
      <fieldset><legend>Performance snapshot</legend>
        <div class="field-grid">${input('Views', 'views', row.views, 'type="number" min="0"')}
        ${input('Tracked clicks', 'clicks', row.clicks, 'type="number" min="0"')}</div>
        ${input('Measured on', 'metrics_on', row.metrics_on, 'type="date"')}
      </fieldset>
      <button class="primary">Save post</button></form>`)}
    </div><div class="stack">
      ${panel('Post assets', linked + attachForm, `<a href="/media?post=${id}">Stage media</a>`)}
      ${panel('Campaign link', tracked ? `<label>Tagged destination<input aria-label="Tagged destination" readonly value="${h(tracked)}"></label>
        <p class="muted">Use this link wherever this post sends people.</p>` :
        `<p class="muted">Add a destination URL in <a href="/marketing/campaign/${h(record.id)}">campaign details</a> to generate a tagged link.</p>`)}
    </div></div>`, url);
}

export function library(assets, usage, draft, page, search, url) {
  const pageLink = target => {
    const params = new URLSearchParams();
    if (draft) params.set('post', draft.id);
    if (search) params.set('q', search);
    if (target > 1) params.set('page', target);
    return '/media' + (params.size ? '?' + params.toString() : '');
  };
  return layout('Media library', '/media', `
    ${draft ? `<a class="back" href="/marketing/post/${h(draft.id)}">← ${h(draft.title)}</a>` : ''}
    ${title('Media library', 'Stage the images and clips you’ll use in upcoming posts.')}
    <div class="work-grid upload-grid">
      <section class="panel drop-zone" id="upload-zone" data-post="${h(draft?.id)}">
        <h2>${draft ? 'Upload and attach to draft' : 'Stage media'}</h2>
        <p class="muted">JPEG, PNG, WebP, GIF, AVIF, MP4, WebM, or MOV · Up to 1 GB per file</p>
        <label class="file-picker">Choose files<input id="media-file" type="file" multiple accept=".jpg,.jpeg,.png,.webp,.gif,.avif,.mp4,.webm,.mov"></label>
        <p class="muted drop-hint">Or drop files here. Select the same file to resume an interrupted upload.</p>
        <div aria-live="polite" id="upload-status"></div>
        <noscript><p>Enable JavaScript to upload files and see progress.</p></noscript>
      </section>
      ${panel('Staging storage', `<p class="storage-total">${bytes(usage)} <span>of ${bytes(MEDIA_CAPACITY)}</span></p>
        <progress value="${usage}" max="${MEDIA_CAPACITY}" aria-label="Staging storage used"></progress>
        <p class="muted">Includes finished and in-progress uploads.</p>`)}
    </div>
    <section class="library">
    <header class="panel-heading"><h2>Staged files</h2>
      <form class="library-search" method="get" action="/media">
        ${draft ? `<input type="hidden" name="post" value="${h(draft.id)}">` : ''}
        <input type="search" name="q" maxlength="180" value="${h(search)}" aria-label="Search files by name" placeholder="Search filenames">
        <button class="secondary">Search</button>
      </form></header>
    ${assets.length ? `<div class="asset-grid">${assets.slice(0, 24).map(asset => {
      const id = h(asset.id);
      const ready = asset.state === 'ready';
      const label = asset.state === 'deleting' ? 'Removal pending' : 'Upload pending';
      return `<article class="asset">
        <div class="preview">${ready ? mediaPreview(asset) : `<span>${label}</span>`}</div>
        <div class="asset-info"><h3>${h(asset.name)}</h3><small>${bytes(asset.bytes)}${ready ? ` · ${asset.attachments} attached` : ''}</small>
        <div class="actions">${ready ? `<a href="/media/file/${id}?download=1">Download</a>` : ''}
          ${ready && draft ? `<form method="post" action="/marketing/post/${h(draft.id)}/attach">
            <input type="hidden" name="asset" value="${id}"><button class="text-button">Attach to draft</button></form>` : ''}
          ${asset.attachments === 0 && asset.state !== 'completing' ? `<form method="post" action="/media/${id}/remove" data-confirm="Remove this staged file?">
            <button class="text-button danger">${ready ? 'Remove' : 'Discard'}</button></form>` : ''}
        </div></div></article>`;
    }).join('')}</div>` : empty(search ? 'No files match this search.' : 'Uploaded assets will appear here.')}
    <div class="actions pagination">${page > 1 ? `<a href="${h(pageLink(page - 1))}">Newer files</a>` : ''}
    ${assets.length > 24 ? `<a href="${h(pageLink(page + 1))}">Older files</a>` : ''}</div></section>
  `, url, true);
}

export function beta(reports, versions, stages, current, page, url) {
  const filters = (targetPage) => {
    const params = new URLSearchParams();
    for (const key of ['build', 'stage']) {
      const val = url.searchParams.get(key);
      if (val) params.set(key, val);
    }
    if (targetPage > 1) params.set('page', targetPage);
    return '/beta' + (params.size ? '?' + params.toString() : '');
  };
  return layout('Beta', '/beta', `
    ${title('Beta', 'Review reports, track fixes, and verify them on a build.', '<a class="button secondary" href="/beta/builds">Release builds</a>')}
    <div class="work-grid"><div class="stack">
      ${panel('Feedback queue', `<form class="filters" method="get" action="/beta">
        ${select('Build', 'build', versions, url.searchParams.get('build'), 'All builds')}
        ${select('Status', 'stage', stages, url.searchParams.get('stage'), 'All statuses')}
        <button class="secondary">Apply filters</button></form>
        ${reportList(reports.slice(0, 30), 'No reports match the current view.')}
        <div class="actions pagination">${page > 1 ? `<a href="${h(filters(page - 1))}">Newer reports</a>` : ''}
        ${reports.length > 30 ? `<a href="${h(filters(page + 1))}">Older reports</a>` : ''}</div>`)}
    </div><div class="stack">
      ${panel('Feedback intake', `<p class="muted">Export a CSV from the signed-in feedback inbox. Import it here to track triage and retests.</p>
        <p>${external(INBOX, 'Open tester feedback inbox')}</p>
        <form method="post" action="/beta/import" enctype="multipart/form-data">
          <label>Inbox CSV<input type="file" name="csv" accept=".csv,text/csv" required></label>
          <button class="primary">Import reports</button></form>`)}
      ${panel('Active build', current ? `<p class="row-title">${h(current.version)}</p>
        <p class="muted">${h(current.track)}</p>${external(current.play_url, 'Open Play Console')}` : empty('Set the current version in Release builds.'))}
    </div></div>`, url);
}

export function report(record, stages, severities, url) {
  return layout('Feedback report', '/beta', `
    <a class="back" href="/beta">← Feedback queue</a>
    ${title(record.category, [day(record.submitted_at), record.build, record.location].filter(Boolean).join(' · '), badge(record.stage))}
    <div class="work-grid"><div>${panel('Player report', `<blockquote>${h(record.message)}</blockquote>
      <dl class="details"><div><dt>Build</dt><dd>${h(record.build || '—')}</dd></div>
      <div><dt>Room or encounter</dt><dd>${h(record.location || '—')}</dd></div>
      <div><dt>Device</dt><dd>${h(record.device || '—')}</dd></div>
      <div><dt>Tracked quest</dt><dd>${h(record.quest || '—')}</dd></div></dl>`)}</div>
    <div>${panel('Triage and retest', `<form method="post" action="/beta/report/${h(record.id)}">
      ${select('Severity', 'severity', severities, record.severity)}${select('Status', 'stage', stages, record.stage)}
      ${input('Issue link', 'issue_url', record.issue_url, 'type="url" placeholder="https://…"')}
      ${external(record.issue_url, 'Open issue')}
      ${input('Retest build', 'retest_build', record.retest_build, 'placeholder="Version and version code"')}
      ${textarea('Notes', 'notes', record.notes, 'rows="4" maxlength="2400"')}
      <button class="primary">Save triage</button></form>`)}</div></div>`, url);
}

function buildForm(build, tracks, stages) {
  return `<form method="post" action="/beta/builds">
    ${input('Version and version code', 'version', build.version, 'required placeholder="1.4.0 (235)"')}
    <div class="field-grid">${select('Track', 'track', tracks, build.track)}${select('Status', 'stage', stages, build.stage)}</div>
    ${input('Play Console URL', 'play_url', build.play_url, 'type="url" placeholder="https://…"')}
    ${textarea('Release notes or next check', 'notes', build.notes, 'rows="3" maxlength="1200"')}
    <button class="primary">Save build</button></form>`;
}

export function builds(records, tracks, stages, url) {
  return layout('Release builds', '/beta', `
    <a class="back" href="/beta">← Beta</a>${title('Release builds', 'Record the version and track your playtesters are using.')}
    <div class="work-grid"><div>${panel('Build history', records.length ? `<div class="build-history">${records.map(record => `<details>
      <summary><span><strong>${h(record.version)}</strong><small>${h(record.track)}</small></span>${badge(record.stage)}</summary>
      ${buildForm(record, tracks, stages)}</details>`).join('')}</div>` : empty('No builds recorded yet.'))}</div>
      <div>${panel('Add a build', buildForm({}, tracks, stages))}</div></div>`, url);
}

export function errorPage(status, message) {
  return layout('Console message', '', `<div class="panel error-panel"><h1>${status === 403 ? 'Access required' : 'Check this step'}</h1>
    <p>${h(message)}</p><a href="/">Return to overview</a></div>`, null, false, status);
}
