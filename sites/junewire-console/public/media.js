const zone = document.getElementById('upload-zone');
const input = document.getElementById('media-file');
const status = document.getElementById('upload-status');
const post = zone.dataset.post;
let uploading = false;

async function fingerprint(file) {
  const sampleBytes = 64 * 1024;
  const metadata = JSON.stringify([file.name, file.size, file.lastModified]);
  const sample = new Blob([
    metadata,
    file.slice(0, sampleBytes),
    file.slice(Math.max(sampleBytes, file.size - sampleBytes)),
  ]);
  const digest = await crypto.subtle.digest('SHA-256', await sample.arrayBuffer());
  return Array.from(new Uint8Array(digest), byte => byte.toString(16).padStart(2, '0')).join('');
}

async function api(path, options) {
  for (let attempt = 0; attempt < 3; attempt += 1) {
    let response;
    try {
      response = await fetch(path, options);
    } catch (error) {
      if (attempt === 2) throw error;
      continue;
    }
    if (response.ok) return response.json();
    if (response.status >= 500 && attempt < 2) continue;
    const data = await response.json().catch(() => ({}));
    throw new Error(data.error ?? 'The console could not complete the upload.');
  }
}

function uploadStatus(file) {
  const row = document.createElement('div');
  const description = document.createElement('span');
  const progress = document.createElement('progress');
  row.className = 'upload-progress';
  description.textContent = file.name;
  progress.max = file.size || 1;
  progress.value = 0;
  progress.setAttribute('aria-label', 'Upload progress for ' + file.name);
  row.append(description, progress);
  status.append(row);
  return { description, progress };
}

async function stage(file, progress) {
  const upload = await api('/api/upload', {
    method: 'POST', headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ name: file.name, size: file.size, fingerprint: await fingerprint(file) }),
  });
  const path = '/api/upload/' + upload.id;
  if (upload.state === 'uploading') {
    const received = new Set(upload.parts);
    for (let offset = 0, part = 1; offset < file.size; offset += upload.partBytes, part += 1) {
      const end = Math.min(offset + upload.partBytes, file.size);
      if (!received.has(part)) {
        await api(path + '/part/' + part, { method: 'PUT', body: file.slice(offset, end) });
      }
      progress.value = end;
    }
  }
  if (upload.state !== 'ready') await api(path + '/finish', { method: 'POST' });
  progress.value = file.size;
  return upload.id;
}

async function stageFiles(files) {
  if (uploading || !files.length) return;
  uploading = true;
  input.disabled = true;
  status.replaceChildren();
  let successful = 0;
  for (const file of files) {
    const { description, progress } = uploadStatus(file);
    try {
      const id = await stage(file, progress);
      if (post) {
        const attachment = await fetch('/marketing/post/' + post + '/attach', {
          method: 'POST', body: new URLSearchParams({ asset: id }),
        });
        if (!attachment.ok) throw new Error('The file is staged. Attach it from the media library.');
      }
      description.textContent = file.name + (post ? ' · Attached' : ' · Staged');
      successful += 1;
    } catch (error) {
      description.textContent = file.name + ' · ' + error.message;
      description.className = 'danger';
    }
  }
  if (successful === files.length) {
    uploading = false;
    window.location.assign(post ? '/marketing/post/' + post + '?notice=attached' : '/media?notice=uploaded');
    return;
  }
  if (successful) {
    const link = document.createElement('a');
    link.href = post ? '/marketing/post/' + post : '/media';
    link.textContent = post ? 'Return to draft' : 'Refresh library';
    status.append(link);
  }
  input.value = '';
  input.disabled = false;
  uploading = false;
}

input.addEventListener('change', () => stageFiles([...input.files]));
zone.addEventListener('dragover', event => {
  event.preventDefault();
  if (!uploading) zone.classList.add('dragging');
});
zone.addEventListener('dragleave', event => {
  if (!zone.contains(event.relatedTarget)) zone.classList.remove('dragging');
});
zone.addEventListener('drop', event => {
  event.preventDefault();
  zone.classList.remove('dragging');
  stageFiles([...event.dataTransfer.files]);
});
document.addEventListener('submit', event => {
  const message = event.target.dataset.confirm;
  if (message && !window.confirm(message)) event.preventDefault();
});
window.addEventListener('beforeunload', event => {
  if (uploading) event.preventDefault();
});
