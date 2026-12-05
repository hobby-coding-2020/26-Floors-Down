// 26 Floors Down. GPLv3 or later.
import assert from 'node:assert/strict';
import test from 'node:test';
import { startGameWindow } from './session.mjs';

test('a frozen window retires on wake even if its storage notification never arrived', t => {
  const replacements = [], storage = new Map();
  for (const [name, value] of Object.entries({
    window: new EventTarget(), document: new EventTarget(),
    localStorage: {getItem: key => storage.get(key), setItem: (key, value) => storage.set(key, value)},
    location: {replace: path => replacements.push(path)},
  })) {
    Object.defineProperty(globalThis, name, {configurable: true, value});
    t.after(() => { delete globalThis[name]; });
  }
  const old = startGameWindow();
  const latest = startGameWindow();
  assert.notEqual(latest.id, old.id);
  assert.equal(latest.current(), true);
  document.dispatchEvent(new Event('visibilitychange'));
  assert.equal(old.current(), false);
  assert.equal(latest.current(), true);
  assert.deepEqual(replacements, ['./closed.html']);
});
