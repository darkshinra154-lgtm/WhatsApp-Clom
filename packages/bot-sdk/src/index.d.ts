export interface BotOptions {
  baseUrl?: string;
  timeoutMs?: number;
  storage?: StorageAdapter;
}

export interface StorageAdapter {
  get(key: string): Promise<Record<string, unknown> | null>;
  set(key: string, value: Record<string, unknown>): Promise<void>;
  delete(key: string): Promise<void>;
}

export declare class InlineKeyboard {
  row(): this;
  callback(text: string, callbackData?: string): this;
  url(text: string, url: string): this;
  webApp(text: string, url: string): this;
  copyText(text: string, copyText: string): this;
  switchInline(text: string, query?: string): this;
  disabled(text: string): this;
  toJSON(): Array<Array<Record<string, unknown>>>;
}

export declare class Keyboard {
  row(): this;
  button(text: string): this;
  resized(val?: boolean): this;
  oneTime(val?: boolean): this;
  placeholder(text: string): this;
  toJSON(): Record<string, unknown>;
}

export declare class Context {
  update: Record<string, unknown>;
  chat: { id: string; type: string; title?: string } | null;
  from: { id: string; name?: string; username?: string } | null;
  message: { id: string; text?: string; type?: string } | null;
  callbackQuery: { callback_data?: string; message_id?: string } | null;
  match: string | RegExpMatchArray | null;
  state: Record<string, unknown>;
  session: Record<string, unknown>;
  reply(text: string, options?: Record<string, unknown>): Promise<unknown>;
  replyWithInlineKeyboard(text: string, keyboard: InlineKeyboard, options?: Record<string, unknown>): Promise<unknown>;
  replyWithKeyboard(text: string, keyboard: Keyboard, options?: Record<string, unknown>): Promise<unknown>;
  editMessage(text: string, options?: Record<string, unknown>): Promise<unknown>;
  deleteMessage(messageId?: string): Promise<unknown>;
  answerCallback(text?: string, options?: { showAlert?: boolean }): Promise<unknown>;
  sendChatAction(action?: string): Promise<unknown>;
}

export declare class Bot {
  constructor(token: string, options?: BotOptions);
  use(middleware: (ctx: Context, next: () => Promise<void>) => Promise<void>): this;
  command(name: string, handler: (ctx: Context) => Promise<void>): this;
  hears(pattern: string | RegExp, handler: (ctx: Context) => Promise<void>): this;
  callbackQuery(pattern: string | RegExp, handler: (ctx: Context) => Promise<void>): this;
  on(eventType: string, handler: (ctx: Context) => Promise<void>): this;
  catch(handler: (err: Error, ctx: Context | null) => void | Promise<void>): this;
  handleUpdate(update: Record<string, unknown>): Promise<void>;
  start(options?: { timeout?: number; limit?: number }): Promise<void>;
  stop(): void;
}
