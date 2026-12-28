# Digital Chat — Node.js Backend (`ديجيتال شات`)

خادم Node.js متكامل جاهز للنشر (Node 20+) بدون اعتماديات خارجية ثقيلة، يوفّر REST API + بث لحظي (SSE) للمراسلة، الإشعارات، حالات الكتابة، إشارات مكالمات WebRTC، المجموعات، القنوات، المجتمعات، أدوات الأعمال، الأجهزة المرتبطة، والبلاغات.

## التشغيل المحلي

```bash
cd backend
cp .env.example .env
# ضع قيمة قوية لـ JWT_SECRET
npm start
```

## الاختبارات الآلية

```bash
cd backend
npm test
```

## النشر عبر Docker / Render / Railway / Cloud Run

```bash
docker build -t digital-chat-backend ./backend
docker run -p 8080:8080 -e JWT_SECRET="<STRONG_RANDOM_SECRET>" digital-chat-backend
```

بعد النشر، أدخل رابط الخادم (مثل `https://your-server.example.com`) داخل تطبيق Android عبر:
**الإعدادات → اتصال الخادم (Server Connection)** ثم اضغط **اختبار الاتصال**.

## ملاحظات مهمة للإنتاج
- اضبط `JWT_SECRET` و`ALLOWED_ORIGINS` بقيم حقيقية في بيئة الإنتاج.
- لمكالمات الصوت/الفيديو عبر شبكات مختلفة أضف خادم TURN في متغيرات `WEBRTC_TURN_*`.
- يدعم هذا الخادم حفظ البيانات ذريًا في `DATA_DIR/db.json`؛ للتوسّع العالي يمكنك استبدال `src/store.js` بقاعدة PostgreSQL أو MongoDB.
