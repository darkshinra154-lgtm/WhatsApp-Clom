import { Bot, InlineKeyboard, JsonStorageAdapter } from '../../packages/bot-sdk/src/index.js';

const bot = new Bot(process.env.DIGITALCHAT_BOT_TOKEN, {
  baseUrl: process.env.DIGITALCHAT_SERVER_URL || 'http://127.0.0.1:8080',
  storage: new JsonStorageAdapter('./data/support-sessions.json'),
});

bot.command('start', async (ctx) => {
  const kb = new InlineKeyboard()
    .callback('مشكلة تقنية', 'ticket:tech')
    .callback('استفسار حساب', 'ticket:account')
    .row()
    .callback('تواصل مع مشرف', 'ticket:human');
  await ctx.replyWithInlineKeyboard('مرحباً بك في الدعم الفني! اختر القسم:', kb);
});

bot.callbackQuery(/^ticket:/, async (ctx) => {
  const topic = ctx.callbackQuery.callback_data.split(':')[1];
  ctx.session.ticketTopic = topic;
  await ctx.answerCallback('تم فتح التذكرة');
  await ctx.reply(`تم فتح تذكرة (${topic}). اكتب تفاصيل مشكلتك الآن.`);
});

await bot.start();
