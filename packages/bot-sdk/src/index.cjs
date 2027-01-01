'use strict';

// CommonJS bridge delegating cleanly to ESM exports on Node 20+
async function loadSdk() {
  return import('./index.js');
}

module.exports = { loadSdk };
