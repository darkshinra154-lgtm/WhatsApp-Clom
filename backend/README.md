# Digital Chat — Node.js Backend

Self-hosted REST, SSE real-time, and WebRTC signaling backend for **Digital Chat (ديجيتال شات)**.

## Quick Start with ngrok Free Domain

1. Install dependencies inside `backend/`:
   ```bash
   cd backend && npm install
   ```
2. Copy `.env.example` to `.env` and paste your private `NGROK_AUTHTOKEN` (and your reserved free domain):
   ```env
   NGROK_ENABLED=true
   NGROK_AUTHTOKEN=your_private_token_here
   NGROK_DOMAIN=composure-hatchet-parasail.ngrok-free.dev
   ```
3. Start the server:
   ```bash
   npm start
   ```
   The server listens on `http://127.0.0.1:8080` and automatically exposes `https://<NGROK_DOMAIN>`.
4. In the Android app, open **Settings → Server Connection**, enter your `https://...ngrok-free.dev` URL, test the connection, and sign in.

## Security Note

- Never commit `backend/.env` or share your `NGROK_AUTHTOKEN` in source code or chat.
- If a token was ever pasted publicly, rotate it immediately in the ngrok dashboard.
- The Android client automatically sends the `ngrok-skip-browser-warning: true` header on REST and SSE requests, and CORS explicitly allows it.

## Running Tests

```bash
npm run check
npm test
```
