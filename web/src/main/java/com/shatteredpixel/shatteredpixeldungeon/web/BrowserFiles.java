/* 26 Floors Down. Copyright (C) 2026 contributors. GPLv3 or later. */
package com.shatteredpixel.shatteredpixeldungeon.web;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.github.xpenatan.gdx.teavm.backends.web.*;
import com.github.xpenatan.gdx.teavm.backends.web.filesystem.*;
import com.github.xpenatan.gdx.teavm.backends.web.dom.typedarray.TypedArrays;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import org.teavm.jso.core.JSPromise;
import org.teavm.jso.JSObject;
import org.teavm.jso.JSBody;
import org.teavm.jso.typedarrays.Int8Array;

final class BrowserFiles extends WebFiles implements Messages.Catalog {
    private final AssetStorage internalAssets = new AssetStorage();
    private final AssetStorage classpathAssets = new AssetStorage();
    BrowserFiles(WebApplicationConfiguration config, boolean tutorial) {
        super(config, null);
        internalStorage = internalAssets;
        classpathStorage = classpathAssets;
        localStorage = tutorial ? new MemoryFileStorage() : new SavedFiles();
    }

    private static final class AssetStorage extends MemoryFileStorage {
        void install(FileHandle file, Int8Array data) {
            // The backend registers parent directories and uses this array directly.
            byte[] bytes = data.copyToJavaArray();
            writeInternal((WebFileHandle) file, bytes, false, bytes.length);
        }
    }

    @Override public FileHandle internal(String path) {
        FileHandle handle = super.internal(path);
        if (deferred(path) && !handle.exists()) {
            Int8Array data = cached(path);
            if (data == null) data = fetch(path).await();
            internalAssets.install(handle, data);
        }
        return handle;
    }

    @Override public String message(String language, String key) {
        if (needsCatalog(language, key)) loadCatalog(language).await();
        return lookup(language, key);
    }

    @JSBody(params = {"lang", "key"}, script = "return window.tossGame.needsCatalog(lang,key);")
    private static native boolean needsCatalog(String lang, String key);
    @JSBody(params = "lang", script = "return window.tossGame.loadCatalog(lang);")
    private static native JSPromise<JSObject> loadCatalog(String lang);
    @JSBody(params = {"lang", "key"}, script = "return window.tossGame.message(lang,key);")
    private static native String lookup(String lang, String key);

    @JSBody(params = "path", script = "return window.tossGame.deferred(path);")
    private static native boolean deferred(String path);
    @JSBody(params = "path", script = "return window.tossGame.cached(path);")
    private static native Int8Array cached(String path);
    @JSBody(params = "path", script = "return window.tossGame.readAsset(path);")
    private static native JSPromise<Int8Array> fetch(String path);

    static final class Startup extends ApplicationAdapter {
        @Override public void create() {
            WebApplication app = WebApplication.get();
            BrowserFiles files = new BrowserFiles(app.getConfig(), WebLauncher.tutorial);
            Gdx.files = files;
            int count = count();
            for (int i = 0; i < count; i++) {
                if (classpath(i)) files.classpathAssets.install(files.classpath(path(i)), bytes(i));
                else files.internalAssets.install(files.internal(path(i)), bytes(i));
            }
            release();
            app.setPreloadReady();
        }
        @JSBody(script = "return window.tossGame.assets.length;") static native int count();
        @JSBody(params = "i", script = "return window.tossGame.assets[i].type === 'c';") static native boolean classpath(int i);
        @JSBody(params = "i", script = "return window.tossGame.assets[i].path;") static native String path(int i);
        @JSBody(params = "i", script = "return window.tossGame.assets[i].data;") static native Int8Array bytes(int i);
        @JSBody(script = "delete window.tossGame.assets;") static native void release();
    }

    private static final class SavedFiles extends MemoryFileStorage {
        SavedFiles() {
            int count = count();
            for (int i = 0; i < count; i++) {
                Int8Array bytes = row(i);
                if (bytes == null) putFolderInternal(key(i), false);
                else putFileInternal(key(i), bytes.copyToJavaArray(), false);
            }
            release();
        }
        @Override protected void putFile(String key, FileData data) {
            put(key, data.isDirectory() ? null : TypedArrays.getInt8Array(data.getBytes()));
        }
        @Override protected void removeFile(String key) { remove(key); }

        @JSBody(script = "return window.tossGame.files.keys.length;") static native int count();
        @JSBody(params = "i", script = "return window.tossGame.files.keys[i];") static native String key(int i);
        @JSBody(params = "i", script = "return window.tossGame.files.rows[i];") static native Int8Array row(int i);
        @JSBody(script = "delete window.tossGame.files.keys; delete window.tossGame.files.rows;") static native void release();
        @JSBody(params = {"key","bytes"}, script = "window.tossGame.files.put(key,bytes);") static native void put(String key, Int8Array bytes);
        @JSBody(params = "key", script = "window.tossGame.files.remove(key);") static native void remove(String key);
    }
}
