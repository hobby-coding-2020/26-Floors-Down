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

package com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.soulcaster;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Terror;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.SoulDomain;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.effects.Flare;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.SoulOrb;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

import java.util.ArrayList;
import java.util.List;

/**
 * Open Domain: the v2 Soulcaster's self-cast reprisal for holding the front line. It fills the Soul
 * Domain with awe, terrifying every char standing inside it except the caster.
 *
 * <p><b>The awe does not spare allies.</b> Per a locked product decision, the hero's own Soul
 * Soldiers standing in the domain are terrified along with everyone else, and there is no
 * ally-immunity talent or code path anywhere in this class. Recalling the soldiers before casting is
 * the intended cost of the ability, not a bug to be patched.
 *
 * <p>Focused Command is dropped for v2 in favour of this, because the domain talents already amplify
 * a soldier's damage and a second damage-up ability would be redundant; Open Domain is control, not
 * more damage. None of its talents amplify damage for the same reason.
 */
public class OpenDomain extends ArmorAbility {

	/** Base turns of Terror applied to each awed char before {@code LASTING_AWE}. */
	public static final float BASE_TERROR_DURATION = 5f;

	{
		baseChargeUse = 35f;
	}

	// No targetingPrompt(): like Soul Guard this is a self-cast, so ArmorAbility.use() invokes
	// activate() with the hero's own cell and never opens a cell selector.

	@Override
	protected void activate( ClassArmor armor, Hero hero, Integer target ) {
		if (armor == null || hero == null || hero != Dungeon.hero || Dungeon.level == null) {
			return;
		}

		// Every refusal path below must leave charge and the world untouched: nothing is spent and
		// no char is awed unless the cast actually goes through.
		if (equippedSoulOrb(hero) == null) {
			GLog.w(Messages.get(this, "no_orb"));
			return;
		}

		float charge = chargeUse(hero);
		if (armor.charge < charge) {
			GLog.w(Messages.get(ClassArmor.class, "low_charge"));
			return;
		}

		armor.charge -= charge;
		armor.updateQuickslot();

		awe(hero, castRadius(hero), terrorDuration(hero), crippleDuration(hero));

		if (hero.sprite != null && hero.sprite.parent != null) {
			new Flare(8, 32).color(0x66FFFF, true).show(hero.sprite, 2f);
		}

		hero.spendAndNext(Actor.TICK);
	}

	/**
	 * The reach of this cast in cells. It is the domain radius plus {@code OPEN_REACH}, computed here
	 * rather than in {@link SoulDomain} so the talent widens only this one cast and never the domain
	 * that every other Soulcaster effect reads.
	 */
	public static int castRadius( Hero hero ) {
		if (hero == null) {
			return 0;
		}
		return SoulDomain.radius(hero) + hero.pointsInTalent(Talent.OPEN_REACH);
	}

	/** Turns of Terror per cast: base five, plus two per point of {@code LASTING_AWE}. */
	public static float terrorDuration( Hero hero ) {
		if (hero == null) {
			return BASE_TERROR_DURATION;
		}
		return BASE_TERROR_DURATION + 2f * hero.pointsInTalent(Talent.LASTING_AWE);
	}

	/** Turns of Cripple applied to each awed enemy by {@code AWE_BACKLASH}, or zero without it. */
	public static float crippleDuration( Hero hero ) {
		if (hero == null) {
			return 0f;
		}
		return 2f * hero.pointsInTalent(Talent.AWE_BACKLASH);
	}

	/**
	 * Awes every char inside the hero's domain except the hero, applying Terror for
	 * {@code terrorDuration} turns and, to each awed char whose alignment is {@code ENEMY}, Cripple
	 * for {@code crippleDuration} turns when that duration is positive. Returns the chars that were
	 * awed.
	 *
	 * <p>Headless-callable: it walks {@link Actor#chars()} and the pure {@link #inDomain} geometry
	 * only, touches no sprite, sound or window, and asks nothing of the render thread, so a test can
	 * assert exactly which chars were affected without a live scene. It must run on the actor thread
	 * because it mutates buffs.
	 *
	 * <p>There is no ally exemption on purpose: an owned Soul Soldier standing in the domain is awed
	 * exactly like any wild monster. Only the caster is skipped. The Cripple half is gated by the
	 * {@code ENEMY} alignment check, which spares an ally from the extra debuff without sparing it
	 * from the awe itself.
	 */
	public static List<Char> awe( Hero hero, int radius, float terrorDuration,
			float crippleDuration ) {
		ArrayList<Char> awed = new ArrayList<>();
		if (hero == null || radius <= 0) {
			return awed;
		}
		for (Char ch : Actor.chars()) {
			if (ch == hero || !inDomain(hero, ch, radius)) {
				continue;
			}
			Terror terror = Buff.prolong(ch, Terror.class, terrorDuration);
			terror.object = hero.id();
			if (crippleDuration > 0f && ch.alignment == Char.Alignment.ENEMY) {
				Buff.prolong(ch, Cripple.class, crippleDuration);
			}
			awed.add(ch);
		}
		return awed;
	}

	/**
	 * Whether a char is inside the domain for this cast, using an explicit radius so {@code
	 * OPEN_REACH} can widen the reach without changing {@link SoulDomain#radius}. This mirrors
	 * {@link SoulDomain#contains} geometry: a living char whose cell is within Chebyshev distance of
	 * the hero, both cells in bounds. Pure over positions and geometry.
	 */
	private static boolean inDomain( Hero hero, Char ch, int radius ) {
		if (radius <= 0 || ch == null || !ch.isAlive() || Dungeon.level == null) {
			return false;
		}
		int length = Dungeon.level.length();
		if (hero.pos < 0 || hero.pos >= length || ch.pos < 0 || ch.pos >= length) {
			return false;
		}
		return Dungeon.level.distance(hero.pos, ch.pos) <= radius;
	}

	private static SoulOrb equippedSoulOrb( Hero hero ) {
		if (hero.belongings.artifact() instanceof SoulOrb) {
			return (SoulOrb)hero.belongings.artifact();
		}
		if (hero.belongings.misc() instanceof SoulOrb) {
			return (SoulOrb)hero.belongings.misc();
		}
		return null;
	}

	@Override
	public int icon() {
		return HeroIcon.DOMAIN_AWE;
	}

	@Override
	public Talent[] talents() {
		return new Talent[]{Talent.LASTING_AWE, Talent.OPEN_REACH,
				Talent.AWE_BACKLASH, Talent.HEROIC_ENERGY};
	}
}
