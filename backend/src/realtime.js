/**
 * Lightweight Server-Sent Events (SSE) real-time hub for instant chat messages,
 * read receipts, typing indicators, presence, and WebRTC call signaling.
 */
export class RealtimeHub {
  constructor() {
    /** @type {Map<string, Set<import('node:http').ServerResponse>>} */
    this.clients = new Map();
  }

  addClient(userId, res) {
    res.writeHead(200, {
      'Content-Type': 'text/event-stream; charset=utf-8',
      'Cache-Control': 'no-cache, no-transform',
      Connection: 'keep-alive',
      'X-Accel-Buffering': 'no',
    });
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
        }
      }
    };

    res.on('close', cleanup);
    this.broadcast('presence:update', { userId, online: true, lastSeen: Date.now() });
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
