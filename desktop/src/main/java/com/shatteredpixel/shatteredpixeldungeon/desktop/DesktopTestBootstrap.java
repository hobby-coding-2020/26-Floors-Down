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

package com.shatteredpixel.shatteredpixeldungeon.desktop;

import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Preferences;
import com.shatteredpixel.shatteredpixeldungeon.IsolatedTestMode;
import com.watabou.utils.PersistenceIsolation;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Predicate;

final class DesktopTestBootstrap {

	private static final String ROOT_PREFIX = "shadow-pixel-dungeon-test-";

	private DesktopTestBootstrap() {
	}

	@FunctionalInterface
	interface GameStarter {
		void start( File isolatedRoot ) throws Exception;
	}

	static File requireParent( String[] args ) throws IOException {
		return requireParent(args, Files::isWritable);
	}

	static File requireParent( String[] args, Predicate<Path> writable ) throws IOException {
		if (args == null || args.length != 1 || args[0] == null || args[0].isEmpty()) {
			throw new IllegalArgumentException(
					"usage: DesktopTestLauncher <existing-absolute-parent-directory>");
		}
		File requested = new File(args[0]);
		if (!requested.isAbsolute()) {
			throw new IllegalArgumentException("isolated test parent must be an absolute path");
		}
		File parent = requested.getCanonicalFile();
		if (!parent.isDirectory()) {
			throw new IllegalArgumentException("isolated test parent must be an existing directory");
		}
		if (!writable.test(parent.toPath())) {
			throw new IllegalArgumentException("isolated test parent must be writable");
		}
		return parent;
	}

	static File createFreshRoot( File validatedParent ) throws IOException {
		File root = Files.createTempDirectory(validatedParent.toPath(), ROOT_PREFIX)
				.toFile().getCanonicalFile();
		if (!validatedParent.equals(root.getParentFile())) {
			throw new IOException("isolated test root was not created directly below its parent");
		}
		return root;
	}

	static void runAtRoot( File isolatedRoot, GameStarter starter ) throws Exception {
		runAtRoot(isolatedRoot, Lwjgl3Preferences::new, (access, path) -> {}, starter);
	}

	static void runAtRoot( File isolatedRoot,
			PersistenceIsolation.PreferencesFactory preferencesFactory,
			PersistenceIsolation.AccessListener accessListener,
			GameStarter starter ) throws Exception {
		if (starter == null) throw new NullPointerException("game starter must not be null");
		try (PersistenceIsolation.Scope persistence = PersistenceIsolation.install(
				isolatedRoot, preferencesFactory, accessListener);
			 IsolatedTestMode.Session testMode = IsolatedTestMode.install(persistence)) {
			starter.start(isolatedRoot);
		}
	}
}
