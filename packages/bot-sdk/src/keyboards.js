import { ValidationError } from './errors.js';

export class InlineKeyboard {
  constructor(rows = []) {
    this.rows = rows;
    this._currentRow = [];
  }

  _flush() {
    if (this._currentRow.length > 0) {
      this.rows.push(this._currentRow);
      this._currentRow = [];
    }
  }

  row() {
    this._flush();
    return this;
  }

  callback(text, callbackData) {
    if (!text) throw new ValidationError('Inline button text is required');
    this._currentRow.push({ text: String(text), type: 'callback', callbackData: String(callbackData ?? text) });
    return this;
  }

  url(text, url) {
    if (!/^https?:\/\//i.test(String(url || ''))) throw new ValidationError('URL button must use http/https');
    this._currentRow.push({ text: String(text), type: 'url', url: String(url) });
    return this;
  }

  webApp(text, url) {
    if (!/^https:\/\//i.test(String(url || ''))) throw new ValidationError('Mini App URL must use https');
    this._currentRow.push({ text: String(text), type: 'web_app', url: String(url) });
    return this;
  }

  copyText(text, copyText) {
    this._currentRow.push({ text: String(text), type: 'copy_text', copyText: String(copyText) });
    return this;
  }

  switchInline(text, query = '') {
    this._currentRow.push({ text: String(text), type: 'switch_inline', query: String(query) });
    return this;
  }

  disabled(text) {
    this._currentRow.push({ text: String(text), type: 'disabled' });
    return this;
  }

  toJSON() {
    const out = this.rows.map((r) => [...r]);
    if (this._currentRow.length > 0) out.push([...this._currentRow]);
    return out;
  }
}

export class Keyboard {
  constructor(rows = []) {
    this.rows = rows;
    this._currentRow = [];
    this._resize = true;
    this._oneTime = false;
    this._placeholder = '';
  }

  row() {
    if (this._currentRow.length > 0) {
      this.rows.push(this._currentRow);
      this._currentRow = [];
    }
    return this;
  }

  button(text) {
    if (!text) throw new ValidationError('Keyboard button text is required');
    this._currentRow.push({ text: String(text) });
    return this;
  }

  resized(val = true) {
    this._resize = Boolean(val);
    return this;
  }

  oneTime(val = true) {
    this._oneTime = Boolean(val);
    return this;
  }

  placeholder(text) {
    this._placeholder = String(text || '');
    return this;
  }

  toJSON() {
    const out = this.rows.map((r) => [...r]);
    if (this._currentRow.length > 0) out.push([...this._currentRow]);
    return { rows: out, resize: this._resize, oneTime: this._oneTime, placeholder: this._placeholder };
  }
}

export const ForceReply = (placeholder = '') => ({ forceReply: true, placeholder: String(placeholder || '') });
export const RemoveKeyboard = () => ({ remove: true });
