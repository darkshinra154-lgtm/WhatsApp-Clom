# Digital Chat Server (`server/`)

خادم Node.js خالص (ESM) متوافق بالكامل مع **Termux** دون الحاجة إلى Docker أو قواعد بيانات خارجية، يربط بين:
- **`userapp/`** (تطبيق المستخدم)
- **`ownerapp/`** (تطبيق المالك والتحكم الحي)
- **`@digitalchat/bot-sdk`** ومطوري البوتات (Long Polling + HMAC Webhooks)

## المزايا
- تخزين **JSON مقسّم وذري** (`tmp` + `rename`) مع ملف مستقل لكل محادثة ونسخ احتياطية فورية.
- التحقق الأصلي من **Firebase Auth ID Tokens (RS256)** دون الحاجة لـ `firebase-admin`.
- صلاحيات مالك منفصلة (`/api/v1/owner/*`) + بث حي لحظي (`SSE`) + سجل تدقيق `Audit Log`.
- منصة بوتات متكاملة (`/api/v1/bots/*`, `/api/v1/bot/*`) مع `Digital Bot Manager` (`@botfather_dc`) وتوكنات مخزّنة كبصمة Hash وLong Polling وHMAC Webhooks وحماية SSRF.
- دعم اختياري لنطاق **ngrok** المجاني عبر متغيرات البيئة في `.env`.

## التشغيل السريع (Termux / Linux / macOS)
```bash
cd server
cp .env.example .env
npm install
npm start
```

## الاختبارات وفحص الصياغة
```bash
npm run check
npm test
```
