import assert from 'node:assert/strict';
import fs from 'node:fs';
import os from 'node:os';
import path from 'node:path';
import { after, before, test } from 'node:test';
import { createAppServer } from '../src/server.js';

let server;
let baseUrl;
let tmpDir;
let ownerToken;
let secondToken;
let secondUserId;
let createdChatId;
let createdProductId;

before(async () => {
  tmpDir = fs.mkdtempSync(path.join(os.tmpdir(), 'digital-chat-test-'));
  const app = createAppServer({
    PORT: '0',
    HOST: '127.0.0.1',
    JWT_SECRET: 'test-secret-key-at-least-32-characters-long',
    DATA_DIR: path.join(tmpDir, 'data'),
    UPLOAD_DIR: path.join(tmpDir, 'uploads'),
    ALLOWED_ORIGINS: 'http://localhost:3000',
  });
  server = app.server;
  await new Promise((resolve) => server.listen(0, '127.0.0.1', resolve));
  const addr = server.address();
  baseUrl = `http://127.0.0.1:${addr.port}`;
});

after(async () => {
  await new Promise((resolve) => server.close(resolve));
  fs.rmSync(tmpDir, { recursive: true, force: true });
});

async function api(route, { method = 'GET', token, body } = {}) {
  const headers = {};
  if (token) headers.Authorization = `Bearer ${token}`;
  if (body !== undefined) headers['Content-Type'] = 'application/json';
  const res = await fetch(`${baseUrl}${route}`, {
    method,
    headers,
    body: body !== undefined ? JSON.stringify(body) : undefined,
  });
  const json = await res.json();
  return { status: res.status, json };
}

test('health endpoint reports ok with v1.1.0, ngrok metadata, and iceServers', async () => {
  const { status, json } = await api('/api/health');
  assert.equal(status, 200);
  assert.equal(json.status, 'ok');
  assert.equal(json.service, 'digital-chat-backend');
  assert.equal(json.version, '1.1.0');
  assert.ok(json.ngrok && typeof json.ngrok === 'object');
  assert.equal(typeof json.ngrok.enabled, 'boolean');
  assert.ok(Array.isArray(json.iceServers));
});

test('CORS preflight allows ngrok-skip-browser-warning header', async () => {
  const res = await fetch(`${baseUrl}/api/health`, {
    method: 'OPTIONS',
    headers: {
      Origin: 'http://localhost:3000',
      'Access-Control-Request-Method': 'GET',
      'Access-Control-Request-Headers': 'ngrok-skip-browser-warning,Authorization',
    },
  });
  assert.ok(res.status === 200 || res.status === 204);
  const allowedHeaders = res.headers.get('access-control-allow-headers') || '';
  assert.ok(allowedHeaders.toLowerCase().includes('ngrok-skip-browser-warning'));
});

test('auth registers users, hashes password, rejects bad login', async () => {
  const reg1 = await api('/api/auth/register', {
    method: 'POST',
    body: { name: 'Sara', email: 'sara@example.com', password: 'StrongPassword1!' },
  });
  assert.equal(reg1.status, 201);
  assert.equal(reg1.json.user.role, 'ADMIN');
  assert.equal(reg1.json.user.passwordHash, undefined);
  ownerToken = reg1.json.token;

  const reg2 = await api('/api/auth/register', {
    method: 'POST',
    body: { name: 'Omar', email: 'omar@example.com', password: 'StrongPassword2!' },
  });
  assert.equal(reg2.status, 201);
  assert.equal(reg2.json.user.role, 'USER');
  secondToken = reg2.json.token;
  secondUserId = reg2.json.user.id;

  const badLogin = await api('/api/auth/login', {
    method: 'POST',
    body: { email: 'sara@example.com', password: 'wrong' },
  });
  assert.equal(badLogin.status, 401);

  const me = await api('/api/auth/me', { token: ownerToken });
  assert.equal(me.status, 200);
  assert.equal(me.json.user.email, 'sara@example.com');
});

test('protected routes reject unauthenticated access and enforce chat ownership', async () => {
  const unauth = await api('/api/chats');
  assert.equal(unauth.status, 401);

  const chatRes = await api('/api/chats', {
    method: 'POST',
    token: ownerToken,
    body: { name: 'Private Notes' },
  });
  assert.equal(chatRes.status, 201);
  createdChatId = chatRes.json.chat.chatId;

  const msgRes = await api(`/api/chats/${createdChatId}/messages`, {
    method: 'POST',
    token: ownerToken,
    body: { message: 'Hello Digital Chat!' },
  });
  assert.equal(msgRes.status, 201);

  // Second user must NOT read or write first user's chat
  const forbidden = await api(`/api/chats/${createdChatId}/messages`, { token: secondToken });
  assert.equal(forbidden.status, 403);
});

test('server calculates order totals strictly from catalog prices', async () => {
  const prodRes = await api('/api/business/catalog', {
    method: 'POST',
    token: ownerToken,
    body: { name: 'Pro Plan', price: 25.5, currency: 'USD' },
  });
  assert.equal(prodRes.status, 201);
  createdProductId = prodRes.json.product.id;

  // Attempt to pass tampered total=0.01 — server must ignore and compute 25.5 * 2 = 51.00
  const orderRes = await api('/api/business/orders', {
    method: 'POST',
    token: ownerToken,
    body: {
      items: [{ productId: createdProductId, quantity: 2 }],
      total: 0.01,
    },
  });
  assert.equal(orderRes.status, 201);
  assert.equal(orderRes.json.order.subtotal, 51);
  assert.equal(orderRes.json.order.total, 51);
});

test('admin analytics requires ADMIN role and rejects regular USER', async () => {
  const userAttempt = await api('/api/admin/analytics', { token: secondToken });
  assert.equal(userAttempt.status, 403);

  const adminRes = await api('/api/admin/analytics', { token: ownerToken });
  assert.equal(adminRes.status, 200);
  assert.equal(adminRes.json.users, 2);
  assert.equal(adminRes.json.orders, 1);
});

test('upload enforces MIME allowlist and serves saved files safely', async () => {
  const badRes = await fetch(`${baseUrl}/api/uploads`, {
    method: 'POST',
    headers: { Authorization: `Bearer ${ownerToken}`, 'Content-Type': 'application/javascript' },
    body: 'alert(1)',
  });
  assert.equal(badRes.status, 415);

  const goodRes = await fetch(`${baseUrl}/api/uploads`, {
    method: 'POST',
    headers: { Authorization: `Bearer ${ownerToken}`, 'Content-Type': 'text/plain' },
    body: 'hello digital chat',
  });
  assert.equal(goodRes.status, 201);
  const uploaded = await goodRes.json();
  assert.ok(uploaded.url.startsWith('/api/uploads/'));

  const dl = await fetch(`${baseUrl}${uploaded.url}`);
  assert.equal(dl.status, 200);
  assert.equal(await dl.text(), 'hello digital chat');
});

test('scheduled messages create list and cancel cleanly', async () => {
  const futureTs = Date.now() + 60_000;
  const create = await api('/api/scheduled', {
    method: 'POST',
    token: ownerToken,
    body: { chatId: createdChatId, message: 'Reminder later', scheduledFor: futureTs },
  });
  assert.equal(create.status, 201);
  const schId = create.json.scheduledMessage.id;
  assert.equal(create.json.scheduledMessage.status, 'SCHEDULED');

  const list = await api('/api/scheduled', { token: ownerToken });
  assert.equal(list.status, 200);
  assert.ok(list.json.scheduledMessages.some((s) => s.id === schId));

  // Second user must not cancel owner's scheduled message
  const badDel = await api(`/api/scheduled/${schId}`, { method: 'DELETE', token: secondToken });
  assert.equal(badDel.status, 403);

  const del = await api(`/api/scheduled/${schId}`, { method: 'DELETE', token: ownerToken });
  assert.equal(del.status, 200);
  assert.equal(del.json.scheduledMessage.status, 'CANCELLED');
});

test('group moderation enforces join approval, slow mode, mute, ban and unban', async () => {
  const grpRes = await api('/api/groups', {
    method: 'POST',
    token: ownerToken,
    body: { name: 'Moderated Group', requireJoinApproval: true },
  });
  assert.equal(grpRes.status, 201);
  const groupId = grpRes.json.group.id;

  // Set slow mode 30s
  const settingsRes = await api(`/api/groups/${groupId}/settings`, {
    method: 'PATCH',
    token: ownerToken,
    body: { slowModeSeconds: 30 },
  });
  assert.equal(settingsRes.status, 200);
  assert.equal(settingsRes.json.group.slowModeSeconds, 30);

  // Regular member requests to join
  const jrRes = await api(`/api/groups/${groupId}/join-requests`, {
    method: 'POST',
    token: secondToken,
    body: { note: 'Please let me in' },
  });
  assert.equal(jrRes.status, 201);
  assert.equal(jrRes.json.pending, true);
  const reqId = jrRes.json.request.id;

  // Approve join request
  const approve = await api(`/api/groups/${groupId}/join-requests/${reqId}/approve`, {
    method: 'POST',
    token: ownerToken,
  });
  assert.equal(approve.status, 200);
  const secondUserId = jrRes.json.request.userId;

  // First message succeeds, second immediately blocked by slow mode (429)
  const msg1 = await api(`/api/chats/${groupId}/messages`, {
    method: 'POST',
    token: secondToken,
    body: { message: 'Hello group' },
  });
  assert.equal(msg1.status, 201);
  const msg2 = await api(`/api/chats/${groupId}/messages`, {
    method: 'POST',
    token: secondToken,
    body: { message: 'Spam too fast' },
  });
  assert.equal(msg2.status, 429);

  // Mute blocks member
  const mute = await api(`/api/groups/${groupId}/members/${secondUserId}/mute`, {
    method: 'POST',
    token: ownerToken,
  });
  assert.equal(mute.status, 200);
  const mutedSend = await api(`/api/chats/${groupId}/messages`, {
    method: 'POST',
    token: secondToken,
    body: { message: 'While muted' },
  });
  assert.equal(mutedSend.status, 403);

  // Ban removes member and blocks re-request; unban clears ban
  const ban = await api(`/api/groups/${groupId}/members/${secondUserId}/ban`, {
    method: 'POST',
    token: ownerToken,
    body: { reason: 'Rule violation' },
  });
  assert.equal(ban.status, 200);
  const bannedJr = await api(`/api/groups/${groupId}/join-requests`, {
    method: 'POST',
    token: secondToken,
    body: {},
  });
  assert.equal(bannedJr.status, 403);

  const unban = await api(`/api/groups/${groupId}/unban/${secondUserId}`, {
    method: 'POST',
    token: ownerToken,
  });
  assert.equal(unban.status, 200);
  assert.equal(unban.json.group.bannedMembers.length, 0);
});

test('statuses support voice metadata and replies, channels support categories and polls', async () => {
  const stRes = await api('/api/statuses', {
    method: 'POST',
    token: ownerToken,
    body: { audioUrl: '/api/uploads/sample.m4a', audioDurationSec: 12, audience: 'contacts' },
  });
  assert.equal(stRes.status, 201);
  const statusId = stRes.json.status.id;

  const replyRes = await api(`/api/statuses/${statusId}/reply`, {
    method: 'POST',
    token: secondToken,
    body: { text: 'Great voice note!' },
  });
  assert.equal(replyRes.status, 201);
  assert.equal(replyRes.json.status.replies.length, 1);

  const chRes = await api('/api/channels', {
    method: 'POST',
    token: ownerToken,
    body: { name: 'Tech Daily', description: 'News', category: 'Tech' },
  });
  assert.equal(chRes.status, 201);
  assert.equal(chRes.json.channel.category, 'Tech');
  assert.equal(chRes.json.channel.isVerified, true);
  const chId = chRes.json.channel.id;

  const pollRes = await api(`/api/channels/${chId}/polls`, {
    method: 'POST',
    token: ownerToken,
    body: { question: 'Best feature?', options: ['SSE', 'Polls'] },
  });
  assert.equal(pollRes.status, 201);
  const postId = pollRes.json.post.id;

  const voteRes = await api(`/api/channels/${chId}/polls/${postId}/vote`, {
    method: 'POST',
    token: secondToken,
    body: { option: 'SSE' },
  });
  assert.equal(voteRes.status, 200);
  assert.equal(voteRes.json.post.pollVotes.SSE.length, 1);
});

test('realtime call-signal validates payload and accepts valid signals', async () => {
  const badKind = await api('/api/realtime/call-signal', {
    method: 'POST',
    token: ownerToken,
    body: { toUserId: secondUserId, kind: 'bogus' },
  });
  assert.equal(badKind.status, 400);

  const badTarget = await api('/api/realtime/call-signal', {
    method: 'POST',
    token: ownerToken,
    body: { toUserId: 'nonexistent-user', kind: 'offer' },
  });
  assert.equal(badTarget.status, 400);

  for (const kind of ['offer', 'answer', 'ice', 'end']) {
    const okRes = await api('/api/realtime/call-signal', {
      method: 'POST',
      token: ownerToken,
      body: { toUserId: secondUserId, kind, data: { video: false } },
    });
    assert.equal(okRes.status, 200);
    assert.equal(okRes.json.ok, true);
  }
});

