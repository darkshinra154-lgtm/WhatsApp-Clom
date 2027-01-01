import { ApiClient } from './api.js';
import { Context } from './context.js';
import { MemoryStorageAdapter } from './storage.js';

export class Bot {
  constructor(token, options = {}) {
    this.api = new ApiClient(token, options);
    this.storage = options.storage || new MemoryStorageAdapter();
    this.middlewares = [];
    this.errorHandler = (err) => console.error('[dc-bot] Handler error:', err.message);
    this.me = null;
    this.running = false;
    this._offset = 0;
    this._seen = new Set();
  }

  use(middleware) {
    this.middlewares.push(middleware);
    return this;
  }

  command(name, handler) {
    const normalized = String(name).replace(/^\//, '').toLowerCase();
    return this.use(async (ctx, next) => {
      const cmd = ctx.update.data?.command || (ctx.message?.text?.startsWith('/') ? ctx.message.text.split(/\s+/)[0].slice(1).split('@')[0].toLowerCase() : null);
      if (cmd === normalized) {
        ctx.match = ctx.update.data?.args ?? '';
        await handler(ctx);
        return;
      }
      await next();
    });
  }

  hears(pattern, handler) {
    return this.use(async (ctx, next) => {
      const text = ctx.message?.text;
      if (typeof text === 'string') {
        if (typeof pattern === 'string' && text === pattern) {
          ctx.match = text;
          await handler(ctx);
          return;
        }
        if (pattern instanceof RegExp) {
          const m = text.match(pattern);
          if (m) {
            ctx.match = m;
            await handler(ctx);
            return;
          }
        }
      }
      await next();
    });
  }

  callbackQuery(dataOrPattern, handler) {
    return this.use(async (ctx, next) => {
      const data = ctx.callbackQuery?.callback_data;
      if (typeof data === 'string') {
        if (typeof dataOrPattern === 'string' && data === dataOrPattern) {
          ctx.match = data;
          await handler(ctx);
          return;
        }
        if (dataOrPattern instanceof RegExp) {
          const m = data.match(dataOrPattern);
          if (m) {
            ctx.match = m;
            await handler(ctx);
            return;
          }
        }
      }
      await next();
    });
  }

  on(eventType, handler) {
    return this.use(async (ctx, next) => {
      if (eventType === 'message:text' && ctx.update.type === 'message.created' && typeof ctx.message?.text === 'string') {
        await handler(ctx);
        return;
      }
      if (ctx.update.type === eventType) {
        await handler(ctx);
        return;
      }
      await next();
    });
  }

  catch(handler) {
    this.errorHandler = handler;
    return this;
  }

  async handleUpdate(update) {
    if (!update?.update_id || this._seen.has(update.update_id)) return;
    this._seen.add(update.update_id);
    if (this._seen.size > 1000) {
      const first = this._seen.values().next().value;
      this._seen.delete(first);
    }

    const sessionKey = `${update.chat?.id || 'global'}:${update.from?.id || 'anon'}`;
    const saved = (await this.storage.get(sessionKey)) || {};
    const ctx = new Context(update, this.api, this, saved);

    let index = -1;
    const dispatch = async (i) => {
      if (i <= index) throw new Error('next() called multiple times');
      index = i;
      const fn = this.middlewares[i];
      if (!fn) return;
      await fn(ctx, () => dispatch(i + 1));
    };

    try {
      await dispatch(0);
      await this.storage.set(sessionKey, ctx.session);
    } catch (err) {
      await this.errorHandler(err, ctx);
    }
  }

  async start({ timeout = 20, limit = 50 } = {}) {
    this.me = await this.api.getMe();
    this.running = true;
    let backoffMs = 1000;

    while (this.running) {
      try {
        const updates = await this.api.getUpdates({ offset: this._offset, limit, timeout });
        backoffMs = 1000;
        for (const update of updates) {
          await this.handleUpdate(update);
          if (typeof update.seq === 'number' && update.seq + 1 > this._offset) {
            this._offset = update.seq + 1;
          }
        }
        if (updates.length > 0 && this._offset > 0) {
          await this.api.ackUpdates(this._offset);
        }
      } catch (err) {
        if (!this.running) break;
        await this.errorHandler(err, null);
        await new Promise((r) => setTimeout(r, backoffMs));
        backoffMs = Math.min(backoffMs * 2, 15000);
      }
    }
  }

  stop() {
    this.running = false;
  }
}
