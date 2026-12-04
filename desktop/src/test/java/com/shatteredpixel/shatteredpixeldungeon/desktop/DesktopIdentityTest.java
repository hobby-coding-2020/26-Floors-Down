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
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <http://www.gnu.org/licenses/>.
 */

package com.shatteredpixel.shatteredpixeldungeon.desktop;

import com.badlogic.gdx.Files.FileType;
import com.badlogic.gdx.utils.Os;

import org.junit.Test;

import java.util.Locale;
import java.util.Properties;

import static org.junit.Assert.assertEquals;

public class DesktopIdentityTest {

	@Test
	public void gradleIdentityAndCompatibilityVersionsAreApprovedValues() {
		// These properties are supplied from the actual root Gradle configuration.
		assertIdentity(DesktopLauncher.resolveIdentity(null, System.getProperties()),
				"26 Floors Down", "com.shadowpixeldungeon.game", "1.0.0", 912);
	}

	@Test
	public void manifestMetadataWinsOverConflictingDebugProperties() {
		Package manifest = new MetadataLoader().metadata(
				"Manifest Game", "com.manifest.game", "3.2.1", "789");
		assertIdentity(DesktopLauncher.resolveIdentity(manifest, System.getProperties()),
				"Manifest Game", "com.manifest.game", "3.2.1", 789);
	}

	@Test
	public void absentManifestFieldsFallBackIndividuallyAndKeepIndevSuffix() {
		Properties debug = new Properties();
		debug.putAll(System.getProperties());
		debug.setProperty("Specification-Version", debug.getProperty("Specification-Version") + "-INDEV");
		assertIdentity(DesktopLauncher.resolveIdentity(null, debug),
				"26 Floors Down", "com.shadowpixeldungeon.game", "1.0.0-INDEV", 912);
		assertIdentity(DesktopLauncher.resolveIdentity(
				new MetadataLoader().metadata(null, null, null, null), debug),
				"26 Floors Down", "com.shadowpixeldungeon.game", "1.0.0-INDEV", 912);
		assertIdentity(DesktopLauncher.resolveIdentity(
				new MetadataLoader().metadata("Manifest Game", null, null, "not-an-integer"), debug),
				"Manifest Game", "com.shadowpixeldungeon.game", "1.0.0-INDEV", 912);
	}

	@Test
	public void newDisplayNameKeepsExistingSavePathsOnEveryOs() {
		assertPath(Os.Windows, "Windows 11", "/fake-home", null,
				"AppData/Roaming/.shadowpixeldungeon/Shadow Pixel Dungeon/", FileType.External);
		assertPath(Os.Windows, "Windows XP", "/fake-home", null,
				"Application Data/.shadowpixeldungeon/Shadow Pixel Dungeon/", FileType.External);
		assertPath(Os.MacOsX, "Mac OS X", "/fake-home", null,
				"Library/Application Support/Shadow Pixel Dungeon/", FileType.External);
		assertPath(Os.Linux, "Linux", "/fake-home", null,
				"/fake-home/.local/share/.shadowpixeldungeon/shadow-pixel-dungeon/", FileType.Absolute);
		assertPath(Os.Linux, "Linux", "/fake-home", "/fake-xdg",
				"/fake-xdg/.shadowpixeldungeon/shadow-pixel-dungeon/", FileType.Absolute);
		// Preserve existing XDG derivation only; these edge cases never perform I/O.
		assertPath(Os.Linux, "Linux", "/fake-home", "relative-xdg",
				"relative-xdg/.shadowpixeldungeon/shadow-pixel-dungeon/", FileType.Absolute);
		assertPath(Os.Linux, "Linux", "/fake-home", "",
				"/.shadowpixeldungeon/shadow-pixel-dungeon/", FileType.Absolute);
	}

	@Test
	public void linuxFolderCasingIsIndependentOfTurkishDefaultLocale() {
		Locale previous = Locale.getDefault();
		try {
			for (Locale locale : new Locale[]{Locale.ROOT, Locale.forLanguageTag("tr-TR")}) {
				Locale.setDefault(locale);
				assertPath(Os.Linux, "Linux", "/fake-home", null,
						"/fake-home/.local/share/.shadowpixeldungeon/shadow-pixel-dungeon/",
						FileType.Absolute);
				assertEquals("/fake-xdg/.shadowpixeldungeon/shadow-pixel-dungeon/",
						DesktopLauncher.productionPersistencePath(Os.Linux, "Linux",
								"/fake-home", "/fake-xdg",
								"com.shadowpixeldungeon.game").path);
			}
		} finally {
			Locale.setDefault(previous);
		}
	}

	private static void assertPath( Os os, String osName, String home, String xdg,
			String expected, FileType type ) {
		DesktopLauncher.LaunchIdentity identity =
				DesktopLauncher.resolveIdentity(null, System.getProperties());
		DesktopLauncher.PersistencePath path = DesktopLauncher.productionPersistencePath(
				os, osName, home, xdg, identity.packageName);
		assertEquals(expected, path.path);
		assertEquals(type, path.type);
	}

	private static void assertIdentity( DesktopLauncher.LaunchIdentity identity,
			String title, String packageName, String version, int versionCode ) {
		assertEquals(title, identity.title);
		assertEquals(packageName, identity.packageName);
		assertEquals(version, identity.version);
		assertEquals(versionCode, identity.versionCode);
	}

	private static final class MetadataLoader extends ClassLoader {
		Package metadata( String title, String packageName, String version, String versionCode ) {
			return definePackage("identity.fixture", title, version, null,
					packageName, versionCode, null, null);
		}
	}
}
