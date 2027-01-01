import path from 'node:path';

let activeListener = null;

/**
 * Starts an optional ngrok tunnel using environment variables only.
 * Gracefully degrades to local mode when disabled or credentials are missing.
 */
export async function startTunnel(port, options = {}) {
  const authtoken = (options.authtoken || process.env.NGROK_AUTHTOKEN || '').trim();
  const domain = (options.domain || process.env.NGROK_DOMAIN || '')
    .trim()
    .replace(/^https?:\/\//i, '')
    .replace(/\/+$/, '');

  if (!authtoken || authtoken === 'your_ngrok_authtoken_here') {
    console.warn('[digital-chat] ngrok skipped: NGROK_AUTHTOKEN not configured in .env');
    return null;
  }

  try {
    const ngrok = await import('@ngrok/ngrok');
    const connectOpts = { addr: port, authtoken };
    if (domain) connectOpts.domain = domain;
    activeListener = await ngrok.default.forward(connectOpts);
    const url = activeListener.url();
    console.log(`[digital-chat] ngrok public domain active: ${url}`);
    return url;
  } catch (err) {
    console.warn(`[digital-chat] ngrok tunnel unavailable (${err?.message || err}); running locally on port ${port}`);
    return null;
  }
}

export async function stopTunnel() {
  if (!activeListener) return;
  try {
    await activeListener.close();
  } catch {
    // ignore cleanup errors
  } finally {
    activeListener = null;
  }
}

export function getPublicTunnelUrl() {
  try {
    return activeListener ? activeListener.url() : null;
  } catch {
    return null;
  }
}

export function describeTunnelStatus(config) {
  return {
    enabled: Boolean(config.ngrokEnabled),
    active: Boolean(activeListener),
    publicUrl: getPublicTunnelUrl() || (config.ngrokDomain ? `https://${config.ngrokDomain}` : null),
    configuredDomain: config.ngrokDomain || null,
    dataDirName: path.basename(config.dataDir),
  };
}
