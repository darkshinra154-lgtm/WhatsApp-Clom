import { Bot, InlineKeyboard } from '../../packages/bot-sdk/src/index.js';

const bot = new Bot(process.env.DIGITALCHAT_BOT_TOKEN, {
  baseUrl: process.env.DIGITALCHAT_SERVER_URL || 'http://127.0.0.1:8080',
});

bot.command('start', async (ctx) => {
  const kb = new InlineKeyboard().callback('ابدأ الآن', 'begin').row().url('التوثيق', 'https://example.com');
  await ctx.replyWithInlineKeyboard('أهلاً بك في بوت الترحيب! ✨', kb);
});

bot.callbackQuery('begin', async (ctx) => {
  await ctx.answerCallback('تم البدء');
  await ctx.reply('تم تفعيل جلستك بنجاح.');
});

await bot.start();
