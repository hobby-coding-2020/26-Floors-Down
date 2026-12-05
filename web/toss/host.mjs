// 26 Floors Down. GPLv3 or later.
import { Device, Environment, Review, SafeArea, Screen, Storage, User, graniteEvent, loadFullScreenAd, showFullScreenAd } from '@apps-in-toss/web-framework';
import { sha256 } from '@noble/hashes/sha2.js';
import { bytesToHex } from '@noble/hashes/utils.js';
import { rewardedAds } from './ads.mjs';
import { nativeBackup, rememberUser } from './backup.mjs';
import { downloadGame } from './download.mjs';
import { gameResources } from './resources.mjs';
import { storeReview } from './review.mjs';
import { launchOrdinaryGame } from './session.mjs';
import { openGameFiles } from './storage.mjs';

function nativeEnvironment() {
  try { return ['sandbox', 'toss'].includes(Environment.environment); }
  catch { return false; }
}
// iOS mutes Web Audio sound effects with the ringer switch unless the page requests playback.
try { if (navigator.audioSession) navigator.audioSession.type = 'playback'; }
catch { /* Older WebKit has no audio session control. */ }
async function boot() {
  const { failed, ready, filesLoaded } = window.gameLoading;
  if (!window.gameSession.current()) return;
  const practice = sessionStorage.getItem('26fd-route') === 'TUTORIAL';
  const nativeControls = nativeEnvironment();
  const backup = nativeControls && !practice ? nativeBackup({
    storage: Storage, prefs: localStorage, current: () => window.gameSession.current(),
    digest: bytes => bytesToHex(sha256(bytes)).slice(0, 32),
  }) : null;
  if (nativeControls && !practice) rememberUser(User, Storage).catch(() => {});
  const [game, files] = await Promise.all([
    downloadGame(window.gameLoading.pack, __PACK_SIZE__, __ASSET_COUNT__, filesLoaded),
    practice ? null : openGameFiles(window.gameSession, failed, backup),
  ]);
  delete window.gameLoading.pack;
  if (disposed || !window.gameSession.current()) return;
  const resources = gameResources(game, __STATIC_BASE__, __MUSIC_BASE__);
  const warm = () => resources.warm(document.documentElement.lang).catch(() => {});
  if (practice) warm();
  // Preferences come back before the game reads them; game files came back with the store.
  if (backup) {
    if (!backup.hasPrefs()) {
      await backup.ready();
      // Another window may have taken the game during the wait.
      if (disposed || !window.gameSession.current()) return;
    }
    backup.restorePrefs();
    document.addEventListener('visibilitychange', () => backup.setBackground(document.hidden));
  }
  const ios = nativeControls && Device.os === 'ios';
  window.tossGame = {
    ...resources, assets: game.assets, files, failed, backup,
    ready() { ready(); warm(); },
    insets: {}, nativeControls, ios, iPhone: ios && /iPhone/i.test(navigator.userAgent),
    ads: practice ? null : rewardedAds(loadFullScreenAd, showFullScreenAd, __AD_GROUPS__),
    requestReview: nativeControls && !practice ? storeReview(Review) : null,
    sha256: text => bytesToHex(sha256(new TextEncoder().encode(text))),
    // The game takes the system back requests it has not handled yet once per frame.
    backPresses: 0,
    close() { Screen.close().catch(() => {}); },
    openURL(url) { Device.openURL(url).catch(() => {}); },
  };
  if (nativeControls) {
    // Without a subscriber Toss closes the game on Android back without asking.
    try {
      const unsubscribe = graniteEvent.addEventListener('backEvent', {
        onEvent() { window.tossGame.backPresses++; }, onError() {},
      });
      window.addEventListener('pagehide', unsubscribe, {once: true});
    } catch { /* The game keeps Toss's default back behavior. */ }
  }
  try {
    window.tossGame.insets = SafeArea.get() || {};
    const unsubscribe = SafeArea.subscribe({onEvent: insets => { window.tossGame.insets = insets; }});
    window.addEventListener('pagehide', unsubscribe, {once: true});
  } catch { /* Ordinary browser preview has no native bridge. */ }
  main(game.version);
}
// gdx-teavm disposes its listener on pagehide. Some WebViews deliver one more
// visibility event after disposal, or restore the disposed page from cache.
let disposed = false;
window.addEventListener('pagehide', () => { disposed = true; });
document.addEventListener('visibilitychange', event => {
  if (disposed) event.stopImmediatePropagation();
}, true);
window.addEventListener('pageshow', event => {
  if (event.persisted && window.gameSession?.current()) location.reload();
});
async function launch() {
  if (!window.gameSession?.current()) return;
  window.gameLoading.filesLoaded(1); // This host script.
  if (sessionStorage.getItem('26fd-route') === 'TUTORIAL') return boot();
  return launchOrdinaryGame(boot, window.gameLoading.waitingForGame);
}
const closedMessage = document.getElementById('closed');
if (closedMessage) {
  const language = localStorage.getItem('pref:26-floors-down:settings.xml:languages') || navigator.language;
  const korean = /^ko(?:-|$)/i.test(language);
  document.documentElement.lang = korean ? 'ko' : 'en';
  closedMessage.textContent = korean ? '새 화면에서 게임을 열었습니다.' : 'The game opened in a new window.';
  // Close the obsolete native view when it comes to the front. A background
  // view must never send a close action to the screen the player just opened.
  if (nativeEnvironment()) {
    let closing = false;
    const close = async () => {
      if (closing || document.hidden || !document.hasFocus()) return;
      closing = true;
      try { await Screen.close(); }
      catch { closing = false; }
    };
    window.addEventListener('focus', close);
    document.addEventListener('visibilitychange', close);
    close();
  }
} else {
  launch().catch(window.gameLoading.failed);
}
