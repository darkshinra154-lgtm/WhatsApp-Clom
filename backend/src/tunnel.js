/**
 * Optional ngrok free-domain tunnel helper (ESM).
 * Dynamically imports `@ngrok/ngrok` only when `NGROK_AUTHTOKEN` is configured,
 * so unit tests and direct cloud deployments run without requiring a tunnel.
 */

let activeListener = null;
let activePublicUrl = null;

export function getTunnelState() {
  return {
    enabled: Boolean(activePublicUrl),
    publicUrl: activePublicUrl,
  };
}

export async function startTunnel(port, { authtoken, domain } = {}) {
  const token = (authtoken || '').trim();
  if (!token || token === 'your_ngrok_authtoken_here') {
    console.log('[digital-chat] ngrok skipped (set NGROK_AUTHTOKEN in backend/.env to expose publicly).');
    return null;
  }

  let ngrok;
  try {
    const mod = await import('@ngrok/ngrok');
    ngrok = mod.default || mod;
  } catch (err) {
    console.warn('[digital-chat] @ngrok/ngrok package not installed. Run `npm install` inside /backend.');
    return null;
  }

  const options = {
    addr: port,
    authtoken: token,
  };
  if (domain) {
    options.domain = domain;
  }

  try {
    activeListener = await ngrok.forward(options);
    activePublicUrl = activeListener.url();
    console.log(`[digital-chat] ngrok tunnel active: ${activePublicUrl}`);
    return activePublicUrl;
  } catch (err) {
    console.error('[digital-chat] Failed to start ngrok tunnel:', err?.message || err);
    activeListener = null;
    activePublicUrl = null;
    return null;
  }
}

export async function stopTunnel() {
  if (!activeListener) {
    activePublicUrl = null;
    return;
  }
  const listener = activeListener;
  activeListener = null;
  activePublicUrl = null;
  try {
    await listener.close();
  } catch {
    // Ignore errors during graceful shutdown
  }
}
