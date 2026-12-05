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

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AllyBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.NPC;

public final class ExtractionTargetPolicy {

	private ExtractionTargetPolicy() {
	}

	/**
	 * Whether one defeated monster may leave a Soul Remnant.
	 *
	 * <p>The rule composes two audits. Upstream's own is
	 * {@code !isImmune(AllyBuff.class)}: {@code BOSS}, {@code MINIBOSS} and {@code STATIC} chars
	 * declare {@code AllyBuff} as an immunity, which is exactly what {@code WandOfCorruption} gates
	 * corrupting an enemy on, and it keeps excluding new bosses as upstream adds them. It is
	 * necessary but not sufficient: boss minions, quest and summon spawns, and mobs which never
	 * award experience all pass it. Ours is {@link SoulSoldiers#isAudited}, the explicit registry of
	 * classes a human has read and cleared, and it is the final authority — an unaudited class never
	 * becomes eligible merely because upstream would allow corrupting it.
	 *
	 * <p>The clauses in between are about this instance rather than its class: alignment, the
	 * properties it is carrying right now, and whether it is already one of the hero's own Soul
	 * Soldiers, which is itself summoned and so leaves no remnant.
	 */
	public static boolean isEligible( Mob mob ) {
		return mob != null
				&& mob.alignment == Char.Alignment.ENEMY
				&& !(mob instanceof NPC)
				&& !Char.hasProp(mob, Char.Property.BOSS)
				&& !Char.hasProp(mob, Char.Property.MINIBOSS)
				&& !Char.hasProp(mob, Char.Property.BOSS_MINION)
				&& !mob.isImmune(AllyBuff.class)
				&& !SoulSoldiers.isSoulSoldier(mob)
				&& SoulSoldiers.hasAuditedSoulPower(mob)
				&& SoulSoldiers.isAudited(mob.getClass());
	}
}
