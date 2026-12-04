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

import java.io.File;

/**
 * Desktop-only developer/test entry. Its sole argument is an existing absolute parent directory;
 * every invocation creates and retains a new isolated child beneath that parent.
 */
public final class DesktopTestLauncher {

	private DesktopTestLauncher() {
	}

	public static void main( String[] args ) throws Exception {
		File parent = DesktopTestBootstrap.requireParent(args);
		if (!DesktopLaunchValidator.verifyValidJVMState(args, DesktopTestLauncher.class)) return;

		File isolatedRoot = DesktopTestBootstrap.createFreshRoot(parent);
		System.out.println("26 Floors Down isolated test root: " + isolatedRoot.getPath());
		DesktopTestBootstrap.runAtRoot(isolatedRoot, DesktopLauncher::launchIsolated);
	}
}
