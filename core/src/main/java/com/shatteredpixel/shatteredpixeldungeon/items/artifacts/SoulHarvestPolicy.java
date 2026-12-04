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

package com.shatteredpixel.shatteredpixeldungeon.items.artifacts;

public final class SoulHarvestPolicy {

	private static final int MIN_CHANCE = 5;
	private static final int MAX_CHANCE = 95;
	private static final int[] ATTEMPT_BONUSES = {0, 10, 20};

	private SoulHarvestPolicy() {
	}

	public static int chance( int heroLevel, int soulPower, int orbLevel, int attemptIndex ) {
		if (attemptIndex < 0 || attemptIndex >= ATTEMPT_BONUSES.length) {
			throw new IllegalArgumentException("attempt index must be 0, 1, or 2");
		}

		long chance = 50L + 8L * (heroLevel - (long)soulPower)
				+ 3L * orbLevel + ATTEMPT_BONUSES[attemptIndex];
		return (int)Math.max(MIN_CHANCE, Math.min(MAX_CHANCE, chance));
	}

	public static boolean succeeds( long remnantSeed, int attemptIndex, int chance ) {
		if (attemptIndex < 0 || attemptIndex >= ATTEMPT_BONUSES.length) {
			throw new IllegalArgumentException("attempt index must be 0, 1, or 2");
		}
		if (chance < MIN_CHANCE || chance > MAX_CHANCE) {
			throw new IllegalArgumentException("chance must be between 5 and 95");
		}
		return rollPercent(remnantSeed, attemptIndex) < chance;
	}

	static int rollPercent( long remnantSeed, int attemptIndex ) {
		if (attemptIndex < 0 || attemptIndex >= ATTEMPT_BONUSES.length) {
			throw new IllegalArgumentException("attempt index must be 0, 1, or 2");
		}
		long value = mix64(remnantSeed + 0x9E3779B97F4A7C15L * (attemptIndex + 1L));
		return (int)Long.remainderUnsigned(value, 100L);
	}

	private static long mix64( long value ) {
		value = (value ^ (value >>> 30)) * 0xBF58476D1CE4E5B9L;
		value = (value ^ (value >>> 27)) * 0x94D049BB133111EBL;
		return value ^ (value >>> 31);
	}
}
