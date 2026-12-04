/*
 * Shadow Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon;

import com.badlogic.gdx.Files;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.files.FileHandle;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.watabou.utils.GameSettings;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

/**
 * Message bundles for headless tests.
 *
 * <p>{@code Messages} initializes itself statically from {@code SPDSettings.language()} and loads its
 * bundles through {@code Gdx.files}, and a test JVM provides neither. The first class to touch
 * {@code Messages} without them fails its static initializer, and every later use in the same JVM
 * then fails with {@code NoClassDefFoundError} — so one unprepared test poisons the whole run rather
 * than only itself. Any test whose subject can reach {@code Messages} calls {@link #ensureLoaded()}
 * first, which is idempotent and safe to call from every such class.
 */
public final class TestMessages {

	private static boolean loaded = false;

	private TestMessages() {
	}

	public static synchronized void ensureLoaded() {
		if (loaded) {
			return;
		}
		GameSettings.set(new MemoryPreferences());
		useLanguage(Languages.ENGLISH);
		loaded = true;
	}

	// The bundles are parsed once and held by Messages, so the file source is only
	// borrowed for the load itself and handed straight back.
	public static void useLanguage( Languages language ) {
		ensureSettings();
		Files previousFiles = Gdx.files;
		Gdx.files = new AssetFiles(messageAssetRoot());
		try {
			Messages.setup(language);
		} finally {
			Gdx.files = previousFiles;
		}
	}

	// useLanguage is also called directly by bilingual assertions, which may run before
	// ensureLoaded in a class that never needed the eager load.
	private static synchronized void ensureSettings() {
		if (!loaded) {
			GameSettings.set(new MemoryPreferences());
		}
	}

	private static File messageAssetRoot() {
		File dir = new File("").getAbsoluteFile();
		while (dir != null) {
			for (String candidate : new String[]{"src/main/assets", "core/src/main/assets"}) {
				File assets = new File(dir, candidate);
				if (new File(assets, "messages").isDirectory()) {
					return assets;
				}
			}
			dir = dir.getParentFile();
		}
		throw new AssertionError("message assets were not found from " + new File("").getAbsolutePath());
	}

	// Only internal() is ever reached, and it resolves straight onto the checked-in
	// message assets. Everything else is deliberately unsupported.
	static class AssetFiles implements Files {

		private final File root;

		AssetFiles( File root ) {
			this.root = root;
		}

		@Override
		public FileHandle getFileHandle( String path, FileType type ) {
			return internal(path);
		}

		@Override
		public FileHandle classpath( String path ) {
			return internal(path);
		}

		@Override
		public FileHandle internal( String path ) {
			return new FileHandle(new File(root, path));
		}

		@Override
		public FileHandle external( String path ) {
			throw new UnsupportedOperationException();
		}

		@Override
		public FileHandle absolute( String path ) {
			return new FileHandle(new File(path));
		}

		@Override
		public FileHandle local( String path ) {
			throw new UnsupportedOperationException();
		}

		@Override
		public String getExternalStoragePath() {
			throw new UnsupportedOperationException();
		}

		@Override
		public boolean isExternalStorageAvailable() {
			return false;
		}

		@Override
		public String getLocalStoragePath() {
			throw new UnsupportedOperationException();
		}

		@Override
		public boolean isLocalStorageAvailable() {
			return false;
		}
	}

	// In-memory stand-in for the settings store Messages reads its language from.
	// Nothing is persisted, and an unset key falls back to the supplied default.
	static class MemoryPreferences implements Preferences {

		private final HashMap<String, Object> values = new HashMap<>();

		@Override
		public Preferences putBoolean( String key, boolean val ) {
			values.put(key, val);
			return this;
		}

		@Override
		public Preferences putInteger( String key, int val ) {
			values.put(key, val);
			return this;
		}

		@Override
		public Preferences putLong( String key, long val ) {
			values.put(key, val);
			return this;
		}

		@Override
		public Preferences putFloat( String key, float val ) {
			values.put(key, val);
			return this;
		}

		@Override
		public Preferences putString( String key, String val ) {
			values.put(key, val);
			return this;
		}

		@Override
		public Preferences put( Map<String, ?> vals ) {
			values.putAll(vals);
			return this;
		}

		@Override
		public boolean getBoolean( String key ) {
			return getBoolean(key, false);
		}

		@Override
		public int getInteger( String key ) {
			return getInteger(key, 0);
		}

		@Override
		public long getLong( String key ) {
			return getLong(key, 0L);
		}

		@Override
		public float getFloat( String key ) {
			return getFloat(key, 0f);
		}

		@Override
		public String getString( String key ) {
			return getString(key, "");
		}

		@Override
		public boolean getBoolean( String key, boolean defValue ) {
			Object value = values.get(key);
			return value instanceof Boolean ? (Boolean)value : defValue;
		}

		@Override
		public int getInteger( String key, int defValue ) {
			Object value = values.get(key);
			return value instanceof Integer ? (Integer)value : defValue;
		}

		@Override
		public long getLong( String key, long defValue ) {
			Object value = values.get(key);
			return value instanceof Long ? (Long)value : defValue;
		}

		@Override
		public float getFloat( String key, float defValue ) {
			Object value = values.get(key);
			return value instanceof Float ? (Float)value : defValue;
		}

		@Override
		public String getString( String key, String defValue ) {
			Object value = values.get(key);
			return value instanceof String ? (String)value : defValue;
		}

		@Override
		public Map<String, ?> get() {
			return values;
		}

		@Override
		public boolean contains( String key ) {
			return values.containsKey(key);
		}

		@Override
		public void clear() {
			values.clear();
		}

		@Override
		public void remove( String key ) {
			values.remove(key);
		}

		@Override
		public void flush() {
		}
	}
}
