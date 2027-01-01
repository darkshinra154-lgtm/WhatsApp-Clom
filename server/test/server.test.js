import assert from 'node:assert/strict';
import fs from 'node:fs';
import os from 'node:os';
import path from 'node:path';
import { after, before, describe, it } from 'node:test';
import { createDigitalChatServer } from '../src/server.js';
import { verifyWebhookSignature } from '../src/security.js';
import { validateWebhookUrl } from '../src/validation.js';

describe('Digital Chat Server v2 (Owner + Firebase Auth + Atomic JSON + Bot Platform)', () => {
  let tmpDir;
  let instance;
  let baseUrl;
  let userToken;
  let userId;
  let ownerToken;
  let createdBot;
  let botToken;
  let botChatId;
  let capturedWebhook;

  before(async () => {
    tmpDir = fs.mkdtempSync(path.join(os.tmpdir(), 'dc-server-test-'));
    instance = createDigitalChatServer(
      {
        PORT: '0',
        HOST: '127.0.0.1',
        DATA_DIR: path.join(tmpDir, 'data'),
        UPLOAD_DIR: path.join(tmpDir, 'uploads'),
        FIREBASE_PROJECT_ID: 'demo-test-project',
        OWNER_EMAILS: 'owner@digitalchat.test',
        JWT_SECRET: 'super_secret_test_key_at_least_32_chars',
      },
      {
        firebaseVerifier: async (idToken) => {
          if (idToken === 'fb_owner_valid') {
            return { uid: 'uid_owner_1', email: 'owner@digitalchat.test', name: 'Platform Owner', emailVerified: true };
          }
          if (idToken === 'fb_user_valid') {
            return { uid: 'uid_user_1', email: 'user@digitalchat.test', name: 'Sara', emailVerified: true };
          }
          throw new Error('Invalid test Firebase token');
        },
        fetchImpl: async (url, opts) => {
          capturedWebhook = { url, opts };
          return { status: 200, ok: true };
        },
      }
    );
    await new Promise((resolve) => instance.server.listen(0, '127.0.0.1', resolve));
    const addr = instance.server.address();
    baseUrl = `http://127.0.0.1:${addr.port}`;
  });

  after(async () => {
    await new Promise((resolve) => instance.server.close(resolve));
    fs.rmSync(tmpDir, { recursive: true, force: true });
  });

  async function req(method, urlPath, { body, token, headers = {} } = {}) {
    const res = await fetch(`${baseUrl}${urlPath}`, {
      method,
      headers: {
        ...(body ? { 'Content-Type': 'application/json' } : {}),
        ...(token ? { Authorization: `Bearer ${token}` } : {}),
        ...headers,
      },
      body: body ? JSON.stringify(body) : undefined,
    });
    const data = await res.json();
    return { status: res.status, data };
  }

  it('health endpoint returns segmented storage metadata and status ok', async () => {
    const { status, data } = await req('GET', '/api/v1/health');
    assert.equal(status, 200);
    assert.equal(data.status, 'ok');
    assert.equal(data.firebaseAuthConfigured, true);
    assert.equal(data.storage.schemaVersion, 2);
  });

  it('exchanges Firebase ID tokens cleanly and assigns Owner role only to OWNER_EMAILS', async () => {
    const bad = await req('POST', '/api/v1/auth/firebase', { body: { idToken: 'bad' } });
    assert.equal(bad.status, 401);

    const usr = await req('POST', '/api/v1/auth/firebase', { body: { idToken: 'fb_user_valid' } });
    assert.equal(usr.status, 200);
    assert.equal(usr.data.user.role, 'USER');
    userToken = usr.data.token;
    userId = usr.data.user.id;

    const own = await req('POST', '/api/v1/auth/firebase', { body: { idToken: 'fb_owner_valid' } });
    assert.equal(own.status, 200);
    assert.equal(own.data.user.role, 'OWNER');
    ownerToken = own.data.token;
  });

  it('blocks normal users from Owner endpoints while granting Owner full live overview', async () => {
    const denied = await req('GET', '/api/v1/owner/overview', { token: userToken });
    assert.equal(denied.status, 403);

    const allowed = await req('GET', '/api/v1/owner/overview', { token: ownerToken });
    assert.equal(allowed.status, 200);
    assert.ok(allowed.data.stats.totalUsers >= 2);
  });

  it('supports BotFather /newbot conversation wizard inside Digital Chat', async () => {
    const start = await req('POST', '/api/v1/bots/system_botfather/start', { token: userToken });
    assert.equal(start.status, 200);
    const bmChatId = start.data.chat.chatId;

    const step1 = await req('POST', `/api/v1/chats/${bmChatId}/messages`, {
      token: userToken,
      body: { message: '/newbot' },
    });
    assert.equal(step1.status, 201);
    assert.ok(step1.data.botReply.message.includes('اسم العرض'));

    await req('POST', `/api/v1/chats/${bmChatId}/messages`, {
      token: userToken,
      body: { message: 'Order Helper' },
    });
    const step3 = await req('POST', `/api/v1/chats/${bmChatId}/messages`, {
      token: userToken,
      body: { message: 'order_helper_bot' },
    });
    assert.equal(step3.status, 201);
    assert.ok(step3.data.botReply.message.includes('dcb_'));
  });

  it('creates bot via REST API, hides stored token hash, rotates & revokes securely', async () => {
    const created = await req('POST', '/api/v1/bots', {
      token: userToken,
      body: {
        name: 'Store Bot',
        username: 'store_demo_bot',
        description: 'Handles store inquiries',
        isPublic: true,
        scopes: ['messages:send', 'messages:read_updates', 'commands:manage', 'webhooks:manage', 'callbacks:receive'],
      },
    });
    assert.equal(created.status, 201);
    assert.ok(created.data.token.startsWith('dcb_'));
    createdBot = created.data.bot;
    botToken = created.data.token;

    const tokenList = await req('GET', `/api/v1/bots/${createdBot.id}/tokens`, { token: userToken });
    assert.equal(tokenList.status, 200);
    assert.equal(tokenList.data.tokens.length, 1);
    assert.ok(tokenList.data.tokens[0].prefix.endsWith('...'));
    assert.equal(tokenList.data.tokens[0].token, undefined);

    const rotated = await req('POST', `/api/v1/bots/${createdBot.id}/tokens/${tokenList.data.tokens[0].id}/rotate`, {
      token: userToken,
    });
    assert.equal(rotated.status, 200);
    assert.notEqual(rotated.data.token, botToken);

    // Old token must fail immediately
    const oldMe = await req('GET', '/api/v1/bot/me', { token: botToken });
    assert.equal(oldMe.status, 401);
    botToken = rotated.data.token;
    const newMe = await req('GET', '/api/v1/bot/me', { token: botToken });
    assert.equal(newMe.status, 200);
    assert.equal(newMe.data.result.username, 'store_demo_bot');
  });

  it('delivers updates via Long Polling with ack cursor and supports Inline Keyboard reply', async () => {
    const startChat = await req('POST', `/api/v1/bots/${createdBot.id}/start`, { token: userToken });
    assert.equal(startChat.status, 200);
    botChatId = startChat.data.chat.chatId;

    await req('POST', `/api/v1/chats/${botChatId}/messages`, {
      token: userToken,
      body: { message: '/start hello' },
    });

    const polled = await req('GET', '/api/v1/bot/updates?offset=1&limit=10', { token: botToken });
    assert.equal(polled.status, 200);
    assert.equal(polled.data.result.length, 1);
    assert.equal(polled.data.result[0].type, 'command.invoked');
    assert.equal(polled.data.result[0].data.command, 'start');

    const sent = await req('POST', '/api/v1/bot/messages', {
      token: botToken,
      headers: { 'Idempotency-Key': 'idem-bot-1' },
      body: {
        chat_id: botChatId,
        text: 'Welcome! Choose an option:',
        inline_keyboard: [[{ text: 'Catalog', type: 'callback', callbackData: 'open_catalog' }]],
      },
    });
    assert.equal(sent.status, 201);
    assert.equal(sent.data.result.inlineKeyboard[0][0].text, 'Catalog');

    // Idempotency prevents duplicate message
    const dup = await req('POST', '/api/v1/bot/messages', {
      token: botToken,
      headers: { 'Idempotency-Key': 'idem-bot-1' },
      body: { chat_id: botChatId, text: 'Welcome! Choose an option:' },
    });
    assert.equal(dup.data.result.id, sent.data.result.id);

    const ack = await req('POST', '/api/v1/bot/updates/ack', {
      token: botToken,
      body: { offset: polled.data.result[0].seq + 1 },
    });
    assert.equal(ack.data.result.pending, 0);
  });

  it('rejects private/SSRF webhook URLs and signs valid HTTPS webhooks with HMAC', async () => {
    const ssrf = validateWebhookUrl('http://127.0.0.1:9999/hook');
    assert.equal(ssrf.ok, false);
    const meta = validateWebhookUrl('https://169.254.169.254/latest/meta-data');
    assert.equal(meta.ok, false);

    const setWh = await req('PUT', `/api/v1/bots/${createdBot.id}/webhook`, {
      token: userToken,
      body: { url: 'https://bot.example.com/webhook', secret: 'my_webhook_secret_123' },
    });
    assert.equal(setWh.status, 200);

    const tested = await req('POST', `/api/v1/bots/${createdBot.id}/webhook/test`, { token: userToken });
    assert.equal(tested.status, 200);
    assert.equal(tested.data.delivery.status, 'DELIVERED');
    assert.ok(capturedWebhook);
    const ts = capturedWebhook.opts.headers['X-DigitalChat-Timestamp'];
    const sig = capturedWebhook.opts.headers['X-DigitalChat-Signature'];
    assert.equal(verifyWebhookSignature('my_webhook_secret_123', ts, capturedWebhook.opts.body, sig), true);
  });

  it('allows Owner to inspect chat, send owner message, suspend bot, and create JSON backup', async () => {
    const ownerMsg = await req('POST', `/api/v1/owner/chats/${botChatId}/messages`, {
      token: ownerToken,
      body: { message: 'Owner administrative notice' },
    });
    assert.equal(ownerMsg.status, 201);
    assert.equal(ownerMsg.data.message.isOwnerAction, true);

    const patchBot = await req('PATCH', `/api/v1/owner/bots/${createdBot.id}`, {
      token: ownerToken,
      body: { status: 'SUSPENDED', isVerified: true },
    });
    assert.equal(patchBot.status, 200);
    assert.equal(patchBot.data.bot.status, 'SUSPENDED');

    const bkp = await req('POST', '/api/v1/owner/backups', { token: ownerToken });
    assert.equal(bkp.status, 201);
    assert.ok(bkp.data.backup.sizeBytes > 0);
  });
});
