export class Context {
  constructor(update, api, bot, session = {}) {
    this.update = update;
    this.api = api;
    this.bot = bot;
    this.chat = update.chat || null;
    this.from = update.from || null;
    this.message = update.message || null;
    this.callbackQuery = update.type === 'callback.queried' ? update.data : null;
    this.match = null;
    this.state = {};
    this.session = session;
  }

  async reply(text, options = {}) {
    if (!this.chat?.id) throw new Error('No chat ID in current context');
    return this.api.sendMessage(this.chat.id, text, options);
  }

  async replyWithInlineKeyboard(text, inlineKeyboard, options = {}) {
    return this.reply(text, { ...options, inlineKeyboard });
  }

  async replyWithKeyboard(text, replyKeyboard, options = {}) {
    return this.reply(text, { ...options, replyKeyboard });
  }

  async editMessage(text, options = {}) {
    const msgId = options.messageId || this.message?.id || this.callbackQuery?.message_id;
    if (!this.chat?.id || !msgId) throw new Error('Missing chat or message ID');
    return this.api.editMessage(this.chat.id, msgId, text, options);
  }

  async deleteMessage(messageId = null) {
    const msgId = messageId || this.message?.id;
    if (!this.chat?.id || !msgId) throw new Error('Missing chat or message ID');
    return this.api.deleteMessage(this.chat.id, msgId);
  }

  async answerCallback(text = '', options = {}) {
    if (!this.from?.id) return null;
    return this.api.answerCallback(this.from.id, this.callbackQuery?.callback_data || '', text, Boolean(options.showAlert));
  }

  async sendChatAction(action = 'typing') {
    if (!this.chat?.id) return null;
    return this.api.sendChatAction(this.chat.id, action);
  }
}
