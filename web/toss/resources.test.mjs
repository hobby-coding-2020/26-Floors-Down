// 26 Floors Down. GPLv3 or later.
import assert from 'node:assert/strict';
import test from 'node:test';
import { gameResources, remoteMusic } from './resources.mjs';

const header = Buffer.from(JSON.stringify({entries: [['i', 'sprites/rat.png', 2]]}));
const length = Buffer.alloc(4);
length.writeUInt32BE(header.length);
const pack = Buffer.concat([length, header, Buffer.from([5, 17])]);
const game = {
  play: {size: pack.length, paths: ['sprites/rat.png']}, deferred: ['splashes/prison.jpg', 'music/theme_1.mp3'],
  messages: {ko: {enter: '입장'}, en: {enter: 'Enter'}},
};

test('intro needs no secondary requests and demand joins the active warmup', async () => {
  const reads = [];
  let finishPack;
  const resources = gameResources(game, './static/', null, async url => {
    reads.push(url);
    if (url.endsWith('play.bin')) return new Promise(resolve => { finishPack = () => resolve(new Response(pack)); });
    return Response.json({heal: '치유'});
  });
  assert.equal(resources.needsCatalog('ko', 'enter'), false);
  assert.equal(resources.message('ko', 'enter'), '입장');
  assert.equal(resources.needsCatalog('ko', 'heal'), true);
  assert.deepEqual(reads, []);
  const warm = resources.warm('ko');
  const next = resources.readAsset('sprites/rat.png');
  await resources.loadCatalog('ko');
  assert.equal(resources.message('ko', 'heal'), '치유');
  assert.equal(resources.message('ko', 'constructor'), null);
  assert.equal(resources.needsCatalog('en', 'heal'), true);
  assert.equal(resources.playLoaded(), false);
  finishPack();
  await warm;
  assert.deepEqual([...await next], [5, 17]);
  assert.equal(resources.cached('sprites/rat.png'), await next);
  assert.equal(resources.playLoaded(), true);
  assert.deepEqual(reads, ['./play.bin', './messages/ko.json']);
});

test('failed speculative loads can be retried by the scene that needs them', async () => {
  let online = false;
  const resources = gameResources(game, './static/', null, async url => {
    if (!online) throw new Error('offline');
    return url.endsWith('.bin') ? new Response(pack) : Response.json({reset: 'Reset'});
  });
  await assert.rejects(resources.warm('en'), /offline/);
  assert.equal(resources.needsCatalog('en', 'reset'), true);
  online = true;
  await resources.warm('en');
  assert.equal(resources.message('en', 'reset'), 'Reset');
  assert.equal(resources.playLoaded(), true);
});

test('only the title stays local when a separate music host is configured', () => {
  assert.equal(remoteMusic('music/theme_1.mp3'), false);
  assert.equal(remoteMusic('music/theme_finale.m4a'), true);
  assert.equal(remoteMusic('music/sewers_tense.m4a'), true);
  assert.equal(remoteMusic('environment/tiles_halls.png'), false);
});
