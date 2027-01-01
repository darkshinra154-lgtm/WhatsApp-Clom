import assert from 'node:assert/strict';
import crypto from 'node:crypto';
import { describe, it } from 'node:test';
import { Bot, InlineKeyboard, Keyboard, verifyWebhookSignature } from '../src/index.js';

describe('@digitalchat/bot-sdk', () => {
  it('builds validated InlineKeyboard and Reply Keyboard payloads', () => {
    const ik = new InlineKeyboard()
      .callback('Start', 'go_start')
      .url('Docs', 'https://example.com')
      .row()
      .copyText('Copy Code', 'ABC-123');
    const json = ik.toJSON();
    assert.equal(json.length, 2);
    assert.equal(json[0][0].type, 'callback');
    assert.equal(json[1][0].copyText, 'ABC-123');

    const rk = new Keyboard().button('Help').button('Catalog').row().button('Settings').resized().oneTime();
    assert.equal(rk.toJSON().rows.length, 2);
    assert.equal(rk.toJSON().oneTime, true);
  });

  it('runs middleware, commands, hears, callbackQuery, sessions, and deduplicates update_id', async () => {
    const replies = [];
    const bot = new Bot('dcb_test_token', {
      fetchImpl: async (_url, opts) => {
        replies.push(JSON.parse(opts.body));
        return { ok: true, status: 201, json: async () => ({ ok: true, result: { id: 'm1' } }) };
      },
    });

    const trail = [];
    bot.use(async (ctx, next) => {
      trail.push('mw_before');
      ctx.session.count = (ctx.session.count || 0) + 1;
      await next();
      trail.push('mw_after');
    });
    bot.command('start', async (ctx) => {
      trail.push('cmd_start');
      await ctx.reply(`Hi #${ctx.session.count}`);
    });
    bot.callbackQuery('btn_ok', async (ctx) => {
      trail.push('cb_ok');
      await ctx.reply('Confirmed!');
    });

    const upd = {
      update_id: 'u_1',
      type: 'command.invoked',
      chat: { id: 'c_1', type: 'private' },
      from: { id: 'usr_1', name: 'Ali' },
      message: { id: 'msg_1', text: '/start' },
      data: { command: 'start', args: '' },
    };
    await bot.handleUpdate(upd);
    await bot.handleUpdate(upd); // duplicate must be ignored
    assert.equal(replies.length, 1);
    assert.equal(replies[0].text, 'Hi #1');
    assert.deepEqual(trail, ['mw_before', 'cmd_start', 'mw_after']);

    await bot.handleUpdate({
      update_id: 'u_2',
      type: 'callback.queried',
      chat: { id: 'c_1', type: 'private' },
      from: { id: 'usr_1', name: 'Ali' },
      data: { callback_data: 'btn_ok' },
    });
    assert.equal(replies.length, 2);
    assert.equal(replies[1].text, 'Confirmed!');
  });

  it('verifies HMAC webhook signatures strictly', () => {
    const secret = 'whsec_test_123';
    const ts = Math.floor(Date.now() / 1000);
    const body = JSON.stringify({ update_id: 'u_9' });
    const sig = crypto.createHmac('sha256', secret).update(`${ts}.${body}`).digest('hex');
    assert.equal(verifyWebhookSignature({ secret, timestamp: ts, signature: sig, rawBody: body }), true);
    assert.equal(verifyWebhookSignature({ secret, timestamp: ts, signature: '0'.repeat(64), rawBody: body }), false);
  });
});
