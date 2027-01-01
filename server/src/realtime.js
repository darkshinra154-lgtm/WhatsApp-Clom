/**
 * Lightweight Server-Sent Events (SSE) real-time hub for both userapp clients
 * and ownerapp live monitoring streams.
 */
export class RealtimeHub {
  constructor() {
    /** @type {Map<string, Set<import('node:http').ServerResponse>>} */
    this.clients = new Map();
    /** @type {Set<import('node:http').ServerResponse>} */
    this.ownerClients = new Set();
    /** @type {Array<{ id: string, event: string, payload: object, timestamp: number }>} */
    this.recentEvents = [];
  }

  _writeHeaders(res) {
    res.writeHead(200, {
      'Content-Type': 'text/event-stream; charset=utf-8',
      'Cache-Control': 'no-cache, no-transform',
      Connection: 'keep-alive',
      'X-Accel-Buffering': 'no',
    });
  }

  addClient(userId, res) {
    this._writeHeaders(res);
    res.write(`event: connected\ndata: ${JSON.stringify({ userId, onlineUsers: this.onlineUserIds() })}\n\n`);

    if (!this.clients.has(userId)) {
      this.clients.set(userId, new Set());
    }
    this.clients.get(userId).add(res);

    const heartbeat = setInterval(() => {
      try {
        res.write(': ping\n\n');
      } catch {
        clearInterval(heartbeat);
      }
    }, 25_000);

    const cleanup = () => {
      clearInterval(heartbeat);
      const set = this.clients.get(userId);
      if (set) {
        set.delete(res);
        if (set.size === 0) {
          this.clients.delete(userId);
          this.broadcast('presence:update', { userId, online: false, lastSeen: Date.now() });
          this.emitToOwners('presence:update', { userId, online: false, lastSeen: Date.now() });
        }
      }
    };

    res.on('close', cleanup);
    const onlinePayload = { userId, online: true, lastSeen: Date.now() };
    this.broadcast('presence:update', onlinePayload);
    this.emitToOwners('presence:update', onlinePayload);
  }

  addOwnerClient(res, snapshot = {}) {
    this._writeHeaders(res);
    res.write(
      `event: owner:connected\ndata: ${JSON.stringify({
        onlineUsers: this.onlineUserIds(),
        recentEvents: this.recentEvents.slice(0, 40),
        ...snapshot,
      })}\n\n`
    );
    this.ownerClients.add(res);

    const heartbeat = setInterval(() => {
      try {
        res.write(': ping\n\n');
      } catch {
        clearInterval(heartbeat);
      }
    }, 20_000);

    res.on('close', () => {
      clearInterval(heartbeat);
      this.ownerClients.delete(res);
    });
  }

  onlineUserIds() {
    return Array.from(this.clients.keys());
  }

  emitToUser(userId, event, payload) {
    const set = this.clients.get(userId);
    if (!set) return;
    const frame = `event: ${event}\ndata: ${JSON.stringify(payload)}\n\n`;
    for (const res of set) {
      try {
        res.write(frame);
      } catch {
        set.delete(res);
      }
    }
  }

  emitToUsers(userIds, event, payload) {
    const unique = new Set(userIds);
    for (const uid of unique) {
      this.emitToUser(uid, event, payload);
    }
  }

  emitToOwners(event, payload) {
    const entry = {
      id: `evt_${Date.now()}_${Math.random().toString(36).slice(2, 7)}`,
      event,
      payload,
      timestamp: Date.now(),
    };
    this.recentEvents.unshift(entry);
    if (this.recentEvents.length > 200) this.recentEvents.length = 200;

    const frame = `event: live\ndata: ${JSON.stringify(entry)}\n\n`;
    for (const res of this.ownerClients) {
      try {
        res.write(frame);
      } catch {
        this.ownerClients.delete(res);
      }
    }
  }

  broadcast(event, payload) {
    const frame = `event: ${event}\ndata: ${JSON.stringify(payload)}\n\n`;
    for (const set of this.clients.values()) {
      for (const res of set) {
        try {
          res.write(frame);
        } catch {
          set.delete(res);
        }
      }
    }
  }
}
