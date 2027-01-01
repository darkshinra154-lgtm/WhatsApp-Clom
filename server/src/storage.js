import crypto from 'node:crypto';
import fs from 'node:fs';
import path from 'node:path';
import { isSafeId, resolveSafePath } from './validation.js';

const SCHEMA_VERSION = 2;

function atomicWriteJson(filePath, data) {
  fs.mkdirSync(path.dirname(filePath), { recursive: true });
  const tmpPath = `${filePath}.${process.pid}.${crypto.randomBytes(4).toString('hex')}.tmp`;
  fs.writeFileSync(tmpPath, JSON.stringify(data, null, 2), 'utf8');
  fs.renameSync(tmpPath, filePath);
}

function readJsonOrDefault(filePath, fallback) {
  try {
    if (!fs.existsSync(filePath)) return fallback;
    const raw = fs.readFileSync(filePath, 'utf8');
    return JSON.parse(raw);
  } catch {
    return fallback;
  }
}

function defaultMeta() {
  return {
    schemaVersion: SCHEMA_VERSION,
    ownerClaimed: false,
    ownerSetupHash: '',
    platformConfig: {
      maxGroupMembers: 1024,
      maxCommunityGroups: 100,
      maxBroadcastRecipients: 256,
      maxPinnedMessages: 4,
      editWindowMinutes: 15,
      deleteForEveryoneHours: 48,
      maxUploadMb: 15,
      maintenanceMode: false,
      maintenanceMessage: '',
      botManagerName: 'Digital Bot Manager',
      botManagerUsername: 'botfather_dc',
      defaultBotPrivacyMode: 'COMMANDS_ONLY',
    },
  };
}

/**
 * Segmented atomic JSON database tailored for Termux / zero-Docker Node.js deployments.
 * Separates heavy domains (messages per chat, bots, tokens, updates, webhooks, audit logs)
 * into individual files with atomic temp-rename writes and backup/restore support.
 */
export class SegmentedJsonStore {
  constructor(dataDir) {
    this.dataDir = path.resolve(dataDir);
    this.dirs = {
      root: this.dataDir,
      messages: path.join(this.dataDir, 'messages'),
      bots: path.join(this.dataDir, 'bots'),
      updates: path.join(this.dataDir, 'updates'),
      backups: path.join(this.dataDir, 'backups'),
    };
    Object.values(this.dirs).forEach((d) => fs.mkdirSync(d, { recursive: true }));

    this.files = {
      meta: path.join(this.dataDir, 'meta.json'),
      users: path.join(this.dataDir, 'users.json'),
      contacts: path.join(this.dataDir, 'contacts.json'),
      chats: path.join(this.dataDir, 'chats.json'),
      groups: path.join(this.dataDir, 'groups.json'),
      communities: path.join(this.dataDir, 'communities.json'),
      channels: path.join(this.dataDir, 'channels.json'),
      broadcasts: path.join(this.dataDir, 'broadcasts.json'),
      statuses: path.join(this.dataDir, 'statuses.json'),
      calls: path.join(this.dataDir, 'calls.json'),
      scheduled: path.join(this.dataDir, 'scheduled.json'),
      devices: path.join(this.dataDir, 'devices.json'),
      reports: path.join(this.dataDir, 'reports.json'),
      audit: path.join(this.dataDir, 'audit.json'),
      botsIndex: path.join(this.dirs.bots, 'index.json'),
      botTokens: path.join(this.dirs.bots, 'tokens.json'),
      webhooks: path.join(this.dirs.bots, 'webhooks.json'),
      webhookDeliveries: path.join(this.dirs.bots, 'webhook_deliveries.json'),
      botLogs: path.join(this.dirs.bots, 'logs.json'),
      projects: path.join(this.dirs.bots, 'projects.json'),
    };

    this.meta = { ...defaultMeta(), ...readJsonOrDefault(this.files.meta, defaultMeta()) };
    this.users = readJsonOrDefault(this.files.users, []);
    this.contacts = readJsonOrDefault(this.files.contacts, {});
    this.chats = readJsonOrDefault(this.files.chats, {});
    this.groups = readJsonOrDefault(this.files.groups, {});
    this.communities = readJsonOrDefault(this.files.communities, {});
    this.channels = readJsonOrDefault(this.files.channels, {});
    this.broadcasts = readJsonOrDefault(this.files.broadcasts, {});
    this.statuses = readJsonOrDefault(this.files.statuses, []);
    this.calls = readJsonOrDefault(this.files.calls, { history: [], links: [] });
    this.scheduledMessages = readJsonOrDefault(this.files.scheduled, []);
    this.devices = readJsonOrDefault(this.files.devices, {});
    this.reports = readJsonOrDefault(this.files.reports, []);
    this.auditLogs = readJsonOrDefault(this.files.audit, []);

    this.bots = readJsonOrDefault(this.files.botsIndex, {});
    this.botTokens = readJsonOrDefault(this.files.botTokens, []);
    this.webhooks = readJsonOrDefault(this.files.webhooks, {});
    this.webhookDeliveries = readJsonOrDefault(this.files.webhookDeliveries, []);
    this.botLogs = readJsonOrDefault(this.files.botLogs, []);
    this.projects = readJsonOrDefault(this.files.projects, {});

    /** @type {Map<string, Array<object>>} */
    this.messagesCache = new Map();
    /** @type {Map<string, { nextSeq: number, cursor: number, items: Array<object> }>} */
    this.updatesCache = new Map();
    this._saveQueue = Promise.resolve();
    this.ensureSystemBotManager();
  }

  newId(prefix) {
    return `${prefix}_${crypto.randomBytes(8).toString('hex')}`;
  }

  ensureSystemBotManager() {
    const sysId = 'system_botfather';
    if (!this.users.some((u) => u.id === sysId)) {
      this.users.push({
        id: sysId,
        firebaseUid: '',
        name: this.meta.platformConfig.botManagerName || 'Digital Bot Manager',
        username: this.meta.platformConfig.botManagerUsername || 'botfather_dc',
        email: '',
        phone: '',
        bio: 'الحساب الرسمي لإدارة وبناء البوتات داخل Digital Chat — أرسل /newbot أو /help للبدء.',
        role: 'SYSTEM_BOT',
        status: 'ACTIVE',
        isVerified: true,
        isBot: true,
        avatarUrl: '',
        createdAt: Date.now(),
        lastSeenAt: Date.now(),
      });
      this.saveSection('users');
    }
  }

  saveSection(section) {
    const mapping = {
      meta: [this.files.meta, this.meta],
      users: [this.files.users, this.users],
      contacts: [this.files.contacts, this.contacts],
      chats: [this.files.chats, this.chats],
      groups: [this.files.groups, this.groups],
      communities: [this.files.communities, this.communities],
      channels: [this.files.channels, this.channels],
      broadcasts: [this.files.broadcasts, this.broadcasts],
      statuses: [this.files.statuses, this.statuses],
      calls: [this.files.calls, this.calls],
      scheduled: [this.files.scheduled, this.scheduledMessages],
      devices: [this.files.devices, this.devices],
      reports: [this.files.reports, this.reports],
      audit: [this.files.audit, this.auditLogs],
      bots: [this.files.botsIndex, this.bots],
      botTokens: [this.files.botTokens, this.botTokens],
      webhooks: [this.files.webhooks, this.webhooks],
      webhookDeliveries: [this.files.webhookDeliveries, this.webhookDeliveries],
      botLogs: [this.files.botLogs, this.botLogs],
      projects: [this.files.projects, this.projects],
    };
    const entry = mapping[section];
    if (!entry) return;
    atomicWriteJson(entry[0], entry[1]);
  }

  _chatFilePath(chatId) {
    if (!isSafeId(chatId)) throw Object.assign(new Error('Invalid chat id'), { statusCode: 400 });
    const safeName = `${encodeURIComponent(chatId)}.json`;
    return resolveSafePath(this.dirs.messages, safeName);
  }

  getMessages(chatId) {
    if (this.messagesCache.has(chatId)) return this.messagesCache.get(chatId);
    const list = readJsonOrDefault(this._chatFilePath(chatId), []);
    this.messagesCache.set(chatId, list);
    return list;
  }

  saveMessages(chatId, list) {
    this.messagesCache.set(chatId, list);
    atomicWriteJson(this._chatFilePath(chatId), list);
  }

  appendMessage(chatId, msg) {
    const list = this.getMessages(chatId);
    list.push(msg);
    this.saveMessages(chatId, list);
    return msg;
  }

  _botUpdatesPath(botId) {
    if (!isSafeId(botId)) throw Object.assign(new Error('Invalid bot id'), { statusCode: 400 });
    return resolveSafePath(this.dirs.updates, `${encodeURIComponent(botId)}.json`);
  }

  getBotUpdateQueue(botId) {
    if (this.updatesCache.has(botId)) return this.updatesCache.get(botId);
    const data = readJsonOrDefault(this._botUpdatesPath(botId), { nextSeq: 1, cursor: 0, items: [] });
    this.updatesCache.set(botId, data);
    return data;
  }

  saveBotUpdateQueue(botId, queue) {
    if (queue.items.length > 500) {
      queue.items = queue.items.slice(queue.items.length - 500);
    }
    this.updatesCache.set(botId, queue);
    atomicWriteJson(this._botUpdatesPath(botId), queue);
  }

  addAudit(actorId, action, target = '', details = {}) {
    this.auditLogs.unshift({
      id: this.newId('aud'),
      actorId,
      action,
      target,
      details,
      timestamp: Date.now(),
    });
    if (this.auditLogs.length > 1000) this.auditLogs.length = 1000;
    this.saveSection('audit');
  }

  addBotLog(botId, level, message, meta = {}) {
    this.botLogs.unshift({
      id: this.newId('log'),
      botId,
      level,
      message: String(message || '').slice(0, 400),
      meta,
      timestamp: Date.now(),
    });
    if (this.botLogs.length > 1500) this.botLogs.length = 1500;
    this.saveSection('botLogs');
  }

  pruneExpiredStatuses() {
    const now = Date.now();
    const before = this.statuses.length;
    this.statuses = this.statuses.filter((s) => s.expiresAt > now);
    if (this.statuses.length !== before) this.saveSection('statuses');
  }

  findUserById(id) {
    return this.users.find((u) => u.id === id) || null;
  }

  findUserByEmail(email) {
    const normalized = String(email || '').trim().toLowerCase();
    if (!normalized) return null;
    return this.users.find((u) => u.email === normalized) || null;
  }

  findUserByFirebaseUid(uid) {
    if (!uid) return null;
    return this.users.find((u) => u.firebaseUid === uid) || null;
  }

  findUserByUsername(username) {
    const norm = String(username || '').trim().toLowerCase().replace(/^@/, '');
    if (!norm) return null;
    return this.users.find((u) => (u.username || '').toLowerCase() === norm) || null;
  }

  findBotByUsername(username) {
    const norm = String(username || '').trim().toLowerCase().replace(/^@/, '');
    return Object.values(this.bots).find((b) => (b.username || '').toLowerCase() === norm) || null;
  }

  userCanAccessChat(userId, chatId) {
    const chat = this.chats[chatId];
    if (!chat) return false;
    return Array.isArray(chat.participantIds) && chat.participantIds.includes(userId);
  }

  getDirectChatId(userA, userB) {
    const pair = [userA, userB].sort();
    return `dm_${pair[0]}__${pair[1]}`.slice(0, 120);
  }

  ensureDirectChat(userA, userB, nameOverride = '') {
    const chatId = this.getDirectChatId(userA.id, userB.id);
    if (!this.chats[chatId]) {
      this.chats[chatId] = {
        chatId,
        type: userB.isBot || userA.isBot ? 'BOT' : 'DIRECT',
        name: nameOverride || userB.name,
        participantIds: [userA.id, userB.id],
        isGroup: false,
        lastMessage: '',
        lastTime: Date.now(),
        disappearingSeconds: 0,
        pinnedMessageIds: [],
        createdAt: Date.now(),
      };
      this.saveSection('chats');
    }
    return this.chats[chatId];
  }

  createBackup() {
    const stamp = new Date().toISOString().replace(/[:.]/g, '-');
    const backupId = `bkp_${stamp}`;
    const snapshot = {
      backupId,
      schemaVersion: SCHEMA_VERSION,
      createdAt: Date.now(),
      meta: this.meta,
      users: this.users,
      chats: this.chats,
      groups: this.groups,
      communities: this.communities,
      channels: this.channels,
      bots: this.bots,
      projects: this.projects,
      reports: this.reports,
      auditLogs: this.auditLogs.slice(0, 200),
      messageCount: Object.keys(this.chats).reduce((sum, cid) => sum + this.getMessages(cid).length, 0),
    };
    const filePath = resolveSafePath(this.dirs.backups, `${backupId}.json`);
    atomicWriteJson(filePath, snapshot);
    return {
      backupId,
      createdAt: snapshot.createdAt,
      sizeBytes: fs.statSync(filePath).size,
      users: this.users.length,
      chats: Object.keys(this.chats).length,
      bots: Object.keys(this.bots).length,
      messages: snapshot.messageCount,
    };
  }

  listBackups() {
    return fs.readdirSync(this.dirs.backups)
      .filter((f) => f.endsWith('.json'))
      .map((f) => {
        const full = resolveSafePath(this.dirs.backups, f);
        const stat = fs.statSync(full);
        return {
          backupId: f.replace(/\.json$/, ''),
          sizeBytes: stat.size,
          createdAt: stat.mtimeMs,
        };
      })
      .sort((a, b) => b.createdAt - a.createdAt);
  }

  getStorageStats() {
    const dirBytes = (dir) => {
      if (!fs.existsSync(dir)) return 0;
      let total = 0;
      for (const entry of fs.readdirSync(dir, { withFileTypes: true })) {
        const full = path.join(dir, entry.name);
        if (entry.isDirectory()) total += dirBytes(full);
        else total += fs.statSync(full).size;
      }
      return total;
    };
    return {
      schemaVersion: SCHEMA_VERSION,
      dataBytes: dirBytes(this.dataDir),
      totalUsers: this.users.filter((u) => !u.isBot).length,
      totalChats: Object.keys(this.chats).length,
      totalGroups: Object.keys(this.groups).length,
      totalCommunities: Object.keys(this.communities).length,
      totalChannels: Object.keys(this.channels).length,
      totalBots: Object.keys(this.bots).length,
      totalReports: this.reports.length,
      totalStatuses: this.statuses.length,
      backupsCount: this.listBackups().length,
    };
  }
}
