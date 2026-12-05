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
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bless;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.Flare;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.SoulOrb;
import com.shatteredpixel.shatteredpixeldungeon.levels.TutorialLevel;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

import java.util.Collections;
import java.util.List;

public class SoulGuard extends ArmorAbility {

	{
		baseChargeUse = 35f;
	}

	@Override
	protected void activate( ClassArmor armor, Hero hero, Integer target ) {
		if (armor == null || hero == null || hero != Dungeon.hero || Dungeon.level == null) {
			return;
		}

		float charge = chargeUse(hero);
		if (armor.charge < charge) {
			GLog.w(Messages.get(ClassArmor.class, "low_charge"));
			return;
		}

		List<Mob> soldiers = hasEquippedSoulOrb(hero)
				? SoulOrb.activeOwnedSoldiers(hero) : Collections.emptyList();
		armor.charge -= charge;
		armor.updateQuickslot();

		int barrierPercent = 25 + 5 * hero.pointsInTalent(Talent.THICK_BOND);
		protect(hero, barrierPercent);
		for (Mob soldier : soldiers) {
			protect(soldier, barrierPercent);
		}

		int healingPercent = 5 * hero.pointsInTalent(Talent.HEALING_WAVE);
		if (healingPercent > 0) {
			for (Mob soldier : soldiers) {
				int previousHP = soldier.HP;
				soldier.HP = Math.min(soldier.HT,
						soldier.HP + percentOfMaxHealth(soldier, healingPercent));
				showHealing(soldier, soldier.HP - previousHP);
			}
		}

		float blessDuration = 2f * hero.pointsInTalent(Talent.RESTORE_ORDER);
		if (blessDuration > 0f) {
			bless(hero, blessDuration);
			for (Mob soldier : soldiers) {
				float soldierDuration = blessDuration
						+ soldier.cooldown() - soldier.attackDelay();
				bless(soldier, soldierDuration);
			}
		}

		if (Dungeon.level instanceof TutorialLevel) {
			((TutorialLevel) Dungeon.level).guardedSoldiers(soldiers);
		}
		hero.spendAndNext(Actor.TICK);
	}

	private static boolean hasEquippedSoulOrb( Hero hero ) {
		return hero.belongings.artifact() instanceof SoulOrb
				|| hero.belongings.misc() instanceof SoulOrb;
	}

	private static void protect( Char recipient, int percent ) {
		Buff.affect(recipient, Barrier.class).setShield(percentOfMaxHealth(recipient, percent));
	}

	private static void showHealing( Char recipient, int restoredHP ) {
		if (restoredHP > 0 && hasRenderSprite(recipient)) {
			recipient.sprite.showStatusWithIcon(CharSprite.POSITIVE,
					Integer.toString(restoredHP), FloatingText.HEALING);
		}
	}

	private static void bless( Char recipient, float duration ) {
		Buff.prolong(recipient, Bless.class, duration);
		if (hasRenderSprite(recipient)) {
			new Flare(6, 32).color(0xFFFF00, true).show(recipient.sprite, 2f);
		}
	}

	private static boolean hasRenderSprite( Char recipient ) {
		return recipient.sprite != null && recipient.sprite.parent != null;
	}

	private static int percentOfMaxHealth( Char recipient, int percent ) {
		return (int)(((long)recipient.HT * percent + 99L) / 100L);
	}

	@Override
	public int icon() {
		return HeroIcon.SOUL_GUARD;
	}

	@Override
	public Talent[] talents() {
		return new Talent[]{Talent.THICK_BOND, Talent.HEALING_WAVE,
				Talent.RESTORE_ORDER, Talent.HEROIC_ENERGY};
	}
}
