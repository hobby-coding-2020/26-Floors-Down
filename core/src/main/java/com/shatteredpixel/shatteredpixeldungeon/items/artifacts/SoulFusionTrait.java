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

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Acidic;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Albino;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Bat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CausticSlime;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Crab;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Ghoul;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Gnoll;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Guard;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.HermitCrab;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Monk;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RipperDemon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Scorpio;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Senior;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Shaman;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Skeleton;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Slime;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Warlock;

/** Exact-class authority for the representative ability of each audited Soul Soldier. */
public enum SoulFusionTrait {

	ISOLATED_HUNT(Rat.class, SoulFusionRole.ATTACK, true),
	OPENING_WOUND(Albino.class, SoulFusionRole.ATTACK, true),
	HUNTERS_EYE(Gnoll.class, SoulFusionRole.ATTACK, true),
	BONE_SHARD_BURST(Skeleton.class, SoulFusionRole.ATTACK, true),
	NOT_DONE_YET(Ghoul.class, SoulFusionRole.ATTACK, true),
	HUNTING_LEAP(RipperDemon.class, SoulFusionRole.ATTACK, true),

	SWALLOWED_IMPACT(Slime.class, SoulFusionRole.GUARD, true),
	ACIDIC_HIDE(CausticSlime.class, SoulFusionRole.GUARD, true),
	SOUL_CHAIN(Guard.class, SoulFusionRole.GUARD, true),
	DISCARDED_SHELL(HermitCrab.class, SoulFusionRole.GUARD, true),

	SIDE_STEP(Crab.class, SoulFusionRole.MOBILITY, true),
	BLOOD_RETURN(Bat.class, SoulFusionRole.MOBILITY, true),
	ONE_PERFECT_BLOCK(Monk.class, SoulFusionRole.MOBILITY, true),
	DEFLECT_AND_RETURN(Senior.class, SoulFusionRole.MOBILITY, true),

	POISON_STING(Scorpio.class, SoulFusionRole.HEX, true),
	MELTING_VENOM(Acidic.class, SoulFusionRole.HEX, true),
	SPREADING_WEAKNESS(Shaman.RedShaman.class, SoulFusionRole.HEX, true),
	CRUMBLING_DEFENSE(Shaman.BlueShaman.class, SoulFusionRole.HEX, true),
	ERRANT_FATE(Shaman.PurpleShaman.class, SoulFusionRole.HEX, true),
	CURSE_HARVEST(Warlock.class, SoulFusionRole.HEX, true);

	private final Class<? extends Mob> mobClass;
	private final SoulFusionRole role;
	private final boolean implemented;

	SoulFusionTrait( Class<? extends Mob> mobClass, SoulFusionRole role, boolean implemented ) {
		this.mobClass = mobClass;
		this.role = role;
		this.implemented = implemented;
	}

	public Class<? extends Mob> mobClass() {
		return mobClass;
	}

	public SoulFusionRole role() {
		return role;
	}

	public boolean implemented() {
		return implemented;
	}

	/** Deliberately exact: audited subclasses never inherit another creature's fusion trait. */
	public static SoulFusionTrait forClass( Class<? extends Mob> mobClass ) {
		if (mobClass == null) return null;
		for (SoulFusionTrait trait : values()) {
			if (trait.mobClass == mobClass) return trait;
		}
		return null;
	}
}
