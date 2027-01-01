import crypto from 'node:crypto';
import path from 'node:path';

export function loadConfig(env = process.env) {
  const port = Number.parseInt(env.PORT || '8080', 10);
  const host = env.HOST || '127.0.0.1';
  const ttl = Number.parseInt(env.JWT_TTL_SECONDS || '604800', 10);
  const maxUploadMb = Math.min(Math.max(Number.parseInt(env.MAX_UPLOAD_MB || '15', 10) || 15, 1), 50);

  let jwtSecret = (env.JWT_SECRET || '').trim();
  let ephemeralSecret = false;
  if (jwtSecret.length < 16) {
    jwtSecret = crypto.randomBytes(32).toString('hex');
    ephemeralSecret = true;
  }

  const ngrokAuthtoken = (env.NGROK_AUTHTOKEN || '').trim();
  const ngrokDomain = (env.NGROK_DOMAIN || '')
    .trim()
    .replace(/^https?:\/\//i, '')
    .replace(/\/+$/, '');
  const ngrokFlag = String(env.NGROK_ENABLED || '').trim().toLowerCase();
  const ngrokEnabled =
    ngrokFlag === 'true' ||
    ngrokFlag === '1' ||
    (ngrokFlag === '' && Boolean(ngrokAuthtoken) && ngrokAuthtoken !== 'your_ngrok_authtoken_here');

  const allowedOrigins = (env.ALLOWED_ORIGINS || '')
    .split(',')
    .map((s) => s.trim())
    .filter(Boolean);

  if (ngrokDomain) {
    const ngrokOrigin = `https://${ngrokDomain}`;
    if (!allowedOrigins.includes(ngrokOrigin)) {
      allowedOrigins.push(ngrokOrigin);
    }
  }

  const ownerEmails = (env.OWNER_EMAILS || env.ADMIN_EMAIL || '')
    .split(',')
    .map((s) => s.trim().toLowerCase())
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
    nodeEnv: env.NODE_ENV || 'development',
    jwtSecret,
    ephemeralSecret,
    jwtTtlSeconds: Number.isFinite(ttl) && ttl > 60 ? ttl : 604800,
    firebaseProjectId: (env.FIREBASE_PROJECT_ID || '').trim(),
    ownerEmails,
    ownerSetupPasscode: (env.OWNER_SETUP_PASSCODE || '').trim(),
    allowedOrigins,
    dataDir,
    uploadDir,
    maxUploadBytes: maxUploadMb * 1024 * 1024,
    botRateLimitPerMin: Math.max(Number.parseInt(env.BOT_RATE_LIMIT_PER_MIN || '60', 10) || 60, 5),
    maxBotsPerUser: Math.max(Number.parseInt(env.MAX_BOTS_PER_USER || '20', 10) || 20, 1),
    webhookTimeoutMs: Math.min(Math.max(Number.parseInt(env.WEBHOOK_TIMEOUT_MS || '6000', 10) || 6000, 1000), 15000),
    webhookMaxRetries: Math.min(Math.max(Number.parseInt(env.WEBHOOK_MAX_RETRIES || '5', 10) || 5, 1), 10),
    allowInsecureLocalWebhookInDev: String(env.ALLOW_INSECURE_LOCAL_WEBHOOK_IN_DEV || '').toLowerCase() === 'true',
    ngrokEnabled,
    ngrokAuthtoken,
    ngrokDomain,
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
