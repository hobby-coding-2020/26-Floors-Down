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

package com.shatteredpixel.shatteredpixeldungeon.actors.hero;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;

/**
 * The Soulcaster's Soul Domain: the area around the hero inside which their own Soul Soldiers fight
 * harder.
 *
 * <p>The point of it is positional. Before this, nothing stopped the player from sending a soldier
 * down a corridor and watching from the far end, so every shared talent could only ever be about
 * keeping that soldier alive. A bonus that exists only near the hero makes standing on the front
 * line the price of the roster being strong, and it does so without touching what the hero swings:
 * no weapon type is favoured, which is a locked product decision.
 *
 * <p>The bonus is strictly additive with the other Soulcaster outgoing bonuses and is never a
 * penalty outside the radius. A soldier out of the domain fights exactly as well as it did before
 * this class existed, so the balance every earlier slice was tuned against still holds, and a
 * multiplicative reading could not run away late game.
 *
 * <p>Everything here is a pure function of the hero, a char and the level's geometry. Nothing walks
 * {@code Dungeon.level.mobs} and nothing reaches {@code Actor.id()}, so these calls are safe from
 * the render thread as well as the actor thread. Callers that need to find the hero's soldiers must
 * still obey the ownership and thread rules of whichever lookup they use.
 */
public final class SoulDomain {

	/**
	 * Cells from the hero, before subclass and talent adjustments.
	 *
	 * <p>Three rather than two: {@code BOND_PROTECTION} already uses two cells for "practically
	 * touching", and the domain has to be big enough that walking in with the soldier is a plan
	 * rather than a shuffle, while still small enough that hanging back gives it up.
	 */
	public static final int BASE_RADIUS = 3;

	/** Added to a soldier's direct attack damage multiplier while it is inside the domain. */
	public static final float SOLDIER_DAMAGE_BONUS = 0.10f;

	private SoulDomain() {
	}

	/**
	 * The current radius in cells, or {@code 0} for anyone who is not a Soulcaster.
	 *
	 * <p>A radius of zero means there is no domain at all, not a domain covering only the hero's own
	 * cell, which is why {@link #contains} rejects it outright.
	 */
	public static int radius( Hero hero ) {
		if (hero == null || hero.heroClass != HeroClass.SOULCASTER) {
			return 0;
		}
		return Math.max(0,
				BASE_RADIUS + subClassAdjustment(hero.subClass) + expansionBonus(hero));
	}

	/**
	 * {@code DOMAIN_EXPANSION} widens the domain by one cell per point, so a maxed talent reaches two
	 * further. It is a pure read of the hero's talent points and never negative.
	 */
	private static int expansionBonus( Hero hero ) {
		return hero.pointsInTalent(Talent.DOMAIN_EXPANSION);
	}

	/**
	 * Soul Commander reaches one cell further and Soulbinder one cell less.
	 *
	 * <p>This is what stops the two subclasses being the same class with a different soldier count.
	 * The Commander plays wide and thin, the Soulbinder narrow and dense; the density half of that
	 * arrives with the subclass coefficient slice, so for now only the reach differs.
	 */
	private static int subClassAdjustment( HeroSubClass subClass ) {
		if (subClass == HeroSubClass.SOULCOMMANDER) {
			return 1;
		}
		if (subClass == HeroSubClass.SOULBINDER) {
			return -1;
		}
		return 0;
	}

	/**
	 * Whether this char is standing inside the hero's domain right now.
	 *
	 * <p>Says nothing about ownership: a wild monster inside the radius is "in the domain" as far as
	 * geometry goes, and it is the caller's job to have established that the char is a soldier the
	 * hero's Orb owns. A dead char is never inside, so a bonus cannot be read off a corpse between
	 * the killing blow and its removal.
	 */
	public static boolean contains( Hero hero, Char ch ) {
		int radius = radius(hero);
		if (radius <= 0 || ch == null || !ch.isAlive() || Dungeon.level == null) {
			return false;
		}
		int length = Dungeon.level.length();
		if (hero.pos < 0 || hero.pos >= length || ch.pos < 0 || ch.pos >= length) {
			return false;
		}
		return Dungeon.level.distance(hero.pos, ch.pos) <= radius;
	}

	/**
	 * The personal reach in cells at which a specific owned soldier still counts as inside the
	 * domain, widened by {@code WIDE_DEPLOYMENT} for a Soul Commander.
	 *
	 * <p>This is the Commander's answer to the Soulbinder doubling its narrow domain: rather than
	 * one bigger domain for everyone, each of the Commander's own soldiers keeps its bonus one cell
	 * further out per point, so a wide, thin formation is rewarded. It is a pure read of the hero's
	 * talent points and never changes {@link #radius}, so the hero's own reach — and every other
	 * class — is untouched, exactly like {@code OpenDomain.castRadius} keeps its widening local.
	 * The widening only ever applies to a Soul Commander, so a Soulbinder gets the plain radius.
	 */
	public static int soldierReach( Hero hero ) {
		int radius = radius(hero);
		if (radius <= 0) {
			return radius;
		}
		if (hero.subClass == HeroSubClass.SOULCOMMANDER) {
			return radius + hero.pointsInTalent(Talent.WIDE_DEPLOYMENT);
		}
		return radius;
	}

	/**
	 * Whether a specific soldier is inside the hero's domain for that soldier, honouring
	 * {@code WIDE_DEPLOYMENT}'s per-soldier reach. Ownership is the caller's responsibility, exactly
	 * as with {@link #contains}: geometry alone never establishes that the char is an owned soldier.
	 */
	public static boolean containsForSoldier( Hero hero, Char soldier ) {
		int reach = soldierReach(hero);
		if (reach <= 0 || soldier == null || !soldier.isAlive() || Dungeon.level == null) {
			return false;
		}
		int length = Dungeon.level.length();
		if (hero.pos < 0 || hero.pos >= length || soldier.pos < 0 || soldier.pos >= length) {
			return false;
		}
		return Dungeon.level.distance(hero.pos, soldier.pos) <= reach;
	}
}
