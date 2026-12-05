// 26 Floors Down. GPLv3 or later.
import { readStartupPack } from './download.mjs';

export function remoteMusic(path) {
  return path.startsWith('music/') && path !== 'music/theme_1.mp3';
}

// Share in-flight reads between a background warmup and the first scene needing
// the data. A failed warmup leaves the next foreground request free to retry.
function onceLoaded(load) {
  let pending;
  return () => pending ??= load().catch(error => {
    pending = undefined;
    throw error;
  });
}

export function gameResources(game, staticBase, musicBase, request = fetch) {
  const staged = new Set(game.play.paths);
  const separate = new Set(game.deferred.filter(path => !path.startsWith('music/')));
  // Dictionaries have no inherited keys, including for misses during superclass lookup.
  const dictionary = values => Object.assign(Object.create(null), values);
  const hot = new Map(Object.entries(game.messages).map(([lang, values]) => [lang, dictionary(values)]));
  const catalogs = new Map();
  const loaders = new Map();
  let play;
  const loadPlay = onceLoaded(async () => {
    const pack = await readStartupPack(await request('./play.bin'), game.play.size, staged.size, () => {});
    play = new Map(pack.assets.map(asset => [asset.path, asset.data]));
    return play;
  });
  function loadCatalog(lang) {
    if (!loaders.has(lang)) loaders.set(lang, onceLoaded(async () => {
      const response = await request('./messages/' + lang + '.json');
      if (!response.ok) throw new Error('Could not load messages for ' + lang);
      const catalog = await response.json();
      catalogs.set(lang, dictionary(catalog));
      return catalog;
    }));
    return loaders.get(lang)();
  }
  function assetUrl(path) {
    const base = musicBase && remoteMusic(path) ? musicBase : staticBase;
    return new URL(path, new URL(base, location.href)).href;
  }
  return {
    assetUrl, loadCatalog,
    needsCatalog: (lang, key) => hot.get(lang)[key] === undefined && !catalogs.has(lang),
    message: (lang, key) => hot.get(lang)[key] ?? catalogs.get(lang)?.[key] ?? null,
    deferred: path => staged.has(path) || separate.has(path) || path === 'fonts/droid_sans.ttf',
    cached: path => play?.get(path) ?? null,
    playLoaded: () => !!play,
    async readAsset(path) {
      if (staged.has(path)) return (await loadPlay()).get(path);
      const url = path === 'fonts/droid_sans.ttf' ? './' + path : assetUrl(path);
      const response = await request(url);
      if (!response.ok) throw new Error('Could not load ' + path);
      return new Int8Array(await response.arrayBuffer());
    },
    warm(lang) { return Promise.all([loadPlay(), loadCatalog(lang)]); },
  };
}
