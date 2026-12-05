// 26 Floors Down. GPLv3 or later.
export const startupScripts = ['game.js', 'scripts/gdx.wasm.js', 'scripts/freetype.js', 'scripts/howler.js'];

function loadScript(path) {
  return new Promise((resolve, reject) => {
    const script = document.createElement('script');
    script.onload = resolve;
    script.onerror = () => reject(new Error('Could not load ' + path));
    script.src = './' + path;
    document.head.appendChild(script);
  });
}

// Count each manifest entry when its final byte arrives, including when a
// chunk straddles several files. Keep one buffer for the Java asset views.
export async function readStartupPack(response, packSize, assetCount, filesLoaded) {
  if (!response.ok) throw new Error('Could not load startup.bin');
  const bytes = new Int8Array(packSize);
  let received = 0, complete = 0;
  let header, assets;
  function append(chunk) {
    bytes.set(chunk, received);
    received += chunk.byteLength;
    if (!header && received >= 4) {
      const headerEnd = 4 + new DataView(bytes.buffer).getUint32(0);
      if (headerEnd > packSize) throw new Error('Invalid startup manifest size');
      if (received < headerEnd) return;
      header = JSON.parse(new TextDecoder().decode(bytes.subarray(4, headerEnd)));
      let offset = headerEnd;
      if (header.entries.length !== assetCount) throw new Error('Unexpected startup file count');
      assets = header.entries.map(([type, path, size]) => {
        if (!Number.isSafeInteger(size) || size < 0) throw new Error('Invalid startup file size');
        const data = bytes.subarray(offset, offset + size);
        offset += size;
        return { type, path, data };
      });
      if (offset !== packSize) throw new Error('Startup manifest does not match pack size');
    }
    if (!assets) return;
    const previous = complete;
    while (complete < assets.length) {
      const file = assets[complete].data;
      if (file.byteOffset + file.byteLength > received) break;
      complete++;
    }
    if (complete > previous) filesLoaded(complete - previous);
  }

  if (response.body?.getReader) {
    const reader = response.body.getReader();
    try {
      for (;;) {
        const { done, value } = await reader.read();
        if (done) break;
        append(value);
      }
    } finally {
      reader.releaseLock();
    }
  } else {
    append(new Uint8Array(await response.arrayBuffer()));
  }
  if (received !== packSize || !header) throw new Error('Incomplete startup pack');
  return { ...header, assets };
}

export async function downloadGame(response, packSize, assetCount, filesLoaded) {
  const pack = response.then(value => readStartupPack(value, packSize, assetCount, filesLoaded));
  const scripts = startupScripts.map(async path => {
    await loadScript(path);
    filesLoaded(1);
  });
  const [game] = await Promise.all([pack, ...scripts]);
  performance.mark('26fd-downloaded');
  return game;
}
