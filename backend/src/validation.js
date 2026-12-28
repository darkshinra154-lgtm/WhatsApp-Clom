const EMAIL_RE = /^[^\s@]+@[^\s@]+\.[^\s@]{2,}$/;
const SAFE_ID_RE = /^[a-zA-Z0-9._:@+-]{1,120}$/;

export function cleanString(value, maxLen = 500) {
  if (typeof value !== 'string') return '';
  return value.trim().slice(0, maxLen);
}

export function isValidEmail(email) {
  return typeof email === 'string' && EMAIL_RE.test(email.trim()) && email.length <= 254;
}

export function isSafeId(id) {
  return typeof id === 'string' && SAFE_ID_RE.test(id);
}

export function isSafeNumber(value, { min = 0, max = 1_000_000 } = {}) {
  return typeof value === 'number' && Number.isFinite(value) && value >= min && value <= max;
}

export function isSafeMimeType(mime) {
  const allowed = new Set([
    'image/jpeg',
    'image/png',
    'image/webp',
    'audio/mpeg',
    'audio/mp4',
    'audio/ogg',
    'video/mp4',
    'application/pdf',
    'text/plain',
  ]);
  return typeof mime === 'string' && allowed.has(mime.toLowerCase());
}

export function extensionForMime(mime) {
  const map = {
    'image/jpeg': '.jpg',
    'image/png': '.png',
    'image/webp': '.webp',
    'audio/mpeg': '.mp3',
    'audio/mp4': '.m4a',
    'audio/ogg': '.ogg',
    'video/mp4': '.mp4',
    'application/pdf': '.pdf',
    'text/plain': '.txt',
  };
  return map[mime.toLowerCase()] || '.bin';
}

export function createRateLimiter({ windowMs, max }) {
  const buckets = new Map();
  return function checkRateLimit(key) {
    const now = Date.now();
    const record = buckets.get(key);
    if (!record || record.resetAt <= now) {
      buckets.set(key, { count: 1, resetAt: now + windowMs });
      // Bound map memory opportunistically
      if (buckets.size > 5000) {
        for (const [k, v] of buckets) {
          if (v.resetAt <= now) buckets.delete(k);
        }
      }
      return { allowed: true, remaining: max - 1 };
    }
    if (record.count >= max) {
      return { allowed: false, retryAfterMs: record.resetAt - now };
    }
    record.count += 1;
    return { allowed: true, remaining: max - record.count };
  };
}
