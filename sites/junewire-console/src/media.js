import { all, HttpError, json, one, redirect, run } from './http.js';

export const MEDIA_CAPACITY = 8_000_000_000;
export const PART_BYTES = 8 * 1024 * 1024;
const MAX_ASSET_BYTES = 1_000_000_000;
const MEDIA_TYPES = new Map([
  ['jpg', 'image/jpeg'], ['jpeg', 'image/jpeg'], ['png', 'image/png'],
  ['webp', 'image/webp'], ['gif', 'image/gif'], ['avif', 'image/avif'],
  ['mp4', 'video/mp4'], ['webm', 'video/webm'], ['mov', 'video/quicktime'],
]);

function objectKey(id) {
  return `staged/${id}`;
}

async function findMedia(db, id) {
  const row = await one(db, 'SELECT * FROM media WHERE id = ?', id);
  if (!row) throw new HttpError(404, 'That asset is no longer in the library.');
  return row;
}

export async function beginUpload(request, { DB, MEDIA }) {
  const input = await request.json().catch(() => null);
  const name = typeof input?.name === 'string' ? input.name.trim().slice(0, 220) : '';
  const extension = name.split('.').at(-1)?.toLowerCase();
  const mime = MEDIA_TYPES.get(extension);
  const size = input?.size;
  const fingerprint = input?.fingerprint;
  if (!mime || !name.includes('.') || /[\/\\\p{Cc}]/u.test(name)) {
    throw new HttpError(400, 'Choose a supported image or video file.');
  }
  if (!Number.isSafeInteger(size) || size < 1 || size > MAX_ASSET_BYTES) {
    throw new HttpError(400, 'Choose a file between 1 byte and 1 GB.');
  }
  if (typeof fingerprint !== 'string' || !/^[a-f0-9]{64}$/.test(fingerprint)) {
    throw new HttpError(400, 'Select the file again to start its upload.');
  }

  await run(DB, `INSERT INTO media (id, fingerprint, name, mime, bytes, state)
    SELECT ?, ?, ?, ?, ?, 'uploading' WHERE (SELECT COALESCE(SUM(bytes), 0) FROM media) + ? <= ?
    ON CONFLICT(fingerprint) DO NOTHING`, crypto.randomUUID(), fingerprint, name, mime, size, size, MEDIA_CAPACITY);
  const asset = await one(DB, 'SELECT * FROM media WHERE fingerprint = ?', fingerprint);
  if (!asset) throw new HttpError(409, 'The staging library is full. Remove an unused asset to free space.');
  if (asset.name !== name || asset.bytes !== size || asset.mime !== mime || asset.state === 'deleting') {
    throw new HttpError(409, 'That asset cannot be resumed. Wait for removal to finish or select the original file.');
  }

  if (!asset.upload_id && asset.state === 'uploading') {
    const upload = await MEDIA.createMultipartUpload(objectKey(asset.id), {
      httpMetadata: { contentType: mime },
    });
    let saved;
    try {
      saved = await run(DB, `UPDATE media SET upload_id = ? WHERE id = ?
        AND state = 'uploading' AND upload_id IS NULL`, upload.uploadId, asset.id);
    } catch (error) {
      await upload.abort().catch(() => {});
      throw error;
    }
    if (!saved.meta.changes) await upload.abort();
  }
  const current = await findMedia(DB, asset.id);
  const parts = current.state === 'uploading'
    ? await all(DB, 'SELECT part_number FROM upload_parts WHERE media_id = ?', asset.id) : [];
  return json({ id: asset.id, state: current.state, partBytes: PART_BYTES, parts: parts.map(p => p.part_number) });
}

export async function uploadPart(request, { DB, MEDIA }, id, partNumber) {
  const asset = await findMedia(DB, id);
  if (asset.state !== 'uploading' || !asset.upload_id) throw new HttpError(409, 'This upload has already moved on.');
  const start = (partNumber - 1) * PART_BYTES;
  const expected = Math.min(PART_BYTES, asset.bytes - start);
  if (!Number.isSafeInteger(partNumber) || partNumber < 1 || expected <= 0) {
    throw new HttpError(400, 'Invalid upload part.');
  }
  if (Number(request.headers.get('Content-Length')) !== expected) {
    throw new HttpError(400, 'The upload part has an unexpected size.');
  }
  const existing = await one(DB, 'SELECT etag FROM upload_parts WHERE media_id = ? AND part_number = ?', id, partNumber);
  if (existing) return json({ received: true });

  const upload = MEDIA.resumeMultipartUpload(objectKey(id), asset.upload_id);
  const part = await upload.uploadPart(partNumber, request.body);
  await run(DB, `INSERT INTO upload_parts (media_id, part_number, etag)
    SELECT id, ?, ? FROM media WHERE id = ? AND state = 'uploading'
    ON CONFLICT(media_id, part_number) DO UPDATE SET etag = excluded.etag`, partNumber, part.etag, id);
  return json({ received: true });
}

export async function finishUpload({ DB, MEDIA }, id) {
  const asset = await findMedia(DB, id);
  if (asset.state === 'ready') return json({ id, state: 'ready' });
  if (!['uploading', 'completing'].includes(asset.state) || !asset.upload_id) {
    throw new HttpError(409, 'That upload is no longer available.');
  }
  const parts = await all(DB, 'SELECT part_number, etag FROM upload_parts WHERE media_id = ? ORDER BY part_number', id);
  const expected = Math.ceil(asset.bytes / PART_BYTES);
  if (parts.length !== expected || parts.some((part, index) => part.part_number !== index + 1)) {
    throw new HttpError(409, 'Some parts are missing. Select the same file to resume.');
  }
  const changed = await run(DB, `UPDATE media SET state = 'completing'
    WHERE id = ? AND state IN ('uploading', 'completing')`, id);
  if (!changed.meta.changes) {
    const current = await findMedia(DB, id);
    if (current.state === 'ready') return json({ id, state: 'ready' });
    throw new HttpError(409, 'That upload is no longer available.');
  }

  const key = objectKey(id);
  let uploaded = await MEDIA.head(key);
  if (!uploaded) {
    try {
      uploaded = await MEDIA.resumeMultipartUpload(key, asset.upload_id)
        .complete(parts.map(p => ({ partNumber: p.part_number, etag: p.etag })));
    } catch (error) {
      uploaded = await MEDIA.head(key);
      if (!uploaded) throw error;
    }
  }
  if (uploaded.size !== asset.bytes) throw new HttpError(409, 'The uploaded file has an unexpected size.');
  await DB.batch([
    DB.prepare("UPDATE media SET state = 'ready', upload_id = NULL WHERE id = ? AND state = 'completing'").bind(id),
    DB.prepare('DELETE FROM upload_parts WHERE media_id = ?').bind(id),
  ]);
  return json({ id, state: 'ready' });
}

export async function removeMedia({ DB, MEDIA }, id) {
  await findMedia(DB, id);
  const marked = await run(DB, `UPDATE media SET state = 'deleting'
    WHERE id = ? AND state <> 'completing' AND NOT EXISTS (SELECT 1 FROM post_media WHERE media_id = ?)`, id, id);
  if (!marked.meta.changes) throw new HttpError(409, 'Detach this asset from its posts or let the upload finish first.');
  const asset = await findMedia(DB, id);
  if (asset.upload_id) {
    try {
      await MEDIA.resumeMultipartUpload(objectKey(id), asset.upload_id).abort();
    } catch (error) {
      if (!/NoSuchUpload|multipart upload does not exist/i.test(error.message)) throw error;
    }
    await run(DB, "UPDATE media SET upload_id = NULL WHERE id = ? AND state = 'deleting'", id);
  }
  await MEDIA.delete(objectKey(id));
  await run(DB, "DELETE FROM media WHERE id = ? AND state = 'deleting'", id);
  return redirect('/media?notice=removed');
}

function rangeFor(header, size) {
  if (!header) return null;
  const match = /^bytes=(\d*)-(\d*)$/.exec(header);
  if (!match || (!match[1] && !match[2])) return false;
  const start = match[1] ? Number(match[1]) : Math.max(0, size - Number(match[2]));
  const end = match[1] && match[2] ? Math.min(size - 1, Number(match[2])) : size - 1;
  if (!Number.isSafeInteger(start) || !Number.isSafeInteger(end) || start < 0 || start > end) return false;
  return { offset: start, length: end - start + 1 };
}

export async function readMedia(request, { DB, MEDIA }, id) {
  const asset = await findMedia(DB, id);
  if (asset.state !== 'ready') throw new HttpError(404, 'That file is still being uploaded.');
  const range = rangeFor(request.headers.get('Range'), asset.bytes);
  if (range === false) return new Response(null, { status: 416, headers: { 'Content-Range': `bytes */${asset.bytes}` } });
  const headers = new Headers({
    'Content-Type': asset.mime,
    'Content-Length': String(range?.length ?? asset.bytes),
    'Accept-Ranges': 'bytes',
    'Cache-Control': 'private, no-store',
  });
  if (range) headers.set('Content-Range', `bytes ${range.offset}-${range.offset + range.length - 1}/${asset.bytes}`);
  if (new URL(request.url).searchParams.has('download')) {
    const encoded = encodeURIComponent(asset.name).replace(/['()*]/g, c => '%' + c.charCodeAt(0).toString(16));
    headers.set('Content-Disposition', `attachment; filename*=UTF-8''${encoded}`);
  }
  const key = objectKey(id);
  const object = request.method === 'HEAD' ? await MEDIA.head(key) : await MEDIA.get(key, range ? { range } : undefined);
  if (!object) throw new HttpError(404, 'The media file could not be found.');
  return new Response(request.method === 'HEAD' ? null : object.body, { status: range ? 206 : 200, headers });
}
