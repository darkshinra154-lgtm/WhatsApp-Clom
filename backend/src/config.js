import crypto from 'node:crypto';
import path from 'node:path';

export function loadConfig(env = process.env) {
  const port = Number.parseInt(env.PORT || '8080', 10);
  const host = env.HOST || '0.0.0.0';
  const ttl = Number.parseInt(env.JWT_TTL_SECONDS || '604800', 10);
  const maxUploadMb = Math.min(Math.max(Number.parseInt(env.MAX_UPLOAD_MB || '10', 10) || 10, 1), 25);

  let jwtSecret = (env.JWT_SECRET || '').trim();
  let ephemeralSecret = false;
  if (jwtSecret.length < 16) {
    jwtSecret = crypto.randomBytes(32).toString('hex');
    ephemeralSecret = true;
  }

  const allowedOrigins = (env.ALLOWED_ORIGINS || '')
    .split(',')
    .map((s) => s.trim())
    .filter(Boolean);

  const dataDir = path.resolve(env.DATA_DIR || './data');
  const uploadDir = path.resolve(env.UPLOAD_DIR || './uploads');

  const stunUrls = (env.WEBRTC_STUN_URLS || 'stun:stun.l.google.com:19302')
    .split(',')
    .map((s) => s.trim())
    .filter(Boolean);

  return {
    port: Number.isFinite(port) && port >= 0 ? port : 8080,
    host,
    jwtSecret,
    ephemeralSecret,
    jwtTtlSeconds: Number.isFinite(ttl) && ttl > 60 ? ttl : 604800,
    allowedOrigins,
    dataDir,
    uploadDir,
    maxUploadBytes: maxUploadMb * 1024 * 1024,
    adminEmail: (env.ADMIN_EMAIL || '').trim().toLowerCase(),
    iceServers: [
      ...stunUrls.map((url) => ({ urls: url })),
      ...(env.WEBRTC_TURN_URL
        ? [{
            urls: env.WEBRTC_TURN_URL,
            username: env.WEBRTC_TURN_USERNAME || '',
            credential: env.WEBRTC_TURN_CREDENTIAL || '',
          }]
        : []),
    ],
  };
}
