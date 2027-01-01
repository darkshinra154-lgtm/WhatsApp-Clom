import { ApiError, NetworkError, RateLimitError, TokenError, ValidationError } from './errors.js';

export class ApiClient {
  constructor(token, { baseUrl = 'http://127.0.0.1:8080', timeoutMs = 15000, fetchImpl = fetch } = {}) {
    if (!token || typeof token !== 'string') throw new ValidationError('Bot token is required');
    this.token = token.trim();
    this.baseUrl = String(baseUrl).replace(/\/+$/, '');
    this.timeoutMs = timeoutMs;
    this.fetchImpl = fetchImpl;
  }

  async request(method, path, { body, headers = {}, query, timeoutMs } = {}) {
    const url = new URL(`${this.baseUrl}${path}`);
    if (query) {
      for (const [k, v] of Object.entries(query)) {
        if (v !== undefined && v !== null) url.searchParams.set(k, String(v));
      }
    }
    const controller = new AbortController();
    const timer = setTimeout(() => controller.abort(), timeoutMs || this.timeoutMs);
    let res;
    try {
      res = await this.fetchImpl(url.toString(), {
        method,
        signal: controller.signal,
        headers: {
          Authorization: `Bearer ${this.token}`,
          'User-Agent': 'digitalchat-bot-sdk/1.0.0',
          ...(body ? { 'Content-Type': 'application/json' } : {}),
          ...headers,
        },
        body: body ? JSON.stringify(body) : undefined,
      });
    } catch (err) {
      throw new NetworkError(err?.message || 'Network failure', err);
    } finally {
      clearTimeout(timer);
    }

    const data = await res.json().catch(() => ({}));
    if (!res.ok) {
      if (res.status === 401) throw new TokenError(data.error || 'Unauthorized bot token');
      if (res.status === 429) throw new RateLimitError(data.error || 'Rate limited', data.retry_after || 1);
      throw new ApiError(data.error || `HTTP ${res.status}`, res.status, data.code || 'API_ERROR');
    }
    return data.result ?? data;
  }

  getMe() { return this.request('GET', '/api/v1/bot/me'); }
  getUpdates({ offset = 0, limit = 50, timeout = 20 } = {}) {
    return this.request('GET', '/api/v1/bot/updates', {
      query: { offset, limit, timeout },
      timeoutMs: Math.max(this.timeoutMs, (timeout + 5) * 1000),
    });
  }
  ackUpdates(offset) { return this.request('POST', '/api/v1/bot/updates/ack', { body: { offset } }); }

  sendMessage(chatId, text, options = {}) {
    const inlineKb = options.inlineKeyboard?.toJSON ? options.inlineKeyboard.toJSON() : options.inlineKeyboard;
    const replyKb = options.replyKeyboard?.toJSON ? options.replyKeyboard.toJSON() : options.replyKeyboard;
    return this.request('POST', '/api/v1/bot/messages', {
      headers: options.idempotencyKey ? { 'Idempotency-Key': options.idempotencyKey } : {},
      body: {
        chat_id: chatId,
        text,
        type: options.type || 'TEXT',
        reply_to_message_id: options.replyToMessageId || null,
        inline_keyboard: inlineKb || undefined,
        reply_keyboard: replyKb || undefined,
      },
    });
  }

  editMessage(chatId, messageId, text, options = {}) {
    const inlineKb = options.inlineKeyboard?.toJSON ? options.inlineKeyboard.toJSON() : options.inlineKeyboard;
    return this.request('POST', `/api/v1/bot/messages/${encodeURIComponent(messageId)}/edit`, {
      body: { chat_id: chatId, text, inline_keyboard: inlineKb || undefined },
    });
  }

  deleteMessage(chatId, messageId) {
    return this.request('DELETE', `/api/v1/bot/messages/${encodeURIComponent(messageId)}`, {
      query: { chat_id: chatId },
    });
  }

  sendChatAction(chatId, action = 'typing') {
    return this.request('POST', '/api/v1/bot/actions', { body: { chat_id: chatId, action } });
  }

  answerCallback(userId, callbackId, text = '', showAlert = false) {
    return this.request('POST', '/api/v1/bot/callbacks/answer', {
      body: { user_id: userId, callback_id: callbackId, text, show_alert: showAlert },
    });
  }

  setCommands(commands) { return this.request('PUT', '/api/v1/bot/commands', { body: { commands } }); }
  setWebhook(url, options = {}) { return this.request('PUT', '/api/v1/bot/webhook', { body: { url, ...options } }); }
  getWebhookInfo() { return this.request('GET', '/api/v1/bot/webhook'); }
  deleteWebhook() { return this.request('DELETE', '/api/v1/bot/webhook'); }
}
