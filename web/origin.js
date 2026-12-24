// Explicit and fail-closed. Never infer trust from URL parameters, paths, or suffixes.
// Set only after verifying ownership and exclusive use by this app.
(() => {
  const dedicatedOrigin = '';
  const allow = (url) => {
    let u;
    try { u = new URL(url); } catch { return false; }
    if (u.hostname === 'majkey25.github.io' || u.username || u.password) return false;
    const local = ['localhost', '127.0.0.1', '[::1]'].includes(u.hostname);
    if (local) return u.protocol === 'https:' || u.protocol === 'http:';
    return !!dedicatedOrigin && u.protocol === 'https:' && u.origin === dedicatedOrigin;
  };
  Object.defineProperty(globalThis, 'seliaCyclesAllowsOrigin', {value: allow});
})();
