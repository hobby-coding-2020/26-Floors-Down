/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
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

package com.watabou.utils;

import com.badlogic.gdx.Files;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.utils.GdxRuntimeException;

import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileFilter;
import java.io.FilenameFilter;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.Reader;
import java.io.Writer;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;

/**
 * Installs a disposable persistence root for one early game bootstrap.
 * <p>
 * This must be installed before game settings, records, saves, or cached persistence handles are
 * read. It is deliberately not a live-profile switching API or a general operating-system sandbox.
 * The trusted preferences factory must use only the validated settings handle it receives; global
 * persistence access fails closed while the factory is running. Descendant symbolic links and
 * lexical filesystem aliases are rejected. Guarded copy and move operations support files only,
 * and reject directory sources or existing directory destinations.
 */
public final class PersistenceIsolation {

	private static final Object LOCK = new Object();

	private static volatile boolean installing;
	private static volatile Scope activeScope;

	private PersistenceIsolation() {
	}

	@FunctionalInterface
	public interface PreferencesFactory {
		Preferences create( FileHandle settingsFile ) throws Exception;
	}

	@FunctionalInterface
	public interface AccessListener {
		void onAccess( Access access, String canonicalPath );
	}

	public enum Access {
		RESOLVE,
		READ,
		WRITE,
		LIST,
		METADATA,
		MKDIR,
		DELETE,
		COPY,
		MOVE,
		FILE
	}

	public static Scope install( File rootDirectory, PreferencesFactory preferencesFactory ) throws IOException {
		return install(rootDirectory, preferencesFactory, (access, path) -> {});
	}

	public static Scope install( File rootDirectory, PreferencesFactory preferencesFactory,
			AccessListener accessListener ) throws IOException {
		if (rootDirectory == null || preferencesFactory == null || accessListener == null) {
			throw new NullPointerException("persistence isolation arguments must not be null");
		}

		synchronized (LOCK) {
			if (installing || activeScope != null) {
				throw new IllegalStateException("a persistence isolation scope is already active");
			}
			installing = true;
			IsolationState state = null;
			FileUtils.DefaultFileProperties previousFiles = null;
			Preferences previousPreferences = null;
			boolean previousStateCaptured = false;
			boolean installed = false;
			try {
				previousFiles = FileUtils.captureDefaultFileProperties();
				previousPreferences = GameSettings.capturePreferences();
				previousStateCaptured = true;

				if (!rootDirectory.isAbsolute()) {
					throw new IllegalArgumentException("persistence isolation root must be absolute");
				}
				File root = rootDirectory.getCanonicalFile();
				if (!root.isDirectory()) {
					throw new IllegalArgumentException("persistence isolation root must be an existing directory");
				}
				if (root.getParentFile() == null) {
					throw new IllegalArgumentException("filesystem root cannot be used for persistence isolation");
				}

				state = new IsolationState(root, accessListener);
				FileHandle settingsFile = state.guard(new FileHandle(
						new File(root, GameSettings.DEFAULT_PREFS_FILE)));
				Preferences preferences = preferencesFactory.create(settingsFile);
				if (preferences == null) {
					throw new IllegalArgumentException("preferences factory returned null");
				}

				FileUtils.installIsolatedDefaultFileProperties(root);
				GameSettings.installIsolatedPreferences(preferences);

				Scope scope = new Scope(state, previousFiles, previousPreferences);
				activeScope = scope;
				installed = true;
				return scope;
			} catch (RuntimeException e) {
				throw e;
			} catch (Exception e) {
				throw new IOException("could not install persistence isolation", e);
			} finally {
				if (!installed) {
					activeScope = null;
					if (previousStateCaptured) {
						GameSettings.restorePreferences(previousPreferences);
						FileUtils.restoreDefaultFileProperties(previousFiles);
					}
					if (state != null) state.invalidate();
				}
				installing = false;
			}
		}
	}

	static void checkConfigurationMutation() {
		if (installing || activeScope != null) {
			throw new IllegalStateException("persistence configuration cannot change while isolation is active");
		}
	}

	static void checkSettingsAccess() {
		if (installing) {
			throw new IllegalStateException("global settings are unavailable while persistence isolation is installing");
		}
	}

	static void checkFileAccess( Files.FileType type ) {
		if (installing && type != Files.FileType.Classpath && type != Files.FileType.Internal) {
			throw new IllegalStateException("global files are unavailable while persistence isolation is installing");
		}
	}

	static FileHandle guardFileHandle( Files.FileType type, FileHandle handle ) {
		if (type == Files.FileType.Classpath || type == Files.FileType.Internal) {
			return handle;
		}
		Scope scope = activeScope;
		return scope == null ? handle : scope.state.guard(handle);
	}

	public static final class Scope implements AutoCloseable {

		private final IsolationState state;
		private final FileUtils.DefaultFileProperties previousFiles;
		private final Preferences previousPreferences;
		private boolean closed;

		private Scope( IsolationState state, FileUtils.DefaultFileProperties previousFiles,
				Preferences previousPreferences ) {
			this.state = state;
			this.previousFiles = previousFiles;
			this.previousPreferences = previousPreferences;
		}

		public File rootDirectory() {
			return state.root;
		}

		/**
		 * Returns whether this scope still owns the installed persistence configuration.
		 * Callers must re-check this rather than retaining root access after shutdown.
		 */
		public boolean isActive() {
			synchronized (LOCK) {
				return !closed && activeScope == this && state.valid;
			}
		}

		@Override
		public void close() {
			synchronized (LOCK) {
				if (closed) return;
				if (activeScope != this) {
					throw new IllegalStateException("persistence isolation scopes must close in installation order");
				}
				installing = true;
				try {
					GameSettings.restorePreferences(previousPreferences);
					FileUtils.restoreDefaultFileProperties(previousFiles);
					activeScope = null;
					state.invalidate();
					closed = true;
				} finally {
					installing = false;
				}
			}
		}
	}

	private static final class IsolationState {

		private final File root;
		private final String rootPath;
		private final AccessListener listener;
		private volatile boolean valid = true;

		private IsolationState( File root, AccessListener listener ) {
			this.root = root;
			this.rootPath = root.getPath();
			this.listener = listener;
		}

		private FileHandle guard( FileHandle handle ) {
			if (handle instanceof GuardedFileHandle) {
				GuardedFileHandle guarded = (GuardedFileHandle)handle;
				if (guarded.state == this) {
					guarded.check(Access.RESOLVE);
					return guarded;
				}
				throw new SecurityException("file handle belongs to another persistence isolation scope");
			}
			GuardedFileHandle guarded = new GuardedFileHandle(this, handle);
			guarded.check(Access.RESOLVE);
			return guarded;
		}

		private File check( FileHandle handle, Access access ) {
			if (!valid) {
				throw new IllegalStateException("persistence isolation scope is closed");
			}
			try {
				File unresolved = handle.file();
				if (hasLexicalAlias(unresolved)) {
					throw new SecurityException("persistence path contains a lexical alias: " + unresolved);
				}
				File absolute = unresolved.getAbsoluteFile();
				String absolutePath = absolute.getPath();
				if (!contains(absolutePath)) {
					throw new SecurityException("persistence path escapes isolated root: " + absolutePath);
				}
				checkDescendantAliases(absolute);

				File canonical = absolute.getCanonicalFile();
				String path = canonical.getPath();
				if (!contains(path)) {
					throw new SecurityException("persistence path escapes isolated root: " + path);
				}
				listener.onAccess(access, path);
				return canonical;
			} catch (IOException e) {
				throw new GdxRuntimeException("could not validate isolated persistence path", e);
			}
		}

		private boolean contains( String path ) {
			return path.equals(rootPath) || path.startsWith(rootPath + File.separator);
		}

		private boolean hasLexicalAlias( File file ) {
			String path = file.getPath();
			int segmentStart = 0;
			for (int i = 0; i <= path.length(); i++) {
				if (i == path.length() || path.charAt(i) == File.separatorChar) {
					String segment = path.substring(segmentStart, i);
					if (segment.equals(".") || segment.equals("..")) return true;
					segmentStart = i + 1;
				}
			}
			return false;
		}

		private void checkDescendantAliases( File absolute ) throws IOException {
			String path = absolute.getPath();
			if (path.equals(rootPath)) return;

			String relative = path.substring(rootPath.length() + File.separator.length());
			File current = root;
			int segmentStart = 0;
			for (int i = 0; i <= relative.length(); i++) {
				if (i == relative.length() || relative.charAt(i) == File.separatorChar) {
					current = new File(current, relative.substring(segmentStart, i));
					if (!current.getCanonicalFile().equals(current.getAbsoluteFile())) {
						throw new SecurityException(
								"persistence path uses a symbolic or filesystem alias: " + current);
					}
					segmentStart = i + 1;
				}
			}
		}

		private void invalidate() {
			valid = false;
		}
	}

	private static final class GuardedFileHandle extends FileHandle {

		private final IsolationState state;
		private final FileHandle delegate;

		private GuardedFileHandle( IsolationState state, FileHandle delegate ) {
			super(delegate.file(), delegate.type());
			this.state = state;
			this.delegate = delegate;
		}

		private File check( Access access ) {
			return state.check(delegate, access);
		}

		private FileHandle[] guard( FileHandle[] handles ) {
			FileHandle[] guarded = new FileHandle[handles.length];
			for (int i = 0; i < handles.length; i++) {
				guarded[i] = state.guard(handles[i]);
			}
			return guarded;
		}

		@Override public String path() { return delegate.path(); }
		@Override public String name() { return delegate.name(); }
		@Override public String extension() { return delegate.extension(); }
		@Override public String nameWithoutExtension() { return delegate.nameWithoutExtension(); }
		@Override public String pathWithoutExtension() { return delegate.pathWithoutExtension(); }
		@Override public Files.FileType type() { return delegate.type(); }

		@Override
		public File file() {
			return check(Access.FILE);
		}

		@Override
		public InputStream read() {
			check(Access.READ);
			return delegate.read();
		}

		@Override
		public BufferedInputStream read( int bufferSize ) {
			check(Access.READ);
			return delegate.read(bufferSize);
		}

		@Override
		public Reader reader() {
			check(Access.READ);
			return delegate.reader();
		}

		@Override
		public Reader reader( String charset ) {
			check(Access.READ);
			return delegate.reader(charset);
		}

		@Override
		public BufferedReader reader( int bufferSize ) {
			check(Access.READ);
			return delegate.reader(bufferSize);
		}

		@Override
		public BufferedReader reader( int bufferSize, String charset ) {
			check(Access.READ);
			return delegate.reader(bufferSize, charset);
		}

		@Override
		public String readString() {
			check(Access.READ);
			return delegate.readString();
		}

		@Override
		public String readString( String charset ) {
			check(Access.READ);
			return delegate.readString(charset);
		}

		@Override
		public byte[] readBytes() {
			check(Access.READ);
			return delegate.readBytes();
		}

		@Override
		public int readBytes( byte[] bytes, int offset, int size ) {
			check(Access.READ);
			return delegate.readBytes(bytes, offset, size);
		}

		@Override
		public ByteBuffer map() {
			check(Access.READ);
			return delegate.map();
		}

		@Override
		public ByteBuffer map( FileChannel.MapMode mode ) {
			check(mode == FileChannel.MapMode.READ_ONLY ? Access.READ : Access.WRITE);
			return delegate.map(mode);
		}

		@Override
		public OutputStream write( boolean append ) {
			check(Access.WRITE);
			return delegate.write(append);
		}

		@Override
		public OutputStream write( boolean append, int bufferSize ) {
			check(Access.WRITE);
			return delegate.write(append, bufferSize);
		}

		@Override
		public void write( InputStream input, boolean append ) {
			check(Access.WRITE);
			delegate.write(input, append);
		}

		@Override
		public Writer writer( boolean append ) {
			check(Access.WRITE);
			return delegate.writer(append);
		}

		@Override
		public Writer writer( boolean append, String charset ) {
			check(Access.WRITE);
			return delegate.writer(append, charset);
		}

		@Override
		public void writeString( String string, boolean append ) {
			check(Access.WRITE);
			delegate.writeString(string, append);
		}

		@Override
		public void writeString( String string, boolean append, String charset ) {
			check(Access.WRITE);
			delegate.writeString(string, append, charset);
		}

		@Override
		public void writeBytes( byte[] bytes, boolean append ) {
			check(Access.WRITE);
			delegate.writeBytes(bytes, append);
		}

		@Override
		public void writeBytes( byte[] bytes, int offset, int length, boolean append ) {
			check(Access.WRITE);
			delegate.writeBytes(bytes, offset, length, append);
		}

		@Override
		public FileHandle[] list() {
			check(Access.LIST);
			return guard(delegate.list());
		}

		@Override
		public FileHandle[] list( FileFilter filter ) {
			check(Access.LIST);
			return guard(delegate.list(filter));
		}

		@Override
		public FileHandle[] list( FilenameFilter filter ) {
			check(Access.LIST);
			return guard(delegate.list(filter));
		}

		@Override
		public FileHandle[] list( String suffix ) {
			check(Access.LIST);
			return guard(delegate.list(suffix));
		}

		@Override
		public boolean isDirectory() {
			check(Access.METADATA);
			return delegate.isDirectory();
		}

		@Override
		public FileHandle child( String name ) {
			check(Access.RESOLVE);
			return state.guard(delegate.child(name));
		}

		@Override
		public FileHandle sibling( String name ) {
			check(Access.RESOLVE);
			return state.guard(delegate.sibling(name));
		}

		@Override
		public FileHandle parent() {
			check(Access.RESOLVE);
			return state.guard(delegate.parent());
		}

		@Override
		public void mkdirs() {
			check(Access.MKDIR);
			delegate.mkdirs();
		}

		@Override
		public boolean exists() {
			check(Access.METADATA);
			return delegate.exists();
		}

		@Override
		public boolean delete() {
			check(Access.DELETE);
			return delegate.delete();
		}

		@Override
		public boolean deleteDirectory() {
			check(Access.DELETE);
			if (!delegate.exists()) return false;
			if (delegate.isDirectory()) {
				for (FileHandle child : list()) {
					GuardedFileHandle guarded = (GuardedFileHandle)child;
					if (guarded.delegate.isDirectory()) guarded.deleteDirectory();
					else guarded.delete();
				}
			}
			return delegate.delete();
		}

		@Override
		public void emptyDirectory() {
			emptyDirectory(false);
		}

		@Override
		public void emptyDirectory( boolean preserveTree ) {
			check(Access.DELETE);
			for (FileHandle child : list()) {
				GuardedFileHandle guarded = (GuardedFileHandle)child;
				if (guarded.delegate.isDirectory()) {
					if (preserveTree) guarded.emptyDirectory(true);
					else guarded.deleteDirectory();
				} else {
					guarded.delete();
				}
			}
		}

		@Override
		public void copyTo( FileHandle dest ) {
			GuardedFileHandle destination = validateFileTransfer(Access.COPY, dest);
			delegate.copyTo(destination.delegate);
		}

		@Override
		public void moveTo( FileHandle dest ) {
			GuardedFileHandle destination = validateFileTransfer(Access.MOVE, dest);
			delegate.moveTo(destination.delegate);
		}

		private GuardedFileHandle validateFileTransfer( Access access, FileHandle dest ) {
			check(access);
			if (delegate.isDirectory()) {
				throw new GdxRuntimeException("directory transfers are unavailable for isolated persistence");
			}

			GuardedFileHandle destination = (GuardedFileHandle)state.guard(dest);
			destination.check(Access.WRITE);
			if (destination.delegate.exists() && destination.delegate.isDirectory()) {
				throw new GdxRuntimeException(
						"directory destinations are unavailable for isolated persistence");
			}
			return destination;
		}

		@Override
		public long length() {
			check(Access.METADATA);
			return delegate.length();
		}

		@Override
		public long lastModified() {
			check(Access.METADATA);
			return delegate.lastModified();
		}

		@Override
		public boolean equals( Object obj ) {
			if (obj == this) return true;
			if (obj instanceof GuardedFileHandle) {
				return delegate.equals(((GuardedFileHandle)obj).delegate);
			}
			return delegate.equals(obj);
		}

		@Override public int hashCode() { return delegate.hashCode(); }
		@Override public String toString() { return delegate.toString(); }
	}
}
