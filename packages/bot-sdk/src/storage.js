import crypto from 'node:crypto';
import fs from 'node:fs';
import path from 'node:path';

export class MemoryStorageAdapter {
  constructor() {
    this.map = new Map();
  }
  async get(key) { return this.map.get(key) ?? null; }
  async set(key, value) { this.map.set(key, value); }
  async delete(key) { this.map.delete(key); }
}

/**
 * Atomic JSON session storage adapter designed for Termux and lightweight deployments.
 */
export class JsonStorageAdapter {
  constructor(filePath = './data/sessions.json') {
    this.filePath = path.resolve(filePath);
    fs.mkdirSync(path.dirname(this.filePath), { recursive: true });
    this._data = this._load();
  }

  _load() {
    try {
      if (!fs.existsSync(this.filePath)) return {};
      return JSON.parse(fs.readFileSync(this.filePath, 'utf8'));
    } catch {
      return {};
    }
  }

  _save() {
    const tmp = `${this.filePath}.${process.pid}.${crypto.randomBytes(3).toString('hex')}.tmp`;
    fs.writeFileSync(tmp, JSON.stringify(this._data, null, 2), 'utf8');
    fs.renameSync(tmp, this.filePath);
  }

  async get(key) { return this._data[key] ?? null; }
  async set(key, value) {
    this._data[key] = value;
    this._save();
  }
  async delete(key) {
    delete this._data[key];
    this._save();
  }
}
