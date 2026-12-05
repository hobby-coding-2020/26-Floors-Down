// 26 Floors Down. GPLv3 or later.
import assert from 'node:assert/strict';
import test from 'node:test';
import { readStartupPack } from './download.mjs';
import { preparations, tips } from './loading-lines.mjs';
import { barPlan, eased, loadPace, pickLine, pickLines, rememberedLoad } from './loading.mjs';

test('both languages have 100 different preparations and 20 different tips', () => {
  for (const [pool, expected] of [[preparations, 100], [tips, 20]]) {
    assert.equal(pool.length, expected);
    for (const pair of pool) {
      assert.equal(pair.length, 2);
      assert.match(pair[0], /[가-힣]/);
      assert.match(pair[1], /[a-z]/i);
      if (pool === preparations) assert.match(pair[0], / 중\.\.\.$/);
    }
    for (const i of [0, 1]) assert.equal(new Set(pool.map(pair => pair[i])).size, expected);
  }
});

test('first draw is always a preparation and later draws sample with replacement', () => {
  for (const [i, korean] of [[0, true], [1, false]]) {
    for (let n = 0; n < preparations.length; n++) {
      assert.equal(pickLine(korean, true, () => (n + 0.5) / preparations.length), preparations[n][i]);
    }
    for (const category of [0, 0.799999, 0.8, 0.999999]) {
      const pool = category < 0.8 ? preparations : tips;
      for (let n = 0; n < pool.length; n++) {
        for (let repeat = 0; repeat < 2; repeat++) {
          const rolls = [category, (n + 0.5) / pool.length];
          assert.equal(pickLine(korean, false, () => rolls.shift()),
            (pool === tips ? 'TIP: ' : '') + pool[n][i]);
        }
      }
    }
  }
});

test('a rotation starts with a preparation and shows each line at most once', () => {
  const lines = pickLines(true, 8, () => 0); // Every draw would repeat the first preparation.
  assert.equal(lines.length, 8);
  assert.equal(lines[0], preparations[0][0]);
  assert.equal(new Set(lines).size, 8);
  for (let seed = 1; seed <= 50; seed++) {
    let state = seed;
    const random = () => (state = (state * 16807) % 2147483647) / 2147483647;
    const english = pickLines(false, 8, random);
    assert.ok(preparations.some(pair => pair[1] === english[0]));
    assert.equal(new Set(english).size, 8);
  }
});

test('the bar paces itself on the last load and keeps moving without reaching the end', () => {
  for (const missing of [null, undefined, '', 'x', '-1', '0']) assert.equal(loadPace(missing), 5000);
  assert.equal(loadPace('8000'), 5000);
  assert.equal(loadPace('100'), 1500);
  assert.equal(loadPace('90000'), 15000);
  // A slow load is remembered at once; a quick cached one lowers the estimate only by 30%.
  assert.equal(rememberedLoad(null, 9000.4), 9000);
  assert.equal(rememberedLoad('3000', 9000), 9000);
  assert.equal(rememberedLoad('9000', 177), 6300);
  assert.equal(rememberedLoad('6300', 177), 4410);
  assert.equal(rememberedLoad('junk', 2500), 2500);
  // A load as long as the remembered one ends at about three quarters, then the bar jumps to the game.
  assert.ok(Math.abs(eased(0, loadPace('9000'), 9000) - 0.76) < 0.01);
  for (const [from, pace, catchUp, to] of [[0, 5000, 0, 0], [0.3, 1500, 300, 0.85], [0.9, 1500, 0, 0.9]]) {
    const plan = barPlan(from, pace, catchUp, to);
    assert.equal(plan.frames[0].offset, 0);
    assert.equal(plan.frames[0].progress, from);
    assert.equal(plan.frames.at(-1).offset, 1);
    if (catchUp) {
      assert.equal(plan.frames[1].progress, to);
      assert.equal(plan.frames[1].offset * plan.duration, catchUp);
    }
    for (let i = 1; i < plan.frames.length; i++) {
      assert.ok(plan.frames[i].offset >= plan.frames[i - 1].offset);
      assert.ok(plan.frames[i].progress >= plan.frames[i - 1].progress);
    }
    assert.ok(plan.frames.at(-1).progress < 0.95);
    // Still moving near the end of the plan, so the bar never looks stuck.
    assert.ok(plan.frames.at(-1).progress > plan.frames.at(-3).progress);
  }
});

test('pack progress counts only complete files across chunk boundaries', async () => {
  const header = Buffer.from(JSON.stringify({
    version: ['1', '2'], deferred: [], entries: [['i', 'a', 2], ['c', 'b', 3], ['i', 'c', 1]],
  }));
  const size = Buffer.alloc(4);
  size.writeUInt32BE(header.length);
  const prefix = Buffer.concat([size, header]);
  const parts = [prefix.subarray(0, 3), prefix.subarray(3, 11), prefix.subarray(11),
    Uint8Array.of(10), Uint8Array.of(11, 12), Uint8Array.of(13, 14, 15)];
  const response = chunks => new Response(new ReadableStream({
    start(controller) {
      for (const part of chunks) controller.enqueue(part);
      controller.close();
    },
  }));
  const counts = [];
  const pack = await readStartupPack(response(parts), prefix.length + 6, 3, n => counts.push(n));
  assert.deepEqual(counts, [1, 2]);
  assert.deepEqual(pack.assets.map(file => [...file.data]), [[10, 11], [12, 13, 14], [15]]);

  const partial = [];
  await assert.rejects(readStartupPack(response(parts.slice(0, -1)), prefix.length + 6, 3, n => partial.push(n)), /Incomplete/);
  assert.deepEqual(partial, [1]);
  await assert.rejects(readStartupPack(response(parts), prefix.length + 6, 4, () => assert.fail()), /file count/);
});
