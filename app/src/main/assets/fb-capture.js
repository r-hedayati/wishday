// Injected at document start into facebook.com pages inside the app's Facebook Sync screen.
// Forwards, unchanged, any data the page itself loads that contains birthdates, then on the
// Birthdays page scrolls slowly so the page loads every month. It makes no requests of its own.
// Parsing happens in Kotlin (ParseCapture.kt), so this script stays dumb and stable.
(() => {
  if (window.top !== window || window.__birthdayCapture) return;
  window.__birthdayCapture = true;

  const send = (msg) => {
    try { if (window.BirthdayBridge) window.BirthdayBridge.postMessage(JSON.stringify(msg)); } catch (e) {}
  };
  const forward = (text) => {
    if (typeof text === 'string' && text.includes('birthdate')) send({ type: 'data', text });
  };

  const nativeFetch = window.fetch;
  window.fetch = async function (...args) {
    const res = await nativeFetch.apply(this, args);
    try {
      const url = String((args[0] && args[0].url) || args[0]);
      if (url.includes('/api/graphql')) res.clone().text().then(forward).catch(() => {});
    } catch (e) {}
    return res;
  };

  const open = XMLHttpRequest.prototype.open;
  XMLHttpRequest.prototype.open = function (method, url, ...rest) {
    this.__birthdayUrl = String(url);
    return open.call(this, method, url, ...rest);
  };
  const xhrSend = XMLHttpRequest.prototype.send;
  XMLHttpRequest.prototype.send = function (...args) {
    if ((this.__birthdayUrl || '').includes('/api/graphql')) {
      this.addEventListener('load', () => {
        try { if (this.responseType === '' || this.responseType === 'text') forward(this.responseText); } catch (e) {}
      });
    }
    return xhrSend.apply(this, args);
  };

  const onBirthdaysPage = () => location.pathname.startsWith('/events/birthdays');
  const forwardEmbedded = () =>
    document.querySelectorAll('script[type="application/json"]').forEach((s) => forward(s.textContent));
  const sleep = (ms) => new Promise((r) => setTimeout(r, ms));

  let started = false;
  const read = async () => {
    if (started || !onBirthdaysPage()) return;
    started = true;
    send({ type: 'status', text: 'reading' });
    await sleep(2000);
    forwardEmbedded();
    let lastHeight = 0, stable = 0;
    for (let round = 1; round <= 60 && stable < 3; round++) {
      window.scrollTo(0, document.body.scrollHeight);
      await sleep(3000); // slow on purpose: looks like a person scrolling
      const h = document.body.scrollHeight;
      stable = h === lastHeight ? stable + 1 : 0;
      lastHeight = h;
      send({ type: 'progress', round });
    }
    forwardEmbedded();
    send({ type: 'done' });
  };
  // Covers both a direct load of the Birthdays page and arriving there after logging in.
  setInterval(read, 2000);
})();
