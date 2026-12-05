import assert from 'node:assert/strict';
import test from 'node:test';
import { gameWrites } from './storage.mjs';

function fixture() {
  const disk = new Map(), attempts = [], errors = [];
  let owner = 'first', retired = false;
  const session = {id: owner, current: () => !retired, retire() { retired = true; }};
  const writer = gameWrites({transaction() {
    const changes = [], lookup = {};
    let aborted = false;
    const tx = {
      objectStore: () => ({get: () => lookup, put: (value,key) => changes.push([key,value]), delete: key => changes.push([key])}),
      abort() { aborted = true; tx.onabort(); },
      succeed() {
        lookup.result = new TextEncoder().encode(owner);
        lookup.onsuccess();
        if (aborted) return;
        for (const [key,value] of changes) {
          if (value === undefined) disk.delete(key); else disk.set(key,value);
        }
        tx.oncomplete();
      },
      fail() { tx.error = Error('quota'); tx.onabort(); },
    };
    attempts.push(tx);
    return tx;
  }}, session, error => errors.push(error));
  return {writer, disk, attempts, errors, replaceOwner() { owner = 'second'; }, retired: () => retired};
}

test('an aborted reward batch retries the same bytes and removals without exposing a partial grant', async () => {
  const {writer, disk, attempts, errors} = fixture();
  disk.set('game', 'earned'); disk.set('receipt', 'old');
  const inventory = new Uint8Array([1,2,3]);
  writer.put('floor', inventory); inventory.fill(0);
  writer.put('game', new Uint8Array([4])); writer.remove('receipt');
  const ticket = writer.confirmRewardSave();
  await Promise.resolve();
  assert.equal(ticket.state, 'pending');
  attempts[0].fail(); assert.equal(ticket.state, 'failed');
  assert.deepEqual([...disk], [['game','earned'],['receipt','old']]);
  ticket.retry(); ticket.retry();
  assert.equal(attempts.length, 2);
  attempts[1].fail(); ticket.retry(); attempts[2].succeed();
  assert.equal(ticket.state, 'saved');
  assert.deepEqual([...disk.get('floor')], [1,2,3]);
  assert.deepEqual([...disk.get('game')], [4]);
  assert.equal(disk.has('receipt'), false);
  assert.deepEqual(errors, []);
});

test('ordinary storage failures still report to the host', async () => {
  const {writer, attempts, errors} = fixture();
  writer.put('dir', null);
  await Promise.resolve(); attempts[0].fail();
  assert.equal(errors.length, 1);
  assert.throws(() => writer.remove('dir'));
});

test('a delayed reward retry from a replaced window cannot change or delete newer save files', async () => {
  const f = fixture();
  f.writer.put('game', Uint8Array.of(1));
  f.writer.remove('floor');
  const ticket = f.writer.confirmRewardSave();
  await Promise.resolve();
  f.attempts[0].fail();
  f.replaceOwner();
  f.disk.set('game', Uint8Array.of(2));
  f.disk.set('floor', Uint8Array.of(3));
  ticket.retry();
  f.attempts[1].succeed();
  assert.equal(ticket.state, 'failed');
  assert.equal(f.retired(), true);
  assert.deepEqual([...f.disk.get('game')], [2]);
  assert.deepEqual([...f.disk.get('floor')], [3]);
  ticket.retry();
  assert.equal(f.attempts.length, 2);
  assert.deepEqual(f.errors, []);
});
