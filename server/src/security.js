import crypto from 'node:crypto';

const SCRYPT_KEY_LEN = 64;
const GOOGLE_CERTS_URL = 'https://www.googleapis.com/robot/v1/metadata/x509/securetoken@system.gserviceaccount.com';

let certCache = { certs: null, expiresAt: 0 };

export function hashPassword(password) {
  const salt = crypto.randomBytes(16).toString('hex');
  const derived = crypto.scryptSync(password, salt, SCRYPT_KEY_LEN).toString('hex');
  return `${salt}:${derived}`;
}

export function verifyPassword(password, storedHash) {
  if (typeof storedHash !== 'string' || !storedHash.includes(':')) return false;
  const [salt, keyHex] = storedHash.split(':');
  if (!salt || !keyHex) return false;
  try {
    const derived = crypto.scryptSync(password, salt, SCRYPT_KEY_LEN);
    const stored = Buffer.from(keyHex, 'hex');
    if (derived.length !== stored.length) return false;
    return crypto.timingSafeEqual(derived, stored);
  } catch {
    return false;
  }
}

export function timingSafeEqualStr(a, b) {
  const bufA = Buffer.from(String(a || ''));
  const bufB = Buffer.from(String(b || ''));
  if (bufA.length !== bufB.length) return false;
  return crypto.timingSafeEqual(bufA, bufB);
}

function base64UrlEncode(input) {
  return Buffer.from(input)
    .toString('base64')
    .replace(/\+/g, '-')
    .replace(/\//g, '_')
    .replace(/=+$/g, '');
}

function base64UrlDecodeBuf(input) {
  const pad = '='.repeat((4 - (input.length % 4)) % 4);
  return Buffer.from(input.replace(/-/g, '+').replace(/_/g, '/') + pad, 'base64');
}

function base64UrlDecode(input) {
  return base64UrlDecodeBuf(input).toString('utf8');
}

export function signToken(payload, secret, ttlSeconds) {
  const header = base64UrlEncode(JSON.stringify({ alg: 'HS256', typ: 'JWT' }));
  const now = Math.floor(Date.now() / 1000);
  const body = base64UrlEncode(JSON.stringify({ ...payload, iat: now, exp: now + ttlSeconds }));
  const signature = crypto
    .createHmac('sha256', secret)
    .update(`${header}.${body}`)
    .digest('base64')
    .replace(/\+/g, '-')
    .replace(/\//g, '_')
    .replace(/=+$/g, '');
  return `${header}.${body}.${signature}`;
}

export function verifyToken(token, secret) {
  if (typeof token !== 'string') return null;
  const parts = token.split('.');
  if (parts.length !== 3) return null;
  const [header, body, signature] = parts;
  const expected = crypto
    .createHmac('sha256', secret)
    .update(`${header}.${body}`)
    .digest('base64')
    .replace(/\+/g, '-')
    .replace(/\//g, '_')
    .replace(/=+$/g, '');
  if (!timingSafeEqualStr(signature, expected)) return null;
  try {
    const decoded = JSON.parse(base64UrlDecode(body));
    const now = Math.floor(Date.now() / 1000);
    if (!decoded || typeof decoded.sub !== 'string' || typeof decoded.exp !== 'number' || decoded.exp < now) {
      return null;
    }
    return decoded;
  } catch {
    return null;
  }
}

export function generateBotToken() {
  const raw = `dcb_${crypto.randomBytes(32).toString('base64url')}`;
  return {
    token: raw,
    prefix: raw.slice(0, 12),
    hash: hashBotToken(raw),
  };
}

export function hashBotToken(token) {
  return crypto.createHash('sha256').update(String(token || '')).digest('hex');
}

export function signWebhookPayload(secret, timestampSec, bodyStr) {
  return crypto
    .createHmac('sha256', String(secret))
    .update(`${timestampSec}.${bodyStr}`)
    .digest('hex');
}

export function verifyWebhookSignature(secret, timestampSec, bodyStr, signatureHex, maxSkewSec = 300) {
  const ts = Number.parseInt(String(timestampSec || ''), 10);
  if (!Number.isFinite(ts)) return false;
  const now = Math.floor(Date.now() / 1000);
  if (Math.abs(now - ts) > maxSkewSec) return false;
  const expected = signWebhookPayload(secret, ts, bodyStr);
  return timingSafeEqualStr(expected, String(signatureHex || ''));
}

async function fetchGoogleCerts(fetchImpl = fetch) {
  const now = Date.now();
  if (certCache.certs && certCache.expiresAt > now) {
    return certCache.certs;
  }
  const res = await fetchImpl(GOOGLE_CERTS_URL);
  if (!res.ok) throw new Error('Unable to fetch Firebase public certificates');
  const cacheControl = res.headers.get('cache-control') || '';
  const match = cacheControl.match(/max-age=(\d+)/i);
  const maxAgeMs = match ? Math.min(Number.parseInt(match[1], 10) * 1000, 6 * 60 * 60 * 1000) : 3600_000;
  const certs = await res.json();
  certCache = { certs, expiresAt: now + maxAgeMs };
  return certs;
}

/**
 * Verifies a Firebase Auth ID Token (RS256) using Google's public x509 certs natively
 * (zero firebase-admin dependency — Termux friendly!).
 */
export async function verifyFirebaseIdToken(idToken, projectId, { fetchImpl = fetch, customCerts = null } = {}) {
  if (!projectId) throw new Error('FIREBASE_PROJECT_ID is not configured on the server');
  if (typeof idToken !== 'string') throw new Error('Missing Firebase ID token');
  const parts = idToken.split('.');
  if (parts.length !== 3) throw new Error('Malformed Firebase ID token');
  const [headerB64, payloadB64, sigB64] = parts;

  const header = JSON.parse(base64UrlDecode(headerB64));
  const payload = JSON.parse(base64UrlDecode(payloadB64));
  if (header.alg !== 'RS256' || !header.kid) {
    throw new Error('Unsupported Firebase token algorithm');
  }

  const certs = customCerts || (await fetchGoogleCerts(fetchImpl));
  const certPem = certs[header.kid];
  if (!certPem) throw new Error('Unknown Firebase signing key');

  const verifier = crypto.createVerify('RSA-SHA256');
  verifier.update(`${headerB64}.${payloadB64}`);
  verifier.end();
  const isValid = verifier.verify(certPem, base64UrlDecodeBuf(sigB64));
  if (!isValid) throw new Error('Invalid Firebase token signature');

  const now = Math.floor(Date.now() / 1000);
  const expectedIss = `https://securetoken.google.com/${projectId}`;
  if (payload.aud !== projectId) throw new Error('Firebase token audience mismatch');
  if (payload.iss !== expectedIss) throw new Error('Firebase token issuer mismatch');
  if (typeof payload.exp !== 'number' || payload.exp < now) throw new Error('Firebase token expired');
  if (typeof payload.sub !== 'string' || !payload.sub) throw new Error('Firebase token missing subject');

  return {
    uid: payload.sub,
    email: String(payload.email || '').trim().toLowerCase(),
    emailVerified: Boolean(payload.email_verified),
    name: String(payload.name || '').trim(),
    picture: String(payload.picture || '').trim(),
    phone: String(payload.phone_number || '').trim(),
  };
}

export function extractBearerToken(req) {
  const header = req.headers.authorization || '';
  if (!header.startsWith('Bearer ')) return null;
  const token = header.slice(7).trim();
  return token || null;
}

export function publicUser(user) {
  return {
    id: user.id,
    firebaseUid: user.firebaseUid || '',
    name: user.name,
    username: user.username || '',
    email: user.email || '',
    phone: user.phone || '',
    bio: user.bio || '',
    role: user.role || 'USER',
    status: user.status || 'ACTIVE',
    avatarUrl: user.avatarUrl || '',
    privacy: user.privacy || {
      lastSeen: 'EVERYONE',
      profilePhoto: 'EVERYONE',
      about: 'EVERYONE',
      readReceipts: true,
      groups: 'EVERYONE',
    },
    createdAt: user.createdAt,
    lastSeenAt: user.lastSeenAt || user.createdAt,
  };
}
