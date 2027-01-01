#!/usr/bin/env node
import fs from 'node:fs';
import path from 'node:path';

const [, , command = 'help', ...args] = process.argv;

function printHelp() {
  console.log(`
dc-bot — Digital Chat Bot Developer CLI

Usage:
  dc-bot init <bot-folder>       Scaffold a new Termux-ready bot project
  dc-bot doctor                  Check Node.js version, env vars & server health
  dc-bot status                  Query /api/v1/bot/me using DIGITALCHAT_BOT_TOKEN
  dc-bot webhook info            Inspect configured webhook
  dc-bot webhook set <httpsUrl>  Register a webhook endpoint
  dc-bot webhook delete          Delete the configured webhook
  dc-bot commands sync [file]    Sync commands JSON to the platform
`);
}

function initProject(dirName = 'my-digital-bot') {
  const target = path.resolve(dirName);
  fs.mkdirSync(path.join(target, 'src'), { recursive: true });
  fs.writeFileSync(
    path.join(target, 'package.json'),
    JSON.stringify({
      name: path.basename(target),
      version: '1.0.0',
      type: 'module',
      scripts: { start: 'node src/index.js' },
      dependencies: { '@digitalchat/bot-sdk': '^1.0.0' },
    }, null, 2) + '\n'
  );
  fs.writeFileSync(
    path.join(target, '.env.example'),
    'DIGITALCHAT_BOT_TOKEN=\nDIGITALCHAT_SERVER_URL=https://composure-hatchet-parasail.ngrok-free.dev\n'
  );
  fs.writeFileSync(path.join(target, '.gitignore'), 'node_modules/\n.env\ndata/\n');
  fs.writeFileSync(
    path.join(target, 'src', 'index.js'),
    `import { Bot, InlineKeyboard } from '@digitalchat/bot-sdk';

const token = process.env.DIGITALCHAT_BOT_TOKEN;
const baseUrl = process.env.DIGITALCHAT_SERVER_URL || 'http://127.0.0.1:8080';
if (!token) throw new Error('Set DIGITALCHAT_BOT_TOKEN in .env');

const bot = new Bot(token, { baseUrl });

bot.command('start', async (ctx) => {
  const kb = new InlineKeyboard().callback('👋 ترحيب', 'greet').callback('ℹ️ مساعدة', 'help');
  await ctx.replyWithInlineKeyboard('أهلاً بك! البوت يعمل بنجاح عبر Digital Chat SDK.', kb);
});

bot.callbackQuery('greet', async (ctx) => {
  await ctx.answerCallback('تم الاستلام');
  await ctx.reply(\`مرحباً \${ctx.from?.name || 'صديقي'}!\`);
});

bot.on('message:text', async (ctx) => {
  await ctx.reply(\`وصلتني رسالتك: \${ctx.message.text}\`);
});

await bot.start();
`
  );
  console.log(`Created Digital Chat bot project at: ${target}`);
}

async function callApi(method, urlPath, body) {
  const baseUrl = (process.env.DIGITALCHAT_SERVER_URL || 'http://127.0.0.1:8080').replace(/\/+$/, '');
  const token = (process.env.DIGITALCHAT_BOT_TOKEN || '').trim();
  const headers = { ...(body ? { 'Content-Type': 'application/json' } : {}) };
  if (token) headers.Authorization = `Bearer ${token}`;
  const res = await fetch(`${baseUrl}${urlPath}`, { method, headers, body: body ? JSON.stringify(body) : undefined });
  const data = await res.json().catch(() => ({}));
  if (!res.ok) throw new Error(data.error || `HTTP ${res.status}`);
  return data;
}

async function runDoctor() {
  const nodeMajor = Number.parseInt(process.versions.node.split('.')[0], 10);
  console.log(`Node.js: v${process.versions.node} (${nodeMajor >= 20 ? 'OK' : 'UPGRADE TO >=20'})`);
  console.log(`Token configured: ${process.env.DIGITALCHAT_BOT_TOKEN ? 'YES (hidden)' : 'NO'}`);
  console.log(`Server URL: ${process.env.DIGITALCHAT_SERVER_URL || 'http://127.0.0.1:8080'}`);
  try {
    const health = await callApi('GET', '/api/v1/health');
    console.log(`Server health: OK (v${health.version}, online=${health.onlineCount})`);
  } catch (err) {
    console.log(`Server health: UNREACHABLE (${err.message})`);
  }
}

(async () => {
  try {
    switch (command) {
      case 'init':
        initProject(args[0]);
        break;
      case 'doctor':
        await runDoctor();
        break;
      case 'status':
        console.log(JSON.stringify(await callApi('GET', '/api/v1/bot/me'), null, 2));
        break;
      case 'webhook':
        if (args[0] === 'set' && args[1]) {
          console.log(JSON.stringify(await callApi('PUT', '/api/v1/bot/webhook', { url: args[1] }), null, 2));
        } else if (args[0] === 'delete') {
          console.log(JSON.stringify(await callApi('DELETE', '/api/v1/bot/webhook'), null, 2));
        } else {
          console.log(JSON.stringify(await callApi('GET', '/api/v1/bot/webhook'), null, 2));
        }
        break;
      case 'commands': {
        const file = args[1] || 'commands.json';
        const commands = JSON.parse(fs.readFileSync(path.resolve(file), 'utf8'));
        console.log(JSON.stringify(await callApi('PUT', '/api/v1/bot/commands', { commands }), null, 2));
        break;
      }
      default:
        printHelp();
    }
  } catch (err) {
    console.error(`[dc-bot] Error: ${err.message}`);
    process.exitCode = 1;
  }
})();
