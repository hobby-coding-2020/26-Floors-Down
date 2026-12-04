/* 26 Floors Down. Copyright (C) 2026 contributors. GPLv3 or later. */
package com.shatteredpixel.shatteredpixeldungeon;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.journal.Journal;
import com.watabou.noosa.Game;
import com.watabou.utils.Bundle;
import com.watabou.utils.FileUtils;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.zip.CRC32;

/** Format 1 contains only cross-run progress. Native dungeon files are never addressed. */
public final class ProgressBackup {
	public static final String FILENAME = "26-floors-down-backup.dat";
	private static final int MAGIC = 0x32364644; // 26FD
	private static final String GAME = "com.shadowpixeldungeon.game";
	private static final int MAX_PAYLOAD = 16 * 1024 * 1024;

	public interface Host {
		Storage progressStorage(); // ordinary Android activity only
	}

	public interface Storage {
		String folder();
		void chooseFolder(Runnable finished, Runnable failed);
		boolean hasBackup() throws IOException;
		void write(byte[] bytes, boolean replace) throws IOException;
		InputStream open() throws IOException;
		void install(ProgressBackup backup) throws IOException;
	}

	public static Storage storage() {
		return Game.platform instanceof Host ? ((Host) Game.platform).progressStorage() : null;
	}

	private final Bundle profile;

	private ProgressBackup(Bundle profile) {
		this.profile = profile;
	}

	public static byte[] capture() throws IOException {
		Bundle profile = new Bundle();
		profile.put("game", GAME);
		profile.put("format", 1);
		profile.put("version", Game.versionCode);
		// The native loader supplies legacy counter defaults. Preserve exact saved counters here.
		Bundle ranks;
		if (FileUtils.getFileHandle(Rankings.RANKINGS_FILE).exists()) {
			ranks = FileUtils.bundleFromFile(Rankings.RANKINGS_FILE);
		} else {
			Rankings.INSTANCE.load();
			ranks = Rankings.INSTANCE.progressBundle();
		}
		ranks.remove(Rankings.COMPLETED_ADS);
		profile.put(Rankings.RANKINGS_FILE, ranks);
		profile.put(Badges.BADGES_FILE, Badges.progressBundle());
		profile.put(Journal.JOURNAL_FILE, Journal.backupBundle());
		profile.put(SPDSettings.KEY_WARRIOR_UNLOCKED, SPDSettings.warriorUnlocked());
		byte[] payload = profile.toString().getBytes(StandardCharsets.UTF_8);
		require(payload.length <= MAX_PAYLOAD);
		validate(payload);
		CRC32 crc = new CRC32();
		crc.update(payload);
		ByteArrayOutputStream bytes = new ByteArrayOutputStream();
		DataOutputStream data = new DataOutputStream(bytes);
		data.writeInt(MAGIC);
		data.writeInt(payload.length);
		data.writeInt((int) crc.getValue());
		data.write(payload);
		return bytes.toByteArray();
	}

	public static ProgressBackup read(InputStream input) throws IOException {
		DataInputStream data = new DataInputStream(input);
		require(data.readInt() == MAGIC);
		int length = data.readInt();
		require(length > 0 && length <= MAX_PAYLOAD);
		int checksum = data.readInt();
		byte[] payload = new byte[length];
		data.readFully(payload);
		CRC32 crc = new CRC32();
		crc.update(payload);
		require((int) crc.getValue() == checksum && data.read() == -1);
		validate(payload);
		return new ProgressBackup(Bundle.read(new ByteArrayInputStream(payload)));
	}

	private static void validate(byte[] payload) throws IOException {
		try {
			JsonValue root = new JsonReader().parse(new String(payload, StandardCharsets.UTF_8));
			require(root.isObject() && GAME.equals(root.getString("game")));
			require(integer(root, "format") == 1);
			long version = integer(root, "version");
			require(version > 0 && version <= Game.versionCode);
			require(root.require(SPDSettings.KEY_WARRIOR_UNLOCKED).isBoolean());

			JsonValue ranks = root.require(Rankings.RANKINGS_FILE);
			JsonValue records = ranks.require("records");
			require(ranks.isObject() && !ranks.has(Rankings.COMPLETED_ADS));
			require(records.isArray() && records.size <= Rankings.TABLE_SIZE);
			long latest = integer(ranks, "latest");
			require(latest >= -1 && latest < Math.max(1, records.size));
			require(integer(ranks, "total") >= 0 && integer(ranks, "won") >= 0);
			for (JsonValue entry : records) validateRecord(entry);
			if (ranks.has(Rankings.LATEST_DAILY)) validateRecord(ranks.require(Rankings.LATEST_DAILY));
			require(array(ranks, Rankings.DAILY_HISTORY_DATES, JsonValue.ValueType.longValue)
					== array(ranks, Rankings.DAILY_HISTORY_SCORES, JsonValue.ValueType.longValue));

			JsonValue badges = root.require(Badges.BADGES_FILE);
			array(badges, "badges", JsonValue.ValueType.stringValue);
			for (JsonValue badge : badges.require("badges")) Badges.Badge.valueOf(badge.asString());

			JsonValue journal = root.require(Journal.JOURNAL_FILE);
			validateCounts(journal, "catalog_classes", "catalog_seen", "catalog_uses");
			validateCounts(journal, "bestiary_classes", "bestiary_seen", "bestiary_encounters");
			JsonValue docs = journal.require("documents");
			require(docs.isObject());
			for (JsonValue document : docs) {
				require(document.isObject());
				for (JsonValue page : document) require(page.isLong() && page.asLong() >= 0 && page.asLong() <= 2);
			}
		} catch (RuntimeException invalid) {
			throw new IOException("Invalid progress backup", invalid);
		}
	}

	private static void validateRecord(JsonValue record) throws IOException {
		require(record.isObject() && Rankings.Record.class.getName().equals(record.getString("__className")));
		HeroClass.valueOf(record.getString("class"));
		require(record.require("win").isBoolean());
		for (String field : new String[]{"score", "tier", "level", "depth"}) integer(record, field);
		if (record.has("gameData")) {
			JsonValue data = record.require("gameData");
			require(data.isObject() && Hero.class.getName().equals(data.require(Rankings.HERO).getString("__className")));
			require(data.require(Rankings.STATS).isObject() && data.require(Rankings.HANDLERS).isObject());
			array(data.require(Rankings.BADGES), "badges", JsonValue.ValueType.stringValue);
			integer(data, Rankings.GAME_VERSION);
		}
	}

	private static void validateCounts(JsonValue journal, String types, String seen, String counts) throws IOException {
		int length = array(journal, types, JsonValue.ValueType.stringValue);
		require(length == array(journal, seen, JsonValue.ValueType.booleanValue));
		require(length == array(journal, counts, JsonValue.ValueType.longValue));
	}

	private static int array(JsonValue parent, String key, JsonValue.ValueType type) throws IOException {
		JsonValue values = parent.require(key);
		require(values.isArray());
		for (JsonValue value : values) require(value.type() == type);
		return values.size;
	}

	private static long integer(JsonValue parent, String key) throws IOException {
		JsonValue value = parent.require(key);
		require(value.isLong() && value.asLong() >= Integer.MIN_VALUE && value.asLong() <= Integer.MAX_VALUE);
		return value.asLong();
	}

	private static void require(boolean condition) throws IOException {
		if (!condition) throw new IOException("Invalid or unsupported progress backup");
	}

	public boolean warriorUnlocked() {
		return profile.getBoolean(SPDSettings.KEY_WARRIOR_UNLOCKED);
	}

	public Bundle record(String filename) throws IOException {
		Bundle section = profile.getBundle(filename);
		if (Rankings.RANKINGS_FILE.equals(filename)) {
			section.remove(Rankings.COMPLETED_ADS);
			if (!FileUtils.getFileHandle(filename).exists()) return section;
			Bundle destination = FileUtils.bundleFromFile(filename);
			if (destination.contains(Rankings.COMPLETED_ADS)) {
				String[] tokens = destination.getStringArray(Rankings.COMPLETED_ADS);
				if (tokens == null) throw new IOException("Unreadable device reward history");
				section.put(Rankings.COMPLETED_ADS, tokens);
			}
		}
		return section;
	}

	public static void reload() {
		Rankings.INSTANCE.reload();
		Badges.reloadGlobal();
		Journal.reloadGlobal();
	}
}
