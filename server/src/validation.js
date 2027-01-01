import crypto from 'node:crypto';
import net from 'node:net';
import path from 'node:path';

export function cleanString(value, maxLen = 500) {
  if (typeof value !== 'string') return '';
  return value.trim().replace(/\u0000/g, '').slice(0, maxLen);
}

export function isValidEmail(email) {
  if (typeof email !== 'string') return false;
  return /^[^\s@]+@[^\s@]+\.[^\s@]{2,}$/.test(email.trim()) && email.length <= 254;
}

export function isSafeId(id) {
  return typeof id === 'string' && /^[A-Za-z0-9_+.:-]{1,128}$/.test(id) && !id.includes('..');
}

export function isValidUsername(username) {
  return typeof username === 'string' && /^[a-z][a-z0-9_]{2,31}$/.test(username) && !/^\d+$/.test(username);
}

export function isValidBotUsername(username) {
  if (typeof username !== 'string') return false;
  return /^[a-z][a-z0-9_]{3,31}$/.test(username) && username.endsWith('bot');
}

export function isSafeNumber(value, min = 0, max = 1_000_000_000) {
  return typeof value === 'number' && Number.isFinite(value) && value >= min && value <= max;
}

const ALLOWED_MIME_TYPES = new Set([
  'image/jpeg',
  'image/png',
  'image/webp',
  'image/gif',
  'audio/mpeg',
  'audio/mp4',
  'audio/ogg',
  'audio/wav',
  'audio/webm',
  'video/mp4',
  'video/webm',
  'application/pdf',
  'text/plain',
]);

export function isSafeMimeType(mime) {
  return ALLOWED_MIME_TYPES.has(String(mime || '').toLowerCase().split(';')[0].trim());
}

export function extensionForMime(mime) {
  const base = String(mime || '').toLowerCase().split(';')[0].trim();
  const map = {
    'image/jpeg': '.jpg',
    'image/png': '.png',
    'image/webp': '.webp',
    'image/gif': '.gif',
    'audio/mpeg': '.mp3',
    'audio/mp4': '.m4a',
    'audio/ogg': '.ogg',
    'audio/wav': '.wav',
    'audio/webm': '.weba',
    'video/mp4': '.mp4',
    'video/webm': '.webm',
    'application/pdf': '.pdf',
    'text/plain': '.txt',
  };
  return map[base] || '.bin';
}

export function resolveSafePath(baseDir, untrustedRelative) {
  const root = path.resolve(baseDir);
  const candidate = path.resolve(root, String(untrustedRelative || ''));
  if (!candidate.startsWith(root + path.sep)) {
    throw Object.assign(new Error('Invalid path'), { statusCode: 400 });
  }
  return candidate;
}

export function isPrivateOrLoopbackHost(hostname) {
  const host = String(hostname || '').toLowerCase().replace(/^\[|\]$/g, '');
  if (!host) return true;
  if (host === 'localhost' || host.endsWith('.local') || host.endsWith('.internal')) return true;
  if (host === '169.254.169.254' || host === 'metadata.google.internal') return true;
  const ipVersion = net.isIP(host);
  if (ipVersion === 4) {
    const [a, b] = host.split('.').map(Number);
    if (a === 10 || a === 127 || a === 0) return true;
    if (a === 169 && b === 254) return true;
    if (a === 172 && b >= 16 && b <= 31) return true;
    if (a === 192 && b === 168) return true;
    if (a === 100 && b >= 64 && b <= 127) return true;
    return false;
  }
  if (ipVersion === 6) {
    if (host === '::1' || host === '::' || host.startsWith('fc') || host.startsWith('fd') || host.startsWith('fe80:')) {
      return true;
    }
    return false;
  }
  return false;
}

export function validateWebhookUrl(rawUrl, { allowInsecureDev = false } = {}) {
  try {
    const parsed = new URL(String(rawUrl || '').trim());
    const protocol = parsed.protocol.toLowerCase();
    if (protocol !== 'https:' && !(allowInsecureDev && protocol === 'http:')) {
      return { ok: false, error: 'Webhook URL must use HTTPS' };
    }
    if (!parsed.hostname) return { ok: false, error: 'Missing hostname' };
    if (!allowInsecureDev && isPrivateOrLoopbackHost(parsed.hostname)) {
      return { ok: false, error: 'Webhook host cannot be a private, loopback, or metadata address' };
    }
    if (parsed.username || parsed.password) {
      return { ok: false, error: 'Webhook URL must not embed credentials' };
    }
    return { ok: true, url: parsed.toString() };
  } catch {
    return { ok: false, error: 'Invalid webhook URL' };
  }
}

export function redactSecrets(input) {
  if (input == null) return input;
  const str = typeof input === 'string' ? input : JSON.stringify(input);
  return str
    .replace(/dcb_[A-Za-z0-9_-]{16,}/g, 'dcb_[REDACTED]')
    .replace(/Bearer\s+[A-Za-z0-9._-]+/gi, 'Bearer [REDACTED]')
    .replace(/("?(?:token|secret|password|authorization|authtoken)"?\s*[:=]\s*"?)[^",\s}]+/gi, '$1[REDACTED]');
}

export function createRateLimiter({ windowMs = 60_000, max = 60 }) {
  const hits = new Map();
  return function check(key) {
    const now = Date.now();
    const record = hits.get(key);
    if (!record || record.resetAt <= now) {
      hits.set(key, { count: 1, resetAt: now + windowMs });
      return { allowed: true, remaining: max - 1, retryAfterSec: 0 };
    }
    record.count += 1;
    if (hits.size > 10_000) {
      for (const [k, v] of hits.entries()) {
        if (v.resetAt <= now) hits.delete(k);
      }
    }
    const retryAfterSec = Math.max(1, Math.ceil((record.resetAt - now) / 1000));
    return {
      allowed: record.count <= max,
      remaining: Math.max(0, max - record.count),
      retryAfterSec,
    };
  };
}

export function newOpaqueId(prefix) {
  return `${prefix}_${crypto.randomBytes(8).toString('hex')}`;
}
