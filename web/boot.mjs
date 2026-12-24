// A denied origin must not mount controls, touch storage, or register a worker.
if (self.isSecureContext && window.top === window.self &&
    globalThis.seliaCyclesAllowsOrigin?.(location.href)) {
  const template = document.getElementById('calendar-template');
  const app = template.content.cloneNode(true);
  document.getElementById('origin-notice').remove();
  template.replaceWith(app);
  const manifest = document.createElement('link');
  manifest.rel = 'manifest'; manifest.href = './manifest.webmanifest';
  document.head.append(manifest);
  await import('./app.js');
}
