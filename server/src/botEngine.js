import { generateBotToken, hashBotToken, signWebhookPayload } from './security.js';
import {
  cleanString,
  isValidBotUsername,
  redactSecrets,
  validateWebhookUrl,
} from './validation.js';

export const DEFAULT_BOT_SCOPES = [
  'messages:send',
  'messages:edit',
  'messages:delete',
  'messages:read_updates',
  'chats:read',
  'commands:manage',
  'callbacks:receive',
];

export const ALL_BOT_SCOPES = [
  ...DEFAULT_BOT_SCOPES,
  'media:upload',
  'media:read',
  'chats:manage',
  'groups:read',
  'groups:manage',
  'members:read',
  'members:manage',
  'channels:read',
  'channels:publish',
  'polls:create',
  'webhooks:manage',
  'analytics:read',
  'bot_profile:manage',
];

export function validateInlineKeyboard(rows) {
  if (!Array.isArray(rows)) return null;
  if (rows.length > 10) throw Object.assign(new Error('Too many inline keyboard rows (max 10)'), { statusCode: 400 });
  return rows.map((row) => {
    if (!Array.isArray(row) || row.length > 6) {
      throw Object.assign(new Error('Each inline keyboard row must have 1-6 buttons'), { statusCode: 400 });
    }
    return row.map((btn) => {
      const text = cleanString(btn?.text, 64);
      if (!text) throw Object.assign(new Error('Inline button text is required'), { statusCode: 400 });
      const type = String(btn?.type || 'callback').toLowerCase();
      if (type === 'url') {
        const url = cleanString(btn?.url, 512);
        if (!/^https?:\/\//i.test(url)) {
          throw Object.assign(new Error('Inline button URL must use http:// or https://'), { statusCode: 400 });
        }
        return { text, type: 'url', url };
      }
      if (type === 'copy_text') {
        return { text, type: 'copy_text', copyText: cleanString(btn?.copyText || btn?.copy_text, 256) };
      }
      if (type === 'switch_inline') {
        return { text, type: 'switch_inline', query: cleanString(btn?.query, 128) };
      }
      if (type === 'web_app') {
        const url = cleanString(btn?.url, 512);
        if (!/^https:\/\//i.test(url)) {
          throw Object.assign(new Error('Mini App button URL must use https://'), { statusCode: 400 });
        }
        return { text, type: 'web_app', url };
      }
      if (type === 'disabled') {
        return { text, type: 'disabled' };
      }
      return {
        text,
        type: 'callback',
        callbackData: cleanString(btn?.callbackData || btn?.callback_data || btn?.data || text, 128),
      };
    });
  });
}

export function validateReplyKeyboard(keyboard) {
  if (!keyboard || typeof keyboard !== 'object') return null;
  if (keyboard.remove) return { remove: true };
  if (keyboard.forceReply) return { forceReply: true, placeholder: cleanString(keyboard.placeholder, 80) };
  if (!Array.isArray(keyboard.rows) || keyboard.rows.length > 8) {
    throw Object.assign(new Error('Reply keyboard rows must be an array (max 8)'), { statusCode: 400 });
  }
  return {
    rows: keyboard.rows.map((row) =>
      (Array.isArray(row) ? row.slice(0, 4) : []).map((btn) => ({
        text: cleanString(typeof btn === 'string' ? btn : btn?.text, 48),
      })).filter((b) => b.text)
    ),
    resize: Boolean(keyboard.resize ?? true),
    oneTime: Boolean(keyboard.oneTime ?? false),
    placeholder: cleanString(keyboard.placeholder, 80),
  };
}

export function sanitizeBotForClient(bot, { includeStats = false } = {}) {
  const base = {
    id: bot.id,
    userId: bot.userId,
    ownerId: bot.ownerId,
    name: bot.name,
    username: bot.username,
    category: bot.category || 'UTILITY',
    description: bot.description || '',
    about: bot.about || '',
    avatarUrl: bot.avatarUrl || '',
    allowGroups: Boolean(bot.allowGroups ?? true),
    allowChannels: Boolean(bot.allowChannels ?? false),
    privacyMode: bot.privacyMode || 'COMMANDS_ONLY',
    inlineEnabled: Boolean(bot.inlineEnabled ?? false),
    inlinePlaceholder: bot.inlinePlaceholder || '',
    isPublic: Boolean(bot.isPublic ?? false),
    isVerified: Boolean(bot.isVerified ?? false),
    status: bot.status || 'RUNNING',
    maintenanceMessage: bot.maintenanceMessage || '',
    scopes: Array.isArray(bot.scopes) ? bot.scopes : DEFAULT_BOT_SCOPES,
    commands: Array.isArray(bot.commands) ? bot.commands : [],
    menuButton: bot.menuButton || { type: 'commands', label: 'الأوامر' },
    createdAt: bot.createdAt,
    updatedAt: bot.updatedAt,
    lastActiveAt: bot.lastActiveAt || bot.updatedAt,
  };
  if (includeStats) {
    base.stats = bot.stats || { updatesSent: 0, messagesSent: 0, activeUsers: 0, errors: 0 };
  }
  return base;
}

export class BotEngine {
  constructor({ config, store, realtime, fetchImpl = fetch }) {
    this.config = config;
    this.store = store;
    this.realtime = realtime;
    this.fetchImpl = fetchImpl;
    /** @type {Map<string, Set<() => void>>} */
    this.pollWaiters = new Map();
    this.botManagerWizard = new Map(); // userId -> { step, name, ... }
  }

  createBot(ownerUser, input = {}) {
    const ownedCount = Object.values(this.store.bots).filter((b) => b.ownerId === ownerUser.id).length;
    if (ownedCount >= this.config.maxBotsPerUser) {
      throw Object.assign(new Error(`Bot limit reached (${this.config.maxBotsPerUser})`), { statusCode: 429 });
    }
    const name = cleanString(input.name, 64);
    const username = cleanString(input.username, 32).toLowerCase().replace(/^@/, '');
    if (!name) throw Object.assign(new Error('Bot display name is required'), { statusCode: 400 });
    if (!isValidBotUsername(username)) {
      throw Object.assign(
        new Error('Bot username must be 4-32 chars (a-z, 0-9, _), start with a letter, and end with "bot"'),
        { statusCode: 400 }
      );
    }
    if (this.store.findBotByUsername(username) || this.store.findUserByUsername(username)) {
      throw Object.assign(new Error('Username is already taken'), { statusCode: 409 });
    }
    const reserved = new Set(['botfather_dc', 'digitalchat_bot', 'admin_bot', 'owner_bot', 'system_bot']);
    if (reserved.has(username)) {
      throw Object.assign(new Error('Username is reserved'), { statusCode: 400 });
    }

    const botId = this.store.newId('bot');
    const userId = `botusr_${botId.slice(4)}`;
    const now = Date.now();
    const scopes = Array.isArray(input.scopes)
      ? input.scopes.filter((s) => ALL_BOT_SCOPES.includes(s))
      : [...DEFAULT_BOT_SCOPES];

    const privacyMode = ['COMMANDS_ONLY', 'MENTIONS_AND_COMMANDS', 'ALL_MESSAGES'].includes(input.privacyMode)
      ? input.privacyMode
      : 'COMMANDS_ONLY';

    const bot = {
      id: botId,
      userId,
      ownerId: ownerUser.id,
      name,
      username,
      category: cleanString(input.category || 'UTILITY', 32).toUpperCase(),
      description: cleanString(input.description, 500),
      about: cleanString(input.about, 160),
      avatarUrl: cleanString(input.avatarUrl, 400),
      allowGroups: Boolean(input.allowGroups ?? true),
      allowChannels: Boolean(input.allowChannels ?? false),
      privacyMode,
      inlineEnabled: Boolean(input.inlineEnabled ?? false),
      inlinePlaceholder: cleanString(input.inlinePlaceholder, 64),
      isPublic: Boolean(input.isPublic ?? false),
      isVerified: false,
      status: 'RUNNING',
      maintenanceMessage: '',
      scopes: scopes.length ? scopes : [...DEFAULT_BOT_SCOPES],
      commands: Array.isArray(input.commands)
        ? this._normalizeCommands(input.commands)
        : [
            { id: this.store.newId('cmd'), name: 'start', description: 'بدء التفاعل مع البوت', language: 'ar', scope: 'ALL' },
            { id: this.store.newId('cmd'), name: 'help', description: 'عرض المساعدة والأوامر', language: 'ar', scope: 'ALL' },
          ],
      menuButton: { type: 'commands', label: 'الأوامر' },
      stats: { updatesSent: 0, messagesSent: 0, activeUsers: 0, errors: 0 },
      createdAt: now,
      updatedAt: now,
      lastActiveAt: now,
    };

    // Create companion Bot User account so bots live natively inside chats, groups & channels
    this.store.users.push({
      id: userId,
      firebaseUid: '',
      name,
      username,
      email: '',
      phone: '',
      bio: bot.about || bot.description || 'Digital Chat Bot',
      role: 'BOT',
      status: 'ACTIVE',
      isBot: true,
      botId,
      ownerId: ownerUser.id,
      isVerified: false,
      avatarUrl: bot.avatarUrl,
      createdAt: now,
      lastSeenAt: now,
    });
    this.store.bots[botId] = bot;
    this.store.saveSection('users');
    this.store.saveSection('bots');

    const tokenRecord = this.issueToken(botId, ownerUser.id, { name: 'Production Token', environment: 'production', scopes: bot.scopes });
    this.store.addAudit(ownerUser.id, 'bot.create', botId, { username });
    this.store.addBotLog(botId, 'INFO', `Bot @${username} created`);
    this.realtime.emitToOwners('bot:created', sanitizeBotForClient(bot, { includeStats: true }));

    return { bot, token: tokenRecord.plainToken, tokenMeta: tokenRecord.meta };
  }

  _normalizeCommands(list) {
    return list
      .slice(0, 50)
      .map((cmd) => ({
        id: cmd?.id || this.store.newId('cmd'),
        name: cleanString(cmd?.name, 32).toLowerCase().replace(/^\//, '').replace(/[^a-z0-9_]/g, ''),
        description: cleanString(cmd?.description, 160),
        language: cleanString(cmd?.language || 'ar', 8),
        scope: cleanString(cmd?.scope || 'ALL', 24).toUpperCase(),
      }))
      .filter((c) => c.name && c.description);
  }

  issueToken(botId, actorId, { name = 'API Token', environment = 'production', scopes = null } = {}) {
    const bot = this.store.bots[botId];
    if (!bot) throw Object.assign(new Error('Bot not found'), { statusCode: 404 });
    const generated = generateBotToken();
    const record = {
      id: this.store.newId('tok'),
      botId,
      name: cleanString(name, 48),
      environment: ['development', 'staging', 'production'].includes(environment) ? environment : 'production',
      prefix: generated.prefix,
      tokenHash: generated.hash,
      scopes: Array.isArray(scopes) && scopes.length ? scopes.filter((s) => ALL_BOT_SCOPES.includes(s)) : [...bot.scopes],
      revokedAt: null,
      createdAt: Date.now(),
      lastUsedAt: null,
      createdBy: actorId,
    };
    this.store.botTokens.push(record);
    this.store.saveSection('botTokens');
    this.store.addAudit(actorId, 'bot.token.issue', botId, { tokenId: record.id, prefix: record.prefix });
    return { plainToken: generated.token, meta: this.publicTokenMeta(record) };
  }

  publicTokenMeta(record) {
    return {
      id: record.id,
      botId: record.botId,
      name: record.name,
      environment: record.environment,
      prefix: `${record.prefix}...`,
      scopes: record.scopes,
      revokedAt: record.revokedAt,
      createdAt: record.createdAt,
      lastUsedAt: record.lastUsedAt,
    };
  }

  rotateToken(botId, tokenId, actorId) {
    const existing = this.store.botTokens.find((t) => t.id === tokenId && t.botId === botId && !t.revokedAt);
    if (!existing) throw Object.assign(new Error('Active token not found'), { statusCode: 404 });
    existing.revokedAt = Date.now();
    this.store.saveSection('botTokens');
    const issued = this.issueToken(botId, actorId, {
      name: `${existing.name} (Rotated)`,
      environment: existing.environment,
      scopes: existing.scopes,
    });
    this.store.addBotLog(botId, 'WARN', `Token ${existing.prefix}... rotated`);
    return issued;
  }

  revokeToken(botId, tokenId, actorId) {
    const existing = this.store.botTokens.find((t) => t.id === tokenId && t.botId === botId && !t.revokedAt);
    if (!existing) throw Object.assign(new Error('Active token not found'), { statusCode: 404 });
    existing.revokedAt = Date.now();
    this.store.saveSection('botTokens');
    this.store.addAudit(actorId, 'bot.token.revoke', botId, { tokenId });
    this.store.addBotLog(botId, 'WARN', `Token ${existing.prefix}... revoked`);
    return this.publicTokenMeta(existing);
  }

  authenticateBotToken(rawToken) {
    if (!rawToken || !rawToken.startsWith('dcb_')) return null;
    const hash = hashBotToken(rawToken);
    const record = this.store.botTokens.find((t) => t.tokenHash === hash && !t.revokedAt);
    if (!record) return null;
    const bot = this.store.bots[record.botId];
    if (!bot || bot.status === 'SUSPENDED') return null;
    record.lastUsedAt = Date.now();
    this.store.saveSection('botTokens');
    return { bot, tokenRecord: record };
  }

  hasScope(auth, requiredScope) {
    if (!auth) return false;
    return auth.tokenRecord.scopes.includes(requiredScope);
  }

  updateBot(botId, actorId, patch = {}, { isOwnerOverride = false } = {}) {
    const bot = this.store.bots[botId];
    if (!bot) throw Object.assign(new Error('Bot not found'), { statusCode: 404 });
    if (typeof patch.name === 'string' && cleanString(patch.name, 64)) bot.name = cleanString(patch.name, 64);
    if (typeof patch.description === 'string') bot.description = cleanString(patch.description, 500);
    if (typeof patch.about === 'string') bot.about = cleanString(patch.about, 160);
    if (typeof patch.avatarUrl === 'string') bot.avatarUrl = cleanString(patch.avatarUrl, 400);
    if (typeof patch.category === 'string') bot.category = cleanString(patch.category, 32).toUpperCase();
    if (typeof patch.allowGroups === 'boolean') bot.allowGroups = patch.allowGroups;
    if (typeof patch.allowChannels === 'boolean') bot.allowChannels = patch.allowChannels;
    if (typeof patch.inlineEnabled === 'boolean') bot.inlineEnabled = patch.inlineEnabled;
    if (typeof patch.inlinePlaceholder === 'string') bot.inlinePlaceholder = cleanString(patch.inlinePlaceholder, 64);
    if (typeof patch.isPublic === 'boolean') bot.isPublic = patch.isPublic;
    if (typeof patch.maintenanceMessage === 'string') bot.maintenanceMessage = cleanString(patch.maintenanceMessage, 240);
    if (['COMMANDS_ONLY', 'MENTIONS_AND_COMMANDS', 'ALL_MESSAGES'].includes(patch.privacyMode)) {
      bot.privacyMode = patch.privacyMode;
    }
    if (Array.isArray(patch.commands)) bot.commands = this._normalizeCommands(patch.commands);
    if (Array.isArray(patch.scopes)) {
      const valid = patch.scopes.filter((s) => ALL_BOT_SCOPES.includes(s));
      if (valid.length) bot.scopes = valid;
    }
    if (isOwnerOverride) {
      if (typeof patch.isVerified === 'boolean') bot.isVerified = patch.isVerified;
      if (['RUNNING', 'PAUSED', 'SUSPENDED', 'MAINTENANCE'].includes(patch.status)) bot.status = patch.status;
    }
    bot.updatedAt = Date.now();

    const companion = this.store.findUserById(bot.userId);
    if (companion) {
      companion.name = bot.name;
      companion.bio = bot.about || bot.description;
      companion.isVerified = bot.isVerified;
      companion.avatarUrl = bot.avatarUrl;
      this.store.saveSection('users');
    }
    this.store.saveSection('bots');
    this.store.addAudit(actorId, 'bot.update', botId, { fields: Object.keys(patch) });
    this.realtime.emitToOwners('bot:updated', sanitizeBotForClient(bot, { includeStats: true }));
    return bot;
  }

  deleteBot(botId, actorId) {
    const bot = this.store.bots[botId];
    if (!bot) throw Object.assign(new Error('Bot not found'), { statusCode: 404 });
    delete this.store.bots[botId];
    delete this.store.webhooks[botId];
    this.store.botTokens.forEach((t) => {
      if (t.botId === botId && !t.revokedAt) t.revokedAt = Date.now();
    });
    this.store.users = this.store.users.filter((u) => u.id !== bot.userId);
    this.store.saveSection('bots');
    this.store.saveSection('webhooks');
    this.store.saveSection('botTokens');
    this.store.saveSection('users');
    this.store.addAudit(actorId, 'bot.delete', botId, { username: bot.username });
    this.realtime.emitToOwners('bot:deleted', { botId, username: bot.username });
  }

  enqueueUpdate(botId, { type, chat, from, message = null, data = {} }) {
    const bot = this.store.bots[botId];
    if (!bot || bot.status !== 'RUNNING') return null;

    const queue = this.store.getBotUpdateQueue(botId);
    const seq = queue.nextSeq++;
    const update = {
      schema_version: '1.0',
      update_id: `upd_${botId.slice(4, 10)}_${seq}`,
      seq,
      type,
      created_at: new Date().toISOString(),
      bot_id: botId,
      chat,
      from,
      message,
      data,
      delivery: { attempt: 1, request_id: this.store.newId('req') },
    };
    queue.items.push(update);
    this.store.saveBotUpdateQueue(botId, queue);

    bot.stats = bot.stats || { updatesSent: 0, messagesSent: 0, activeUsers: 0, errors: 0 };
    bot.stats.updatesSent += 1;
    bot.lastActiveAt = Date.now();
    this.store.saveSection('bots');

    // Wake long-polling listeners immediately
    const waiters = this.pollWaiters.get(botId);
    if (waiters) {
      for (const wake of waiters) wake();
      waiters.clear();
    }

    // Deliver to configured webhook if enabled and event is allowed
    const webhook = this.store.webhooks[botId];
    if (webhook && webhook.enabled && webhook.url) {
      const allowed = Array.isArray(webhook.allowedUpdates) && webhook.allowedUpdates.length > 0
        ? webhook.allowedUpdates.includes(type)
        : true;
      if (allowed) {
        void this.deliverWebhook(botId, webhook, update);
      }
    }
    return update;
  }

  async waitForUpdates(botId, { offset = 0, limit = 50, timeoutSec = 0 } = {}) {
    const read = () => {
      const queue = this.store.getBotUpdateQueue(botId);
      const filtered = queue.items.filter((u) => u.seq >= offset);
      return filtered.slice(0, Math.min(Math.max(limit, 1), 100));
    };

    const immediate = read();
    if (immediate.length > 0 || timeoutSec <= 0) return immediate;

    const clampedMs = Math.min(Math.max(timeoutSec, 1), 25) * 1000;
    await new Promise((resolve) => {
      let done = false;
      const finish = () => {
        if (done) return;
        done = true;
        clearTimeout(timer);
        const set = this.pollWaiters.get(botId);
        if (set) set.delete(finish);
        resolve();
      };
      const timer = setTimeout(finish, clampedMs);
      if (typeof timer.unref === 'function') timer.unref();
      if (!this.pollWaiters.has(botId)) this.pollWaiters.set(botId, new Set());
      this.pollWaiters.get(botId).add(finish);
    });

    return read();
  }

  ackUpdates(botId, offset) {
    const queue = this.store.getBotUpdateQueue(botId);
    const num = Number(offset) || 0;
    if (num > queue.cursor) {
      queue.cursor = num;
      queue.items = queue.items.filter((u) => u.seq >= num);
      this.store.saveBotUpdateQueue(botId, queue);
    }
    return { cursor: queue.cursor, pending: queue.items.length };
  }

  setWebhook(botId, actorId, { url, secret, allowedUpdates = [] }) {
    const check = validateWebhookUrl(url, { allowInsecureDev: this.config.allowInsecureLocalWebhookInDev });
    if (!check.ok) throw Object.assign(new Error(check.error), { statusCode: 400 });
    const wh = {
      botId,
      url: check.url,
      secret: cleanString(secret || this.store.newId('whsec'), 128),
      enabled: true,
      allowedUpdates: Array.isArray(allowedUpdates) ? allowedUpdates.slice(0, 30) : [],
      lastSuccessAt: null,
      lastErrorAt: null,
      lastError: '',
      updatedAt: Date.now(),
    };
    this.store.webhooks[botId] = wh;
    this.store.saveSection('webhooks');
    this.store.addAudit(actorId, 'bot.webhook.set', botId, { url: check.url });
    this.store.addBotLog(botId, 'INFO', `Webhook configured: ${check.url}`);
    return { ...wh, secret: '[SET]' };
  }

  async deliverWebhook(botId, webhook, update, isTest = false) {
    const start = Date.now();
    const ts = Math.floor(start / 1000);
    const bodyStr = JSON.stringify(update);
    const sig = signWebhookPayload(webhook.secret, ts, bodyStr);
    const delivery = {
      id: this.store.newId('del'),
      botId,
      updateId: update.update_id,
      url: webhook.url,
      isTest,
      status: 'PENDING',
      httpStatus: 0,
      latencyMs: 0,
      error: '',
      timestamp: start,
    };

    try {
      const controller = new AbortController();
      const timer = setTimeout(() => controller.abort(), this.config.webhookTimeoutMs);
      const res = await this.fetchImpl(webhook.url, {
        method: 'POST',
        redirect: 'manual',
        signal: controller.signal,
        headers: {
          'Content-Type': 'application/json',
          'X-DigitalChat-Webhook-Secret': webhook.secret,
          'X-DigitalChat-Timestamp': String(ts),
          'X-DigitalChat-Signature': sig,
          'X-DigitalChat-Event': update.type,
        },
        body: bodyStr,
      });
      clearTimeout(timer);
      delivery.httpStatus = res.status;
      delivery.latencyMs = Date.now() - start;
      if (res.status >= 200 && res.status < 300) {
        delivery.status = 'DELIVERED';
        webhook.lastSuccessAt = Date.now();
        webhook.lastError = '';
      } else {
        delivery.status = 'FAILED';
        delivery.error = `HTTP ${res.status}`;
        webhook.lastErrorAt = Date.now();
        webhook.lastError = delivery.error;
      }
    } catch (err) {
      delivery.status = 'FAILED';
      delivery.latencyMs = Date.now() - start;
      delivery.error = redactSecrets(err?.message || 'Webhook delivery failed').slice(0, 200);
      webhook.lastErrorAt = Date.now();
      webhook.lastError = delivery.error;
      const bot = this.store.bots[botId];
      if (bot) {
        bot.stats = bot.stats || { updatesSent: 0, messagesSent: 0, activeUsers: 0, errors: 0 };
        bot.stats.errors += 1;
        this.store.saveSection('bots');
      }
    }

    this.store.saveSection('webhooks');
    this.store.webhookDeliveries.unshift(delivery);
    if (this.store.webhookDeliveries.length > 500) this.store.webhookDeliveries.length = 500;
    this.store.saveSection('webhookDeliveries');
    return delivery;
  }

  /**
   * Handles messages sent to the official system Bot Manager (@botfather_dc)
   * mirroring Telegram BotFather workflows in Arabic/English with Inline Keyboards.
   */
  handleBotManagerMessage(user, text) {
    const trimmed = cleanString(text, 500);
    const lower = trimmed.toLowerCase();
    const myBots = Object.values(this.store.bots).filter((b) => b.ownerId === user.id);

    // Check active wizard steps
    const wizard = this.botManagerWizard.get(user.id);
    if (lower === '/cancel') {
      this.botManagerWizard.delete(user.id);
      return {
        text: 'تم إلغاء العملية الحالية.',
        inlineKeyboard: [[{ text: 'إنشاء بوت جديد', type: 'callback', callbackData: 'bm:newbot' }, { text: 'بوتاتي', type: 'callback', callbackData: 'bm:mybots' }]],
      };
    }

    if (wizard && wizard.step === 'await_name') {
      wizard.name = trimmed;
      wizard.step = 'await_username';
      this.botManagerWizard.set(user.id, wizard);
      return {
        text: `رائع! اسم العرض هو: ${wizard.name}\n\nالآن أرسل اسم المستخدم (Username) باللغة الإنجليزية وينتهي بكلمة bot (مثال: my_helper_bot).`,
        inlineKeyboard: [[{ text: 'إلغاء', type: 'callback', callbackData: 'bm:cancel' }]],
      };
    }

    if (wizard && wizard.step === 'await_username') {
      try {
        const result = this.createBot(user, { name: wizard.name, username: trimmed });
        this.botManagerWizard.delete(user.id);
        return {
          text:
            `✅ تم إنشاء البوت بنجاح!\n` +
            `• الاسم: ${result.bot.name}\n` +
            `• المعرّف: @${result.bot.username}\n` +
            `• Bot ID: ${result.bot.id}\n\n` +
            `🔑 رمز التوكن (يُعرض مرة واحدة فقط — احفظه بأمان في .env):\n${result.token}\n\n` +
            `npm install @digitalchat/bot-sdk`,
          inlineKeyboard: [
            [{ text: 'نسخ التوكن', type: 'copy_text', copyText: result.token }],
            [{ text: 'بوتاتي', type: 'callback', callbackData: 'bm:mybots' }],
          ],
        };
      } catch (err) {
        return {
          text: `⚠️ ${err.message}\nأرسل اسم مستخدم آخر ينتهي بـ bot أو اكتب /cancel للإلغاء.`,
          inlineKeyboard: [[{ text: 'إلغاء', type: 'callback', callbackData: 'bm:cancel' }]],
        };
      }
    }

    if (lower.startsWith('/start') || lower.startsWith('/help')) {
      return {
        text:
          'أهلاً بك في Digital Bot Manager 🤖\n\n' +
          'يمكنك إنشاء وإدارة بوتات Digital Chat تماماً مثل BotFather:\n' +
          '/newbot — إنشاء بوت جديد وإصدار توكن\n' +
          '/mybots — استعراض وإدارة بوتاتك\n' +
          '/token — عرض إرشادات التوكن والتدوير\n' +
          '/stats — إحصاءات بوتاتك\n' +
          '/cancel — إلغاء العملية الحالية',
        inlineKeyboard: [
          [{ text: '➕ إنشاء بوت جديد', type: 'callback', callbackData: 'bm:newbot' }],
          [{ text: `🤖 بوتاتي (${myBots.length})`, type: 'callback', callbackData: 'bm:mybots' }],
        ],
      };
    }

    if (lower.startsWith('/newbot')) {
      this.botManagerWizard.set(user.id, { step: 'await_name' });
      return {
        text: 'لنُنشئ بوتاً جديداً! أرسل أولاً اسم العرض الذي سيظهر للمستخدمين (مثال: مساعد المتجر).',
        inlineKeyboard: [[{ text: 'إلغاء', type: 'callback', callbackData: 'bm:cancel' }]],
      };
    }

    if (lower.startsWith('/mybots')) {
      if (myBots.length === 0) {
        return {
          text: 'لا تملك أي بوتات بعد. أرسل /newbot للبدء!',
          inlineKeyboard: [[{ text: '➕ إنشاء أول بوت', type: 'callback', callbackData: 'bm:newbot' }]],
        };
      }
      const lines = myBots.map((b, i) => `${i + 1}. ${b.name} (@${b.username}) — ${b.status}`).join('\n');
      return {
        text: `بوتاتك (${myBots.length}):\n\n${lines}`,
        inlineKeyboard: myBots.slice(0, 6).map((b) => [
          { text: `@${b.username} (${b.status})`, type: 'callback', callbackData: `bm:info:${b.id}` },
        ]),
      };
    }

    if (lower.startsWith('/stats')) {
      const totalUpdates = myBots.reduce((s, b) => s + (b.stats?.updatesSent || 0), 0);
      const totalMsgs = myBots.reduce((s, b) => s + (b.stats?.messagesSent || 0), 0);
      return {
        text: `إحصاءاتك:\n• عدد البوتات: ${myBots.length}\n• التحديثات المسلمة: ${totalUpdates}\n• الرسائل المرسلة من البوتات: ${totalMsgs}`,
        inlineKeyboard: [[{ text: 'بوتاتي', type: 'callback', callbackData: 'bm:mybots' }]],
      };
    }

    return {
      text: 'لم أتعرف على هذا الأمر. استخدم /newbot أو /mybots أو /help.',
      inlineKeyboard: [
        [{ text: '➕ إنشاء بوت', type: 'callback', callbackData: 'bm:newbot' }, { text: 'المساعدة', type: 'callback', callbackData: 'bm:help' }],
      ],
    };
  }
}
