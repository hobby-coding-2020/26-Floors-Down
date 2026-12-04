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

import com.badlogic.gdx.Files;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Files;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Preferences;
import com.badlogic.gdx.utils.Os;
import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.Rankings;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.watabou.utils.Bundle;
import com.watabou.utils.FileUtils;
import com.watabou.utils.GameSettings;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;

import static org.junit.Assert.*;

public class DesktopFreshRootTest {

	@Rule public final TemporaryFolder temporary = new TemporaryFolder();

	private Files previousFiles;
	private Preferences previousPreferences;
	private Files.FileType previousType;
	private String previousPath;
	private Object previousSlots;
	private final Map<Field, Object> previousRankings = new HashMap<>();

	@Before
	public void captureGlobals() throws Exception {
		previousFiles = Gdx.files;
		previousPreferences = (Preferences)field(GameSettings.class, "prefs").get(null);
		previousType = (Files.FileType)field(FileUtils.class, "defaultFileType").get(null);
		previousPath = (String)field(FileUtils.class, "defaultPath").get(null);
		previousSlots = field(GamesInProgress.class, "slotStates").get(null);
		for (Field field : Rankings.class.getFields()) {
			if (!Modifier.isStatic(field.getModifiers())) {
				previousRankings.put(field, field.get(Rankings.INSTANCE));
			}
		}
		Gdx.files = new Lwjgl3Files();
	}

	@After
	public void restoreGlobals() throws Exception {
		GameSettings.set(previousPreferences);
		FileUtils.setDefaultFileProperties(previousType, previousPath);
		Gdx.files = previousFiles;
		field(GamesInProgress.class, "slotStates").set(null, previousSlots);
		for (Map.Entry<Field, Object> entry : previousRankings.entrySet()) {
			entry.getKey().set(Rankings.INSTANCE, entry.getValue());
		}
	}

	@Test
	public void approvedRootStartsFreshAndReopensWithoutChangingOldSettingsSlotsOrRecords() throws Exception {
		Path parent = temporary.newFolder("disposable-home").toPath().toRealPath();
		DesktopLauncher.PersistencePath oldRoot = new DesktopLauncher.PersistencePath(
				parent + "/.local/share/.shatteredpixel/shattered-pixel-dungeon/", Files.FileType.Absolute);
		DesktopLauncher.LaunchIdentity identity =
				DesktopLauncher.resolveIdentity(null, System.getProperties());
		DesktopLauncher.PersistencePath newRoot = path(parent, identity.packageName);
		assertEquals(parent + "/.local/share/.shadowpixeldungeon/shadow-pixel-dungeon/", newRoot.path);
		assertNotEquals(oldRoot.path, newRoot.path);

		configure(oldRoot);
		writeFixture(1, 7, "old-record", 111);
		SPDSettings.version(800);
		SPDSettings.intro(false);
		reopenAndAssert(oldRoot, 1, 7, "old-record", 111, 800, false);
		Map<String, byte[]> oldTree = snapshot(Path.of(oldRoot.path));

		configure(newRoot);
		assertFalse(java.nio.file.Files.exists(Path.of(newRoot.path)));
		assertFalse(GameSettings.contains(SPDSettings.KEY_VERSION));
		assertEquals(0, SPDSettings.version());
		assertTrue(SPDSettings.intro());
		for (int slot = 1; slot <= GamesInProgress.MAX_SLOTS; slot++) {
			assertFalse(GamesInProgress.gameExists(slot));
			assertNull(GamesInProgress.check(slot));
		}
		Rankings.INSTANCE.load();
		assertTrue(Rankings.INSTANCE.records.isEmpty());
		assertEquals(0, Rankings.INSTANCE.totalNumber);
		assertFalse(FileUtils.fileExists(Rankings.RANKINGS_FILE));
		assertFalse(java.nio.file.Files.exists(Path.of(newRoot.path)));

		writeFixture(2, 13, "shadow-record", 222);
		SPDSettings.version(identity.versionCode);
		SPDSettings.intro(false);
		reopenAndAssert(newRoot, 2, 13, "shadow-record", 222, 912, false);
		assertFalse(GamesInProgress.gameExists(1));
		assertNull(GamesInProgress.check(1));
		// Reopen again after another real preferences and records write.
		SPDSettings.version(911);
		Rankings.INSTANCE.save();
		reopenAndAssert(newRoot, 2, 13, "shadow-record", 222, 911, false);

		Map<String, byte[]> after = snapshot(Path.of(oldRoot.path));
		assertEquals(oldTree.keySet(), after.keySet());
		for (String name : oldTree.keySet()) assertArrayEquals(name, oldTree.get(name), after.get(name));
		reopenAndAssert(oldRoot, 1, 7, "old-record", 111, 800, false);
		assertFalse(GamesInProgress.gameExists(2));
	}

	private static DesktopLauncher.PersistencePath path( Path parent, String packageName ) {
		// Linux Absolute injection avoids LWJGL's cached real-home External path entirely.
		DesktopLauncher.PersistencePath result = DesktopLauncher.productionPersistencePath(
				Os.Linux, "Linux", parent.toString(), null, packageName);
		assertEquals(Files.FileType.Absolute, result.type);
		assertTrue(Path.of(result.path).startsWith(parent));
		return result;
	}

	private static void configure( DesktopLauncher.PersistencePath root ) throws Exception {
		// Model a new process's empty caches without changing the live game's cache policy.
		field(GamesInProgress.class, "slotStates").set(null, new HashMap<>());
		Rankings.INSTANCE.records = null;
		Rankings.INSTANCE.lastRecord = Rankings.INSTANCE.totalNumber = Rankings.INSTANCE.wonNumber = 0;
		Rankings.INSTANCE.localTotal = Rankings.INSTANCE.localWon = 0;
		Rankings.INSTANCE.latestDaily = Rankings.INSTANCE.latestDailyReplay = null;
		Rankings.INSTANCE.dailyScoreHistory = new LinkedHashMap<>();
		Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
		DesktopLauncher.configurePersistence(DesktopLauncher.LaunchMode.PRODUCTION, null, config,
				() -> DesktopLauncher.configureProductionPersistence(config, root));
		assertEquals(root.path, field(Lwjgl3ApplicationConfiguration.class, "preferencesDirectory").get(config));
		assertEquals(root.type, field(Lwjgl3ApplicationConfiguration.class, "preferencesFileType").get(config));
		assertTrue(field(GameSettings.class, "prefs").get(null) instanceof Lwjgl3Preferences);
		assertEquals(Path.of(root.path).resolve("probe.dat").toFile(),
				FileUtils.getFileHandle("probe.dat").file());
	}

	private static void writeFixture( int slot, int level, String recordId, int score ) throws Exception {
		// A native preview-valid slot fixture; not a full playable Dungeon/saveAll fixture.
		Bundle hero = new Bundle();
		hero.put("class", HeroClass.SOULCASTER);
		hero.put("subClass", HeroSubClass.NONE);
		hero.put("lvl", level);
		hero.put("STR", 10);
		hero.put("HP", 20);
		hero.put("HT", 20);
		Bundle game = new Bundle();
		game.put("version", 912);
		game.put("depth", 1);
		game.put("hero", hero);
		FileUtils.bundleToFile(GamesInProgress.gameFile(slot), game);
		field(GamesInProgress.class, "slotStates").set(null, new HashMap<>());

		Rankings.Record record = new Rankings.Record();
		record.heroClass = HeroClass.SOULCASTER;
		record.herolevel = level;
		record.depth = 1;
		record.score = score;
		record.gameID = recordId;
		record.customSeed = "";
		record.date = "2026-10-20";
		record.version = "4.0.0";
		Rankings.INSTANCE.records = new ArrayList<>();
		Rankings.INSTANCE.records.add(record);
		Rankings.INSTANCE.totalNumber = 1;
		Rankings.INSTANCE.lastRecord = 0;
		Rankings.INSTANCE.save();
		assertTrue(FileUtils.fileExists(Rankings.RANKINGS_FILE));
	}

	private static void reopenAndAssert( DesktopLauncher.PersistencePath root, int slot, int level,
			String recordId, int score, int settingsVersion, boolean intro ) throws Exception {
		configure(root);
		assertEquals(settingsVersion, SPDSettings.version());
		assertEquals(intro, SPDSettings.intro());
		assertTrue(GamesInProgress.gameExists(slot));
		GamesInProgress.Info info = GamesInProgress.check(slot);
		assertNotNull(info);
		assertEquals(HeroClass.SOULCASTER, info.heroClass);
		assertEquals(level, info.level);
		Rankings.INSTANCE.load();
		assertEquals(1, Rankings.INSTANCE.records.size());
		assertEquals(1, Rankings.INSTANCE.totalNumber);
		assertEquals(recordId, Rankings.INSTANCE.records.get(0).gameID);
		assertEquals(score, Rankings.INSTANCE.records.get(0).score);
	}

	private static Map<String, byte[]> snapshot( Path root ) throws Exception {
		Map<String, byte[]> result = new TreeMap<>();
		try (Stream<Path> paths = java.nio.file.Files.walk(root)) {
			for (Path path : (Iterable<Path>)paths::iterator) {
				result.put(root.relativize(path).toString(),
						java.nio.file.Files.isDirectory(path) ? new byte[0] : java.nio.file.Files.readAllBytes(path));
			}
		}
		return result;
	}

	private static Field field( Class<?> type, String name ) throws Exception {
		Field result = type.getDeclaredField(name);
		result.setAccessible(true);
		return result;
	}
}
