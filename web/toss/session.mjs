// 26 Floors Down. GPLv3 or later.
const activeWindow = '26fd-active-window';

export function startGameWindow() {
  const id = crypto.getRandomValues(new Uint32Array(4)).join('-');
  let retired = false;
  function retire() {
    if (retired) return;
    retired = true;
    location.replace('./closed.html');
  }
  function current() {
    if (!retired && localStorage.getItem(activeWindow) !== id) retire();
    return !retired;
  }
  // A suspended WebView may receive the storage event only after it resumes.
  function check(event) { if (!current()) event.stopImmediatePropagation(); }
  window.addEventListener('storage', event => { if (event.key === activeWindow) current(); });
  window.addEventListener('pageshow', check, true);
  window.addEventListener('focus', check, true);
  document.addEventListener('visibilitychange', check, true);
  localStorage.setItem(activeWindow, id);
  return {id, current, retire};
}

// Older bundles write without checking ownership and take this lock exclusively.
// Updated bundles share it, so they can open while another WebView is frozen.
export async function launchOrdinaryGame(boot, waitingForGame) {
  if (!navigator.locks) return boot();
  const lifetime = new AbortController();
  const closed = new Promise(resolve => window.addEventListener('pagehide', () => {
    lifetime.abort();
    resolve();
  }, {once: true}));
  const timer = setTimeout(() => waitingForGame(true), 500);
  try {
    await navigator.locks.request('26-floors-down-game', {mode: 'shared', signal: lifetime.signal}, async () => {
      clearTimeout(timer);
      if (!window.gameSession.current() || lifetime.signal.aborted) return;
      waitingForGame(false);
      await boot();
      await closed;
    });
  } catch (error) {
    if (!lifetime.signal.aborted) throw error;
  } finally {
    clearTimeout(timer);
  }
}
