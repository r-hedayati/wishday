// =============================================================================
// PROTOTYPE: throwaway. Not app code. Delete once the Facebook Sync is built.
//
// Question it answers:
//   Can we get EVERY friend's Birthday from the owner's own logged-in
//   Facebook session, by capturing the data facebook.com/events/birthdays/
//   loads itself? And what exactly does that data look like?
//   (See docs/adr/0001-facebook-data-via-owner-visible-sync.md)
//
// How to run (desktop Chrome/Edge/Firefox, already logged into Facebook):
//   1. Open https://www.facebook.com/events (the Events page, NOT birthdays).
//   2. Open DevTools (F12 / Cmd+Opt+I) → Console.
//      Chrome may ask you to type "allow pasting" first.
//   3. Paste this whole file and press Enter. It prints "[proto] recording".
//   4. In Facebook's left menu, CLICK "Birthdays". Don't type the URL: that
//      reloads the page and switches the recording off.
//   5. It scrolls by itself; don't touch the page. When it finishes it downloads
//      fb-birthdays-YYYY-MM-DD.json. Move that file into this project's data/.
//
// Why this order (v2): in v1 the script was pasted after the birthdays page had
// loaded, so it missed the page's first data fetch (February came back empty).
// Recording before navigating catches every fetch. The Android app gets the
// same effect by injecting its capture before the page starts loading.
//
// RESULTS SO FAR
//   v1 (pasted after a full page load): 439 friends, all from JSON embedded in
//     the page (133 scripts); only 5 graphql responses. 11 months complete,
//     February 0. 339 with year, all with id/link/60x60 photo.
//   v2 (record, then click Birthdays): 0 friends, 0 graphql responses, 0 embedded
//     scripts. Client-side navigation embeds no JSON, and the patched fetch/XHR
//     saw no traffic: Facebook probably keeps its own reference to the network
//     functions from before the patch. So the v2 theory is unproven, and patching
//     after page load is unreliable. In the app, capture must be injected at
//     document start, or read the embedded JSON of a full page load.

// What it does: listens to the page's own /api/graphql/ responses, reads JSON
// embedded in the page, scrolls slowly to the bottom so the page loads every
// month, then downloads what it found. It sends NOTHING anywhere and makes no
// requests of its own. Scrolling is what makes the page fetch more months.
// =============================================================================
(async () => {
  const friends = new Map();          // key → record
  const oddBirthdates = [];           // objects with a birthdate we didn't understand
  const stats = { embeddedScripts: 0, graphqlResponses: 0, scrollRounds: 0 };

  // ---- recognise a friend anywhere in a JSON tree --------------------------
  function parseBirthdate(bd) {
    if (bd && typeof bd === 'object' && bd.day && bd.month) {
      return { day: +bd.day, month: +bd.month, year: bd.year ? +bd.year : null };
    }
    if (typeof bd === 'string') {
      const m = bd.match(/^(\d{1,2})\/(\d{1,2})(?:\/(\d{4}))?$/); // MM/DD[/YYYY]
      if (m) return { month: +m[1], day: +m[2], year: m[3] ? +m[3] : null };
    }
    return null;
  }

  function walk(root) {
    const stack = [root];
    const seen = new WeakSet();
    while (stack.length) {
      const o = stack.pop();
      if (!o || typeof o !== 'object' || seen.has(o)) continue;
      seen.add(o);
      if (!Array.isArray(o) && ('birthdate' in o || 'birthday' in o)) {
        const bd = parseBirthdate(o.birthdate ?? o.birthday);
        if (bd && typeof o.name === 'string') {
          const rec = {
            id: o.id ?? null,
            name: o.name,
            profileUrl: o.profile_url ?? o.url ?? null,
            photoUrl: o.profile_picture?.uri ?? o.profilePicture?.uri ?? null,
            ...bd,
          };
          const key = rec.id ?? rec.profileUrl ?? rec.name;
          friends.set(key, { ...friends.get(key), ...rec });
        } else if (oddBirthdates.length < 5) {
          oddBirthdates.push(JSON.parse(JSON.stringify(o, (k, v) =>
            typeof v === 'object' && v && k && Object.keys(v).length > 20 ? '[big]' : v)));
        }
      }
      for (const k in o) stack.push(o[k]);
    }
  }

  function ingestText(text) {
    // GraphQL responses can be several JSON documents, one per line, sometimes prefixed.
    for (const line of String(text).replace(/^for \(;;\);/, '').split('\n')) {
      const t = line.trim();
      if (!t.startsWith('{') && !t.startsWith('[')) continue;
      try { walk(JSON.parse(t)); } catch { /* partial line, ignore */ }
    }
  }

  // ---- 1. listen to the page's own GraphQL responses (before navigating) ----
  const isGraphql = (url) => String(url).includes('/api/graphql');
  const origOpen = XMLHttpRequest.prototype.open;
  XMLHttpRequest.prototype.open = function (method, url, ...rest) {
    if (isGraphql(url)) {
      this.addEventListener('load', () => {
        if (this.responseType === '' || this.responseType === 'text') {
          stats.graphqlResponses++;
          ingestText(this.responseText);
        }
      });
    }
    return origOpen.call(this, method, url, ...rest);
  };
  const origFetch = window.fetch;
  window.fetch = async (...args) => {
    const res = await origFetch(...args);
    const url = args[0] instanceof Request ? args[0].url : args[0];
    if (isGraphql(url)) {
      res.clone().text().then((t) => { stats.graphqlResponses++; ingestText(t); }).catch(() => {});
    }
    return res;
  };

  // ---- 2. wait for the owner to click through to the birthdays page --------
  const sleep = (ms) => new Promise((r) => setTimeout(r, ms));
  const onBirthdays = () => location.pathname.startsWith('/events/birthdays');
  if (onBirthdays()) {
    console.warn('[proto] already on the birthdays page: the first fetch may be missed. ' +
      'For a full capture, start from facebook.com/events and click "Birthdays".');
  } else {
    console.log('[proto] recording. Now click "Birthdays" in Facebook\'s left menu.');
    while (!onBirthdays()) await sleep(500);
    console.log(`[proto] arrived at birthdays page; ${stats.graphqlResponses} graphql responses so far`);
    await sleep(5000); // let the page's first fetches finish
  }

  // ---- 3. data embedded in the page (only present after a full page load) --
  for (const s of document.querySelectorAll('script[type="application/json"]')) {
    stats.embeddedScripts++;
    ingestText(s.textContent);
  }
  console.log(`[proto] embedded scripts: ${stats.embeddedScripts}, friends so far: ${friends.size}`);

  // ---- 4. scroll slowly until nothing new loads -----------------------------
  let idle = 0, lastCount = -1, lastHeight = -1;
  while (idle < 4 && stats.scrollRounds < 120) {
    stats.scrollRounds++;
    const el = document.scrollingElement || document.documentElement;
    el.scrollTo(0, el.scrollHeight);
    window.scrollTo(0, document.body.scrollHeight);
    await sleep(2500 + Math.random() * 1000);
    const h = el.scrollHeight;
    idle = (friends.size === lastCount && h === lastHeight) ? idle + 1 : 0;
    lastCount = friends.size; lastHeight = h;
    console.log(`[proto] round ${stats.scrollRounds}: ${friends.size} friends, ${stats.graphqlResponses} graphql responses`);
  }

  // restore the page's own functions
  XMLHttpRequest.prototype.open = origOpen;
  window.fetch = origFetch;

  // ---- 5. show and download the result ---------------------------------------
  const list = [...friends.values()].sort((a, b) => a.month - b.month || a.day - b.day);
  const perMonth = Object.fromEntries(
    Array.from({ length: 12 }, (_, i) => [i + 1, list.filter((f) => f.month === i + 1).length]));
  const summary = {
    total: list.length,
    withYear: list.filter((f) => f.year).length,
    withPhoto: list.filter((f) => f.photoUrl).length,
    withProfileUrl: list.filter((f) => f.profileUrl).length,
    ...stats,
  };
  console.log('[proto] summary', summary);
  console.log('[proto] friends per month', perMonth);
  console.table(list.map(({ name, day, month, year }) => ({ name, day, month, year })));
  if (oddBirthdates.length) console.warn('[proto] birthdate shapes not understood:', oddBirthdates);

  const out = {
    prototype: 'PROTOTYPE-fb-birthdays-capture.js',
    capturedAt: new Date().toISOString(),
    source: location.href,
    summary, perMonth, oddBirthdates,
    friends: list,
  };
  const a = document.createElement('a');
  a.href = URL.createObjectURL(new Blob([JSON.stringify(out, null, 2)], { type: 'application/json' }));
  a.download = `fb-birthdays-${new Date().toISOString().slice(0, 10)}.json`;
  document.body.appendChild(a); a.click(); a.remove();
  console.log(`[proto] downloaded ${a.download}`);
})();
