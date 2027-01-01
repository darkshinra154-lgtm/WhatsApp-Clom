import crypto from 'node:crypto';
import { WebhookError } from './errors.js';

export function verifyWebhookSignature({ secret, timestamp, signature, rawBody, maxSkewSec = 300 }) {
  const ts = Number.parseInt(String(timestamp || ''), 10);
  if (!Number.isFinite(ts)) return false;
  if (Math.abs(Math.floor(Date.now() / 1000) - ts) > maxSkewSec) return false;
  const expected = crypto.createHmac('sha256', String(secret)).update(`${ts}.${rawBody}`).digest('hex');
  const a = Buffer.from(expected);
  const b = Buffer.from(String(signature || ''));
  return a.length === b.length && crypto.timingSafeEqual(a, b);
}

export function createWebhookHandler(bot, { secret }) {
  if (!secret) throw new WebhookError('Webhook secret is required');
  return async (req, res) => {
    const chunks = [];
    for await (const chunk of req) chunks.push(chunk);
    const rawBody = Buffer.concat(chunks).toString('utf8');
    const ok = verifyWebhookSignature({
      secret,
      timestamp: req.headers['x-digitalchat-timestamp'],
      signature: req.headers['x-digitalchat-signature'],
      rawBody,
    });
    if (!ok) {
      res.writeHead(401, { 'Content-Type': 'application/json' });
      return res.end(JSON.stringify({ error: 'Invalid webhook signature' }));
    }
    try {
      const update = JSON.parse(rawBody);
      res.writeHead(200, { 'Content-Type': 'application/json' });
      res.end(JSON.stringify({ ok: true }));
      await bot.handleUpdate(update);
    } catch (err) {
      if (!res.headersSent) {
        res.writeHead(400, { 'Content-Type': 'application/json' });
        res.end(JSON.stringify({ error: err.message }));
      }
    }
  };
}
