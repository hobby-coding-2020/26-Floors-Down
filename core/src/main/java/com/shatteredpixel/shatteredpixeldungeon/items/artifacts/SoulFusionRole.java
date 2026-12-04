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

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;

/** The four deliberately generic Soul Fusion enhancements. */
public enum SoulFusionRole {

	ATTACK(new int[]{20, 25, 30, 35}),
	GUARD(new int[]{15, 17, 19, 21}),
	MOBILITY(new int[]{20, 25, 30, 35}),
	HEX(new int[]{3, 4, 5, 6});

	private final int[] values;

	SoulFusionRole( int[] values ) {
		this.values = values;
	}

	public int value( int rank ) {
		return values[Math.max(0, Math.min(3, rank))];
	}

	public static SoulFusionRole forClass( Class<? extends Mob> mobClass ) {
		SoulFusionTrait trait = SoulFusionTrait.forClass(mobClass);
		return trait == null ? null : trait.role();
	}
}
