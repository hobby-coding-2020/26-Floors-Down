// 26 Floors Down. GPLv3 or later.
// Toss's native Storage keeps a copy of the game files and preferences. iOS
// deletes a WebView's IndexedDB and localStorage after seven days of app use
// without a visit, and a new web origin for the mini-app hides them. The
// native copy survives both. IndexedDB stays the working store with its atomic
// reward saves; the copy is restored only into an empty one.

const MANIFEST = '26fd:files';
const PREFS = '26fd:prefs';
const USER = '26fd:user';
export const PREF_PREFIX = 'pref:26-floors-down:';
// Checkpoints can commit every second. The copy follows at most this often,
// and at once when the game goes to the background.
const INTERVAL_MS = 5000;
const RETRY_MS = [5000, 30000, 120000];
// Only a launch that may restore waits for the stored list, and at most this long.
const RESTORE_WAIT_MS = 3000;
const LOAD_TIMEOUT_MS = 30000;
const RESTORE_TIMEOUT_MS = 15000;

const slotKey = (slot, path) => `26fd:file:${slot}:${path}`;
const view = bytes => new Uint8Array(bytes.buffer, bytes.byteOffset, bytes.byteLength);
export const browserTimers = {
  setTimeout: (callback, ms) => setTimeout(callback, ms),
  clearTimeout: id => clearTimeout(id),
  now: () => performance.now(),
};

export function toBase64(bytes) {
  const data = view(bytes);
  let text = '';
  for (let i = 0; i < data.length; i += 0x8000) text += String.fromCharCode.apply(null, data.subarray(i, i + 0x8000));
  return btoa(text);
}

export function fromBase64(text) {
  const raw = atob(text);
  const bytes = new Int8Array(raw.length);
  for (let i = 0; i < raw.length; i++) bytes[i] = raw.charCodeAt(i);
  return bytes;
}

function within(promise, ms, timers) {
  let timer;
  return Promise.race([
    promise,
    new Promise((_, reject) => { timer = timers.setTimeout(() => reject(new Error('Native storage timed out')), ms); }),
  ]).finally(() => timers.clearTimeout(timer));
}

function batchSupported(fn) {
  try { return typeof fn === 'function' && (typeof fn.isSupported !== 'function' || fn.isSupported()); }
  catch { return false; }
}

/**
 * storage: the SDK's Storage. digest: bytes to a hex string. current: whether
 * this window still owns the game. prefs: the browser's localStorage.
 */
export function nativeBackup({storage, digest, current, prefs, timers = browserTimers}) {
  let manifest = null, prefsText = null, loaded = false;
  // path -> {bytes, digest} for a file, null for a folder.
  let files = null;
  const dirty = new Set();
  let garbage = [], prefsDirty = false, filesEnabled = false;
  let running = false, again = false, waiting = false, failures = 0, lastRun = -Infinity, stopped = false;
  let background = false;
  let loading = null, quick = null, launchEmpty = false, restoredAtLaunch = false, prefsBlocked = false;

  async function getAll(keys) {
    if (batchSupported(storage.getItems)) return storage.getItems(keys);
    const values = await Promise.all(keys.map(key => storage.getItem(key)));
    return Object.fromEntries(keys.map((key, i) => [key, values[i]]));
  }
  async function setAll(values) {
    const keys = Object.keys(values);
    if (!keys.length) return;
    if (batchSupported(storage.setItems)) await storage.setItems(values);
    else await Promise.all(keys.map(key => storage.setItem(key, values[key])));
  }
  async function removeAll(keys) {
    await Promise.all(keys.map(key => storage.removeItem(key)));
  }

  function hasPrefs() {
    for (let i = 0; i < prefs.length; i++) if (prefs.key(i)?.startsWith(PREF_PREFIX)) return true;
    return false;
  }

  function start() {
    if (filesEnabled || !files || !loaded) return;
    // An empty store must not erase a copy it could not restore.
    if (launchEmpty && !restoredAtLaunch && Object.values(manifest.files).some(Boolean)) return;
    filesEnabled = true;
    for (const [path, entry] of files) {
      const old = manifest.files[path];
      if (entry === null ? old !== 0 : !old || old[2] !== entry.digest) dirty.add(path);
    }
    for (const path of Object.keys(manifest.files)) if (!files.has(path)) dirty.add(path);
  }

  function snapshotPrefs() {
    const values = {};
    for (let i = 0; i < prefs.length; i++) {
      const key = prefs.key(i);
      if (key && key.startsWith(PREF_PREFIX)) values[key] = prefs.getItem(key);
    }
    return values;
  }

  async function syncOnce() {
    if (!current()) { stopped = true; return; }
    if (prefsDirty && !prefsBlocked) {
      prefsDirty = false;
      const text = JSON.stringify(snapshotPrefs());
      if (text !== prefsText) {
        try { await storage.setItem(PREFS, text); }
        catch (error) { prefsDirty = true; throw error; }
        prefsText = text;
      }
    }
    if (!filesEnabled) return;
    // Slots dropped by the stored list go before any slot is written again.
    if (garbage.length) {
      await removeAll(garbage);
      garbage = [];
    }
    if (!dirty.size) return;
    const paths = [...dirty];
    dirty.clear();
    try {
      // Read every value before the first await, so the copy is one committed state.
      const next = {...manifest.files}, values = {}, obsolete = [];
      for (const path of paths) {
        const entry = files.get(path), old = manifest.files[path];
        if (entry && old && old[2] === entry.digest) continue;
        if (entry === undefined || entry === null) {
          if (entry === undefined) delete next[path]; else next[path] = 0;
          if (old) obsolete.push(slotKey(0, path), slotKey(1, path));
        } else {
          // The new bytes take the slot the stored list does not use; the old
          // slot goes once the list names the new one.
          const slot = old ? 1 - old[0] : 0;
          values[slotKey(slot, path)] = toBase64(entry.bytes);
          next[path] = [slot, entry.bytes.length, entry.digest];
          if (old) obsolete.push(slotKey(old[0], path));
        }
      }
      await setAll(values);
      if (!current()) { stopped = true; return; }
      const written = {v: 1, files: next, garbage: obsolete};
      await storage.setItem(MANIFEST, JSON.stringify(written));
      manifest = written;
    } catch (error) {
      for (const path of paths) dirty.add(path);
      throw error;
    }
    if (manifest.garbage.length) {
      garbage = manifest.garbage;
      await removeAll(garbage);
      garbage = [];
    }
  }

  async function run() {
    running = true;
    again = false;
    lastRun = timers.now();
    let failed = false;
    try {
      await syncOnce();
      failures = 0;
    } catch {
      failed = true;
      failures++;
    }
    running = false;
    if (failed) {
      // What was not copied stays marked and goes with the retry.
      waiting = true;
      timers.setTimeout(() => { waiting = false; request(true); }, RETRY_MS[Math.min(failures, RETRY_MS.length) - 1]);
    } else if (again) {
      request();
    }
  }

  let throttle = null;
  const work = () => (prefsDirty && !prefsBlocked) || (filesEnabled && (dirty.size > 0 || garbage.length > 0));

  function request(now = false) {
    if (!loaded || stopped || waiting) return;
    if (!running && !work()) return;
    if (running) { again = true; return; }
    const wait = now || background ? 0 : lastRun + INTERVAL_MS - timers.now();
    if (wait <= 0) {
      if (throttle !== null) { timers.clearTimeout(throttle); throttle = null; }
      run();
    } else if (throttle === null) {
      throttle = timers.setTimeout(() => { throttle = null; request(true); }, wait);
    }
  }

  const backup = {
    /** Reads the stored list and preferences once. Never rejects. */
    load() {
      loading ??= (async () => {
        let values;
        try { values = await within(getAll([MANIFEST, PREFS]), LOAD_TIMEOUT_MS, timers); }
        catch { return false; }
        let list = null;
        // A list that does not parse protects nothing and is replaced.
        try { list = values[MANIFEST] == null ? null : JSON.parse(values[MANIFEST]); }
        catch { list = null; }
        manifest = list && list.v === 1 && list.files && typeof list.files === 'object'
            ? list : {v: 1, files: {}, garbage: []};
        garbage = Array.isArray(manifest.garbage) ? manifest.garbage : [];
        prefsText = typeof values[PREFS] === 'string' ? values[PREFS] : null;
        loaded = true;
        // Preferences already here are compared with the copy once.
        if (hasPrefs()) prefsDirty = true;
        start();
        request();
        return true;
      })();
      return loading;
    },

    /** The stored list within three seconds, for a launch that may restore from it. */
    ready() {
      quick ??= Promise.race([backup.load(),
        new Promise(resolve => timers.setTimeout(() => resolve(false), RESTORE_WAIT_MS))]);
      return quick;
    },

    /** The stored files, verified against the list, or null when any is missing or damaged. */
    async restoreFiles() {
      if (!loaded) return null;
      const entries = Object.entries(manifest.files);
      if (!entries.some(([, entry]) => entry)) return null;
      try {
        const keys = entries.filter(([, entry]) => entry).map(([path, [slot]]) => slotKey(slot, path));
        const values = await within(getAll(keys), RESTORE_TIMEOUT_MS, timers);
        const restored = new Map();
        for (const [path, entry] of entries) {
          if (!entry) { restored.set(path, null); continue; }
          const [slot, size, hash] = entry;
          const text = values[slotKey(slot, path)];
          if (typeof text !== 'string') return null;
          const bytes = fromBase64(text);
          if (bytes.length !== size || digest(view(bytes)) !== hash) return null;
          restored.set(path, bytes);
        }
        return restored;
      } catch {
        return null;
      }
    },

    hasPrefs,

    /**
     * Restores the preferences when the browser has none. Call before the game reads them,
     * after ready() when hasPrefs() is false.
     */
    restorePrefs() {
      if (hasPrefs()) return false;
      // Defaults the game writes now must not replace a copy that was not read in time.
      if (!loaded) { prefsBlocked = true; return false; }
      if (prefsText == null) return false;
      try {
        for (const [key, value] of Object.entries(JSON.parse(prefsText))) {
          if (key.startsWith(PREF_PREFIX) && typeof value === 'string') prefs.setItem(key, value);
        }
        return true;
      } catch {
        prefsBlocked = true;
        return false;
      }
    },

    /** Starts copying the files the game opened with, now or once the stored list arrives. */
    track(keys, rows, restored) {
      files = new Map();
      keys.forEach((key, i) => {
        const bytes = rows[i];
        files.set(key, bytes == null ? null : {bytes, digest: digest(view(bytes))});
      });
      launchEmpty = !keys.length;
      restoredAtLaunch = restored;
      start();
      request();
    },

    /** One committed IndexedDB batch: path -> bytes, null for a folder, undefined for a removal. */
    committed(writes) {
      if (!files) return;
      for (const [path, bytes] of writes) {
        if (bytes === undefined) files.delete(path);
        else files.set(path, bytes === null ? null : {bytes, digest: digest(view(bytes))});
        dirty.add(path);
      }
      request();
    },

    prefsChanged() {
      prefsDirty = true;
      request();
    },

    /** Whether the stored copy has been read. */
    active() { return loaded; },

    /** In the background each commit is copied at once, before the WebView may be frozen. */
    setBackground(hidden) {
      background = hidden;
      if (hidden) request(true);
    },
  };
  return backup;
}

/**
 * Asks Toss for the player's key for this mini-app and keeps it in native
 * Storage. The game starts whether or not this succeeds.
 */
export async function rememberUser(user, storage, timers = browserTimers, retries = [5000, 30000]) {
  try { if (user.getAnonymousKey.isSupported?.() === false) return null; }
  catch { return null; }
  for (let attempt = 0; ; attempt++) {
    try {
      const key = await user.getAnonymousKey();
      if (!key || key.type !== 'HASH' || typeof key.hash !== 'string' || !key.hash) throw new Error('No user key');
      if (await storage.getItem(USER) !== key.hash) await storage.setItem(USER, key.hash);
      return key.hash;
    } catch {
      if (attempt >= retries.length) return null;
      await new Promise(resolve => timers.setTimeout(resolve, retries[attempt]));
    }
  }
}
