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

package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AllyBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Acidic;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Albino;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ArmoredBrute;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Bat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Brute;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CausticSlime;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Crab;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM100;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM200;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM201;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DwarfKing;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Elemental;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ExtractionTargetPolicy;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.FetidRat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Gnoll;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollExile;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Ghoul;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Golem;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Guard;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.HermitCrab;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Monk;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Necromancer;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Senior;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Shaman;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Skeleton;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Slime;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Snake;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SoulSoldiers;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Spinner;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Succubus;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Thief;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Warlock;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Wraith;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Ghost;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.RatKing;
import com.watabou.utils.Random;

import org.junit.After;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class ExtractionTargetPolicyTest {

	@After
	public void releaseActorIdentities() {
		Actor.clear();
	}

	@Test
	public void acceptsEveryAuditedEnemy() {
		assertTrue(ExtractionTargetPolicy.isEligible(new Rat()));
		assertTrue(ExtractionTargetPolicy.isEligible(new Gnoll()));
		assertTrue(ExtractionTargetPolicy.isEligible(new Crab()));
		assertTrue(ExtractionTargetPolicy.isEligible(new Slime()));
		assertTrue(ExtractionTargetPolicy.isEligible(new Skeleton()));
		assertTrue(ExtractionTargetPolicy.isEligible(new Guard()));
		assertTrue(ExtractionTargetPolicy.isEligible(new Bat()));
		assertTrue(ExtractionTargetPolicy.isEligible(new Monk()));
		assertTrue(ExtractionTargetPolicy.isEligible(new Ghoul()));
	}

	// The snake was read and turned down: its defenceVerb() nudges an Adventurer's Guide page every
	// time it dodges in view, which a permanent front-line ally would do for the rest of the run.
	// SoulSoldiersTest.EXPLICITLY_REJECTED records the full reason.
	@Test
	public void rejectsTheSnakeTheAuditTurnedDown() {
		Snake snake = new Snake();

		assertFalse(snake.isImmune(AllyBuff.class));
		assertTrue(SoulSoldiers.hasSaneMaxLvl(snake.maxLvl));
		assertFalse(SoulSoldiers.isAudited(Snake.class));

		assertFalse(ExtractionTargetPolicy.isEligible(snake));
	}

	// The registry is the final authority: rejected Prison monsters which pass most or all upstream
	// checks stay out until their setting or retained behavior has a deliberate solution.
	@Test
	public void rejectsTheOtherOrdinaryPrisonCandidatesAndNecromancerSummon() {
		Random.pushGenerator(0x5A17E1L);
		try {
			for (Mob rejected : new Mob[]{
					new DM100(), new Thief(), new Necromancer(),
					new Necromancer.NecroSkeleton()}) {
				assertEquals(Char.Alignment.ENEMY, rejected.alignment);
				assertFalse(ExtractionTargetPolicy.isEligible(rejected));
			}
		} finally {
			Random.popGenerator();
		}
	}

	// Bat, Ghoul and the three gnoll shaman masks are the Caves classes admitted by this audit.
	// Every deferred or rejected concrete alternative stays out even though most of them satisfy the
	// generic enemy and maxLvl checks.
	@Test
	public void rejectsEveryOtherAuditedCavesCandidate() {
		for (Mob rejected : new Mob[]{
				new Brute(), new ArmoredBrute(),
				new Spinner(), new DM200(), new DM201()}) {
			assertEquals(rejected.getClass().getName(), Char.Alignment.ENEMY, rejected.alignment);
			assertFalse(rejected.getClass().getName(),
					ExtractionTargetPolicy.isEligible(rejected));
		}

		for (Mob admitted : new Mob[]{
				new Shaman.RedShaman(), new Shaman.BlueShaman(), new Shaman.PurpleShaman()}) {
			assertTrue(admitted.getClass().getName(),
					ExtractionTargetPolicy.isEligible(admitted));
		}
	}

	// Monk, Ghoul and the dwarf warlock are the City candidates admitted by this audit. Their boss
	// subclasses remain out because the registry is exact-class; every other audited City
	// alternative is still deferred or rejected.
	@Test
	public void rejectsEveryOtherAuditedCityCandidateAndAuditedSubclass() {
		for (Mob rejected : new Mob[]{
				new Elemental.FireElemental(), new Elemental.FrostElemental(),
				new Elemental.ShockElemental(), new Elemental.ChaosElemental(),
				new Golem(), new Succubus(),
				new DwarfKing.DKGhoul(), new DwarfKing.DKMonk()}) {
			assertEquals(rejected.getClass().getName(), Char.Alignment.ENEMY, rejected.alignment);
			assertFalse(rejected.getClass().getName(),
					ExtractionTargetPolicy.isEligible(rejected));
		}

		assertTrue(ExtractionTargetPolicy.isEligible(new Warlock()));
		assertTrue(ExtractionTargetPolicy.isEligible(new Senior()));
	}

	// A rare variant of an audited monster is audited in its own right; a boss or quest subclass is
	// not, because the registry matches the exact class either way.
	@Test
	public void admitsRareVariantsAndStillRejectsQuestSubclasses() {
		for (Mob variant : new Mob[]{
				new Albino(), new HermitCrab(), new CausticSlime(), new Senior(), new Acidic()}) {
			assertTrue(variant.getClass().getName(), ExtractionTargetPolicy.isEligible(variant));
		}

		assertFalse(ExtractionTargetPolicy.isEligible(new FetidRat()));
		assertFalse(ExtractionTargetPolicy.isEligible(new GnollExile()));
	}

	@Test
	public void rejectsAnAuditedClassCarryingABossMinionProperty() {
		Rat minion = new Rat();
		minion.properties.add(Char.Property.BOSS_MINION);

		assertFalse(ExtractionTargetPolicy.isEligible(minion));
	}

	// maxLvl is what a soul's power is snapshotted from, so an exceptional value is not accepted:
	// max(1, maxLvl - 4) would silently turn a sentinel into a power-one soul.
	@Test
	public void rejectsExceptionalMaxLevels() {
		for (int maxLvl : new int[]{ -2, -1, 0, 29, Integer.MAX_VALUE }) {
			Rat rat = new Rat();
			rat.maxLvl = maxLvl;
			assertFalse("maxLvl " + maxLvl, ExtractionTargetPolicy.isEligible(rat));
		}
	}

	// A Soul Soldier is itself summoned, so it never leaves a remnant of its own, however ordinary
	// the monster it was made from is.
	@Test
	public void rejectsTheHerosOwnSoulSoldiers() {
		Mob soldier = SoulSoldiers.create(Gnoll.class);
		assertNotNull(soldier);
		assertFalse(ExtractionTargetPolicy.isEligible(soldier));

		soldier.alignment = Char.Alignment.ENEMY;
		assertFalse(ExtractionTargetPolicy.isEligible(soldier));
	}

	@Test
	public void rejectsAlliedBaseRat() {
		Rat rat = new Rat();
		rat.alignment = Char.Alignment.ALLY;

		assertFalse(ExtractionTargetPolicy.isEligible(rat));
	}

	@Test
	public void rejectsBossBaseRat() {
		Rat rat = new Rat();
		rat.properties.add(Char.Property.BOSS);

		assertFalse(ExtractionTargetPolicy.isEligible(rat));
	}

	@Test
	public void rejectsMinibossBaseRat() {
		Rat rat = new Rat();
		rat.properties.add(Char.Property.MINIBOSS);

		assertFalse(ExtractionTargetPolicy.isEligible(rat));
	}

	@Test
	public void rejectsNpcAndGhostActors() {
		assertFalse(ExtractionTargetPolicy.isEligible(new RatKing()));
		assertFalse(ExtractionTargetPolicy.isEligible(new Ghost()));
		assertFalse(ExtractionTargetPolicy.isEligible(new Wraith()));
	}

	@Test
	public void rejectsNull() {
		assertFalse(ExtractionTargetPolicy.isEligible(null));
	}
}
