// 26 Floors Down. GPLv3 or later.
// Host bookkeeping lives outside /game/ and is never mounted as a game file.
// A byte value is also readable by older builds of the virtual filesystem.
const ownerKey = '/.26fd-window/';

function openDatabase() {
  return new Promise((resolve, reject) => {
    const opening = indexedDB.open('26-floors-down-files', 1);
    opening.onupgradeneeded = () => opening.result.createObjectStore('files');
    opening.onerror = () => reject(opening.error);
    opening.onsuccess = () => resolve(opening.result);
  });
}

function claimFiles(db, session) {
  return new Promise((resolve, reject) => {
    const tx = db.transaction('files', 'readwrite');
    const store = tx.objectStore('files');
    const keys = store.getAllKeys();
    const rows = store.getAll();
    rows.onsuccess = () => {
      // A slow or frozen launch must not reclaim ownership after a newer one.
      if (session.current()) store.put(new TextEncoder().encode(session.id), ownerKey);
      else tx.abort();
    };
    tx.onabort = () => { db.close(); reject(tx.error || new Error('Game window replaced')); };
    tx.oncomplete = () => {
      const index = keys.result.indexOf(ownerKey);
      if (index !== -1) {
        keys.result.splice(index, 1);
        rows.result.splice(index, 1);
      }
      resolve({keys: keys.result, rows: rows.result});
    };
  });
}

// Puts the native copy into a store that is still empty and still ours.
function restoreFiles(db, session, restored) {
  return new Promise(resolve => {
    const tx = db.transaction('files', 'readwrite');
    const store = tx.objectStore('files');
    const owner = store.get(ownerKey);
    const keys = store.getAllKeys();
    keys.onsuccess = () => {
      const mine = owner.result && new TextDecoder().decode(owner.result) === session.id;
      if (!session.current() || !mine || keys.result.some(key => key !== ownerKey)) {
        tx.abort();
        return;
      }
      for (const [key, value] of restored) store.put(value, key);
    };
    tx.onabort = () => resolve(false);
    tx.oncomplete = () => resolve(true);
  });
}

export async function openGameFiles(session, onFailure, backup = null) {
  if (backup) backup.load();
  const db = await openDatabase();
  let {keys, rows} = await claimFiles(db, session);
  let restored = false;
  if (backup) {
    // Only an empty store waits for the copy. Other launches read it in the background.
    if (!keys.length && await backup.ready()) {
      const saved = await backup.restoreFiles();
      if (saved && await restoreFiles(db, session, saved)) {
        keys = [...saved.keys()];
        rows = [...saved.values()];
        restored = true;
      }
    }
    backup.track(keys, rows, restored);
  }
  return {keys, rows, restored, ...gameWrites(db, session, onFailure, backup ? writes => backup.committed(writes) : null)};
}

// A reward receipt and the matching game/floor must reach disk before gameplay resumes.
export function gameWrites(db, session, onFailure, onCommitted = null) {
  let pending, failed = false;
  function commit(batch) {
    const {writes, ticket} = batch;
    function fail(error) {
      if (ticket) ticket.state = 'failed';
      else { failed = true; onFailure(error); }
    }
    let tx;
    try {
      tx = db.transaction('files', 'readwrite');
      const store = tx.objectStore('files');
      const owner = store.get(ownerKey);
      let replaced = false;
      // The check and every put/delete use the same transaction as each other,
      // serialized against the new window's claim and snapshot.
      owner.onsuccess = () => {
        if (!session.current() || !owner.result || new TextDecoder().decode(owner.result) !== session.id) {
          replaced = true;
          tx.abort();
          return;
        }
        for (const [key, value] of writes) {
          if (value === undefined) store.delete(key); else store.put(value, key);
        }
      };
      tx.onabort = () => {
        if (replaced) {
          failed = true;
          if (ticket) ticket.state = 'failed';
          session.retire();
        } else fail(tx.error);
      };
      tx.oncomplete = () => {
        if (ticket) ticket.state = 'saved';
        if (onCommitted) onCommitted(writes);
      };
    } catch (error) {
      if (tx) {
        tx.onabort = null;
        try { tx.abort(); } catch { /* Already inactive. */ }
      }
      fail(error);
    }
  }
  function batch() {
    if (failed) throw new Error('Game storage unavailable');
    if (!pending) {
      const next = pending = {writes: new Map()};
      // Files written by one synchronous update commit atomically. Snapshot
      // the final value per key, including removals, for an exact retry.
      queueMicrotask(() => {
        pending = undefined;
        commit(next);
      });
    }
    return pending;
  }
  return {
    put(key, bytes) { batch().writes.set(key, bytes === null ? null : bytes.slice()); },
    remove(key) { batch().writes.set(key, undefined); },
    confirmRewardSave() {
      const current = batch();
      return current.ticket ??= {
        state: 'pending',
        retry() {
          if (this.state !== 'failed' || failed) return;
          this.state = 'pending';
          commit(current);
        },
      };
    },
  };
}
