# منصة بوتات Digital Chat (SDK + CLI + API)

دليل سريع لتطوير بوتات **Digital Chat** بلغة JavaScript على Termux أو أي بيئة Node.js 20+.

## 1. إنشاء بوت داخل التطبيق
افتح **Digital Bot Manager (`@botfather_dc`)** داخل `userapp` وأرسل `/newbot` أو استخدم شاشة **إدارة البوتات**.

## 2. التشغيل المحلي بـ Long Polling (Termux)
```bash
node packages/bot-cli/bin/dc-bot.js init my-bot
cd my-bot
# ضع التوكن في متغير البيئة (لا تضعه في الكود أو Git)
export DIGITALCHAT_BOT_TOKEN="dcb_..."
export DIGITALCHAT_SERVER_URL="https://YOUR_NGROK_DOMAIN.ngrok-free.dev"
npm start
```

## 3. نقاط API الأساسية
- `GET /api/v1/bot/me`
- `GET /api/v1/bot/updates?offset=0&timeout=20`
- `POST /api/v1/bot/updates/ack`
- `POST /api/v1/bot/messages` (يدعم `inline_keyboard`, `reply_keyboard`, `Idempotency-Key`)
- `POST /api/v1/bot/messages/:id/edit`
- `DELETE /api/v1/bot/messages/:id?chat_id=...`
- `POST /api/v1/bot/actions`
- `PUT /api/v1/bot/commands`
- `PUT / GET / DELETE /api/v1/bot/webhook` (موقّع بـ HMAC-SHA256 + Timestamp)
