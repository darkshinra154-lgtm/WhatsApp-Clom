import { Bot } from '../../packages/bot-sdk/src/index.js';

const bot = new Bot(process.env.DIGITALCHAT_BOT_TOKEN, {
  baseUrl: process.env.DIGITALCHAT_SERVER_URL || 'http://127.0.0.1:8080',
});

bot.on('message:text', async (ctx) => {
  await ctx.reply(`صدى رسالتك: ${ctx.message.text}`);
});

await bot.start();
