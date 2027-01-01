import { Bot } from '../../packages/bot-sdk/src/index.js';

const BANNED_WORDS = ['spam', 'scam'];
const bot = new Bot(process.env.DIGITALCHAT_BOT_TOKEN, {
  baseUrl: process.env.DIGITALCHAT_SERVER_URL || 'http://127.0.0.1:8080',
});

bot.command('rules', async (ctx) => {
  await ctx.reply('قوانين المجموعة:\n1. الاحترام المتبادل.\n2. يُمنع الإزعاج أو الروابط المضللة.');
});

bot.on('message:text', async (ctx) => {
  const text = String(ctx.message?.text || '').toLowerCase();
  if (BANNED_WORDS.some((w) => text.includes(w))) {
    await ctx.deleteMessage(ctx.message.id).catch(() => {});
    await ctx.reply('⚠️ تم حذف رسالة مخالفة لقوانين المجموعة.');
  }
});

await bot.start();
