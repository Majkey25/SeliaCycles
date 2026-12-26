if (window.top === window && isSecureContext) {
  document.querySelector('main').replaceWith(document.querySelector('template').content.cloneNode(true));
}
