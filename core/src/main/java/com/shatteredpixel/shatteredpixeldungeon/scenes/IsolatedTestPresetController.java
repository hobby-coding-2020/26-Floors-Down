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

package com.shatteredpixel.shatteredpixeldungeon.scenes;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.IsolatedTestMode;
import com.shatteredpixel.shatteredpixeldungeon.IsolatedTestState;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.IsolatedSoldierPresets;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.ui.ActionIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.DungeonSeed;

import java.util.Locale;

final class IsolatedTestPresetController {

	enum StartResult {
		READY,
		NO_UNUSED_SLOT,
		SETTINGS_CHANGED,
		STALE
	}

	private IsolatedTestPresetController() {
	}

	static SeedInput parseSeed( String text ) {
		if (text == null || text.trim().isEmpty() || text.length() > 20) {
			throw new IllegalArgumentException("seed must contain between 1 and 20 characters");
		}
		String normalized = DungeonSeed.formatText(text);
		String numericText = normalized.replaceAll("\\s", "");
		if (numericText.matches("-\\d+")) {
			throw new IllegalArgumentException("seed must not be negative");
		}
		long numeric = DungeonSeed.convertFromText(normalized);
		if (numeric < 0 || numeric >= DungeonSeed.TOTAL_SEEDS) {
			throw new IllegalArgumentException("seed did not resolve to the native seed range");
		}
		return new SeedInput(normalized, numeric);
	}

	static PresetSelection confirmSelection( IsolatedTestMode.Session session,
			HeroSubClass subClass, Class<? extends ArmorAbility> abilityClass,
			SeedInput seed ) {
		return confirmSelection(session, subClass, abilityClass, seed, null);
	}

	static PresetSelection confirmSelection( IsolatedTestMode.Session session,
			HeroSubClass subClass, Class<? extends ArmorAbility> abilityClass,
			SeedInput seed, IsolatedSoldierPresets.Preset soldier ) {
		if (seed == null) throw new NullPointerException("seed must not be null");
		IsolatedTestState.validateSoldierChoice(subClass, soldier);
		if (!IsolatedTestState.isProgressionPresetChoice(subClass, abilityClass)) {
			throw new IllegalArgumentException("invalid Soulcaster progression preset choice");
		}

		PresetSelection[] result = new PresetSelection[1];
		if (!IsolatedTestMode.runSessionAction(session, () -> result[0] =
				new PresetSelection(session, subClass, abilityClass, seed,
						SPDSettings.challenges(), IsolatedTestMode.checkoutIdentity(session), soldier))) {
			throw new IllegalStateException(
					"preset confirmation requires the live isolated test session");
		}
		return result[0];
	}

	/**
	 * Prepares the same globals as the ordinary HeroSelect start button under one exact-session
	 * action gate. The title callback keeps its outer gate through the subsequent scene transition.
	 */
	static StartResult prepareStart( IsolatedTestMode.Session session,
			PresetSelection selection ) {
		if (selection == null) throw new NullPointerException("preset selection must not be null");
		if (selection.session != session) {
			throw new IllegalArgumentException("preset confirmation belongs to another session");
		}
		if (!IsolatedTestState.isProgressionPresetChoice(
				selection.subClass, selection.abilityClass)) {
			throw new IllegalArgumentException("invalid Soulcaster progression preset choice");
		}
		IsolatedTestState.validateSoldierChoice(selection.subClass, selection.soldier);

		StartResult[] result = new StartResult[1];
		if (!IsolatedTestMode.runSessionAction(session, () -> {
			if (selection.consumed || (selection.soldier != null
					&& Dungeon.hero != selection.titleHero)) {
				result[0] = StartResult.STALE;
				return;
			}
			if (SPDSettings.challenges() != selection.challenges
					|| !IsolatedTestMode.checkoutIdentity(session)
					.equals(selection.checkoutIdentity)) {
				result[0] = StartResult.SETTINGS_CHANGED;
				return;
			}
			int slot = GamesInProgress.firstUnusedSlot();
			if (slot == -1) {
				result[0] = StartResult.NO_UNUSED_SLOT;
				return;
			}

			IsolatedTestState.queueProgressionPreset(session, slot,
					selection.subClass, selection.abilityClass,
					selection.seed.text, selection.seed.numeric,
					selection.challenges, selection.checkoutIdentity, selection.soldier);
			selection.consumed = true;

			GamesInProgress.curSlot = slot;
			GamesInProgress.selectedClass = HeroClass.SOULCASTER;
			GamesInProgress.randomizedClass = false;
			Dungeon.hero = null;
			Dungeon.daily = Dungeon.dailyReplay = false;
			Dungeon.customSeedText = selection.seed.text;
			Dungeon.seed = selection.seed.numeric;
			ActionIndicator.clearAction();
			InterlevelScene.mode = InterlevelScene.Mode.DESCEND;
			result[0] = StartResult.READY;
		})) {
			throw new IllegalStateException("progression preset requires the live isolated test session");
		}
		return result[0];
	}

	static final class SeedInput {

		private final String text;
		private final long numeric;

		private SeedInput( String text, long numeric ) {
			this.text = text;
			this.numeric = numeric;
		}

		String text() {
			return text;
		}

		long numeric() {
			return numeric;
		}
	}

	static final class PresetSelection {

		private final IsolatedTestMode.Session session;
		private final HeroSubClass subClass;
		private final Class<? extends ArmorAbility> abilityClass;
		private final SeedInput seed;
		private final int challenges;
		private final String checkoutIdentity;
		private final IsolatedSoldierPresets.Preset soldier;
		private final Hero titleHero;
		private boolean consumed;

		private PresetSelection( IsolatedTestMode.Session session, HeroSubClass subClass,
				Class<? extends ArmorAbility> abilityClass, SeedInput seed, int challenges,
				String checkoutIdentity, IsolatedSoldierPresets.Preset soldier ) {
			this.session = session;
			this.subClass = subClass;
			this.abilityClass = abilityClass;
			this.seed = seed;
			this.challenges = challenges;
			this.checkoutIdentity = checkoutIdentity;
			this.soldier = soldier;
			this.titleHero = Dungeon.hero;
		}

		String scenarioId() {
			return soldier == null ? IsolatedTestState.PROGRESSION_SCENARIO_ID
					: IsolatedTestState.SOLDIER_SCENARIO_ID;
		}

		String presetId() {
			return scenarioId() + ":" + subClass.name().toLowerCase(Locale.ROOT)
					+ ":" + abilityClass.getSimpleName() + (soldier == null ? "" : ":" + soldier.id());
		}

		String seedText() {
			return seed.text;
		}

		long seedNumeric() {
			return seed.numeric;
		}

		int challenges() {
			return challenges;
		}

		String challengeValue() {
			return challenges + " (0x" + String.format(Locale.ROOT, "%08X", challenges) + ")";
		}

		String checkoutIdentity() {
			return checkoutIdentity;
		}
	}
}
