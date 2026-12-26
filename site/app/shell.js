if (window.top === window && isSecureContext) {
  const content = document.querySelector('template').content.cloneNode(true);
  const frame = content.querySelector('iframe');
  // An opaque window cannot be addressed by hostname. This constant contains no user data.
  frame.addEventListener('load', () => frame.contentWindow.postMessage('selia:open', '*'));
  document.querySelector('main').replaceWith(content);
}
