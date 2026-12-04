/*
 * Shadow Pixel Dungeon
 * Copyright (C) 2026 Shadow Pixel Dungeon contributors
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
package com.shatteredpixel.shatteredpixeldungeon.messages;

import com.shatteredpixel.shatteredpixeldungeon.TestMessages;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Imp;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.VaultMirror;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.soulcaster.BondLeap;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.soulcaster.FocusedCommand;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.soulcaster.OpenDomain;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.soulcaster.SoulAuthority;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.soulcaster.SoulGuard;
import org.junit.Test;

import java.io.File;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.Assert.*;

/** Native I18NBundle lookups over every root key, rather than a hand-maintained feature subset. */
public class WholeContentLocaleFallbackTest {
	private static final String[] BUNDLES = {"actors", "items", "journal", "levels", "misc",
			"plants", "scenes", "ui", "windows"};
	private static final Pattern FORMAT = Pattern.compile("%(?:(\\d+)\\$)?(?:\\.\\d+)?([sdf%])");

	@Test
	public void bothLanguagesResolveEveryMessageUnderBothSystemDefaults()
			throws Exception {
		TestMessages.ensureLoaded();
		Languages previous = Messages.lang();
		Locale previousDefault = Locale.getDefault();
		try {
			for (Locale system : new Locale[]{Locale.ENGLISH, Locale.KOREAN}) {
				Locale.setDefault(system);
				for (Languages language : Languages.values()) {
					TestMessages.useLanguage(language);
					assertSame(language, Messages.lang());
					for (String bundle : BUNDLES) {
						Properties english = properties(bundle, "");
						Properties translated = language == Languages.ENGLISH ? english
								: properties(bundle, "_" + language.code());
						for (String key : english.stringPropertyNames()) {
							String expected = translated.getProperty(key, english.getProperty(key));
							assertEquals(system + "/" + language + "/" + key, expected, Messages.get(key));
							if (isShadowContent(key)) assertFormattedLookup(key, expected);
						}
					}
					assertEquals(Messages.NO_TEXT_FOUND, Messages.get("shadow.genuinely_undefined"));
					assertHeroProducers();
					assertNpcProducers();
				}
			}
		} finally {
			Locale.setDefault(previousDefault);
			TestMessages.useLanguage(previous);
		}
	}

	// Include native quest/Imp text used by the class as well as all feature-specific prefixes.
	private static boolean isShadowContent(String key) {
		return key.contains("soul") || key.contains("shadow_") || key.contains("bondleap")
				|| key.contains("focusedcommand") || key.contains("opendomain")
				|| key.startsWith("actors.mobs.npcs.") || key.startsWith("windows.wndimp");
	}

	private static void assertFormattedLookup(String key, String expected) {
		Matcher matcher = FORMAT.matcher(expected);
		Map<Integer, Object> values = new LinkedHashMap<>();
		int next = 0;
		while (matcher.find()) {
			char conversion = matcher.group(2).charAt(0);
			if (conversion == '%' || conversion == 'n') continue;
			int index = matcher.group(1) == null ? next++ : Integer.parseInt(matcher.group(1)) - 1;
			Object value = "doxX".indexOf(conversion) >= 0 ? Integer.valueOf(7)
					: "eEfgGaA".indexOf(conversion) >= 0 ? Double.valueOf(2.5) : "fixture";
			values.put(index, value);
		}
		if (values.isEmpty()) return;
		int size = java.util.Collections.max(values.keySet()) + 1;
		Object[] args = new Object[size];
		for (Map.Entry<Integer, Object> entry : values.entrySet()) args[entry.getKey()] = entry.getValue();
		// String.format throws on a malformed format instead of Messages swallowing the error.
		assertEquals(key, String.format(Messages.locale(), expected, args), Messages.get(key, args));
	}

	private static void assertHeroProducers() {
		assertText(HeroClass.SOULCASTER.title());
		assertText(HeroClass.SOULCASTER.desc());
		assertText(HeroClass.SOULCASTER.shortDesc());
		for (HeroSubClass subclass : new HeroSubClass[]{HeroSubClass.SOULCOMMANDER, HeroSubClass.SOULBINDER}) {
			assertText(subclass.title());
			assertText(subclass.shortDesc());
			assertText(subclass.desc());
		}
		// Iterate the actual enum, including historical talents retained for old saves.
		Properties actors;
		try { actors = properties("actors", ""); } catch (Exception failure) { throw new AssertionError(failure); }
		for (Talent talent : Talent.values()) {
			String prefix = "actors.hero.talent." + talent.name().toLowerCase(Locale.ENGLISH);
			if (actors.containsKey(prefix + ".title") && actors.containsKey(prefix + ".desc")) {
				assertText(talent.title());
				assertText(talent.desc(false));
			}
		}
		for (ArmorAbility ability : new ArmorAbility[]{new SoulGuard(), new BondLeap(),
				new SoulAuthority(), new OpenDomain(), new FocusedCommand()}) {
			assertText(ability.name());
			assertText(ability.shortDesc());
			assertText(ability.desc());
			if (ability.targetingPrompt() != null) assertText(ability.targetingPrompt());
		}
	}

	private static void assertNpcProducers() throws Exception {
		Imp imp = new Imp();
		assertText(imp.name());
		assertText(imp.description());
		String heroName = HeroClass.SOULCASTER.title();
		assertText(Messages.get(imp, "hey", heroName));
		assertText(Messages.get(imp, "cya", heroName));
		java.lang.reflect.Method sceneText = VaultMirror.class.getDeclaredMethod("sceneText", HeroClass.class);
		sceneText.setAccessible(true);
		String scene = (String)sceneText.invoke(new VaultMirror(), HeroClass.SOULCASTER);
		assertEquals(Messages.get(VaultMirror.class, "approach") + "\n\n"
				+ Messages.get(VaultMirror.class, "scene_soulcaster") + "\n\n"
				+ Messages.get(VaultMirror.class, "scene_final"), scene);
		assertText(scene);
	}

	private static void assertText(String value) {
		assertNotNull(value);
		assertFalse(value, value.contains(Messages.NO_TEXT_FOUND));
		assertFalse(value, Pattern.compile("%(?:\\d+\\$)?[sdf]").matcher(value).find());
	}

	@Test
	public void languageSelectionDefaultsToEnglishOutsideKoreanLocales() {
		assertArrayEquals(new Languages[]{Languages.ENGLISH, Languages.KOREAN}, Languages.values());
		assertEquals(Languages.KOREAN, Languages.matchLocale(Locale.KOREA));
		assertEquals(Languages.ENGLISH, Languages.matchLocale(Locale.TRADITIONAL_CHINESE));
		assertEquals(Languages.ENGLISH, Languages.matchCode("fr"));
	}

	private static Properties properties(String bundle, String suffix) throws Exception {
		Path root = new File("src/main/assets/messages").toPath();
		if (!Files.isDirectory(root)) root = new File("core/src/main/assets/messages").toPath();
		Properties values = new Properties();
		try (Reader reader = Files.newBufferedReader(root.resolve(bundle + "/" + bundle + suffix
				+ ".properties"), StandardCharsets.UTF_8)) { values.load(reader); }
		return values;
	}
}
