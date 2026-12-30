import crypto from 'node:crypto';
import fs from 'node:fs';
import path from 'node:path';

function createEmptyDb() {
  return {
    version: 1,
    users: [],
    contacts: {},     // userId -> Contact[]
    chats: {},        // chatId -> Chat
    messages: {},     // chatId -> Message[]
    groups: {},       // groupId -> Group
    broadcasts: {},   // userId -> Broadcast[]
    statuses: [],     // Status[] (24h expiry)
    channels: {},     // channelId -> Channel
    communities: {},  // communityId -> Community
    businessProfiles: {}, // userId -> BusinessProfile
    catalog: {},      // userId -> Product[]
    orders: [],       // Order[]
    quickReplies: {}, // userId -> QuickReply[]
    labels: {},       // userId -> Label[]
    devices: {},      // userId -> LinkedDevice[]
    scheduledMessages: [], // ScheduledMessage[]
    reports: [],      // Report[]
    auditLogs: [],    // AuditLog[]
  };
}

export class JsonStore {
  constructor(dataDir) {
    this.dataDir = path.resolve(dataDir);
    this.dbPath = path.join(this.dataDir, 'db.json');
    fs.mkdirSync(this.dataDir, { recursive: true });
    this.db = this._load();
  }

  _load() {
    try {
      if (!fs.existsSync(this.dbPath)) return createEmptyDb();
      const raw = fs.readFileSync(this.dbPath, 'utf8');
      const parsed = JSON.parse(raw);
      return { ...createEmptyDb(), ...parsed };
    } catch {
      return createEmptyDb();
    }
  }

  save() {
    const tmpPath = `${this.dbPath}.${process.pid}.${crypto.randomBytes(4).toString('hex')}.tmp`;
    fs.writeFileSync(tmpPath, JSON.stringify(this.db, null, 2), 'utf8');
    fs.renameSync(tmpPath, this.dbPath);
  }

  newId(prefix) {
    return `${prefix}_${crypto.randomBytes(8).toString('hex')}`;
  }

  pruneExpiredStatuses() {
    const now = Date.now();
    const before = this.db.statuses.length;
    this.db.statuses = this.db.statuses.filter((s) => s.expiresAt > now);
    if (this.db.statuses.length !== before) {
      this.save();
    }
  }

  addAudit(actorId, action, target = '') {
    this.db.auditLogs.unshift({
      id: this.newId('aud'),
      actorId,
      action,
      target,
      timestamp: Date.now(),
    });
    if (this.db.auditLogs.length > 500) {
      this.db.auditLogs.length = 500;
    }
  }

  findUserByEmail(email) {
    const normalized = String(email || '').trim().toLowerCase();
    return this.db.users.find((u) => u.email === normalized) || null;
  }

  findUserById(id) {
    return this.db.users.find((u) => u.id === id) || null;
  }

  userCanAccessChat(userId, chatId) {
    const chat = this.db.chats[chatId];
    if (!chat) return false;
    return Array.isArray(chat.participantIds) && chat.participantIds.includes(userId);
  }
}
