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

test('health endpoint reports ok with iceServers', async () => {
  const { status, json } = await api('/api/health');
  assert.equal(status, 200);
  assert.equal(json.status, 'ok');
  assert.equal(json.service, 'digital-chat-backend');
  assert.ok(Array.isArray(json.iceServers));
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
