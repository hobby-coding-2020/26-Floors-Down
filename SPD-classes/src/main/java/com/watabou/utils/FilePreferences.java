/* Shadow Pixel Dungeon. Copyright (C) 2026 contributors. GPLv3 or later. */
package com.watabou.utils;

import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.utils.GdxRuntimeException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

/** File-backed preferences using the supplied guarded handle for every disk operation. */
public final class FilePreferences implements Preferences {
    private final FileHandle file;
    private final Map<String, Object> values = new HashMap<>();
    public FilePreferences(FileHandle file) throws IOException {
        this.file = file;
        if (file.exists()) {
            Properties stored = new Properties();
            try (InputStream in = file.read()) { stored.load(in); }
            for (String key : stored.stringPropertyNames()) {
                String value = stored.getProperty(key);
                if (value.length() < 2 || value.charAt(1) != ':') throw new IOException("Invalid practice preference");
                String data = value.substring(2);
                try {
                    switch (value.charAt(0)) {
                        case 'b': values.put(key, Boolean.valueOf(data)); break;
                        case 'i': values.put(key, Integer.valueOf(data)); break;
                        case 'l': values.put(key, Long.valueOf(data)); break;
                        case 'f': values.put(key, Float.valueOf(data)); break;
                        case 's': values.put(key, data); break;
                        default: throw new IOException("Invalid practice preference type");
                    }
                } catch (IllegalArgumentException e) { throw new IOException("Invalid practice preference", e); }
            }
        }
    }
    @Override public synchronized Preferences putBoolean(String key, boolean value) { values.put(key, value); return this; }
    @Override public synchronized Preferences putInteger(String key, int value) { values.put(key, value); return this; }
    @Override public synchronized Preferences putLong(String key, long value) { values.put(key, value); return this; }
    @Override public synchronized Preferences putFloat(String key, float value) { values.put(key, value); return this; }
    @Override public synchronized Preferences putString(String key, String value) { values.put(key, value); return this; }
    @Override public synchronized Preferences put(Map<String, ?> entries) {
        for (Map.Entry<String, ?> entry : entries.entrySet()) {
            Object v = entry.getValue();
            if (!(v instanceof Boolean || v instanceof Integer || v instanceof Long || v instanceof Float || v instanceof String)) {
                throw new IllegalArgumentException("Unsupported preference type");
            }
            values.put(entry.getKey(), v);
        }
        return this;
    }
    @Override public boolean getBoolean(String key) { return getBoolean(key, false); }
    @Override public int getInteger(String key) { return getInteger(key, 0); }
    @Override public long getLong(String key) { return getLong(key, 0); }
    @Override public float getFloat(String key) { return getFloat(key, 0); }
    @Override public String getString(String key) { return getString(key, ""); }
    @Override public synchronized boolean getBoolean(String key, boolean fallback) { return values.containsKey(key) ? (Boolean)values.get(key) : fallback; }
    @Override public synchronized int getInteger(String key, int fallback) { return values.containsKey(key) ? (Integer)values.get(key) : fallback; }
    @Override public synchronized long getLong(String key, long fallback) { return values.containsKey(key) ? (Long)values.get(key) : fallback; }
    @Override public synchronized float getFloat(String key, float fallback) { return values.containsKey(key) ? (Float)values.get(key) : fallback; }
    @Override public synchronized String getString(String key, String fallback) { return values.containsKey(key) ? (String)values.get(key) : fallback; }
    @Override public synchronized Map<String, ?> get() { return new HashMap<>(values); }
    @Override public synchronized boolean contains(String key) { return values.containsKey(key); }
    @Override public synchronized void clear() { values.clear(); }
    @Override public synchronized void remove(String key) { values.remove(key); }
    @Override public synchronized void flush() {
        Properties stored = new Properties();
        for (Map.Entry<String, Object> entry : values.entrySet()) {
            Object value = entry.getValue();
            String type = value instanceof Boolean ? "b:" : value instanceof Integer ? "i:"
                    : value instanceof Long ? "l:" : value instanceof Float ? "f:" : "s:";
            stored.setProperty(entry.getKey(), type + value);
        }
        try (OutputStream out = file.write(false)) { stored.store(out, null); }
        catch (IOException e) { throw new GdxRuntimeException("Cannot save practice preferences", e); }
    }
}
