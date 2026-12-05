// 26 Floors Down. GPLv3 or later.
export function rewardedGroups(env, production = false) {
  const supplies = env.TOSS_SUPPLIES_AD_GROUP?.trim(), revive = env.TOSS_REVIVE_AD_GROUP?.trim();
  if (supplies && revive) return { START_SUPPLIES: supplies, REVIVE: revive };
  if (production) {
    const missing = [];
    if (!supplies) missing.push('TOSS_SUPPLIES_AD_GROUP');
    if (!revive) missing.push('TOSS_REVIVE_AD_GROUP');
    throw new Error(missing.join('\n'));
  }
  const shared = env.TOSS_REWARDED_AD_GROUP || supplies || revive || 'ait-ad-test-rewarded-id';
  return { START_SUPPLIES: shared, REVIVE: shared };
}

// Count only time spent in the foreground, including across multiple background visits.
function visibleDelay(ms, action, page, clock) {
  let timer, started;
  function pause() {
    if (timer === undefined) return;
    clock.clearTimeout(timer);
    ms -= clock.performance.now() - started;
    timer = undefined;
  }
  function cancel() {
    pause();
    page.removeEventListener('visibilitychange', visibility);
  }
  function visibility() {
    if (page.hidden) pause();
    else if (timer === undefined) {
      started = clock.performance.now();
      timer = clock.setTimeout(() => { cancel(); action(); }, Math.max(0, ms));
    }
  }
  page.addEventListener('visibilitychange', visibility);
  visibility();
  return cancel;
}

function failureReason(error, fallback, online) {
  if (!online()) return 'NETWORK_UNAVAILABLE';
  // The SDK error type is unknown. Numeric codes and generic network errors are ambiguous.
  const codes = typeof error === 'string' ? [error] : [error?.code, error?.name, error?.message];
  if (codes.includes('NO_FILL') || codes.includes('NO_INVENTORY')) return 'NO_INVENTORY';
  return fallback;
}

// AdMob can take up to its 60-second network timeout to answer a load.
const LOAD_WATCHDOG = 65000;
// Foreground delays between automatic attempts after a failed load; the last repeats.
const RETRY_DELAYS = [3000, 10000, 30000, 60000];
const FAILED = ['ERROR', 'NO_INVENTORY', 'NETWORK_UNAVAILABLE'];
// Consecutive failed loads while online after which a group counts as withheld, as when the
// platform stops serving the mini-app. The judgment outlives the launch until a load succeeds.
const UNAVAILABLE_AFTER = 3;
const UNAVAILABLE_KEY = '26fd-ads-unavailable:';

// One cached ad per SDK group and one native fullscreen presentation across all groups.
// Once the ordinary game first states its needs, every group stays loaded so a new run or a
// quick restart finds its ads ready; `needed` only decides which placements may be shown.
// Loads run one group at a time because some Android Toss versions drop events of
// overlapping loads. A withheld group keeps retrying in the background, but the game opens
// no new offer for it.
export function rewardedAds(load, show, ids, page = document, host = window) {
  const groups = new Map();
  const placements = new Map();
  for (const [placement, adGroupId] of Object.entries(ids)) {
    if (!groups.has(adGroupId)) groups.set(adGroupId, { options: { adGroupId }, state: 'DISABLED', failures: 0,
      streak: remembered(adGroupId) ? UNAVAILABLE_AFTER : 0 });
    placements.set(placement, groups.get(adGroupId));
  }
  let needed = new Set(), showing, loadingGroup = null, warm = false, disposed = false;
  const queue = [];
  const online = () => host.navigator.onLine !== false;
  function remembered(adGroupId) {
    try { return host.localStorage?.getItem(UNAVAILABLE_KEY + adGroupId) === '1'; }
    catch { return false; }
  }
  function remember(group, withheld) {
    const key = UNAVAILABLE_KEY + group.options.adGroupId;
    try {
      if (withheld) host.localStorage?.setItem(key, '1');
      else host.localStorage?.removeItem(key);
    } catch { /* The judgment then lasts only for this launch. */ }
  }
  function supported() {
    try { return !disposed && load.isSupported() && show.isSupported(); }
    catch { return false; }
  }
  // Synchronous SDK callbacks can finish a subscription before it returns its cleanup.
  function subscribe(slot, start) {
    const unsubscribe = start();
    if (slot.done) unsubscribe?.();
    else slot.unsubscribe = unsubscribe;
  }
  function finish(slot) {
    slot.done = true;
    slot.unsubscribe?.();
  }
  function wanted(group) {
    for (const placement of needed) if (placements.get(placement) === group) return true;
    return false;
  }
  function stopRetry(group) {
    group.cancelRetry?.();
    group.cancelRetry = null;
  }
  function stopLoad(group) {
    stopRetry(group);
    const index = queue.indexOf(group);
    if (index >= 0) queue.splice(index, 1);
    const slot = group.loading;
    if (slot) {
      group.loading = null;
      if (loadingGroup === group) loadingGroup = null;
      slot.cancelTimeout();
      finish(slot);
    }
  }
  // Queue a load unless the group holds an ad, is loading or waiting, or is on screen.
  function request(group) {
    if (!warm || group.state === 'READY' || group.loading || queue.includes(group)
        || showing?.group === group || !supported()) return;
    stopRetry(group);
    if (!online()) { group.state = 'NETWORK_UNAVAILABLE'; return; }
    group.state = 'LOADING';
    queue.push(group);
  }
  function pump() {
    if (loadingGroup || disposed || !queue.length) return;
    // A placement the game can show now goes before groups kept ready for later.
    const index = Math.max(0, queue.findIndex(wanted));
    const [group] = queue.splice(index, 1);
    if (!online()) {
      group.state = 'NETWORK_UNAVAILABLE';
      pump();
      return;
    }
    const slot = group.loading = {};
    loadingGroup = group;
    function settle(next) {
      if (group.loading !== slot) return;
      group.loading = null;
      loadingGroup = null;
      slot.cancelTimeout();
      finish(slot);
      group.state = next;
      if (next === 'READY') {
        group.failures = 0;
        if (group.streak >= UNAVAILABLE_AFTER) remember(group, false);
        group.streak = 0;
      } else if (next !== 'NETWORK_UNAVAILABLE') {
        if (++group.streak === UNAVAILABLE_AFTER) remember(group, true);
        retryLater(group);
      }
      pump();
    }
    slot.cancelTimeout = visibleDelay(LOAD_WATCHDOG, () => settle(online() ? 'ERROR' : 'NETWORK_UNAVAILABLE'), page, host);
    try {
      subscribe(slot, () => load({ options: group.options,
        onEvent(event) { if (event.type === 'loaded') settle('READY'); },
        onError(error) { settle(failureReason(error, 'ERROR', online)); },
      }));
    } catch (error) { settle(failureReason(error, 'ERROR', online)); }
  }
  function retryLater(group) {
    const delay = RETRY_DELAYS[Math.min(group.failures++, RETRY_DELAYS.length - 1)];
    group.cancelRetry = visibleDelay(delay, () => {
      group.cancelRetry = null;
      request(group);
      pump();
    }, page, host);
  }
  // A failed group the player is waiting for tries again at once with a fresh backoff.
  function retryNow(group) {
    if (!FAILED.includes(group.state)) return;
    stopRetry(group);
    group.failures = 0;
    request(group);
  }
  function setNeeded(supplies, revive) {
    const previous = new Set([...needed].map(placement => placements.get(placement)));
    needed = new Set();
    if (supplies) needed.add('START_SUPPLIES');
    if (revive) needed.add('REVIVE');
    if (!warm) {
      warm = true;
      for (const group of groups.values()) request(group);
    }
    for (const group of groups.values()) if (wanted(group) && !previous.has(group)) retryNow(group);
    pump();
  }
  function readiness(placement) {
    if (!needed.has(placement) || disposed) return 'DISABLED';
    return showing ? 'LOADING' : placements.get(placement).state;
  }
  // Unlike `failures`, the streak survives manual and newly needed retries; only a load clears it.
  function unavailable(placement) {
    const group = placements.get(placement);
    return !disposed && !!group && group.streak >= UNAVAILABLE_AFTER;
  }
  function retry(placement) {
    if (FAILED.includes(readiness(placement))) {
      retryNow(placements.get(placement));
      pump();
    }
  }
  function present(placement, id, callback) {
    if (readiness(placement) !== 'READY') { callback('SHOW_FAILED'); return; }
    const group = placements.get(placement);
    const slot = showing = { id, group, callback, earned: false, shownAt: undefined };
    group.state = 'DISABLED';
    // Some Android Toss versions never send `dismissed`. The WebView receives touches
    // again only after the native ad has gone, so a touch a second after the ad appeared
    // ends the presentation. The second absorbs extra taps while the ad opens.
    const touched = () => {
      if (slot.shownAt !== undefined && host.performance.now() - slot.shownAt >= 1000) close('closed');
    };
    for (const type of ['pointerdown', 'touchstart']) page.addEventListener(type, touched);
    slot.untouch = () => {
      for (const type of ['pointerdown', 'touchstart']) page.removeEventListener(type, touched);
    };
    function close(result) {
      if (showing !== slot) return;
      showing = null;
      slot.untouch();
      finish(slot);
      if (result === 'NETWORK_UNAVAILABLE') group.state = result;
      else if (result === 'NO_INVENTORY') {
        group.state = result;
        retryLater(group);
      } else request(group); // Load the next ad as soon as this one is gone.
      slot.callback?.(result);
      pump();
    }
    try {
      subscribe(slot, () => show({ options: group.options, onEvent({type}) {
        if (showing !== slot) return;
        if (slot.shownAt === undefined && ['show', 'impression', 'userEarnedReward'].includes(type)) {
          slot.shownAt = host.performance.now();
        }
        if (type === 'userEarnedReward' && !slot.earned) {
          slot.earned = true;
          if (slot.callback) {
            needed.delete(placement);
            slot.callback('reward');
          }
        } else if (type === 'dismissed') close('closed');
        else if (type === 'failedToShow') close('SHOW_FAILED');
      }, onError(error) { close(failureReason(error, 'SHOW_FAILED', online)); } }));
    } catch (error) { close(failureReason(error, 'SHOW_FAILED', online)); }
  }
  function offline() {
    for (const group of groups.values()) {
      if (group.state === 'READY' || showing?.group === group) continue;
      stopLoad(group);
      if (warm) group.state = 'NETWORK_UNAVAILABLE';
    }
  }
  function connected() {
    for (const group of groups.values()) if (group.state === 'NETWORK_UNAVAILABLE') retryNow(group);
    pump();
  }
  function dispose() {
    disposed = true;
    needed.clear();
    for (const group of groups.values()) stopLoad(group);
    if (showing) {
      const slot = showing;
      showing = null;
      slot.untouch();
      finish(slot);
    }
    host.removeEventListener('online', connected);
    host.removeEventListener('offline', offline);
  }
  host.addEventListener('online', connected);
  host.addEventListener('offline', offline);
  host.addEventListener('pagehide', dispose, {once: true});
  return { supported, setNeeded, readiness, unavailable, retry, show: present,
    // Native close releases the presentation lock even after the game abandons its request.
    cancel(id) { if (showing?.id === id) showing.callback = null; },
  };
}
