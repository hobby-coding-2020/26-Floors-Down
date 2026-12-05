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

package com.shatteredpixel.shatteredpixeldungeon.levels;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ExtractionTargetPolicy;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SoulSoldiers;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.Chasm;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundlable;
import com.watabou.utils.Bundle;

public class SoulRemnant implements Bundlable {

	public static final int MAX_ATTEMPTS = 3;

	private Class<? extends Mob> mobClass;
	private String mobName = "";
	private int cell = -1;
	private int soulPower;
	private int attemptsRemaining;
	private long rollSeed;
	private boolean rollSeedPresent;

	public SoulRemnant() {
	}

	SoulRemnant( Class<? extends Mob> mobClass, String mobName, int cell,
				 int soulPower, int attemptsRemaining, long rollSeed ) {
		this.mobClass = mobClass;
		this.mobName = mobName == null ? "" : mobName;
		this.cell = cell;
		this.soulPower = soulPower;
		this.attemptsRemaining = attemptsRemaining;
		this.rollSeed = rollSeed;
		this.rollSeedPresent = true;
	}

	public static void recordDeath( Mob mob, Object cause ) {
		Level level = Dungeon.level;
		if (!canRecord(level, mob, cause)) {
			return;
		}

		recordDeath(level, mob, SoulSoldiers.harvestedName(mob), cause,
				Dungeon.seed, Dungeon.depth, Dungeon.branch);
	}

	static void recordDeath( Level level, Mob mob, String mobName, Object cause,
						 long dungeonSeed, int depth, int branch ) {
		if (!canRecord(level, mob, cause)) {
			return;
		}

		// Resolve audited outliers before the ordinary live-XP-cutoff formula, then require that
		// result to agree with the canonical class value. A live ordinary monster whose cutoff has
		// been altered is dropped rather than snapshotted at a power its class does not support.
		int soulPower = SoulSoldiers.soulPowerAtDeath(mob);
		if (soulPower <= 0 || soulPower != SoulSoldiers.soulPower(mob.getClass())) {
			return;
		}

		long rollSeed = deterministicRollSeed(dungeonSeed, depth, branch, mob.id(), mob.pos);
		SoulRemnant remnant = new SoulRemnant(
				mob.getClass(), mobName, mob.pos, soulPower, MAX_ATTEMPTS, rollSeed);
		if (!remnant.isAdmissible()) {
			return;
		}
		// A remnant already marking this cell is the single refusal the player cannot otherwise
		// see: the kill happened, an eligible soul was owed, and it was silently lost. Snapshot the
		// occupancy before the add, then act on addSoulRemnant's result so the message is emitted at
		// most once and only for this case. Every other refusal (inadmissible, PIT, unaudited) is a
		// locked design outcome and stays silent. Gate on the cell being in the hero's field of view
		// so kills in the dark or across the level never spam the log.
		boolean cellAlreadyOccupied = level.soulRemnants.get(remnant.cell()) != null;
		boolean recorded = level.addSoulRemnant(remnant);
		if (recorded && level instanceof RegularLevel) {
			((RegularLevel) level).recordSoulIntroDeath(mob, remnant);
		}
		if (!recorded && cellAlreadyOccupied && cellInHeroFOV(level, remnant.cell())) {
			GLog.i(Messages.get(SoulRemnant.class, "dissipated"));
		}
	}

	// True only when the level's hero field of view is available and the cell is inside it. A
	// headless path with no FOV array treats the cell as not visible rather than throwing.
	private static boolean cellInHeroFOV( Level level, int cell ) {
		if (level == null || level.heroFOV == null || cell < 0
				|| cell >= level.length() || cell >= level.heroFOV.length) {
			return false;
		}
		return level.heroFOV[cell];
	}

	private static boolean canRecord( Level level, Mob mob, Object cause ) {
		if (!ExtractionTargetPolicy.isEligible(mob)) {
			return false;
		}
		if (level == null || level.soulRemnants == null
				|| mob.pos < 0 || mob.pos >= level.length()
				|| level.map == null || level.pit == null) {
			return false;
		}
		if (cause == Chasm.class || cause instanceof Chasm
				|| level.map[mob.pos] == Terrain.CHASM || level.pit[mob.pos]) {
			return false;
		}
		// Occupancy is deliberately NOT checked here: an already-occupied cell must still reach
		// addSoulRemnant so the second soul's loss can be reported. addSoulRemnant remains the sole
		// authority that refuses the duplicate, so nothing extra is ever recorded.
		return true;
	}

	public static long deterministicRollSeed( long dungeonSeed, int depth, int branch,
										  int actorId, int cell ) {
		long value = mix64(dungeonSeed ^ 0x9E3779B97F4A7C15L);
		value = mix64(value ^ Integer.toUnsignedLong(depth));
		value = mix64(value ^ Integer.toUnsignedLong(branch));
		value = mix64(value ^ Integer.toUnsignedLong(actorId));
		return mix64(value ^ Integer.toUnsignedLong(cell));
	}

	private static long mix64( long value ) {
		value = (value ^ (value >>> 30)) * 0xBF58476D1CE4E5B9L;
		value = (value ^ (value >>> 27)) * 0x94D049BB133111EBL;
		return value ^ (value >>> 31);
	}

	public Class<? extends Mob> mobClass() {
		return mobClass;
	}

	public String mobName() {
		return mobName;
	}

	/** Current-language presentation only; the recorded name remains unchanged in saves. */
	public String displayName() {
		return SoulSoldiers.sourceName(mobClass);
	}

	public int cell() {
		return cell;
	}

	public int soulPower() {
		return soulPower;
	}

	public int attemptsRemaining() {
		return attemptsRemaining;
	}

	public long rollSeed() {
		return rollSeed;
	}

	public int attemptIndex() {
		return MAX_ATTEMPTS - attemptsRemaining;
	}

	public boolean consumeAttempt() {
		if (!isAdmissible()) {
			return false;
		}
		attemptsRemaining--;
		return true;
	}

	public boolean isHarvestable() {
		return isAdmissible();
	}

	// A record naming an unaudited class, or claiming a power its class does not have, is not
	// repaired: it simply is not a remnant, so nothing can be harvested from it.
	boolean isAdmissible() {
		return SoulSoldiers.isAudited(mobClass)
				&& hasNonWhitespace(mobName)
				&& soulPower == SoulSoldiers.soulPower(mobClass)
				&& attemptsRemaining >= 1 && attemptsRemaining <= MAX_ATTEMPTS
				&& rollSeedPresent;
	}

	private static boolean hasNonWhitespace( String value ) {
		if (value == null) {
			return false;
		}
		for (int i = 0; i < value.length(); i++) {
			if (!Character.isWhitespace(value.charAt(i))) {
				return true;
			}
		}
		return false;
	}

	private static final String MOB_CLASS = "mob_class";
	private static final String MOB_NAME = "mob_name";
	private static final String CELL = "cell";
	private static final String SOUL_POWER = "soul_power";
	private static final String ATTEMPTS_REMAINING = "attempts_remaining";
	private static final String ROLL_SEED = "roll_seed";

	@Override
	@SuppressWarnings("unchecked")
	public void restoreFromBundle( Bundle bundle ) {
		mobClass = null;
		mobName = "";
		cell = -1;
		soulPower = 0;
		attemptsRemaining = 0;
		rollSeed = 0L;
		rollSeedPresent = false;

		if (bundle.contains(MOB_CLASS)) {
			Class<?> restoredClass = bundle.getClass(MOB_CLASS);
			if (restoredClass != null && Mob.class.isAssignableFrom(restoredClass)) {
				mobClass = (Class<? extends Mob>) restoredClass;
			}
		}
		if (bundle.contains(MOB_NAME)) {
			mobName = bundle.getString(MOB_NAME);
		}
		if (bundle.contains(CELL)) {
			cell = bundle.getInt(CELL);
		}
		if (bundle.contains(SOUL_POWER)) {
			soulPower = bundle.getInt(SOUL_POWER);
		}
		if (bundle.contains(ATTEMPTS_REMAINING)) {
			attemptsRemaining = bundle.getInt(ATTEMPTS_REMAINING);
		}
		if (bundle.contains(ROLL_SEED)) {
			rollSeed = bundle.getLong(ROLL_SEED);
			rollSeedPresent = true;
		}
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		if (mobClass != null) {
			bundle.put(MOB_CLASS, mobClass);
		}
		bundle.put(MOB_NAME, mobName);
		bundle.put(CELL, cell);
		bundle.put(SOUL_POWER, soulPower);
		bundle.put(ATTEMPTS_REMAINING, attemptsRemaining);
		if (rollSeedPresent) {
			bundle.put(ROLL_SEED, rollSeed);
		}
	}
}
