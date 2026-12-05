// 26 Floors Down. GPLv3 or later.
import { cp, mkdir, readFile, rm, stat, writeFile } from 'node:fs/promises';
import { execFileSync } from 'node:child_process';
import { remoteMusic } from './resources.mjs';
import { fileURLToPath } from 'node:url';
import { parseEnv } from 'node:util';
import path from 'node:path';
import { build } from 'esbuild';
import { rewardedGroups } from './ads.mjs';
import { startupScripts } from './download.mjs';

const here = path.dirname(fileURLToPath(import.meta.url));
const web = path.resolve(here, '../build/dist/webapp');
const dev = process.argv.includes('--dev');
const out = dev ? path.resolve(here, '../build/dev') : path.join(here, 'dist');
const staticDir = path.resolve(here, '../build/static');
const production = process.argv.includes('--production');
let localEnv = {};
if (production) {
  try {
    localEnv = parseEnv(await readFile(path.join(here, '.env.local'), 'utf8'));
  } catch (error) {
    if (error.code !== 'ENOENT') throw error;
  }
}
let groups;
try {
  groups = rewardedGroups({ ...localEnv, ...process.env }, production);
} catch (error) {
  console.error(error.message);
  process.exit(1);
}
const page = await readFile(path.join(web, 'index.html'), 'utf8');
const version = JSON.parse(page.match(/main\((\[[^\]]+\])\)/)[1]);
const manifest = await readFile(path.join(web, 'assets/preload.txt'), 'utf8');
const external = process.env.TOSS_STATIC_BASE_URL;
const musicBase = process.env.TOSS_MUSIC_BASE_URL;
if (external && musicBase) throw new Error('Choose one external asset base');
for (const base of [external, musicBase]) {
  if (base && (new URL(base).protocol !== 'https:' || !base.endsWith('/')))
    throw new Error('External assets require an HTTPS directory URL ending in /');
}
for (const dir of [out, staticDir]) {
  await rm(dir, { recursive: true, force: true });
  await mkdir(dir, { recursive: true });
}
function pack(files, metadata = {}) {
  const entries = files.map(({type, asset, bytes}) => [type, asset, bytes.length]);
  const header = Buffer.from(JSON.stringify({ entries, ...metadata }));
  const size = Buffer.alloc(4);
  size.writeUInt32BE(header.length);
  return Buffer.concat([size, header, ...files.map(file => file.bytes)]);
}

const startup = [], play = [], deferred = [];
const messages = {};
const glyphs = new Set('�');
for (let cp = 32; cp < 127; cp++) glyphs.add(String.fromCodePoint(cp));
await mkdir(path.join(out, 'messages'));
for (const lang of ['en', 'ko']) {
  const catalog = JSON.parse(await readFile(path.join(web, '../messages', lang + '.json'), 'utf8'));
  const intro = {}, rest = {};
  for (const key of Object.keys(catalog).sort()) {
    const value = catalog[key];
    for (const ch of value) glyphs.add(ch);
    const firstScreen = /^(scenes\.(titlescene|welcomescene|interlevelscene)|windows\.(wnderror|wndsavenotice)|journal\.document\.intros|web\.weblauncher)[.$]/;
    (firstScreen.test(key) ? intro : rest)[key] = value;
  }
  messages[lang] = intro;
  await writeFile(path.join(out, 'messages', lang + '.json'), JSON.stringify(rest));
}

const font = path.join(web, 'assets/fonts/droid_sans.ttf');
await mkdir(path.join(out, 'fonts'));
await cp(font, path.join(out, 'fonts/droid_sans.ttf'));
const codes = [...glyphs].map(ch => ch.codePointAt(0).toString(16)).join(',');
// Keep every name record, so the cut font still carries its copyright, trademark and Apache license notices.
const subset = execFileSync('hb-subset', [font, '--unicodes=' + codes, '--name-IDs=*', '--output-file=-']);
startup.push({type: 'i', asset: 'fonts/startup.ttf', bytes: subset});

for (const line of manifest.trim().split('\n')) {
  const [type, kind, name] = line.split(':');
  const asset = name.replace(/^\//, '');
  if (kind !== 'b' || asset === 'startup-logo.png' || asset === 'fonts/droid_sans.ttf' || asset.startsWith('messages/')) continue;
  const src = path.join(web, 'assets', asset);
  const music = asset.startsWith('music/');
  if (music || /^splashes\/(prison|caves|city|halls|warrior|mage|rogue|huntress|duelist|cleric)\.jpg$/.test(asset)
      || /^environment\/(tiles_(prison|caves|city|halls)|water[1-4])/.test(asset)) {
    const target = path.join(staticDir, asset);
    await mkdir(path.dirname(target), { recursive: true });
    await cp(src, target);
    if (!external && !(musicBase && remoteMusic(asset))) {
      const local = path.join(out, 'static', asset);
      await mkdir(path.dirname(local), { recursive: true });
      await cp(target, local);
    }
    deferred.push(asset);
  } else {
    const firstScreen = /^(gdx\/|fonts\/|splashes\/title\/|interfaces\/(chrome|banners|icons|shadow)\.png$|effects\/fireball-(short|tall)\.png$|sounds\/(click|badge)\.mp3$)/;
    (type === 'c' || firstScreen.test(asset) ? startup : play).push({type, asset, bytes: await readFile(src)});
  }
}
const later = pack(play);
await writeFile(path.join(out, 'play.bin'), later);
await writeFile(path.join(out, 'startup.bin'), pack(startup, {
  version, deferred, messages, play: {size: later.length, paths: play.map(file => file.asset)},
}));
await cp(path.join(web, 'scripts'), path.join(out, 'scripts'), { recursive: true });
const loader = await build({
  stdin: {
    contents: `import { showLoading } from './loading.mjs';
      import { startGameWindow } from './session.mjs';
      window.gameLoading = showLoading(__FILE_COUNT__);
      try { window.gameSession = startGameWindow(); }
      catch (error) { window.gameLoading.failed(error); }`,
    resolveDir: here,
  },
  define: { __FILE_COUNT__: String(startup.length + startupScripts.length + 1) },
  bundle: true, minify: true, write: false, charset: 'utf8', target: ['safari15', 'chrome100'],
});
const template = await readFile(path.join(here, 'index.html'), 'utf8');
await cp(path.join(here, 'closed.html'), path.join(out, 'closed.html'));
const preloads = startupScripts.map(path => `<link rel="preload" as="script" href="./${path}">`).join('\n');
await writeFile(path.join(out, 'index.html'), template.replace('<!-- startup scripts -->', preloads)
    .replace('/* inline-loader */', () => loader.outputFiles[0].text));
await cp(path.resolve(here, '../../LICENSE.txt'), path.join(out, 'LICENSE.txt'));
const notices = ['@apps-in-toss/web-framework', '@webview-bridge/web', '@webview-bridge/utils', '@noble/hashes', 'semver', 'valibot'];
await mkdir(path.join(out, 'licenses'));
// Notices of the game runtime compiled into game.js and the scripts/ folder.
const legal = path.resolve(here, '../../docs/licenses');
await cp(path.join(legal, 'toss-README.md'), path.join(out, 'licenses', 'README.md'));
for (const name of ['Apache-2.0.txt', 'FreeType.txt', 'Emscripten.txt', 'howler.js.txt',
    'libgdx-AUTHORS.txt', 'libgdx-CC-LICENSE.txt', 'libgdx-THIRDPARTY.txt']) {
  await cp(path.join(legal, name), path.join(out, 'licenses', name));
}
for (const name of notices) {
  await cp(path.join(here, 'node_modules', name, name === 'valibot' ? 'LICENSE.md' : 'LICENSE'),
      path.join(out, 'licenses', name.replace('@', '').replace('/', '-') + '.txt'));
}
await build({ entryPoints: [path.join(web, 'game.js')], outfile: path.join(out, 'game.js'), minify: true, target: 'es2020' });
await build({
  absWorkingDir: here,
  entryPoints: [path.join(here, 'host.mjs')], outfile: path.join(out, 'host.js'),
  alias: dev ? { '@apps-in-toss/web-framework': '@apps-in-toss/devtools/mock/3x' } : {},
  bundle: true, minify: true, target: ['safari15', 'chrome100'],
  define: {
    __ASSET_COUNT__: String(startup.length),
    __PACK_SIZE__: String((await stat(path.join(out, 'startup.bin'))).size),
    __AD_GROUPS__: JSON.stringify(groups),
    __STATIC_BASE__: JSON.stringify(external || './static/'),
    __MUSIC_BASE__: JSON.stringify(musicBase || null),
  },
});
console.log(`First screen: ${startup.length} files. Gameplay: ${play.length} files. Streaming: ${deferred.length} files.`);
