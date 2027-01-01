import crypto from 'node:crypto';
import fs from 'node:fs';
import {
  ALL_BOT_SCOPES,
  sanitizeBotForClient,
  validateInlineKeyboard,
  validateReplyKeyboard,
} from './botEngine.js';
import {
  extractBearerToken,
  hashPassword,
  publicUser,
  signToken,
  timingSafeEqualStr,
  verifyFirebaseIdToken,
  verifyPassword,
  verifyToken,
} from './security.js';
import { describeTunnelStatus } from './tunnel.js';
import {
  cleanString,
  extensionForMime,
  isSafeId,
  isSafeMimeType,
  isValidEmail,
  isValidUsername,
  resolveSafePath,
} from './validation.js';

const MAX_JSON_BYTES = 1024 * 1024;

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

export function dispatchDueScheduled({ store, realtime, nowMs = Date.now() }) {
  let dispatched = 0;
  for (const item of store.scheduledMessages) {
    if (item.status !== 'SCHEDULED' || item.scheduledFor > nowMs) continue;
    const chat = store.chats[item.chatId];
    const sender = store.findUserById(item.senderId);
    if (!chat || !sender || !Array.isArray(chat.participantIds) || !chat.participantIds.includes(sender.id)) {
      item.status = 'CANCELLED';
      continue;
    }
    const msg = {
      id: store.newId('msg'),
      chatId: item.chatId,
      senderId: sender.id,
      senderName: sender.name,
      message: item.message,
      type: item.type || 'TEXT',
      status: 'SENT',
      timestamp: nowMs,
      isEdited: false,
      isPinned: false,
      isStarred: false,
      isViewOnce: false,
      isDeletedForEveryone: false,
      replyToId: null,
      reactions: {},
    };
    store.appendMessage(item.chatId, msg);
    chat.lastMessage = item.message;
    chat.lastTime = nowMs;
    item.status = 'SENT';
    item.sentAt = nowMs;
    realtime.emitToUsers(chat.participantIds, 'message:new', msg);
    realtime.emitToOwners('message:new', { chatId: item.chatId, senderId: sender.id, senderName: sender.name, message: item.message });
    dispatched += 1;
  }
  if (dispatched > 0) {
    store.saveSection('chats');
    store.saveSection('scheduled');
  }
  return dispatched;
}

export function createRouter({
  config,
  store,
  realtime,
  botEngine,
  authLimiter,
  apiLimiter,
  botLimiter,
  firebaseVerifier = verifyFirebaseIdToken,
}) {
  fs.mkdirSync(config.uploadDir, { recursive: true });
  const idempotencyCache = new Map(); // key -> { response, expiresAt }

  function checkIdempotency(req, scope) {
    const key = cleanString(req.headers['idempotency-key'] || '', 128);
    if (!key) return null;
    const full = `${scope}:${key}`;
    const hit = idempotencyCache.get(full);
    if (hit && hit.expiresAt > Date.now()) return hit;
    return { key: full, miss: true };
  }

  function storeIdempotency(entry, data) {
    if (!entry?.key) return;
    idempotencyCache.set(entry.key, { data, expiresAt: Date.now() + 5 * 60 * 1000 });
    if (idempotencyCache.size > 5000) {
      const now = Date.now();
      for (const [k, v] of idempotencyCache.entries()) {
        if (v.expiresAt <= now) idempotencyCache.delete(k);
      }
    }
  }

  function isOwnerUser(user) {
    if (!user) return false;
    if (user.role === 'OWNER' || user.role === 'ADMIN') return true;
    if (user.email && config.ownerEmails.includes(user.email.toLowerCase())) return true;
    return false;
  }

  function requireAuth(req, res) {
    const token = extractBearerToken(req);
    const decoded = verifyToken(token, config.jwtSecret);
    if (!decoded) {
      sendJson(res, 401, { error: 'Unauthorized' });
      return null;
    }
    const user = store.findUserById(decoded.sub);
    if (!user || user.status === 'BANNED') {
      sendJson(res, user?.status === 'BANNED' ? 403 : 401, {
        error: user?.status === 'BANNED' ? 'Account suspended' : 'User not found',
      });
      return null;
    }
    return user;
  }

  function requireOwner(req, res) {
    const user = requireAuth(req, res);
    if (!user) return null;
    if (!isOwnerUser(user)) {
      sendJson(res, 403, { error: 'Owner privilege required' });
      return null;
    }
    return user;
  }

  function requireBotAuth(req, res, requiredScope = null) {
    const token = extractBearerToken(req);
    const auth = botEngine.authenticateBotToken(token);
    if (!auth) {
      sendJson(res, 401, { error: 'Invalid or revoked bot token', code: 'TOKEN_INVALID' });
      return null;
    }
    const rl = botLimiter(`bot:${auth.bot.id}`);
    if (!rl.allowed) {
      res.setHeader('Retry-After', String(rl.retryAfterSec));
      sendJson(res, 429, { error: 'Bot rate limit exceeded', code: 'RATE_LIMIT', retry_after: rl.retryAfterSec });
      return null;
    }
    if (requiredScope && !botEngine.hasScope(auth, requiredScope)) {
      sendJson(res, 403, { error: `Missing required scope: ${requiredScope}`, code: 'SCOPE_DENIED' });
      return null;
    }
    return auth;
  }

  function ensureBotOwner(botId, user, res) {
    const bot = store.bots[botId];
    if (!bot) {
      sendJson(res, 404, { error: 'Bot not found' });
      return null;
    }
    if (bot.ownerId !== user.id && !isOwnerUser(user)) {
      sendJson(res, 403, { error: 'Forbidden' });
      return null;
    }
    return bot;
  }

  function emitBotUpdatesForMessage(chat, sender, msg) {
    const participants = Array.isArray(chat.participantIds) ? chat.participantIds : [];
    for (const pid of participants) {
      if (pid === sender.id || pid === 'system_botfather') continue;
      const pUser = store.findUserById(pid);
      if (!pUser || !pUser.isBot || !pUser.botId) continue;
      const bot = store.bots[pUser.botId];
      if (!bot || bot.status !== 'RUNNING') continue;

      const text = String(msg.message || '');
      const isCommand = text.startsWith('/');
      const isMention = text.toLowerCase().includes(`@${bot.username.toLowerCase()}`);
      const isReplyToBot = Boolean(
        msg.replyToId &&
          store.getMessages(chat.chatId).some((m) => m.id === msg.replyToId && m.senderId === pUser.id)
      );

      // Enforce least-privilege Privacy Mode inside group chats
      if (chat.isGroup) {
        if (bot.privacyMode === 'COMMANDS_ONLY' && !isCommand && !isReplyToBot) continue;
        if (bot.privacyMode === 'MENTIONS_AND_COMMANDS' && !isCommand && !isMention && !isReplyToBot) continue;
      }

      const updateType = isCommand ? 'command.invoked' : 'message.created';
      botEngine.enqueueUpdate(bot.id, {
        type: updateType,
        chat: { id: chat.chatId, type: chat.isGroup ? 'group' : 'private', title: chat.name },
        from: { id: sender.id, name: sender.name, username: sender.username || '', language_code: 'ar' },
        message: {
          id: msg.id,
          text,
          type: msg.type,
          reply_to_message_id: msg.replyToId || null,
          timestamp: msg.timestamp,
        },
        data: isCommand
          ? {
              command: text.split(/\s+/)[0].slice(1).split('@')[0].toLowerCase(),
              args: text.split(/\s+/).slice(1).join(' '),
            }
          : {},
      });
    }
  }

  return async function handleRequest(req, res) {
    const url = new URL(req.url || '/', `http://${req.headers.host || 'localhost'}`);
    const pathname = url.pathname;
    const method = (req.method || 'GET').toUpperCase();
    const clientIp = String(req.headers['x-forwarded-for'] || req.socket?.remoteAddress || 'unknown').split(',')[0].trim();

    // ─── Health & Server Info ───────────────────────────────────────────────────
    if ((pathname === '/api/health' || pathname === '/api/v1/health') && method === 'GET') {
      const storageStats = store.getStorageStats();
      return sendJson(res, 200, {
        status: 'ok',
        service: 'digital-chat-server',
        version: '2.0.0',
        timestamp: Date.now(),
        firebaseAuthConfigured: Boolean(config.firebaseProjectId),
        ownerClaimed: Boolean(store.meta.ownerClaimed || config.ownerEmails.length > 0),
        maintenanceMode: Boolean(store.meta.platformConfig?.maintenanceMode),
        onlineCount: realtime.onlineUserIds().length,
        tunnel: describeTunnelStatus(config),
        storage: storageStats,
        iceServers: config.iceServers,
      });
    }

    // ─── Public Owner Setup Status (zero secret leak) ───────────────────────────
    if (pathname === '/api/v1/owner/setup-status' && method === 'GET') {
      return sendJson(res, 200, {
        ownerConfiguredByEnv: config.ownerEmails.length > 0 || Boolean(config.ownerSetupPasscode),
        ownerClaimed: Boolean(store.meta.ownerClaimed),
      });
    }

    // ─── One-time First-Run Owner Claim (locks permanently once claimed) ────────
    if (pathname === '/api/v1/owner/claim' && method === 'POST') {
      const rl = authLimiter(`owner_claim:${clientIp}`);
      if (!rl.allowed) return sendJson(res, 429, { error: 'Too many requests' });
      const user = requireAuth(req, res);
      if (!user) return;
      if (config.ownerEmails.length > 0) {
        if (config.ownerEmails.includes((user.email || '').toLowerCase())) {
          user.role = 'OWNER';
          store.meta.ownerClaimed = true;
          store.saveSection('users');
          store.saveSection('meta');
          const token = signToken({ sub: user.id, role: 'OWNER' }, config.jwtSecret, config.jwtTtlSeconds);
          return sendJson(res, 200, { token, user: publicUser(user) });
        }
        return sendJson(res, 403, { error: 'Owner account is restricted to configured OWNER_EMAILS' });
      }
      const body = await readJsonBody(req);
      const passcode = String(body.passcode || '');
      if (config.ownerSetupPasscode) {
        if (!timingSafeEqualStr(passcode, config.ownerSetupPasscode)) {
          return sendJson(res, 403, { error: 'Invalid owner setup passcode' });
        }
        user.role = 'OWNER';
        store.meta.ownerClaimed = true;
        store.saveSection('users');
        store.saveSection('meta');
        store.addAudit(user.id, 'owner.claim.env_passcode', user.id);
        const token = signToken({ sub: user.id, role: 'OWNER' }, config.jwtSecret, config.jwtTtlSeconds);
        return sendJson(res, 200, { token, user: publicUser(user) });
      }
      if (store.meta.ownerClaimed) {
        return sendJson(res, 409, { error: 'Owner has already been claimed' });
      }
      if (passcode.length < 8) {
        return sendJson(res, 400, { error: 'Choose an owner passcode of at least 8 characters' });
      }
      store.meta.ownerSetupHash = hashPassword(passcode);
      store.meta.ownerClaimed = true;
      user.role = 'OWNER';
      store.saveSection('meta');
      store.saveSection('users');
      store.addAudit(user.id, 'owner.claim.first_run', user.id);
      const token = signToken({ sub: user.id, role: 'OWNER' }, config.jwtSecret, config.jwtTtlSeconds);
      return sendJson(res, 200, { token, user: publicUser(user) });
    }

    // ─── Auth: Firebase ID Token Exchange (Primary Auth Path) ───────────────────
    if (pathname === '/api/v1/auth/firebase' && method === 'POST') {
      const rl = authLimiter(`fb:${clientIp}`);
      if (!rl.allowed) return sendJson(res, 429, { error: 'Too many authentication attempts' });
      const body = await readJsonBody(req);
      const idToken = String(body.idToken || '');
      try {
        const claims = await firebaseVerifier(idToken, config.firebaseProjectId);
        let user = store.findUserByFirebaseUid(claims.uid) || (claims.email ? store.findUserByEmail(claims.email) : null);
        const isEnvOwner = Boolean(claims.email && config.ownerEmails.includes(claims.email));
        const now = Date.now();
        if (!user) {
          user = {
            id: store.newId('usr'),
            firebaseUid: claims.uid,
            name: cleanString(body.name || claims.name || claims.email.split('@')[0] || 'Digital Chat User', 80),
            username: '',
            email: claims.email,
            phone: claims.phone || cleanString(body.phone, 24),
            bio: cleanString(body.bio || 'متاح عبر ديجيتال شات', 200),
            role: isEnvOwner ? 'OWNER' : 'USER',
            status: 'ACTIVE',
            avatarUrl: claims.picture || '',
            privacy: { lastSeen: 'EVERYONE', profilePhoto: 'EVERYONE', about: 'EVERYONE', readReceipts: true, groups: 'EVERYONE' },
            createdAt: now,
            lastSeenAt: now,
          };
          store.users.push(user);
          store.addAudit(user.id, 'auth.firebase.register', user.id, { email: claims.email });
          realtime.emitToOwners('user:registered', publicUser(user));
        } else {
          if (!user.firebaseUid) user.firebaseUid = claims.uid;
          if (isEnvOwner) user.role = 'OWNER';
          if (user.status === 'BANNED') return sendJson(res, 403, { error: 'Account suspended' });
          user.lastSeenAt = now;
        }
        store.saveSection('users');
        // Ensure official Bot Manager chat exists for every user
        const bf = store.findUserById('system_botfather');
        if (bf) store.ensureDirectChat(user, bf, bf.name);
        const token = signToken({ sub: user.id, role: user.role }, config.jwtSecret, config.jwtTtlSeconds);
        return sendJson(res, 200, { token, user: publicUser(user) });
      } catch (err) {
        return sendJson(res, 401, { error: err.message || 'Firebase verification failed' });
      }
    }

    // ─── Auth: Local Email/Password Register & Login (Termux & Offline Dev) ─────
    if ((pathname === '/api/auth/register' || pathname === '/api/v1/auth/register') && method === 'POST') {
      const rl = authLimiter(`reg:${clientIp}`);
      if (!rl.allowed) return sendJson(res, 429, { error: 'Too many requests' });
      const body = await readJsonBody(req);
      const name = cleanString(body.name, 80);
      const email = cleanString(body.email, 254).toLowerCase();
      const password = String(body.password || '');
      const phone = cleanString(body.phone, 24);
      const username = cleanString(body.username, 32).toLowerCase().replace(/^@/, '');
      if (!name || !isValidEmail(email) || password.length < 8) {
        return sendJson(res, 400, { error: 'Valid name, email, and password (min 8 chars) required' });
      }
      if (store.findUserByEmail(email)) return sendJson(res, 409, { error: 'Email already registered' });
      if (username && (!isValidUsername(username) || store.findUserByUsername(username))) {
        return sendJson(res, 400, { error: 'Username is invalid or taken' });
      }
      const isEnvOwner = config.ownerEmails.includes(email);
      const user = {
        id: store.newId('usr'),
        firebaseUid: '',
        name,
        username,
        email,
        phone,
        bio: cleanString(body.bio || 'متاح عبر ديجيتال شات', 200),
        passwordHash: hashPassword(password),
        role: isEnvOwner ? 'OWNER' : 'USER',
        status: 'ACTIVE',
        avatarUrl: '',
        privacy: { lastSeen: 'EVERYONE', profilePhoto: 'EVERYONE', about: 'EVERYONE', readReceipts: true, groups: 'EVERYONE' },
        createdAt: Date.now(),
        lastSeenAt: Date.now(),
      };
      store.users.push(user);
      store.saveSection('users');
      const bf = store.findUserById('system_botfather');
      if (bf) store.ensureDirectChat(user, bf, bf.name);
      store.addAudit(user.id, 'auth.register', user.id);
      realtime.emitToOwners('user:registered', publicUser(user));
      const token = signToken({ sub: user.id, role: user.role }, config.jwtSecret, config.jwtTtlSeconds);
      return sendJson(res, 201, { token, user: publicUser(user) });
    }

    if ((pathname === '/api/auth/login' || pathname === '/api/v1/auth/login') && method === 'POST') {
      const rl = authLimiter(`login:${clientIp}`);
      if (!rl.allowed) return sendJson(res, 429, { error: 'Too many login attempts' });
      const body = await readJsonBody(req);
      const email = cleanString(body.email, 254).toLowerCase();
      const password = String(body.password || '');
      const user = store.findUserByEmail(email);
      if (!user || !user.passwordHash || !verifyPassword(password, user.passwordHash)) {
        return sendJson(res, 401, { error: 'Invalid email or password' });
      }
      if (user.status === 'BANNED') return sendJson(res, 403, { error: 'Account suspended' });
      if (config.ownerEmails.includes(email)) user.role = 'OWNER';
      user.lastSeenAt = Date.now();
      store.saveSection('users');
      const token = signToken({ sub: user.id, role: user.role }, config.jwtSecret, config.jwtTtlSeconds);
      return sendJson(res, 200, { token, user: publicUser(user) });
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // BOT API (Authenticated with Authorization: Bearer dcb_... bot token)
    // ═══════════════════════════════════════════════════════════════════════════
    if (pathname === '/api/v1/bot/me' && method === 'GET') {
      const auth = requireBotAuth(req, res);
      if (!auth) return;
      return sendJson(res, 200, { ok: true, result: sanitizeBotForClient(auth.bot, { includeStats: true }) });
    }

    if (pathname === '/api/v1/bot/updates' && method === 'GET') {
      const auth = requireBotAuth(req, res, 'messages:read_updates');
      if (!auth) return;
      const offset = Number.parseInt(url.searchParams.get('offset') || '0', 10) || 0;
      const limit = Number.parseInt(url.searchParams.get('limit') || '50', 10) || 50;
      const timeout = Number.parseInt(url.searchParams.get('timeout') || '0', 10) || 0;
      const updates = await botEngine.waitForUpdates(auth.bot.id, { offset, limit, timeoutSec: timeout });
      return sendJson(res, 200, { ok: true, result: updates });
    }

    if (pathname === '/api/v1/bot/updates/ack' && method === 'POST') {
      const auth = requireBotAuth(req, res, 'messages:read_updates');
      if (!auth) return;
      const body = await readJsonBody(req);
      const result = botEngine.ackUpdates(auth.bot.id, body.offset || 0);
      return sendJson(res, 200, { ok: true, result });
    }

    if (pathname === '/api/v1/bot/messages' && method === 'POST') {
      const auth = requireBotAuth(req, res, 'messages:send');
      if (!auth) return;
      const idem = checkIdempotency(req, `botmsg:${auth.bot.id}`);
      if (idem && !idem.miss) return sendJson(res, 200, idem.data);
      const body = await readJsonBody(req);
      const chatId = cleanString(body.chat_id || body.chatId, 128);
      const text = cleanString(body.text || body.message, 4000);
      if (!chatId || !store.chats[chatId]) return sendJson(res, 404, { error: 'Chat not found', code: 'CHAT_NOT_FOUND' });
      const chat = store.chats[chatId];
      if (!chat.participantIds.includes(auth.bot.userId)) {
        return sendJson(res, 403, { error: 'Bot is not a member of this chat', code: 'FORBIDDEN' });
      }
      const inlineKeyboard = body.inline_keyboard || body.inlineKeyboard
        ? validateInlineKeyboard(body.inline_keyboard || body.inlineKeyboard)
        : null;
      const replyKeyboard = body.reply_keyboard || body.replyKeyboard
        ? validateReplyKeyboard(body.reply_keyboard || body.replyKeyboard)
        : null;

      const msg = {
        id: store.newId('msg'),
        chatId,
        senderId: auth.bot.userId,
        senderName: auth.bot.name,
        isBot: true,
        message: text,
        type: cleanString(body.type || 'TEXT', 24).toUpperCase(),
        status: 'SENT',
        timestamp: Date.now(),
        replyToId: cleanString(body.reply_to_message_id || body.replyToId || '', 128) || null,
        inlineKeyboard,
        replyKeyboard,
        isEdited: false,
        isPinned: false,
        isStarred: false,
        reactions: {},
      };
      store.appendMessage(chatId, msg);
      chat.lastMessage = text || `[${msg.type}]`;
      chat.lastTime = msg.timestamp;
      auth.bot.stats.messagesSent += 1;
      auth.bot.lastActiveAt = msg.timestamp;
      store.saveSection('chats');
      store.saveSection('bots');
      realtime.emitToUsers(chat.participantIds, 'message:new', msg);
      realtime.emitToOwners('bot:message', { botId: auth.bot.id, chatId, text });
      const response = { ok: true, result: msg };
      storeIdempotency(idem, response);
      return sendJson(res, 201, response);
    }

    const botMsgEditMatch = pathname.match(/^\/api\/v1\/bot\/messages\/([^/]+)\/edit$/);
    if (botMsgEditMatch && method === 'POST') {
      const auth = requireBotAuth(req, res, 'messages:edit');
      if (!auth) return;
      const body = await readJsonBody(req);
      const chatId = cleanString(body.chat_id || body.chatId, 128);
      const msgId = decodeURIComponent(botMsgEditMatch[1]);
      if (!isSafeId(chatId) || !isSafeId(msgId)) return sendJson(res, 400, { error: 'Invalid ID' });
      const list = store.getMessages(chatId);
      const target = list.find((m) => m.id === msgId && m.senderId === auth.bot.userId);
      if (!target) return sendJson(res, 404, { error: 'Bot message not found' });
      if (typeof body.text === 'string') target.message = cleanString(body.text, 4000);
      if (body.inline_keyboard || body.inlineKeyboard) {
        target.inlineKeyboard = validateInlineKeyboard(body.inline_keyboard || body.inlineKeyboard);
      }
      target.isEdited = true;
      target.editedAt = Date.now();
      store.saveMessages(chatId, list);
      const chat = store.chats[chatId];
      if (chat) realtime.emitToUsers(chat.participantIds, 'message:edited', target);
      return sendJson(res, 200, { ok: true, result: target });
    }

    const botMsgDelMatch = pathname.match(/^\/api\/v1\/bot\/messages\/([^/]+)$/);
    if (botMsgDelMatch && method === 'DELETE') {
      const auth = requireBotAuth(req, res, 'messages:delete');
      if (!auth) return;
      const chatId = cleanString(url.searchParams.get('chat_id') || '', 128);
      const msgId = decodeURIComponent(botMsgDelMatch[1]);
      if (!isSafeId(chatId) || !isSafeId(msgId)) return sendJson(res, 400, { error: 'Invalid ID' });
      const list = store.getMessages(chatId);
      const target = list.find((m) => m.id === msgId);
      if (!target) return sendJson(res, 404, { error: 'Message not found' });
      if (target.senderId !== auth.bot.userId && !botEngine.hasScope(auth, 'groups:manage')) {
        return sendJson(res, 403, { error: 'Cannot delete this message' });
      }
      target.isDeletedForEveryone = true;
      target.message = '';
      store.saveMessages(chatId, list);
      const chat = store.chats[chatId];
      if (chat) realtime.emitToUsers(chat.participantIds, 'message:deleted', { chatId, id: msgId });
      return sendJson(res, 200, { ok: true });
    }

    if (pathname === '/api/v1/bot/actions' && method === 'POST') {
      const auth = requireBotAuth(req, res, 'messages:send');
      if (!auth) return;
      const body = await readJsonBody(req);
      const chatId = cleanString(body.chat_id || body.chatId, 128);
      const action = cleanString(body.action || 'typing', 32);
      const chat = store.chats[chatId];
      if (!chat || !chat.participantIds.includes(auth.bot.userId)) return sendJson(res, 404, { error: 'Chat not found' });
      realtime.emitToUsers(chat.participantIds, 'typing:update', {
        chatId,
        userId: auth.bot.userId,
        name: auth.bot.name,
        typing: action === 'typing',
      });
      return sendJson(res, 200, { ok: true });
    }

    if (pathname === '/api/v1/bot/commands' && method === 'PUT') {
      const auth = requireBotAuth(req, res, 'commands:manage');
      if (!auth) return;
      const body = await readJsonBody(req);
      botEngine.updateBot(auth.bot.id, auth.bot.ownerId, { commands: body.commands || [] });
      return sendJson(res, 200, { ok: true, result: auth.bot.commands });
    }

    if (pathname === '/api/v1/bot/webhook' && method === 'PUT') {
      const auth = requireBotAuth(req, res, 'webhooks:manage');
      if (!auth) return;
      const body = await readJsonBody(req);
      const wh = botEngine.setWebhook(auth.bot.id, auth.bot.ownerId, body);
      return sendJson(res, 200, { ok: true, result: wh });
    }

    if (pathname === '/api/v1/bot/webhook' && method === 'GET') {
      const auth = requireBotAuth(req, res, 'webhooks:manage');
      if (!auth) return;
      const wh = store.webhooks[auth.bot.id];
      const queue = store.getBotUpdateQueue(auth.bot.id);
      return sendJson(res, 200, {
        ok: true,
        result: wh
          ? { url: wh.url, enabled: wh.enabled, pendingCount: queue.items.length, lastSuccessAt: wh.lastSuccessAt, lastError: wh.lastError }
          : { url: '', enabled: false, pendingCount: queue.items.length },
      });
    }

    if (pathname === '/api/v1/bot/webhook' && method === 'DELETE') {
      const auth = requireBotAuth(req, res, 'webhooks:manage');
      if (!auth) return;
      delete store.webhooks[auth.bot.id];
      store.saveSection('webhooks');
      return sendJson(res, 200, { ok: true });
    }

    if (pathname === '/api/v1/bot/callbacks/answer' && method === 'POST') {
      const auth = requireBotAuth(req, res, 'callbacks:receive');
      if (!auth) return;
      const body = await readJsonBody(req);
      const userId = cleanString(body.user_id || body.userId, 128);
      if (userId) {
        realtime.emitToUser(userId, 'bot:callback_answer', {
          botId: auth.bot.id,
          callbackId: cleanString(body.callback_id || body.callbackId, 128),
          text: cleanString(body.text, 200),
          showAlert: Boolean(body.show_alert),
        });
      }
      return sendJson(res, 200, { ok: true });
    }

    // ─── Bot Store Discovery (Public to Authenticated Users) ────────────────────
    if (pathname === '/api/v1/bots/store' && method === 'GET') {
      const user = requireAuth(req, res);
      if (!user) return;
      const q = cleanString(url.searchParams.get('q') || '', 64).toLowerCase();
      const list = Object.values(store.bots)
        .filter((b) => b.isPublic && b.status === 'RUNNING')
        .filter((b) => !q || b.name.toLowerCase().includes(q) || b.username.toLowerCase().includes(q) || b.description.toLowerCase().includes(q))
        .map((b) => sanitizeBotForClient(b));
      return sendJson(res, 200, { bots: list });
    }

    // ─── Rate limit standard authenticated endpoints ────────────────────────────
    if (pathname.startsWith('/api/')) {
      const rl = apiLimiter(`api:${clientIp}`);
      if (!rl.allowed) return sendJson(res, 429, { error: 'Rate limit exceeded' });
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // OWNER APP CONTROL CENTER API (/api/v1/owner/*)
    // ═══════════════════════════════════════════════════════════════════════════
    if (pathname === '/api/v1/owner/events/stream' && method === 'GET') {
      const owner = requireOwner(req, res);
      if (!owner) return;
      realtime.addOwnerClient(res, {
        stats: store.getStorageStats(),
        tunnel: describeTunnelStatus(config),
      });
      return;
    }

    if (pathname === '/api/v1/owner/overview' && method === 'GET') {
      const owner = requireOwner(req, res);
      if (!owner) return;
      const storageStats = store.getStorageStats();
      const bots = Object.values(store.bots);
      return sendJson(res, 200, {
        stats: {
          ...storageStats,
          onlineUsers: realtime.onlineUserIds().length,
          runningBots: bots.filter((b) => b.status === 'RUNNING').length,
          pausedBots: bots.filter((b) => b.status === 'PAUSED').length,
          suspendedBots: bots.filter((b) => b.status === 'SUSPENDED').length,
          openReports: store.reports.filter((r) => r.status !== 'RESOLVED').length,
          scheduledPending: store.scheduledMessages.filter((s) => s.status === 'SCHEDULED').length,
        },
        onlineUserIds: realtime.onlineUserIds(),
        platformConfig: store.meta.platformConfig,
        tunnel: describeTunnelStatus(config),
        recentEvents: realtime.recentEvents.slice(0, 30),
        recentAudit: store.auditLogs.slice(0, 30),
      });
    }

    if (pathname === '/api/v1/owner/users' && method === 'GET') {
      const owner = requireOwner(req, res);
      if (!owner) return;
      const q = cleanString(url.searchParams.get('q') || '', 64).toLowerCase();
      const onlineSet = new Set(realtime.onlineUserIds());
      const users = store.users
        .filter((u) => !u.isBot)
        .filter((u) => !q || u.name.toLowerCase().includes(q) || (u.email || '').toLowerCase().includes(q) || (u.username || '').toLowerCase().includes(q))
        .map((u) => ({ ...publicUser(u), isOnline: onlineSet.has(u.id) }));
      return sendJson(res, 200, { users });
    }

    const ownerUserMatch = pathname.match(/^\/api\/v1\/owner\/users\/([^/]+)$/);
    if (ownerUserMatch && method === 'PATCH') {
      const owner = requireOwner(req, res);
      if (!owner) return;
      const userId = decodeURIComponent(ownerUserMatch[1]);
      const target = store.findUserById(userId);
      if (!target) return sendJson(res, 404, { error: 'User not found' });
      const body = await readJsonBody(req);
      if (typeof body.name === 'string' && cleanString(body.name, 80)) target.name = cleanString(body.name, 80);
      if (typeof body.bio === 'string') target.bio = cleanString(body.bio, 200);
      if (['USER', 'MODERATOR', 'OWNER'].includes(body.role)) target.role = body.role;
      if (['ACTIVE', 'RESTRICTED', 'BANNED'].includes(body.status)) target.status = body.status;
      if (body.privacy && typeof body.privacy === 'object') {
        target.privacy = { ...(target.privacy || {}), ...body.privacy };
      }
      store.saveSection('users');
      store.addAudit(owner.id, 'owner.user.update', userId, { fields: Object.keys(body) });
      realtime.emitToUser(userId, 'account:updated', publicUser(target));
      realtime.emitToOwners('owner:action', { action: 'user.update', target: userId });
      return sendJson(res, 200, { user: publicUser(target) });
    }

    if (pathname === '/api/v1/owner/chats' && method === 'GET') {
      const owner = requireOwner(req, res);
      if (!owner) return;
      const chats = Object.values(store.chats).sort((a, b) => (b.lastTime || 0) - (a.lastTime || 0));
      return sendJson(res, 200, { chats });
    }

    const ownerChatMsgsMatch = pathname.match(/^\/api\/v1\/owner\/chats\/([^/]+)\/messages$/);
    if (ownerChatMsgsMatch && method === 'GET') {
      const owner = requireOwner(req, res);
      if (!owner) return;
      const chatId = decodeURIComponent(ownerChatMsgsMatch[1]);
      if (!store.chats[chatId]) return sendJson(res, 404, { error: 'Chat not found' });
      const messages = store.getMessages(chatId);
      store.addAudit(owner.id, 'owner.chat.inspect', chatId, { messageCount: messages.length });
      return sendJson(res, 200, { chat: store.chats[chatId], messages });
    }

    if (ownerChatMsgsMatch && method === 'POST') {
      const owner = requireOwner(req, res);
      if (!owner) return;
      const chatId = decodeURIComponent(ownerChatMsgsMatch[1]);
      const chat = store.chats[chatId];
      if (!chat) return sendJson(res, 404, { error: 'Chat not found' });
      const body = await readJsonBody(req);
      const text = cleanString(body.message || body.text, 4000);
      if (!text) return sendJson(res, 400, { error: 'Message text required' });
      const msg = {
        id: store.newId('msg'),
        chatId,
        senderId: owner.id,
        senderName: `${owner.name} (المالك)`,
        isOwnerAction: true,
        message: text,
        type: 'TEXT',
        status: 'SENT',
        timestamp: Date.now(),
        reactions: {},
      };
      store.appendMessage(chatId, msg);
      chat.lastMessage = text;
      chat.lastTime = msg.timestamp;
      store.saveSection('chats');
      store.addAudit(owner.id, 'owner.chat.send', chatId, { msgId: msg.id });
      realtime.emitToUsers(chat.participantIds, 'message:new', msg);
      realtime.emitToOwners('message:new', { chatId, senderName: msg.senderName, message: text });
      return sendJson(res, 201, { message: msg });
    }

    if (pathname === '/api/v1/owner/groups' && method === 'GET') {
      const owner = requireOwner(req, res);
      if (!owner) return;
      return sendJson(res, 200, { groups: Object.values(store.groups) });
    }

    const ownerGroupMatch = pathname.match(/^\/api\/v1\/owner\/groups\/([^/]+)$/);
    if (ownerGroupMatch && method === 'PATCH') {
      const owner = requireOwner(req, res);
      if (!owner) return;
      const groupId = decodeURIComponent(ownerGroupMatch[1]);
      const group = store.groups[groupId];
      if (!group) return sendJson(res, 404, { error: 'Group not found' });
      const body = await readJsonBody(req);
      if (typeof body.name === 'string') group.name = cleanString(body.name, 80);
      if (typeof body.description === 'string') group.description = cleanString(body.description, 400);
      if (Number.isInteger(body.slowModeSeconds)) group.slowModeSeconds = Math.max(0, Math.min(3600, body.slowModeSeconds));
      if (typeof body.adminsOnlyMessaging === 'boolean') group.adminsOnlyMessaging = body.adminsOnlyMessaging;
      if (typeof body.isFrozen === 'boolean') group.isFrozen = body.isFrozen;
      store.saveSection('groups');
      store.addAudit(owner.id, 'owner.group.update', groupId, body);
      return sendJson(res, 200, { group });
    }

    if (pathname === '/api/v1/owner/channels' && method === 'GET') {
      const owner = requireOwner(req, res);
      if (!owner) return;
      return sendJson(res, 200, { channels: Object.values(store.channels) });
    }

    const ownerChannelMatch = pathname.match(/^\/api\/v1\/owner\/channels\/([^/]+)$/);
    if (ownerChannelMatch && method === 'PATCH') {
      const owner = requireOwner(req, res);
      if (!owner) return;
      const chId = decodeURIComponent(ownerChannelMatch[1]);
      const ch = store.channels[chId];
      if (!ch) return sendJson(res, 404, { error: 'Channel not found' });
      const body = await readJsonBody(req);
      if (typeof body.isVerified === 'boolean') ch.isVerified = body.isVerified;
      if (typeof body.isSuspended === 'boolean') ch.isSuspended = body.isSuspended;
      if (typeof body.category === 'string') ch.category = cleanString(body.category, 32);
      store.saveSection('channels');
      store.addAudit(owner.id, 'owner.channel.update', chId, body);
      return sendJson(res, 200, { channel: ch });
    }

    if (pathname === '/api/v1/owner/bots' && method === 'GET') {
      const owner = requireOwner(req, res);
      if (!owner) return;
      return sendJson(res, 200, {
        bots: Object.values(store.bots).map((b) => sanitizeBotForClient(b, { includeStats: true })),
      });
    }

    const ownerBotMatch = pathname.match(/^\/api\/v1\/owner\/bots\/([^/]+)$/);
    if (ownerBotMatch && method === 'PATCH') {
      const owner = requireOwner(req, res);
      if (!owner) return;
      const botId = decodeURIComponent(ownerBotMatch[1]);
      const body = await readJsonBody(req);
      const updated = botEngine.updateBot(botId, owner.id, body, { isOwnerOverride: true });
      return sendJson(res, 200, { bot: sanitizeBotForClient(updated, { includeStats: true }) });
    }

    if (pathname === '/api/v1/owner/reports' && method === 'GET') {
      const owner = requireOwner(req, res);
      if (!owner) return;
      return sendJson(res, 200, { reports: store.reports });
    }

    const ownerReportMatch = pathname.match(/^\/api\/v1\/owner\/reports\/([^/]+)$/);
    if (ownerReportMatch && method === 'PATCH') {
      const owner = requireOwner(req, res);
      if (!owner) return;
      const rId = decodeURIComponent(ownerReportMatch[1]);
      const report = store.reports.find((r) => r.id === rId);
      if (!report) return sendJson(res, 404, { error: 'Report not found' });
      const body = await readJsonBody(req);
      if (['OPEN', 'REVIEWING', 'RESOLVED', 'DISMISSED'].includes(body.status)) report.status = body.status;
      report.ownerNote = cleanString(body.ownerNote || '', 300);
      report.resolvedAt = Date.now();
      store.saveSection('reports');
      store.addAudit(owner.id, 'owner.report.update', rId, { status: report.status });
      return sendJson(res, 200, { report });
    }

    if (pathname === '/api/v1/owner/config' && method === 'PATCH') {
      const owner = requireOwner(req, res);
      if (!owner) return;
      const body = await readJsonBody(req);
      store.meta.platformConfig = { ...store.meta.platformConfig, ...body };
      store.saveSection('meta');
      store.addAudit(owner.id, 'owner.config.update', 'platform', { keys: Object.keys(body) });
      realtime.broadcast('platform:config', store.meta.platformConfig);
      return sendJson(res, 200, { platformConfig: store.meta.platformConfig });
    }

    if (pathname === '/api/v1/owner/backups' && method === 'POST') {
      const owner = requireOwner(req, res);
      if (!owner) return;
      const backup = store.createBackup();
      store.addAudit(owner.id, 'owner.backup.create', backup.backupId);
      return sendJson(res, 201, { backup });
    }

    if (pathname === '/api/v1/owner/backups' && method === 'GET') {
      const owner = requireOwner(req, res);
      if (!owner) return;
      return sendJson(res, 200, { backups: store.listBackups() });
    }

    if (pathname === '/api/v1/owner/audit' && method === 'GET') {
      const owner = requireOwner(req, res);
      if (!owner) return;
      return sendJson(res, 200, { logs: store.auditLogs.slice(0, 200) });
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // USER BOT MANAGEMENT (/api/v1/bots/*)
    // ═══════════════════════════════════════════════════════════════════════════
    if (pathname === '/api/v1/bots' && method === 'POST') {
      const user = requireAuth(req, res);
      if (!user) return;
      const body = await readJsonBody(req);
      const created = botEngine.createBot(user, body);
      return sendJson(res, 201, {
        bot: sanitizeBotForClient(created.bot, { includeStats: true }),
        token: created.token,
        tokenMeta: created.tokenMeta,
        scopesAvailable: ALL_BOT_SCOPES,
      });
    }

    if (pathname === '/api/v1/bots' && method === 'GET') {
      const user = requireAuth(req, res);
      if (!user) return;
      const list = Object.values(store.bots)
        .filter((b) => b.ownerId === user.id || isOwnerUser(user))
        .map((b) => sanitizeBotForClient(b, { includeStats: true }));
      return sendJson(res, 200, { bots: list });
    }

    const botItemMatch = pathname.match(/^\/api\/v1\/bots\/([^/]+)$/);
    if (botItemMatch) {
      const user = requireAuth(req, res);
      if (!user) return;
      const botId = decodeURIComponent(botItemMatch[1]);
      const bot = ensureBotOwner(botId, user, res);
      if (!bot) return;
      if (method === 'GET') return sendJson(res, 200, { bot: sanitizeBotForClient(bot, { includeStats: true }) });
      if (method === 'PATCH') {
        const body = await readJsonBody(req);
        const updated = botEngine.updateBot(botId, user.id, body, { isOwnerOverride: isOwnerUser(user) });
        return sendJson(res, 200, { bot: sanitizeBotForClient(updated, { includeStats: true }) });
      }
      if (method === 'DELETE') {
        botEngine.deleteBot(botId, user.id);
        return sendJson(res, 200, { ok: true });
      }
    }

    const botPauseMatch = pathname.match(/^\/api\/v1\/bots\/([^/]+)\/(pause|resume)$/);
    if (botPauseMatch && method === 'POST') {
      const user = requireAuth(req, res);
      if (!user) return;
      const botId = decodeURIComponent(botPauseMatch[1]);
      const bot = ensureBotOwner(botId, user, res);
      if (!bot) return;
      bot.status = botPauseMatch[2] === 'pause' ? 'PAUSED' : 'RUNNING';
      bot.updatedAt = Date.now();
      store.saveSection('bots');
      store.addBotLog(botId, 'INFO', `Bot status changed to ${bot.status}`);
      return sendJson(res, 200, { bot: sanitizeBotForClient(bot, { includeStats: true }) });
    }

    const botTokensMatch = pathname.match(/^\/api\/v1\/bots\/([^/]+)\/tokens$/);
    if (botTokensMatch) {
      const user = requireAuth(req, res);
      if (!user) return;
      const botId = decodeURIComponent(botTokensMatch[1]);
      if (!ensureBotOwner(botId, user, res)) return;
      if (method === 'GET') {
        const tokens = store.botTokens.filter((t) => t.botId === botId).map((t) => botEngine.publicTokenMeta(t));
        return sendJson(res, 200, { tokens });
      }
      if (method === 'POST') {
        const body = await readJsonBody(req);
        const issued = botEngine.issueToken(botId, user.id, body);
        return sendJson(res, 201, { token: issued.plainToken, tokenMeta: issued.meta });
      }
    }

    const botTokenRotateMatch = pathname.match(/^\/api\/v1\/bots\/([^/]+)\/tokens\/([^/]+)\/rotate$/);
    if (botTokenRotateMatch && method === 'POST') {
      const user = requireAuth(req, res);
      if (!user) return;
      const botId = decodeURIComponent(botTokenRotateMatch[1]);
      if (!ensureBotOwner(botId, user, res)) return;
      const rotated = botEngine.rotateToken(botId, decodeURIComponent(botTokenRotateMatch[2]), user.id);
      return sendJson(res, 200, { token: rotated.plainToken, tokenMeta: rotated.meta });
    }

    const botTokenRevokeMatch = pathname.match(/^\/api\/v1\/bots\/([^/]+)\/tokens\/([^/]+)$/);
    if (botTokenRevokeMatch && method === 'DELETE') {
      const user = requireAuth(req, res);
      if (!user) return;
      const botId = decodeURIComponent(botTokenRevokeMatch[1]);
      if (!ensureBotOwner(botId, user, res)) return;
      const meta = botEngine.revokeToken(botId, decodeURIComponent(botTokenRevokeMatch[2]), user.id);
      return sendJson(res, 200, { tokenMeta: meta });
    }

    const botWebhookMatch = pathname.match(/^\/api\/v1\/bots\/([^/]+)\/webhook$/);
    if (botWebhookMatch) {
      const user = requireAuth(req, res);
      if (!user) return;
      const botId = decodeURIComponent(botWebhookMatch[1]);
      if (!ensureBotOwner(botId, user, res)) return;
      if (method === 'GET') {
        const wh = store.webhooks[botId];
        const deliveries = store.webhookDeliveries.filter((d) => d.botId === botId).slice(0, 20);
        return sendJson(res, 200, {
          webhook: wh ? { url: wh.url, enabled: wh.enabled, allowedUpdates: wh.allowedUpdates, lastSuccessAt: wh.lastSuccessAt, lastError: wh.lastError } : null,
          deliveries,
        });
      }
      if (method === 'PUT') {
        const body = await readJsonBody(req);
        const wh = botEngine.setWebhook(botId, user.id, body);
        return sendJson(res, 200, { webhook: wh });
      }
      if (method === 'DELETE') {
        delete store.webhooks[botId];
        store.saveSection('webhooks');
        return sendJson(res, 200, { ok: true });
      }
    }

    const botWebhookTestMatch = pathname.match(/^\/api\/v1\/bots\/([^/]+)\/webhook\/test$/);
    if (botWebhookTestMatch && method === 'POST') {
      const user = requireAuth(req, res);
      if (!user) return;
      const botId = decodeURIComponent(botWebhookTestMatch[1]);
      if (!ensureBotOwner(botId, user, res)) return;
      const wh = store.webhooks[botId];
      if (!wh) return sendJson(res, 404, { error: 'No webhook configured' });
      const delivery = await botEngine.deliverWebhook(
        botId,
        wh,
        { schema_version: '1.0', update_id: store.newId('test'), type: 'bot.webhook.test', created_at: new Date().toISOString(), bot_id: botId, data: { ping: true } },
        true
      );
      return sendJson(res, 200, { delivery });
    }

    const botLogsMatch = pathname.match(/^\/api\/v1\/bots\/([^/]+)\/logs$/);
    if (botLogsMatch && method === 'GET') {
      const user = requireAuth(req, res);
      if (!user) return;
      const botId = decodeURIComponent(botLogsMatch[1]);
      if (!ensureBotOwner(botId, user, res)) return;
      return sendJson(res, 200, { logs: store.botLogs.filter((l) => l.botId === botId).slice(0, 100) });
    }

    const botStartChatMatch = pathname.match(/^\/api\/v1\/bots\/([^/]+)\/start$/);
    if (botStartChatMatch && method === 'POST') {
      const user = requireAuth(req, res);
      if (!user) return;
      const botId = decodeURIComponent(botStartChatMatch[1]);
      const bot = botId === 'system_botfather' ? null : store.bots[botId];
      const botUser = botId === 'system_botfather' ? store.findUserById('system_botfather') : (bot ? store.findUserById(bot.userId) : null);
      if (!botUser) return sendJson(res, 404, { error: 'Bot not found' });
      const chat = store.ensureDirectChat(user, botUser, botUser.name);
      return sendJson(res, 200, { chat, bot: bot ? sanitizeBotForClient(bot) : { id: 'system_botfather', name: botUser.name, username: botUser.username, isVerified: true } });
    }

    const botCallbackMatch = pathname.match(/^\/api\/v1\/chats\/([^/]+)\/bot-callback$/);
    if (botCallbackMatch && method === 'POST') {
      const user = requireAuth(req, res);
      if (!user) return;
      const chatId = decodeURIComponent(botCallbackMatch[1]);
      const chat = store.chats[chatId];
      if (!chat || !store.userCanAccessChat(user.id, chatId)) return sendJson(res, 404, { error: 'Chat not found' });
      const body = await readJsonBody(req);
      const data = cleanString(body.callbackData || body.data, 128);
      if (chat.participantIds.includes('system_botfather')) {
        const replyText = data === 'bm:newbot' ? '/newbot' : data === 'bm:mybots' ? '/mybots' : data === 'bm:cancel' ? '/cancel' : '/help';
        const bmReply = botEngine.handleBotManagerMessage(user, replyText);
        const msg = {
          id: store.newId('msg'),
          chatId,
          senderId: 'system_botfather',
          senderName: store.meta.platformConfig.botManagerName,
          isBot: true,
          message: bmReply.text,
          inlineKeyboard: bmReply.inlineKeyboard,
          type: 'TEXT',
          status: 'SENT',
          timestamp: Date.now(),
          reactions: {},
        };
        store.appendMessage(chatId, msg);
        chat.lastMessage = bmReply.text.slice(0, 80);
        chat.lastTime = msg.timestamp;
        store.saveSection('chats');
        realtime.emitToUser(user.id, 'message:new', msg);
        return sendJson(res, 200, { ok: true, reply: msg });
      }
      const botParticipant = chat.participantIds.map((id) => store.findUserById(id)).find((u) => u && u.isBot && u.botId);
      if (!botParticipant) return sendJson(res, 400, { error: 'No bot in chat' });
      const update = botEngine.enqueueUpdate(botParticipant.botId, {
        type: 'callback.queried',
        chat: { id: chat.chatId, type: chat.isGroup ? 'group' : 'private' },
        from: { id: user.id, name: user.name, username: user.username || '' },
        data: { callback_data: data, message_id: cleanString(body.messageId || '', 128) },
      });
      return sendJson(res, 200, { ok: true, updateId: update?.update_id || null });
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // REAL-TIME SSE & STANDARD MESSAGING API (/api/* & /api/v1/*)
    // ═══════════════════════════════════════════════════════════════════════════
    if ((pathname === '/api/events' || pathname === '/api/v1/events') && method === 'GET') {
      const user = requireAuth(req, res);
      if (!user) return;
      realtime.addClient(user.id, res);
      return;
    }

    if ((pathname === '/api/chats' || pathname === '/api/v1/chats') && method === 'GET') {
      const user = requireAuth(req, res);
      if (!user) return;
      const chats = Object.values(store.chats)
        .filter((c) => Array.isArray(c.participantIds) && c.participantIds.includes(user.id))
        .sort((a, b) => (b.lastTime || 0) - (a.lastTime || 0));
      return sendJson(res, 200, { chats });
    }

    const chatMsgsMatch = pathname.match(/^\/api(?:\/v1)?\/chats\/([^/]+)\/messages$/);
    if (chatMsgsMatch && method === 'GET') {
      const user = requireAuth(req, res);
      if (!user) return;
      const chatId = decodeURIComponent(chatMsgsMatch[1]);
      if (!store.userCanAccessChat(user.id, chatId)) return sendJson(res, 403, { error: 'Forbidden' });
      return sendJson(res, 200, { messages: store.getMessages(chatId) });
    }

    if (chatMsgsMatch && method === 'POST') {
      const user = requireAuth(req, res);
      if (!user) return;
      const chatId = decodeURIComponent(chatMsgsMatch[1]);
      if (!isSafeId(chatId)) return sendJson(res, 400, { error: 'Invalid chat ID' });
      const body = await readJsonBody(req);
      let chat = store.chats[chatId];
      if (!chat) {
        chat = {
          chatId,
          type: body.isGroup ? 'GROUP' : 'DIRECT',
          name: cleanString(body.chatName || chatId, 80),
          participantIds: Array.from(new Set([user.id, ...(Array.isArray(body.participantIds) ? body.participantIds.filter(isSafeId) : [])])),
          isGroup: Boolean(body.isGroup),
          lastMessage: '',
          lastTime: Date.now(),
          createdAt: Date.now(),
        };
        store.chats[chatId] = chat;
      } else if (!chat.participantIds.includes(user.id)) {
        return sendJson(res, 403, { error: 'Forbidden' });
      }

      const text = cleanString(body.message || body.text, 4000);
      const msg = {
        id: isSafeId(body.id) ? body.id : store.newId('msg'),
        chatId,
        senderId: user.id,
        senderName: user.name,
        message: text,
        type: cleanString(body.type || 'TEXT', 24).toUpperCase(),
        status: 'SENT',
        timestamp: Date.now(),
        isViewOnce: Boolean(body.isViewOnce),
        replyToId: cleanString(body.replyToId || '', 128) || null,
        reactions: {},
      };
      const existing = store.getMessages(chatId);
      if (!existing.some((m) => m.id === msg.id)) {
        store.appendMessage(chatId, msg);
      }
      chat.lastMessage = text || `[${msg.type}]`;
      chat.lastTime = msg.timestamp;
      store.saveSection('chats');
      realtime.emitToUsers(chat.participantIds, 'message:new', msg);
      realtime.emitToOwners('message:new', { chatId, senderId: user.id, senderName: user.name, message: text });

      // Dispatch to BotFather if chat includes system_botfather
      if (chat.participantIds.includes('system_botfather')) {
        const bmReply = botEngine.handleBotManagerMessage(user, text);
        const replyMsg = {
          id: store.newId('msg'),
          chatId,
          senderId: 'system_botfather',
          senderName: store.meta.platformConfig.botManagerName,
          isBot: true,
          message: bmReply.text,
          inlineKeyboard: bmReply.inlineKeyboard,
          type: 'TEXT',
          status: 'SENT',
          timestamp: Date.now(),
          reactions: {},
        };
        store.appendMessage(chatId, replyMsg);
        chat.lastMessage = bmReply.text.slice(0, 80);
        chat.lastTime = replyMsg.timestamp;
        store.saveSection('chats');
        realtime.emitToUser(user.id, 'message:new', replyMsg);
        return sendJson(res, 201, { message: msg, botReply: replyMsg });
      }

      emitBotUpdatesForMessage(chat, user, msg);
      return sendJson(res, 201, { message: msg });
    }

    if ((pathname === '/api/realtime/typing' || pathname === '/api/v1/realtime/typing') && method === 'POST') {
      const user = requireAuth(req, res);
      if (!user) return;
      const body = await readJsonBody(req);
      const chat = store.chats[body.chatId];
      if (!chat || !chat.participantIds.includes(user.id)) return sendJson(res, 404, { error: 'Chat not found' });
      realtime.emitToUsers(chat.participantIds.filter((id) => id !== user.id), 'typing:update', {
        chatId: chat.chatId,
        userId: user.id,
        name: user.name,
        typing: Boolean(body.typing),
      });
      return sendJson(res, 200, { ok: true });
    }

    if ((pathname === '/api/realtime/call-signal' || pathname === '/api/v1/realtime/call-signal') && method === 'POST') {
      const user = requireAuth(req, res);
      if (!user) return;
      const body = await readJsonBody(req);
      if (!['offer', 'answer', 'ice', 'end'].includes(body.kind)) return sendJson(res, 400, { error: 'Invalid signal kind' });
      realtime.emitToUser(body.toUserId, `call:${body.kind}`, {
        fromUserId: user.id,
        fromName: user.name,
        data: body.data || null,
        timestamp: Date.now(),
      });
      return sendJson(res, 200, { ok: true });
    }

    if ((pathname === '/api/scheduled' || pathname === '/api/v1/scheduled') && method === 'POST') {
      const user = requireAuth(req, res);
      if (!user) return;
      const body = await readJsonBody(req);
      const item = {
        id: store.newId('sch'),
        chatId: cleanString(body.chatId, 128),
        senderId: user.id,
        message: cleanString(body.message, 4000),
        type: cleanString(body.type || 'TEXT', 24).toUpperCase(),
        scheduledFor: Number(body.scheduledFor) || Date.now() + 60_000,
        status: 'SCHEDULED',
        createdAt: Date.now(),
      };
      store.scheduledMessages.push(item);
      store.saveSection('scheduled');
      return sendJson(res, 201, { scheduled: item });
    }

    if ((pathname === '/api/reports' || pathname === '/api/v1/reports') && method === 'POST') {
      const user = requireAuth(req, res);
      if (!user) return;
      const body = await readJsonBody(req);
      const report = {
        id: store.newId('rep'),
        reporterId: user.id,
        targetType: cleanString(body.targetType || 'USER', 24).toUpperCase(),
        targetId: cleanString(body.targetId, 128),
        reason: cleanString(body.reason, 400),
        status: 'OPEN',
        createdAt: Date.now(),
      };
      store.reports.unshift(report);
      store.saveSection('reports');
      realtime.emitToOwners('report:new', report);
      return sendJson(res, 201, { report });
    }

    // ─── Safe Media Upload ──────────────────────────────────────────────────────
    if ((pathname === '/api/media' || pathname === '/api/v1/media') && method === 'POST') {
      const user = requireAuth(req, res);
      if (!user) return;
      const mime = String(req.headers['content-type'] || '');
      if (!isSafeMimeType(mime)) return sendJson(res, 415, { error: 'Unsupported media type' });
      const buf = await readRawBody(req, config.maxUploadBytes);
      const fileName = `${store.newId('med')}${extensionForMime(mime)}`;
      const filePath = resolveSafePath(config.uploadDir, fileName);
      fs.writeFileSync(filePath, buf);
      return sendJson(res, 201, { fileId: fileName, mimeType: mime, sizeBytes: buf.length, url: `/api/v1/media/${fileName}` });
    }

    const mediaGetMatch = pathname.match(/^\/api(?:\/v1)?\/media\/([A-Za-z0-9_.-]+)$/);
    if (mediaGetMatch && method === 'GET') {
      const filePath = resolveSafePath(config.uploadDir, mediaGetMatch[1]);
      if (!fs.existsSync(filePath)) return sendJson(res, 404, { error: 'File not found' });
      res.writeHead(200, { 'Content-Type': 'application/octet-stream' });
      fs.createReadStream(filePath).pipe(res);
      return;
    }

    return sendJson(res, 404, { error: 'Route not found' });
  };
}
