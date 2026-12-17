export class HttpError extends Error {
  constructor(status, message) {
    super(message);
    this.status = status;
  }
}

export function value(form, name, maximum = 200) {
  const input = form.get(name);
  return typeof input === 'string' ? input.trim().slice(0, maximum) : '';
}

export function required(form, name, label, maximum = 200) {
  const input = value(form, name, maximum);
  if (!input) throw new HttpError(400, `Enter ${label}.`);
  return input;
}

export function option(form, name, options) {
  const input = value(form, name);
  if (!options.includes(input)) throw new HttpError(400, `Choose a valid ${name}.`);
  return input;
}

export function webUrl(form, name) {
  const input = value(form, name, 1500);
  if (!input) return '';
  if (!URL.canParse(input) || !['https:', 'http:'].includes(new URL(input).protocol)) {
    throw new HttpError(400, 'Enter a complete web address.');
  }
  const url = new URL(input);
  if (url.username || url.password) throw new HttpError(400, 'Use a web address without credentials.');
  return url.href;
}

export function date(form, name) {
  const input = value(form, name, 32);
  if (!input) return '';
  const parsed = new Date(input);
  if (!/^\d{4}-\d{2}-\d{2}$/.test(input) || isNaN(parsed.getTime()) ||
      parsed.toISOString().slice(0, 10) !== input) throw new HttpError(400, 'Choose a valid date.');
  return input;
}

export function count(form, name) {
  const input = value(form, name);
  if (!input) return null;
  const number = Number(input);
  if (!/^\d+$/.test(input) || !Number.isSafeInteger(number)) {
    throw new HttpError(400, 'Use a whole number of zero or more for metrics.');
  }
  return number;
}

export function redirect(path) {
  return new Response(null, { status: 303, headers: { Location: path } });
}

export function json(body, status = 200) {
  return Response.json(body, { status, headers: { 'Cache-Control': 'no-store' } });
}

export async function all(db, query, ...params) {
  return (await db.prepare(query).bind(...params).all()).results;
}

export async function one(db, query, ...params) {
  return db.prepare(query).bind(...params).first();
}

export async function run(db, query, ...params) {
  return db.prepare(query).bind(...params).run();
}
