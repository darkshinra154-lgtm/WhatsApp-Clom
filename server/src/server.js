import http from 'node:http';
import { pathToFileURL } from 'node:url';
import { BotEngine } from './botEngine.js';
import { loadConfig } from './config.js';
import { RealtimeHub } from './realtime.js';
import { createRouter, dispatchDueScheduled } from './routes.js';
import { SegmentedJsonStore } from './storage.js';
import { startTunnel, stopTunnel } from './tunnel.js';
import { createRateLimiter } from './validation.js';

export function createDigitalChatServer(env = process.env, options = {}) {
  const config = loadConfig(env);
  if (config.ephemeralSecret && config.nodeEnv === 'production') {
    console.warn('[digital-chat-server] WARNING: JWT_SECRET not set; using ephemeral secret in production.');
  }

  const store = new SegmentedJsonStore(config.dataDir);
  const realtime = new RealtimeHub();
  const botEngine = new BotEngine({ config, store, realtime, fetchImpl: options.fetchImpl });

  const authLimiter = createRateLimiter({ windowMs: 15 * 60 * 1000, max: 40 });
  const apiLimiter = createRateLimiter({ windowMs: 60 * 1000, max: 300 });
  const botLimiter = createRateLimiter({ windowMs: 60 * 1000, max: config.botRateLimitPerMin });

  const router = createRouter({
    config,
    store,
    realtime,
    botEngine,
    authLimiter,
    apiLimiter,
    botLimiter,
    firebaseVerifier: options.firebaseVerifier,
  });

  const server = http.createServer(async (req, res) => {
    res.setHeader('X-Content-Type-Options', 'nosniff');
    res.setHeader('X-Frame-Options', 'DENY');
    res.setHeader('Referrer-Policy', 'no-referrer');
    res.setHeader('Cross-Origin-Resource-Policy', 'same-origin');

    const origin = req.headers.origin;
    if (origin && config.allowedOrigins.includes(origin)) {
      res.setHeader('Access-Control-Allow-Origin', origin);
      res.setHeader('Vary', 'Origin');
      res.setHeader('Access-Control-Allow-Methods', 'GET,POST,PUT,PATCH,DELETE,OPTIONS');
      res.setHeader('Access-Control-Allow-Headers', 'Content-Type,Authorization,Idempotency-Key,ngrok-skip-browser-warning');
    }

    if (req.method === 'OPTIONS') {
      res.writeHead(204);
      return res.end();
    }

    try {
      await router(req, res);
    } catch (err) {
      const status = err && Number.isInteger(err.statusCode) ? err.statusCode : 500;
      const message = status >= 500 ? 'Internal server error' : err.message;
      if (status >= 500) console.error('[digital-chat-server] Unhandled error:', err);
      if (!res.headersSent) {
        res.writeHead(status, { 'Content-Type': 'application/json; charset=utf-8' });
        res.end(JSON.stringify({ error: message }));
      }
    }
  });

  const schedulerTimer = setInterval(() => {
    try {
      dispatchDueScheduled({ store, realtime });
      store.pruneExpiredStatuses();
    } catch (err) {
      console.error('[digital-chat-server] Scheduler error:', err);
    }
  }, 5000);
  if (typeof schedulerTimer.unref === 'function') schedulerTimer.unref();

  server.on('close', () => {
    clearInterval(schedulerTimer);
    void stopTunnel();
  });

  return { server, config, store, realtime, botEngine };
}

const isMain = process.argv[1] && import.meta.url === pathToFileURL(process.argv[1]).href;
if (isMain) {
  (async () => {
    try {
      await import('dotenv/config');
    } catch {
      // Optional dotenv
    }
    const { server, config } = createDigitalChatServer(process.env);
    server.listen(config.port, config.host, async () => {
      console.log(`[digital-chat-server] Listening on http://${config.host}:${config.port}`);
      if (config.ngrokEnabled) {
        const publicUrl = await startTunnel(config.port, {
          authtoken: config.ngrokAuthtoken,
          domain: config.ngrokDomain,
        });
        if (publicUrl) config.publicUrl = publicUrl;
      }
    });
    const shutdown = async () => {
      console.log('\n[digital-chat-server] Shutting down cleanly...');
      await stopTunnel();
      server.close(() => process.exit(0));
    };
    process.on('SIGINT', shutdown);
    process.on('SIGTERM', shutdown);
  })();
}
