import assert from 'node:assert/strict';
import test from 'node:test';
import { storeReview } from './review.mjs';

function review({ supported = true, result = () => Promise.resolve() } = {}) {
  const calls = [];
  const request = () => { calls.push('request'); return result(); };
  request.isSupported = typeof supported === 'function' ? supported : () => supported;
  return { review: { request }, calls };
}

test('a supported host asks Toss each time the game asks', () => {
  const { review: host, calls } = review();
  const ask = storeReview(host);
  ask(); ask();
  assert.deepEqual(calls, ['request', 'request']);
});

test('an older or unknown host offers no request', () => {
  assert.equal(storeReview(review({ supported: false }).review), null);
  assert.equal(storeReview(review({ supported: () => { throw new Error('bridge'); } }).review), null);
});

test('a failing request never reaches the game', async () => {
  const rejected = storeReview(review({ result: () => Promise.reject(new Error('UNSUPPORTED_APP_VERSION')) }).review);
  const thrown = storeReview(review({ result: () => { throw new Error('bridge'); } }).review);
  const unhandled = [];
  const listen = reason => unhandled.push(reason);
  process.on('unhandledRejection', listen);
  try {
    assert.doesNotThrow(rejected);
    assert.doesNotThrow(thrown);
    await new Promise(resolve => setTimeout(resolve, 10));
  } finally { process.off('unhandledRejection', listen); }
  assert.deepEqual(unhandled, []);
});
