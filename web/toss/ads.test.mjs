import assert from 'node:assert/strict';
import test from 'node:test';
import { rewardedAds, rewardedGroups } from './ads.mjs';

const supplies = 'START_SUPPLIES', revive = 'REVIVE';
function memoryStorage(initial = {}) {
  const items = new Map(Object.entries(initial));
  return {
    getItem: key => items.has(key) ? items.get(key) : null,
    setItem(key, value) { items.set(key, String(value)); },
    removeItem(key) { items.delete(key); },
  };
}
function fixture(split = false, immediate = false, storage = undefined) {
  const loads = [], shows = [], results = [], timers = new Map();
  const page = new EventTarget(), host = new EventTarget();
  let now = 0, next = 0;
  Object.assign(host, {
    navigator: {onLine: true}, performance: {now: () => now}, localStorage: storage,
    setTimeout(fn, ms) { timers.set(++next, {at: now + ms, fn}); return next; },
    clearTimeout(id) { timers.delete(id); },
  });
  const subscribe = calls => Object.assign(args => {
    const invocation = { ...args, unsubscribed: 0 };
    calls.push(invocation);
    if (immediate) {
      for (const type of calls === loads ? ['loaded'] : ['userEarnedReward','dismissed']) args.onEvent({type});
    }
    return () => invocation.unsubscribed++;
  }, { isSupported: () => true });
  const ids = split ? rewardedGroups({TOSS_SUPPLIES_AD_GROUP: 's', TOSS_REVIVE_AD_GROUP: 'r'}, true)
    : rewardedGroups({TOSS_REWARDED_AD_GROUP: 'shared'});
  const ads = rewardedAds(subscribe(loads), subscribe(shows), ids, page, host);
  return {
    loads, shows, results, ads, timers, page, host, ids,
    ready(index) { loads[index].onEvent({type: 'loaded'}); },
    watch(placement, id = 'a') { ads.show(placement, id, r => results.push(r)); },
    event(type, index = shows.length - 1) { shows[index].onEvent({type}); },
    advance(ms) {
      const until = now + ms;
      while (true) {
        const first = [...timers].sort((a,b) => a[1].at - b[1].at)[0];
        if (!first || first[1].at > until) break;
        now = first[1].at;
        timers.delete(first[0]);
        first[1].fn();
      }
      now = until;
    },
    visible(visible) { page.hidden = !visible; page.dispatchEvent(new Event('visibilitychange')); },
    online(value) { host.navigator.onLine = value; host.dispatchEvent(new Event(value ? 'online' : 'offline')); },
  };
}

test('build accepts a placement pair or a shared group and defaults to the official test ID', () => {
  assert.equal(rewardedGroups({}).REVIVE, 'ait-ad-test-rewarded-id');
  assert.deepEqual(rewardedGroups({TOSS_REWARDED_AD_GROUP:'one'}), {START_SUPPLIES:'one', REVIVE:'one'});
  assert.deepEqual(rewardedGroups({TOSS_SUPPLIES_AD_GROUP:'a', TOSS_REVIVE_AD_GROUP:'b', TOSS_REWARDED_AD_GROUP:'old'}),
    {START_SUPPLIES:'a', REVIVE:'b'});
  assert.deepEqual(rewardedGroups({TOSS_SUPPLIES_AD_GROUP:'one'}), {START_SUPPLIES:'one', REVIVE:'one'});
});

test('production reports every missing placement even when a shared group is configured', () => {
  const shared = {TOSS_REWARDED_AD_GROUP: 'shared'};
  assert.throws(() => rewardedGroups(shared, true), {message: 'TOSS_SUPPLIES_AD_GROUP\nTOSS_REVIVE_AD_GROUP'});
  assert.throws(() => rewardedGroups({...shared, TOSS_REVIVE_AD_GROUP: 'revive'}, true),
    {message: 'TOSS_SUPPLIES_AD_GROUP'});
  assert.throws(() => rewardedGroups({...shared, TOSS_SUPPLIES_AD_GROUP: 'supplies', TOSS_REVIVE_AD_GROUP: '  '}, true),
    {message: 'TOSS_REVIVE_AD_GROUP'});
});

const touch = f => f.page.dispatchEvent(new Event('pointerdown'));

test('the first stated need loads every group one at a time, the needed group first', () => {
  const f = fixture(true);
  assert.equal(f.loads.length, 0); // Nothing loads before the ordinary game asks.
  f.ads.setNeeded(false, true); // A resumed run with only its revival unused.
  assert.deepEqual(f.loads.map(call => call.options.adGroupId), ['r']);
  assert.equal(f.ads.readiness(supplies), 'DISABLED');
  f.ready(0);
  assert.deepEqual(f.loads.map(call => call.options.adGroupId), ['r', 's']);
  assert.equal(f.ads.readiness(revive), 'READY');
  f.ready(1);
  f.ads.setNeeded(true, true);
  assert.equal(f.ads.readiness(supplies), 'READY');
  assert.equal(f.loads.length, 2);
});

for (const split of [false, true]) {
  test(`a consumed ad loads its successor at once for a quick restart, split=${split}`, () => {
    const f = fixture(split);
    f.ads.setNeeded(true, false); // Ordinary title.
    for (let i = 0; i < f.loads.length; i++) f.ready(i);
    f.ads.setNeeded(true, true); // Eligible run.
    const warmLoads = f.loads.length;
    assert.equal(warmLoads, split ? 2 : 1);
    f.watch(supplies);
    f.event('userEarnedReward'); f.event('userEarnedReward');
    f.ads.setNeeded(false, true);
    f.event('dismissed'); f.event('dismissed');
    assert.deepEqual(f.results, ['reward', 'closed']);
    assert.equal(f.loads.length, warmLoads + 1);
    assert.equal(f.loads.at(-1).options.adGroupId, split ? 's' : 'shared');
    f.ready(f.loads.length - 1);
    assert.equal(f.ads.readiness(revive), 'READY');
    assert.equal(f.ads.readiness(supplies), 'DISABLED'); // Spent for this run.
    f.watch(revive, 'death');
    f.event('userEarnedReward'); f.event('dismissed');
    f.ads.setNeeded(false, false);
    assert.equal(f.loads.length, warmLoads + 2);
    f.ready(f.loads.length - 1);
    // The hero dies again and the player starts a new run straight away.
    f.ads.setNeeded(true, true);
    assert.equal(f.ads.readiness(supplies), 'READY');
    assert.equal(f.ads.readiness(revive), 'READY');
    assert.equal(f.loads.length, warmLoads + 2);
  });
}

test('only one native ad shows even across groups and a cancelled request cannot earn', () => {
  const f = fixture(true);
  f.ads.setNeeded(true,true); f.ready(0); f.ready(1);
  f.watch(supplies); f.ads.cancel('a'); f.watch(revive,'b');
  f.advance(60000);
  assert.equal(f.ads.readiness(revive), 'LOADING');
  assert.equal(f.shows.length, 1);
  f.event('userEarnedReward'); f.event('dismissed');
  assert.deepEqual(f.results, ['SHOW_FAILED']);
  assert.equal(f.ads.readiness(revive), 'READY');
  assert.equal(f.loads.length, 3); // The cancelled presentation was still consumed.
});

test('a missing dismiss ends the presentation at the next touch once the ad has appeared', () => {
  const f = fixture();
  f.ads.setNeeded(true, false); f.ready(0);
  f.watch(supplies);
  touch(f); // The tap that opened the ad.
  assert.deepEqual(f.results, []);
  f.event('show'); f.event('userEarnedReward');
  touch(f); touch(f); f.event('dismissed');
  assert.deepEqual(f.results, ['reward', 'closed']);
  assert.equal(f.loads.length, 2);
  f.ready(1);
  f.ads.setNeeded(true, false);
  f.watch(supplies, 'b'); f.event('impression');
  f.advance(999); touch(f); // A second tap while the ad opens.
  assert.deepEqual(f.results, ['reward', 'closed']);
  f.advance(1); touch(f);
  assert.deepEqual(f.results, ['reward', 'closed', 'closed']);
  assert.equal(f.loads.length, 3);
});

test('a slow load waits for the SDK network timeout counted in foreground time', () => {
  const f = fixture();
  f.ads.setNeeded(true, false);
  f.advance(30000); f.visible(false); f.advance(600000); f.visible(true); f.advance(34999);
  assert.equal(f.ads.readiness(supplies), 'LOADING');
  f.ready(0);
  assert.equal(f.ads.readiness(supplies), 'READY');
  assert.equal(f.loads[0].unsubscribed, 1);
  f.ads.setNeeded(true, false);
  assert.equal(f.loads.length, 1);
  assert.equal(f.timers.size, 0);
});

test('failed loads keep retrying with a foreground backoff and stale events are ignored', () => {
  const f = fixture();
  f.ads.setNeeded(true, false);
  f.advance(64999);
  assert.equal(f.ads.readiness(supplies), 'LOADING');
  f.advance(1);
  assert.equal(f.ads.readiness(supplies), 'ERROR');
  assert.equal(f.loads[0].unsubscribed, 1);
  f.ready(0);
  assert.equal(f.ads.readiness(supplies), 'ERROR');
  for (const [index, delay] of [[1, 3000], [2, 10000], [3, 30000], [4, 60000], [5, 60000]]) {
    f.visible(false); f.advance(600000); f.visible(true);
    f.advance(delay - 1);
    assert.equal(f.loads.length, index);
    f.advance(1);
    assert.equal(f.loads.length, index + 1);
    f.loads[index].onError(index % 2 ? {code: 'NO_FILL'} : 'unknown');
  }
  assert.equal(f.ads.readiness(supplies), 'NO_INVENTORY');
  f.advance(59999);
  f.ready(6 - 1);
  assert.equal(f.loads.length, 6);
  f.advance(1);
  f.ready(6);
  assert.equal(f.ads.readiness(supplies), 'READY');
  f.watch(supplies); f.event('dismissed'); f.loads[7].onError({});
  f.advance(2999);
  assert.equal(f.loads.length, 8); // A success resets the backoff.
  f.advance(1);
  assert.equal(f.loads.length, 9);
});

test('a manual retry or a newly needed placement retries a failed group at once', () => {
  const f = fixture(true);
  f.ads.setNeeded(false, true);
  f.loads[0].onError({code: 3});
  f.loads[1].onError({code: 'NO_FILL'});
  assert.equal(f.ads.readiness(revive), 'ERROR');
  f.ads.retry(revive); f.ads.retry(revive); f.ads.retry(supplies);
  assert.equal(f.loads.length, 3);
  assert.equal(f.loads[2].options.adGroupId, 'r');
  f.ads.setNeeded(true, true); // The supplies offer opens.
  f.ready(2);
  assert.equal(f.loads.length, 4);
  assert.equal(f.loads[3].options.adGroupId, 's');
  f.ready(3);
  assert.equal(f.ads.readiness(supplies), 'READY');
  f.advance(600000);
  assert.equal(f.loads.length, 4);
  assert.equal(f.timers.size, 0);
});

test('offline keeps loaded ads, defers loads and resumes them on reconnection', () => {
  const f = fixture(true);
  f.online(false); f.ads.setNeeded(true,true); f.ads.retry(revive);
  assert.equal(f.loads.length, 0);
  assert.equal(f.ads.readiness(revive), 'NETWORK_UNAVAILABLE');
  f.online(true); f.online(true);
  assert.equal(f.loads.length, 1);
  f.ready(0);
  assert.equal(f.loads.length, 2);
  f.online(false);
  assert.equal(f.loads[1].unsubscribed, 1);
  assert.equal(f.ads.readiness(supplies), 'READY');
  assert.equal(f.ads.readiness(revive), 'NETWORK_UNAVAILABLE');
  f.ready(1);
  assert.equal(f.ads.readiness(revive), 'NETWORK_UNAVAILABLE');
  f.online(true); f.loads[2].onError(new Error('offline?'));
  assert.equal(f.ads.readiness(revive), 'ERROR');
  f.watch(supplies); f.online(false); f.shows[0].onError({});
  assert.equal(f.results.at(-1), 'NETWORK_UNAVAILABLE');
  assert.equal(f.ads.readiness(supplies), 'NETWORK_UNAVAILABLE'); // Not earned, so still offered.
  f.online(true);
  assert.equal(f.loads.at(-1).options.adGroupId, 's');
  f.ready(f.loads.length - 1); f.watch(supplies, 'b'); f.shows[1].onError({code: 'NO_FILL'});
  assert.equal(f.results.at(-1), 'NO_INVENTORY');
  f.ads.setNeeded(true, true);
  assert.equal(f.ads.readiness(supplies), 'NO_INVENTORY');
});

test('three failed loads while online withhold new offers until one loads', () => {
  const storage = memoryStorage();
  const f = fixture(false, false, storage);
  f.ads.setNeeded(true, false);
  f.loads[0].onError({code: 'NO_FILL'});
  f.advance(3000);
  f.host.navigator.onLine = false;
  f.loads[1].onError({}); // A failure while offline is not counted.
  f.online(true);
  f.loads[2].onError('unknown');
  assert.equal(f.ads.unavailable(supplies), false);
  f.ads.setNeeded(true, true); f.ads.retry(supplies); // Retries keep the count.
  f.advance(65000); // The load watchdog counts as a failure.
  assert.equal(f.loads.length, 4);
  assert.equal(f.ads.unavailable(supplies), true);
  assert.equal(f.ads.unavailable(revive), true);
  assert.equal(storage.getItem('26fd-ads-unavailable:shared'), '1');
  assert.equal(f.ads.readiness(supplies), 'ERROR'); // An offer already open keeps its state.
  f.ads.retry(supplies);
  assert.equal(f.ads.readiness(supplies), 'LOADING');
  assert.equal(f.ads.unavailable(supplies), true);
  f.ready(4);
  assert.equal(f.ads.unavailable(supplies), false);
  assert.equal(storage.getItem('26fd-ads-unavailable:shared'), null);
});

test('a remembered judgment withholds its own group from launch and storage faults are ignored', () => {
  const storage = memoryStorage({'26fd-ads-unavailable:r': '1'});
  const f = fixture(true, false, storage);
  assert.equal(f.ads.unavailable(revive), true);
  assert.equal(f.ads.unavailable(supplies), false);
  f.ads.setNeeded(true, true);
  f.loads[0].onError({});
  assert.equal(f.ads.unavailable(supplies), false);
  f.ready(1);
  assert.equal(f.loads[1].options.adGroupId, 'r');
  assert.equal(f.ads.unavailable(revive), false);
  assert.equal(storage.getItem('26fd-ads-unavailable:r'), null);

  const denied = () => { throw new Error('denied'); };
  const g = fixture(false, false, {getItem: denied, setItem: denied, removeItem: denied});
  g.ads.setNeeded(true, false);
  for (const [index, delay] of [[0, 3000], [1, 10000], [2, 30000]]) {
    g.loads[index].onError({});
    g.advance(delay);
  }
  assert.equal(g.ads.unavailable(supplies), true);
  g.ready(3);
  assert.equal(g.ads.unavailable(supplies), false);
  g.host.dispatchEvent(new Event('pagehide'));
  assert.equal(g.ads.unavailable(supplies), false);
});

test('page disposal cleans subscriptions, listeners and timers and rejects late rewards', () => {
  const f = fixture(true);
  f.ads.setNeeded(true,true); f.ready(0); f.ready(1); f.loads[1].onError({});
  f.watch(revive); f.event('show');
  f.host.dispatchEvent(new Event('pagehide')); f.event('userEarnedReward'); touch(f);
  assert.equal(f.shows[0].unsubscribed, 1);
  assert.equal(f.timers.size, 0);
  assert.deepEqual(f.results, []);
  f.ads.setNeeded(true, true);
  assert.equal(f.ads.readiness(supplies), 'DISABLED');
  assert.equal(f.loads.length, 2);
});

test('synchronous SDK notifications release load and show subscriptions', () => {
  const f = fixture(false, true);
  f.ads.setNeeded(true,true); f.watch(supplies);
  assert.deepEqual(f.results,['reward','closed']);
  assert.deepEqual(f.loads.map(call => call.unsubscribed), [1,1]);
  assert.equal(f.shows[0].unsubscribed, 1);
  assert.equal(f.timers.size, 0);
});
