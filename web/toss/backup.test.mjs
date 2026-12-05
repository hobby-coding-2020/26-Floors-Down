import assert from 'node:assert/strict';
import test from 'node:test';
import { sha256 } from '@noble/hashes/sha2.js';
import { bytesToHex } from '@noble/hashes/utils.js';
import { PREF_PREFIX, fromBase64, nativeBackup, rememberUser, toBase64 } from './backup.mjs';

const digest = bytes => bytesToHex(sha256(bytes)).slice(0, 32);
const settle = async () => { for (let i = 0; i < 10; i++) await new Promise(resolve => setImmediate(resolve)); };

function clock() {
  let now = 0, next = 1;
  const queue = new Map();
  return {
    now: () => now,
    setTimeout(callback, ms) { const id = next++; queue.set(id, {at: now + ms, callback}); return id; },
    clearTimeout(id) { queue.delete(id); },
    async advance(ms) {
      const end = now + ms;
      for (;;) {
        const due = [...queue].filter(([, t]) => t.at <= end).sort((a, b) => a[1].at - b[1].at)[0];
        if (!due) break;
        queue.delete(due[0]);
        now = due[1].at;
        due[1].callback();
        await settle();
      }
      now = end;
      await settle();
    },
  };
}

function nativeStorage({batch = true, hang = false, gate = null} = {}) {
  const data = new Map(), calls = [];
  let refuse = () => false;
  function call(name, key) {
    calls.push([name, key]);
    if (refuse(name, key)) throw new Error('bridge');
  }
  const storage = {
    data, calls,
    refuse(rule) { refuse = rule; },
    async getItem(key) { if (hang) return new Promise(() => {}); if (gate) await gate; call('get', key); return data.get(key) ?? null; },
    async setItem(key, value) { call('set', key); data.set(key, value); return null; },
    async removeItem(key) { call('remove', key); data.delete(key); return null; },
  };
  if (batch) {
    storage.getItems = Object.assign(async keys => {
      if (hang) return new Promise(() => {});
      if (gate) await gate;
      call('getItems', keys.length);
      return Object.fromEntries(keys.map(key => [key, data.get(key) ?? null]));
    }, {isSupported: () => true});
    storage.setItems = Object.assign(async items => {
      for (const key of Object.keys(items)) call('set', key);
      for (const [key, value] of Object.entries(items)) data.set(key, value);
    }, {isSupported: () => true});
  }
  return storage;
}

function browserStorage(entries = {}) {
  const data = new Map(Object.entries(entries));
  return {
    data,
    get length() { return data.size; },
    key: i => [...data.keys()][i] ?? null,
    getItem: key => data.get(key) ?? null,
    setItem: (key, value) => data.set(key, String(value)),
  };
}

function launch(storage, {prefs = browserStorage(), timers = clock(), current = () => true} = {}) {
  return {backup: nativeBackup({storage, digest, current, prefs, timers}), timers, prefs};
}

const bytes = (...values) => Int8Array.of(...values);
const fileCopy = storage => JSON.parse(storage.data.get('26fd:files')).files;

test('base64 keeps every byte, including the negative ones a Java array holds', () => {
  const all = new Int8Array(256).map((_, i) => i - 128);
  assert.deepEqual([...fromBase64(toBase64(all))], [...all]);
  const big = new Int8Array(200000).map((_, i) => (i * 37) % 256 - 128);
  assert.deepEqual(fromBase64(toBase64(big)), big);
});

test('existing saves are copied on the first launch and come back into an empty store', async () => {
  const storage = nativeStorage();
  const first = launch(storage);
  assert.equal(await first.backup.load(), true);
  first.backup.track(['game/', 'game/game.dat', 'badges.dat'], [null, bytes(-1, 0, 127), bytes(5)], false);
  await settle();
  assert.deepEqual(Object.keys(fileCopy(storage)).sort(), ['badges.dat', 'game/', 'game/game.dat']);
  assert.equal(fileCopy(storage)['game/'], 0);

  const second = launch(storage);
  await second.backup.load();
  const restored = await second.backup.restoreFiles();
  assert.deepEqual([...restored.keys()].sort(), ['badges.dat', 'game/', 'game/game.dat']);
  assert.equal(restored.get('game/'), null);
  assert.ok(restored.get('game/game.dat') instanceof Int8Array);
  assert.deepEqual([...restored.get('game/game.dat')], [-1, 0, 127]);
});

test('checkpoints during play are copied at most every five seconds, and at once in the background', async () => {
  const storage = nativeStorage();
  const {backup, timers} = launch(storage);
  await backup.load();
  backup.track(['game.dat'], [bytes(0)], false);
  await settle();
  const writes = () => storage.calls.filter(([name, key]) => name === 'set' && key === '26fd:files').length;
  assert.equal(writes(), 1);
  for (let turn = 1; turn <= 4; turn++) {
    backup.committed(new Map([['game.dat', bytes(turn)]]));
    await timers.advance(1000);
  }
  assert.equal(writes(), 1);
  await timers.advance(1000);
  assert.equal(writes(), 2);
  assert.deepEqual([...(await copyOf(storage)).get('game.dat')], [4]);
  backup.committed(new Map([['game.dat', bytes(9)]]));
  await settle();
  assert.equal(writes(), 2);
  backup.setBackground(true);
  await settle();
  assert.equal(writes(), 3);
  backup.committed(new Map([['game.dat', bytes(10)]]));
  await settle();
  assert.equal(writes(), 4);
  assert.deepEqual([...(await copyOf(storage)).get('game.dat')], [10]);
});

async function copyOf(storage) {
  const {backup} = launch(storage);
  await backup.load();
  return backup.restoreFiles();
}

test('a copy interrupted before its list is written still restores the previous state', async () => {
  const storage = nativeStorage();
  const {backup, timers} = launch(storage);
  await backup.load();
  backup.track(['game.dat', 'depth1.dat'], [bytes(1), bytes(1)], false);
  await settle();
  storage.refuse((name, key) => name === 'set' && key === '26fd:files');
  backup.committed(new Map([['game.dat', bytes(2)], ['depth1.dat', bytes(2)]]));
  await timers.advance(5000);
  // Both new files were written to the free slots, but the list still names the old ones.
  const copy = await copyOf(storage);
  assert.deepEqual([...copy.get('game.dat')], [1]);
  assert.deepEqual([...copy.get('depth1.dat')], [1]);
  storage.refuse(() => false);
  await timers.advance(5000);
  const later = await copyOf(storage);
  assert.deepEqual([...later.get('game.dat')], [2]);
  assert.deepEqual([...later.get('depth1.dat')], [2]);
});

test('failed copies retry after 5, 30 and then every 120 seconds', async () => {
  const storage = nativeStorage();
  const {backup, timers} = launch(storage);
  await backup.load();
  storage.refuse(name => name === 'set');
  backup.track(['game.dat'], [bytes(1)], false);
  await settle();
  const attempts = () => storage.calls.filter(([name]) => name === 'set').length;
  assert.equal(attempts(), 1);
  backup.committed(new Map([['game.dat', bytes(2)]]));
  await settle();
  assert.equal(attempts(), 1, 'a commit does not cut a retry wait short');
  await timers.advance(5000); assert.equal(attempts(), 2);
  await timers.advance(29999); assert.equal(attempts(), 2);
  await timers.advance(1); assert.equal(attempts(), 3);
  await timers.advance(120000); assert.equal(attempts(), 4);
  await timers.advance(120000); assert.equal(attempts(), 5);
  storage.refuse(() => false);
  await timers.advance(120000);
  assert.deepEqual([...(await copyOf(storage)).get('game.dat')], [2]);
});

test('an empty store keeps a copy it could not restore', async () => {
  const storage = nativeStorage();
  const first = launch(storage);
  await first.backup.load();
  first.backup.track(['game.dat'], [bytes(1, 2, 3)], false);
  await settle();
  const slot = [...storage.data.keys()].find(key => key.startsWith('26fd:file:'));
  storage.data.set(slot, toBase64(bytes(1, 2, 4)));
  const before = new Map(storage.data);

  const second = launch(storage);
  await second.backup.load();
  assert.equal(await second.backup.restoreFiles(), null);
  second.backup.track([], [], false);
  second.backup.committed(new Map([['game.dat', bytes(7)]]));
  await second.timers.advance(10000);
  assert.deepEqual(storage.data, before);
});

test('removed files leave the list and both of their slots', async () => {
  const storage = nativeStorage();
  const {backup, timers} = launch(storage);
  await backup.load();
  backup.track(['game.dat', 'depth1.dat'], [bytes(1), bytes(1)], false);
  await settle();
  backup.committed(new Map([['depth1.dat', bytes(2)]]));
  await timers.advance(5000);
  backup.committed(new Map([['depth1.dat', undefined], ['game.dat', bytes(3)]]));
  await timers.advance(5000);
  assert.deepEqual(Object.keys(fileCopy(storage)), ['game.dat']);
  assert.equal([...storage.data.keys()].some(key => key.includes('depth1.dat')), false);
  assert.deepEqual([...storage.data.keys()].filter(key => key.startsWith('26fd:file:')), ['26fd:file:1:game.dat']);
});

test('a launch removes slots that an interrupted copy left listed as garbage before reusing them', async () => {
  const storage = nativeStorage();
  const first = launch(storage);
  await first.backup.load();
  first.backup.track(['a.dat'], [bytes(1)], false);
  await settle();
  storage.refuse(name => name === 'remove');
  first.backup.committed(new Map([['a.dat', undefined]]));
  await first.timers.advance(5000);
  assert.ok([...storage.data.keys()].some(key => key.includes('a.dat')));
  storage.refuse(() => false);

  const second = launch(storage);
  await second.backup.load();
  second.backup.track(['a.dat'], [bytes(9)], false);
  await settle();
  assert.deepEqual([...(await copyOf(storage)).get('a.dat')], [9]);
  assert.equal([...storage.data.keys()].filter(key => key.includes('a.dat')).length, 1);
});

test('unchanged files are not written again on the next launch', async () => {
  const storage = nativeStorage();
  const first = launch(storage);
  await first.backup.load();
  first.backup.track(['a.dat', 'b.dat'], [bytes(1), bytes(2)], false);
  await settle();
  const second = launch(storage);
  await second.backup.load();
  storage.calls.length = 0;
  second.backup.track(['a.dat', 'b.dat'], [bytes(1), bytes(3)], false);
  await settle();
  assert.deepEqual(storage.calls.filter(([name]) => name === 'set').map(([, key]) => key),
      ['26fd:file:1:b.dat', '26fd:files']);
});

test('preferences are copied and come back only into a browser that has none', async () => {
  const storage = nativeStorage();
  const prefs = browserStorage({[PREF_PREFIX + 'settings.xml:languages']: 'ko', '26fd-load-ms': '900'});
  const first = launch(storage, {prefs});
  await first.backup.load();
  first.backup.prefsChanged();
  await settle();
  assert.deepEqual(JSON.parse(storage.data.get('26fd:prefs')), {[PREF_PREFIX + 'settings.xml:languages']: 'ko'});

  const fresh = browserStorage({'26fd-active-window': 'x'});
  const second = launch(storage, {prefs: fresh});
  await second.backup.load();
  assert.equal(second.backup.restorePrefs(), true);
  assert.equal(fresh.getItem(PREF_PREFIX + 'settings.xml:languages'), 'ko');

  const kept = browserStorage({[PREF_PREFIX + 'settings.xml:languages']: 'en'});
  const third = launch(storage, {prefs: kept});
  await third.backup.load();
  assert.equal(third.backup.restorePrefs(), false);
  assert.equal(kept.getItem(PREF_PREFIX + 'settings.xml:languages'), 'en');
});

test('without the batch API each value goes through getItem and setItem', async () => {
  const storage = nativeStorage({batch: false});
  const first = launch(storage);
  await first.backup.load();
  first.backup.track(['a.dat', 'b.dat'], [bytes(1), bytes(2)], false);
  await settle();
  const restored = await copyOf(storage);
  assert.deepEqual([...restored.get('b.dat')], [2]);
});

test('a native store that does not answer leaves the backup off and the game starting', async () => {
  const storage = nativeStorage({hang: true});
  const {backup, timers} = launch(storage);
  backup.load();
  const ready = backup.ready();
  await timers.advance(3000);
  assert.equal(await ready, false);
  assert.equal(backup.active(), false);
  backup.track(['a.dat'], [bytes(1)], false);
  backup.committed(new Map([['a.dat', bytes(2)]]));
  backup.prefsChanged();
  await timers.advance(30000);
  assert.equal(await backup.load(), false);
  await timers.advance(10000);
  assert.equal(storage.data.size, 0);
});

test('an ordinary launch does not wait for the copy, and commits made meanwhile are copied once it arrives', async () => {
  const seed = nativeStorage();
  const first = launch(seed);
  await first.backup.load();
  first.backup.track(['game.dat', 'old.dat'], [bytes(1), bytes(1)], false);
  await settle();

  let open;
  const storage = nativeStorage({gate: new Promise(resolve => { open = resolve; })});
  for (const [key, value] of seed.data) storage.data.set(key, value);
  const {backup, timers} = launch(storage);
  backup.load();
  // The store had files, so the game opens at once.
  backup.track(['game.dat', 'old.dat'], [bytes(1), bytes(1)], false);
  backup.committed(new Map([['game.dat', bytes(2)], ['old.dat', undefined]]));
  await timers.advance(10000);
  assert.equal(backup.active(), false);
  assert.equal(storage.calls.filter(([name]) => name === 'set').length, 0);
  open();
  await settle();
  assert.equal(backup.active(), true);
  const copy = await copyOf(storage);
  assert.deepEqual([...copy.keys()], ['game.dat']);
  assert.deepEqual([...copy.get('game.dat')], [2]);
});

test('an empty store whose copy arrives too late keeps that copy and its preferences', async () => {
  const seed = nativeStorage();
  const prefs = browserStorage({[PREF_PREFIX + 'settings.xml:languages']: 'ko'});
  const first = launch(seed, {prefs});
  await first.backup.load();
  first.backup.track(['game.dat'], [bytes(5)], false);
  first.backup.prefsChanged();
  await first.timers.advance(5000);
  assert.deepEqual([...(await copyOf(seed)).get('game.dat')], [5]);
  const before = new Map(seed.data);

  let open;
  const storage = nativeStorage({gate: new Promise(resolve => { open = resolve; })});
  for (const [key, value] of seed.data) storage.data.set(key, value);
  const fresh = browserStorage();
  const {backup, timers} = launch(storage, {prefs: fresh});
  backup.load();
  const ready = backup.ready();
  await timers.advance(3000);
  assert.equal(await ready, false);
  backup.track([], [], false);
  assert.equal(backup.hasPrefs(), false);
  assert.equal(backup.restorePrefs(), false);
  // The game starts empty and writes its defaults.
  fresh.setItem(PREF_PREFIX + 'settings.xml:languages', 'en');
  backup.prefsChanged();
  backup.committed(new Map([['game.dat', bytes(7)]]));
  open();
  await settle();
  await timers.advance(10000);
  assert.equal(backup.active(), true);
  assert.deepEqual(storage.data, before);
});

test('preferences already in the browser are copied once the list arrives, without a flush', async () => {
  const storage = nativeStorage();
  const prefs = browserStorage({[PREF_PREFIX + 'settings.xml:music']: 'false'});
  const {backup} = launch(storage, {prefs});
  await backup.load();
  await settle();
  assert.deepEqual(JSON.parse(storage.data.get('26fd:prefs')), {[PREF_PREFIX + 'settings.xml:music']: 'false'});
  storage.calls.length = 0;
  const again = launch(storage, {prefs});
  await again.backup.load();
  await settle();
  assert.deepEqual(storage.calls.map(([name]) => name), ['getItems']);
});

test('preferences already in the browser need no wait', async () => {
  const storage = nativeStorage({hang: true});
  const prefs = browserStorage({[PREF_PREFIX + 'settings.xml:languages']: 'ko'});
  const {backup} = launch(storage, {prefs});
  backup.load();
  assert.equal(backup.hasPrefs(), true);
  assert.equal(backup.restorePrefs(), false);
  assert.equal(prefs.getItem(PREF_PREFIX + 'settings.xml:languages'), 'ko');
});

test('a replaced window stops copying', async () => {
  const storage = nativeStorage();
  let mine = true;
  const {backup, timers} = launch(storage, {current: () => mine});
  await backup.load();
  backup.track(['a.dat'], [bytes(1)], false);
  await settle();
  mine = false;
  backup.committed(new Map([['a.dat', bytes(2)]]));
  await timers.advance(10000);
  assert.deepEqual([...(await copyOf(storage)).get('a.dat')], [1]);
});

test('the user key is stored once and the game never waits on a failure', async () => {
  const storage = nativeStorage();
  const user = {getAnonymousKey: Object.assign(async () => ({type: 'HASH', hash: 'abc'}), {isSupported: () => true})};
  assert.equal(await rememberUser(user, storage, clock()), 'abc');
  assert.equal(storage.data.get('26fd:user'), 'abc');
  storage.calls.length = 0;
  await rememberUser(user, storage, clock());
  assert.deepEqual(storage.calls.map(([name]) => name), ['get']);

  const timers = clock();
  const answers = ['ERROR', undefined, {type: 'HASH', hash: 'def'}];
  let asked = 0;
  const flaky = {getAnonymousKey: async () => {
    const answer = answers[asked++];
    if (answer === 'ERROR' && asked === 1) throw new Error('UNKNOWN_ERROR');
    return answer;
  }};
  const result = rememberUser(flaky, storage, timers);
  await settle(); assert.equal(asked, 1);
  await timers.advance(5000); assert.equal(asked, 2);
  await timers.advance(30000); assert.equal(await result, 'def');
  assert.equal(storage.data.get('26fd:user'), 'def');

  let called = false;
  const old = {getAnonymousKey: Object.assign(async () => { called = true; }, {isSupported: () => false})};
  assert.equal(await rememberUser(old, storage, clock()), null);
  assert.equal(called, false);
});
