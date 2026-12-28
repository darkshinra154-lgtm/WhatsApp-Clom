import crypto from 'node:crypto';
import fs from 'node:fs';
import path from 'node:path';
import {
  extractBearerToken,
  hashPassword,
  publicUser,
  signToken,
  verifyPassword,
  verifyToken,
} from './auth.js';
import {
  cleanString,
  extensionForMime,
  isSafeId,
  isSafeMimeType,
  isSafeNumber,
  isValidEmail,
} from './validation.js';

const MAX_JSON_BYTES = 1024 * 1024; // 1 MB

function sendJson(res, status, data) {
  const body = JSON.stringify(data);
  res.writeHead(status, {
    'Content-Type': 'application/json; charset=utf-8',
    'Content-Length': Buffer.byteLength(body),
  });
  res.end(body);
}

function readJsonBody(req) {
  return new Promise((resolve, reject) => {
    let size = 0;
    const chunks = [];
    req.on('data', (chunk) => {
      size += chunk.length;
      if (size > MAX_JSON_BYTES) {
        reject(Object.assign(new Error('Payload too large'), { statusCode: 413 }));
        req.destroy();
        return;
      }
      chunks.push(chunk);
    });
    req.on('end', () => {
      if (chunks.length === 0) return resolve({});
      try {
        resolve(JSON.parse(Buffer.concat(chunks).toString('utf8')));
      } catch {
        reject(Object.assign(new Error('Invalid JSON body'), { statusCode: 400 }));
      }
    });
    req.on('error', reject);
  });
}

function readRawBody(req, maxBytes) {
  return new Promise((resolve, reject) => {
    let size = 0;
    const chunks = [];
    req.on('data', (chunk) => {
      size += chunk.length;
      if (size > maxBytes) {
        reject(Object.assign(new Error('File exceeds upload limit'), { statusCode: 413 }));
        req.destroy();
        return;
      }
      chunks.push(chunk);
    });
    req.on('end', () => resolve(Buffer.concat(chunks)));
    req.on('error', reject);
  });
}

export function createRouter({ config, store, realtime, authLimiter, apiLimiter }) {
  fs.mkdirSync(config.uploadDir, { recursive: true });
  const uploadRoot = path.resolve(config.uploadDir) + path.sep;

  function requireAuth(req, res) {
    const token = extractBearerToken(req);
    if (!token) {
      sendJson(res, 401, { error: 'Authentication required' });
      return null;
    }
    const claims = verifyToken(token, config.jwtSecret);
    if (!claims) {
      sendJson(res, 401, { error: 'Invalid or expired token' });
      return null;
    }
    const user = store.findUserById(claims.sub);
    if (!user) {
      sendJson(res, 401, { error: 'Account not found' });
      return null;
    }
    return user;
  }

  return async function handleRequest(req, res) {
    const url = new URL(req.url || '/', `http://${req.headers.host || 'localhost'}`);
    const pathname = url.pathname;
    const method = (req.method || 'GET').toUpperCase();
    const clientIp = String(req.headers['x-forwarded-for'] || req.socket.remoteAddress || 'local').split(',')[0].trim();

    // Global rate limit on API paths
    if (pathname.startsWith('/api/')) {
      const limiter = pathname.startsWith('/api/auth/') ? authLimiter : apiLimiter;
      const limit = limiter(clientIp);
      if (!limit.allowed) {
        return sendJson(res, 429, { error: 'Too many requests, please retry later' });
      }
    }

    // ---------- Health ----------
    if (method === 'GET' && pathname === '/api/health') {
      return sendJson(res, 200, {
        status: 'ok',
        service: 'digital-chat-backend',
        version: '1.0.0',
        timestamp: Date.now(),
        iceServers: config.iceServers,
      });
    }

    // ---------- Auth ----------
    if (method === 'POST' && pathname === '/api/auth/register') {
      const body = await readJsonBody(req);
      const name = cleanString(body.name, 80);
      const email = cleanString(body.email, 254).toLowerCase();
      const password = typeof body.password === 'string' ? body.password : '';
      const phone = cleanString(body.phone, 32);

      if (!name || !isValidEmail(email) || password.length < 8) {
        return sendJson(res, 400, {
          error: 'Valid name, email, and password (minimum 8 characters) are required',
        });
      }
      if (store.findUserByEmail(email)) {
        return sendJson(res, 409, { error: 'Email is already registered' });
      }

      const role =
        (config.adminEmail && email === config.adminEmail) || store.db.users.length === 0
          ? 'ADMIN'
          : 'USER';

      const user = {
        id: store.newId('usr'),
        name,
        email,
        phone,
        bio: '',
        role,
        passwordHash: hashPassword(password),
        avatarUrl: '',
        createdAt: Date.now(),
      };
      store.db.users.push(user);
      store.addAudit(user.id, 'user.register', email);
      store.save();

      const token = signToken({ sub: user.id, role: user.role }, config.jwtSecret, config.jwtTtlSeconds);
      return sendJson(res, 201, { token, user: publicUser(user) });
    }

    if (method === 'POST' && pathname === '/api/auth/login') {
      const body = await readJsonBody(req);
      const email = cleanString(body.email, 254).toLowerCase();
      const password = typeof body.password === 'string' ? body.password : '';
      const user = store.findUserByEmail(email);

      if (!user || !verifyPassword(password, user.passwordHash)) {
        return sendJson(res, 401, { error: 'Invalid email or password' });
      }
      const token = signToken({ sub: user.id, role: user.role }, config.jwtSecret, config.jwtTtlSeconds);
      store.addAudit(user.id, 'user.login', email);
      store.save();
      return sendJson(res, 200, { token, user: publicUser(user) });
    }

    if (method === 'GET' && pathname === '/api/auth/me') {
      const user = requireAuth(req, res);
      if (!user) return;
      return sendJson(res, 200, { user: publicUser(user) });
    }

    // ---------- Real-time SSE stream ----------
    if (method === 'GET' && pathname === '/api/events') {
      const token = extractBearerToken(req);
      if (!token) return sendJson(res, 401, { error: 'Authentication required' });
      const claims = verifyToken(token, config.jwtSecret);
      if (!claims || !store.findUserById(claims.sub)) {
        return sendJson(res, 401, { error: 'Invalid or expired token' });
      }
      return realtime.addClient(claims.sub, res);
    }

    // ---------- Profile ----------
    if (method === 'PATCH' && pathname === '/api/profile') {
      const user = requireAuth(req, res);
      if (!user) return;
      const body = await readJsonBody(req);
      if (body.name !== undefined) user.name = cleanString(body.name, 80) || user.name;
      if (body.bio !== undefined) user.bio = cleanString(body.bio, 240);
      if (body.phone !== undefined) user.phone = cleanString(body.phone, 32);
      store.save();
      return sendJson(res, 200, { user: publicUser(user) });
    }

    // ---------- Contacts ----------
    if (pathname === '/api/contacts' && method === 'GET') {
      const user = requireAuth(req, res);
      if (!user) return;
      return sendJson(res, 200, { contacts: store.db.contacts[user.id] || [] });
    }
    if (pathname === '/api/contacts' && method === 'POST') {
      const user = requireAuth(req, res);
      if (!user) return;
      const body = await readJsonBody(req);
      const name = cleanString(body.name, 80);
      if (!name) return sendJson(res, 400, { error: 'Contact name is required' });
      const contact = {
        id: store.newId('cnt'),
        name,
        phone: cleanString(body.phone, 32),
        username: cleanString(body.username, 40),
        bio: cleanString(body.bio, 180),
        isFavorite: Boolean(body.isFavorite),
        createdAt: Date.now(),
      };
      store.db.contacts[user.id] = [contact, ...(store.db.contacts[user.id] || [])];
      store.save();
      return sendJson(res, 201, { contact });
    }

    // ---------- Chats & Messages ----------
    if (pathname === '/api/chats' && method === 'GET') {
      const user = requireAuth(req, res);
      if (!user) return;
      const chats = Object.values(store.db.chats)
        .filter((c) => Array.isArray(c.participantIds) && c.participantIds.includes(user.id))
        .sort((a, b) => (b.lastTime || 0) - (a.lastTime || 0));
      return sendJson(res, 200, { chats });
    }

    if (pathname === '/api/chats' && method === 'POST') {
      const user = requireAuth(req, res);
      if (!user) return;
      const body = await readJsonBody(req);
      const chatId = isSafeId(body.chatId) ? body.chatId : store.newId('chat');
      const existing = store.db.chats[chatId];
      if (existing) {
        if (!existing.participantIds.includes(user.id)) {
          return sendJson(res, 403, { error: 'Forbidden' });
        }
        return sendJson(res, 200, { chat: existing });
      }
      const extraParticipants = Array.isArray(body.participantIds)
        ? body.participantIds.filter((id) => typeof id === 'string' && isSafeId(id) && store.findUserById(id))
        : [];
      const participants = Array.from(new Set([user.id, ...extraParticipants]));
      const chat = {
        chatId,
        name: cleanString(body.name, 100) || 'Chat',
        isGroup: Boolean(body.isGroup),
        participantIds: participants,
        lastMessage: '',
        lastTime: Date.now(),
        createdAt: Date.now(),
      };
      store.db.chats[chatId] = chat;
      store.db.messages[chatId] = [];
      store.save();
      return sendJson(res, 201, { chat });
    }

    const messagesMatch = pathname.match(/^\/api\/chats\/([^/]+)\/messages$/);
    if (messagesMatch) {
      const user = requireAuth(req, res);
      if (!user) return;
      const chatId = decodeURIComponent(messagesMatch[1]);
      if (!isSafeId(chatId)) return sendJson(res, 400, { error: 'Invalid chat id' });

      if (method === 'GET') {
        if (!store.userCanAccessChat(user.id, chatId)) {
          return sendJson(res, 403, { error: 'Chat not accessible' });
        }
        return sendJson(res, 200, { messages: store.db.messages[chatId] || [] });
      }

      if (method === 'POST') {
        const body = await readJsonBody(req);
        if (!store.db.chats[chatId]) {
          // Auto-create a private chat owned by the sender when syncing from Android client
          store.db.chats[chatId] = {
            chatId,
            name: cleanString(body.chatName, 100) || chatId,
            isGroup: Boolean(body.isGroup),
            participantIds: [user.id],
            lastMessage: '',
            lastTime: Date.now(),
            createdAt: Date.now(),
          };
          store.db.messages[chatId] = [];
        }
        if (!store.userCanAccessChat(user.id, chatId)) {
          return sendJson(res, 403, { error: 'Chat not accessible' });
        }
        const text = cleanString(body.message, 4000);
        const type = cleanString(body.type, 24) || 'TEXT';
        const message = {
          id: isSafeId(body.id) ? body.id : store.newId('msg'),
          chatId,
          senderId: user.id,
          senderName: user.name,
          message: text,
          type,
          status: 'SENT',
          timestamp: Date.now(),
          isEdited: false,
          isPinned: false,
          isStarred: false,
          isViewOnce: Boolean(body.isViewOnce),
          isDeletedForEveryone: false,
          replyToId: cleanString(body.replyToId, 120) || null,
          reactions: {},
        };
        store.db.messages[chatId] = [...(store.db.messages[chatId] || []), message];
        store.db.chats[chatId].lastMessage = text || `[${type}]`;
        store.db.chats[chatId].lastTime = message.timestamp;
        store.save();
        realtime.emitToUsers(store.db.chats[chatId].participantIds, 'message:new', message);
        return sendJson(res, 201, { message });
      }
    }

    const messageItemMatch = pathname.match(/^\/api\/chats\/([^/]+)\/messages\/([^/]+)$/);
    if (messageItemMatch && (method === 'PATCH' || method === 'DELETE')) {
      const user = requireAuth(req, res);
      if (!user) return;
      const chatId = decodeURIComponent(messageItemMatch[1]);
      const msgId = decodeURIComponent(messageItemMatch[2]);
      if (!store.userCanAccessChat(user.id, chatId)) {
        return sendJson(res, 403, { error: 'Chat not accessible' });
      }
      const list = store.db.messages[chatId] || [];
      const target = list.find((m) => m.id === msgId);
      if (!target) return sendJson(res, 404, { error: 'Message not found' });

      if (method === 'DELETE') {
        if (target.senderId !== user.id && user.role !== 'ADMIN') {
          return sendJson(res, 403, { error: 'Only the sender can delete this message' });
        }
        target.isDeletedForEveryone = true;
        target.message = '';
        store.save();
        realtime.emitToUsers(store.db.chats[chatId].participantIds, 'message:deleted', { chatId, id: msgId });
        return sendJson(res, 200, { message: target });
      }

      const body = await readJsonBody(req);
      if (body.message !== undefined) {
        if (target.senderId !== user.id) {
          return sendJson(res, 403, { error: 'Only the sender can edit text' });
        }
        target.message = cleanString(body.message, 4000);
        target.isEdited = true;
      }
      if (body.reaction !== undefined) {
        const emoji = cleanString(body.reaction, 16);
        if (emoji) {
          const current = new Set(target.reactions[emoji] || []);
          if (current.has(user.id)) current.delete(user.id);
          else current.add(user.id);
          target.reactions[emoji] = Array.from(current);
          if (target.reactions[emoji].length === 0) delete target.reactions[emoji];
        }
      }
      if (body.isPinned !== undefined) target.isPinned = Boolean(body.isPinned);
      if (body.isStarred !== undefined) target.isStarred = Boolean(body.isStarred);
      if (body.status === 'DELIVERED' || body.status === 'READ') target.status = body.status;
      store.save();
      realtime.emitToUsers(store.db.chats[chatId].participantIds, 'message:updated', target);
      return sendJson(res, 200, { message: target });
    }

    // ---------- Typing & WebRTC Call Signaling ----------
    if (method === 'POST' && pathname === '/api/realtime/typing') {
      const user = requireAuth(req, res);
      if (!user) return;
      const body = await readJsonBody(req);
      const chatId = cleanString(body.chatId, 120);
      if (!store.userCanAccessChat(user.id, chatId)) {
        return sendJson(res, 403, { error: 'Chat not accessible' });
      }
      realtime.emitToUsers(store.db.chats[chatId].participantIds, 'typing:update', {
        chatId,
        userId: user.id,
        name: user.name,
        typing: Boolean(body.typing),
      });
      return sendJson(res, 200, { ok: true });
    }

    if (method === 'POST' && pathname === '/api/realtime/call-signal') {
      const user = requireAuth(req, res);
      if (!user) return;
      const body = await readJsonBody(req);
      const toUserId = cleanString(body.toUserId, 120);
      const kind = cleanString(body.kind, 24);
      if (!['offer', 'answer', 'ice', 'end'].includes(kind) || !store.findUserById(toUserId)) {
        return sendJson(res, 400, { error: 'Invalid signaling payload' });
      }
      realtime.emitToUser(toUserId, `call:${kind}`, {
        fromUserId: user.id,
        fromName: user.name,
        data: body.data || null,
        timestamp: Date.now(),
      });
      return sendJson(res, 200, { ok: true });
    }

    // ---------- Groups ----------
    if (pathname === '/api/groups' && method === 'GET') {
      const user = requireAuth(req, res);
      if (!user) return;
      const groups = Object.values(store.db.groups).filter((g) => g.members.some((m) => m.id === user.id));
      return sendJson(res, 200, { groups });
    }
    if (pathname === '/api/groups' && method === 'POST') {
      const user = requireAuth(req, res);
      if (!user) return;
      const body = await readJsonBody(req);
      const name = cleanString(body.name, 100);
      if (!name) return sendJson(res, 400, { error: 'Group name is required' });
      const groupId = store.newId('grp');
      const group = {
        id: groupId,
        name,
        description: cleanString(body.description, 400),
        inviteCode: crypto.randomBytes(4).toString('hex').toUpperCase(),
        ownerId: user.id,
        members: [{ id: user.id, name: user.name, role: 'OWNER' }],
        permissions: {
          membersCanSendMessages: true,
          membersCanAddMembers: false,
          membersCanCreatePolls: true,
        },
        createdAt: Date.now(),
      };
      store.db.groups[groupId] = group;
      store.db.chats[groupId] = {
        chatId: groupId,
        name: group.name,
        isGroup: true,
        participantIds: [user.id],
        lastMessage: '',
        lastTime: Date.now(),
        createdAt: Date.now(),
      };
      store.db.messages[groupId] = [];
      store.addAudit(user.id, 'group.create', groupId);
      store.save();
      return sendJson(res, 201, { group });
    }

    // ---------- Broadcasts ----------
    if (pathname === '/api/broadcasts' && method === 'GET') {
      const user = requireAuth(req, res);
      if (!user) return;
      return sendJson(res, 200, { broadcasts: store.db.broadcasts[user.id] || [] });
    }
    if (pathname === '/api/broadcasts' && method === 'POST') {
      const user = requireAuth(req, res);
      if (!user) return;
      const body = await readJsonBody(req);
      const name = cleanString(body.name, 80);
      if (!name) return sendJson(res, 400, { error: 'Broadcast name is required' });
      const list = {
        id: store.newId('bc'),
        name,
        recipientIds: Array.isArray(body.recipientIds) ? body.recipientIds.slice(0, 256).map((x) => cleanString(x, 120)) : [],
        createdAt: Date.now(),
      };
      store.db.broadcasts[user.id] = [list, ...(store.db.broadcasts[user.id] || [])];
      store.save();
      return sendJson(res, 201, { broadcast: list });
    }

    // ---------- Statuses (24h TTL) ----------
    if (pathname === '/api/statuses' && method === 'GET') {
      const user = requireAuth(req, res);
      if (!user) return;
      store.pruneExpiredStatuses();
      return sendJson(res, 200, { statuses: store.db.statuses });
    }
    if (pathname === '/api/statuses' && method === 'POST') {
      const user = requireAuth(req, res);
      if (!user) return;
      const body = await readJsonBody(req);
      const text = cleanString(body.text, 700);
      if (!text && !body.mediaUrl) {
        return sendJson(res, 400, { error: 'Status text or mediaUrl is required' });
      }
      const now = Date.now();
      const status = {
        id: store.newId('st'),
        authorId: user.id,
        authorName: user.name,
        text,
        mediaUrl: cleanString(body.mediaUrl, 500),
        createdAt: now,
        expiresAt: now + 24 * 60 * 60 * 1000,
      };
      store.db.statuses.unshift(status);
      store.save();
      return sendJson(res, 201, { status });
    }

    // ---------- Channels & Communities ----------
    if (pathname === '/api/channels' && method === 'GET') {
      const user = requireAuth(req, res);
      if (!user) return;
      return sendJson(res, 200, { channels: Object.values(store.db.channels) });
    }
    if (pathname === '/api/channels' && method === 'POST') {
      const user = requireAuth(req, res);
      if (!user) return;
      const body = await readJsonBody(req);
      const name = cleanString(body.name, 100);
      if (!name) return sendJson(res, 400, { error: 'Channel name is required' });
      const channel = {
        id: store.newId('ch'),
        name,
        description: cleanString(body.description, 400),
        ownerId: user.id,
        followers: [user.id],
        posts: [],
        createdAt: Date.now(),
      };
      store.db.channels[channel.id] = channel;
      store.save();
      return sendJson(res, 201, { channel });
    }

    if (pathname === '/api/communities' && method === 'GET') {
      const user = requireAuth(req, res);
      if (!user) return;
      return sendJson(res, 200, { communities: Object.values(store.db.communities) });
    }
    if (pathname === '/api/communities' && method === 'POST') {
      const user = requireAuth(req, res);
      if (!user) return;
      const body = await readJsonBody(req);
      const name = cleanString(body.name, 100);
      if (!name) return sendJson(res, 400, { error: 'Community name is required' });
      const community = {
        id: store.newId('com'),
        name,
        description: cleanString(body.description, 400),
        ownerId: user.id,
        memberIds: [user.id],
        subgroupIds: [],
        createdAt: Date.now(),
      };
      store.db.communities[community.id] = community;
      store.save();
      return sendJson(res, 201, { community });
    }

    // ---------- Business Catalog & Server-Calculated Orders ----------
    if (pathname === '/api/business/catalog' && method === 'GET') {
      const user = requireAuth(req, res);
      if (!user) return;
      return sendJson(res, 200, { products: store.db.catalog[user.id] || [] });
    }
    if (pathname === '/api/business/catalog' && method === 'POST') {
      const user = requireAuth(req, res);
      if (!user) return;
      const body = await readJsonBody(req);
      const name = cleanString(body.name, 120);
      const price = Number(body.price);
      if (!name || !isSafeNumber(price, { min: 0.01, max: 1_000_000 })) {
        return sendJson(res, 400, { error: 'Valid product name and positive price are required' });
      }
      const product = {
        id: store.newId('prd'),
        ownerId: user.id,
        name,
        description: cleanString(body.description, 500),
        price: Number(price.toFixed(2)),
        currency: cleanString(body.currency, 8) || 'USD',
        sku: cleanString(body.sku, 40),
        category: cleanString(body.category, 60),
        createdAt: Date.now(),
      };
      store.db.catalog[user.id] = [product, ...(store.db.catalog[user.id] || [])];
      store.save();
      return sendJson(res, 201, { product });
    }

    if (pathname === '/api/business/orders' && method === 'GET') {
      const user = requireAuth(req, res);
      if (!user) return;
      const orders = store.db.orders.filter(
        (o) => o.buyerId === user.id || o.sellerId === user.id || user.role === 'ADMIN'
      );
      return sendJson(res, 200, { orders });
    }
    if (pathname === '/api/business/orders' && method === 'POST') {
      const user = requireAuth(req, res);
      if (!user) return;
      const body = await readJsonBody(req);
      const sellerId = isSafeId(body.sellerId) ? body.sellerId : user.id;
      const items = Array.isArray(body.items) ? body.items : [];
      if (items.length === 0) return sendJson(res, 400, { error: 'Order items are required' });

      // Never trust client-supplied prices or totals: look up authoritative catalog records.
      const catalog = store.db.catalog[sellerId] || [];
      let subtotal = 0;
      const verifiedItems = [];
      for (const item of items) {
        const product = catalog.find((p) => p.id === item.productId);
        const qty = Number.parseInt(String(item.quantity || 0), 10);
        if (!product || !Number.isFinite(qty) || qty < 1 || qty > 100) {
          return sendJson(res, 400, { error: 'Invalid product or quantity in order' });
        }
        const lineTotal = Number((product.price * qty).toFixed(2));
        subtotal += lineTotal;
        verifiedItems.push({
          productId: product.id,
          name: product.name,
          unitPrice: product.price,
          quantity: qty,
          lineTotal,
        });
      }
      subtotal = Number(subtotal.toFixed(2));
      const shippingFee = 0;
      const total = Number((subtotal + shippingFee).toFixed(2));

      const order = {
        id: store.newId('ord'),
        buyerId: user.id,
        sellerId,
        items: verifiedItems,
        subtotal,
        shippingFee,
        total,
        status: 'PENDING',
        createdAt: Date.now(),
      };
      store.db.orders.unshift(order);
      store.addAudit(user.id, 'order.create', order.id);
      store.save();
      return sendJson(res, 201, { order });
    }

    // ---------- Linked Devices ----------
    if (pathname === '/api/devices' && method === 'GET') {
      const user = requireAuth(req, res);
      if (!user) return;
      return sendJson(res, 200, { devices: store.db.devices[user.id] || [] });
    }
    if (pathname === '/api/devices' && method === 'POST') {
      const user = requireAuth(req, res);
      if (!user) return;
      const body = await readJsonBody(req);
      const device = {
        id: store.newId('dev'),
        deviceName: cleanString(body.deviceName, 80) || 'Linked Device',
        platform: cleanString(body.platform, 40) || 'Web',
        isActive: true,
        lastActiveAt: Date.now(),
      };
      store.db.devices[user.id] = [device, ...(store.db.devices[user.id] || [])];
      store.save();
      return sendJson(res, 201, { device });
    }

    // ---------- Reports & Admin Dashboard ----------
    if (pathname === '/api/reports' && method === 'POST') {
      const user = requireAuth(req, res);
      if (!user) return;
      const body = await readJsonBody(req);
      const targetId = cleanString(body.targetId, 120);
      const reason = cleanString(body.reason, 400);
      if (!targetId || !reason) return sendJson(res, 400, { error: 'targetId and reason required' });
      const report = {
        id: store.newId('rep'),
        reporterId: user.id,
        targetId,
        targetType: cleanString(body.targetType, 40) || 'MESSAGE',
        reason,
        status: 'OPEN',
        createdAt: Date.now(),
      };
      store.db.reports.unshift(report);
      store.addAudit(user.id, 'report.create', targetId);
      store.save();
      return sendJson(res, 201, { report });
    }

    if (pathname === '/api/admin/analytics' && method === 'GET') {
      const user = requireAuth(req, res);
      if (!user) return;
      if (user.role !== 'ADMIN') return sendJson(res, 403, { error: 'Admin access required' });
      return sendJson(res, 200, {
        users: store.db.users.length,
        chats: Object.keys(store.db.chats).length,
        messages: Object.values(store.db.messages).reduce((acc, arr) => acc + arr.length, 0),
        groups: Object.keys(store.db.groups).length,
        channels: Object.keys(store.db.channels).length,
        communities: Object.keys(store.db.communities).length,
        orders: store.db.orders.length,
        openReports: store.db.reports.filter((r) => r.status === 'OPEN').length,
        onlineUsers: realtime.onlineUserIds().length,
      });
    }

    if (pathname === '/api/admin/audit' && method === 'GET') {
      const user = requireAuth(req, res);
      if (!user) return;
      if (user.role !== 'ADMIN') return sendJson(res, 403, { error: 'Admin access required' });
      return sendJson(res, 200, { auditLogs: store.db.auditLogs.slice(0, 100) });
    }

    // ---------- Uploads (MIME + size + path confinement) ----------
    if (pathname === '/api/uploads' && method === 'POST') {
      const user = requireAuth(req, res);
      if (!user) return;
      const mime = String(req.headers['content-type'] || '').split(';')[0].trim().toLowerCase();
      if (!isSafeMimeType(mime)) {
        return sendJson(res, 415, { error: 'Unsupported media type' });
      }
      const buffer = await readRawBody(req, config.maxUploadBytes);
      if (buffer.length === 0) return sendJson(res, 400, { error: 'Empty upload body' });
      const fileName = `${crypto.randomUUID()}${extensionForMime(mime)}`;
      const fullPath = path.resolve(config.uploadDir, fileName);
      if (!fullPath.startsWith(uploadRoot)) {
        return sendJson(res, 400, { error: 'Invalid upload path' });
      }
      fs.writeFileSync(fullPath, buffer);
      return sendJson(res, 201, {
        fileId: fileName,
        url: `/api/uploads/${fileName}`,
        size: buffer.length,
        mimeType: mime,
      });
    }

    const uploadMatch = pathname.match(/^\/api\/uploads\/([a-f0-9-]+\.[a-z0-9]+)$/i);
    if (uploadMatch && method === 'GET') {
      const fileName = uploadMatch[1];
      const fullPath = path.resolve(config.uploadDir, fileName);
      if (!fullPath.startsWith(uploadRoot) || !fs.existsSync(fullPath)) {
        return sendJson(res, 404, { error: 'File not found' });
      }
      const data = fs.readFileSync(fullPath);
      res.writeHead(200, {
        'Content-Type': 'application/octet-stream',
        'Content-Disposition': `attachment; filename="${path.basename(fullPath)}"`,
        'X-Content-Type-Options': 'nosniff',
        'Content-Length': data.length,
      });
      return res.end(data);
    }

    return sendJson(res, 404, { error: 'Route not found' });
  };
}
