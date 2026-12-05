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
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SoulSoldiers;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.SoulOrb;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

public class FocusedCommand extends ArmorAbility {

	private static final int RANGE = 6;
	private static final float BASE_DURATION = 8f;
	private static final int BASE_DAMAGE_PERCENT = 30;

	{
		baseChargeUse = 35f;
	}

	@Override
	public String targetingPrompt() {
		return Messages.get(this, "prompt");
	}

	@Override
	public int targetedPos( Char user, int dst ) {
		return dst;
	}

	@Override
	protected void activate( ClassArmor armor, Hero hero, Integer target ) {
		if (armor == null || target == null || hero == null || hero != Dungeon.hero
				|| Dungeon.level == null || Dungeon.level.heroFOV == null) {
			return;
		}

		if (target < 0 || target >= Dungeon.level.length()
				|| target >= Dungeon.level.heroFOV.length) {
			GLog.w(Messages.get(this, "invalid_target"));
			return;
		}

		Char enemy = Actor.findChar(target);
		if (enemy == null || enemy.pos != target || !enemy.isAlive()
				|| enemy.alignment != Char.Alignment.ENEMY
				|| !Dungeon.level.heroFOV[target]) {
			GLog.w(Messages.get(this, "invalid_target"));
			return;
		}
		if (Dungeon.level.distance(hero.pos, target) > RANGE) {
			GLog.w(Messages.get(this, "too_far"));
			return;
		}
		if (equippedSoulOrb(hero) == null) {
			GLog.w(Messages.get(this, "no_orb"));
			return;
		}

		float charge = chargeUse(hero);
		if (armor.charge < charge) {
			GLog.w(Messages.get(ClassArmor.class, "low_charge"));
			return;
		}
		if (enemy.isImmune(FocusedCommandMark.class)) {
			GLog.w(Messages.get(this, "immune"));
			return;
		}

		float duration = BASE_DURATION
				+ 2f * hero.pointsInTalent(Talent.LINGERING_COMMAND);
		FocusedCommandMark mark = Buff.prolong(enemy, FocusedCommandMark.class, duration);
		if (mark.target != enemy || enemy.buff(FocusedCommandMark.class) != mark) {
			GLog.w(Messages.get(this, "immune"));
			return;
		}
		mark.setDamagePercent(BASE_DAMAGE_PERCENT
				+ 5 * hero.pointsInTalent(Talent.FOCUSED_RESONANCE));
		mark.setFullDuration(duration);

		armor.charge -= charge;
		armor.updateQuickslot();

		int binding = hero.pointsInTalent(Talent.BINDING_ORDER);
		if (binding > 0) {
			Buff.prolong(enemy, Cripple.class, binding);
		}
		for (Mob soldier : SoulOrb.activeOwnedSoldiers(hero)) {
			SoulSoldiers.targetChar(soldier, enemy);
		}

		hero.spendAndNext(Actor.TICK);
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
		return HeroIcon.DEATH_MARK;
	}

	@Override
	public Talent[] talents() {
		return new Talent[]{Talent.FOCUSED_RESONANCE, Talent.LINGERING_COMMAND,
				Talent.BINDING_ORDER, Talent.HEROIC_ENERGY};
	}

	public static class FocusedCommandMark extends FlavourBuff {

		private static final String DAMAGE_PERCENT = "damage_percent";
		private static final String FULL_DURATION = "full_duration";
		private static final int MIN_DAMAGE_PERCENT = 30;
		private static final int MAX_DAMAGE_PERCENT = 50;

		private int damagePercent = MIN_DAMAGE_PERCENT;
		// Only drives how fast the icon fades, so a save from before it was tracked
		// simply starts from the base duration.
		private float fullDuration = BASE_DURATION;

		{
			type = buffType.NEGATIVE;
			announced = true;
			// The casting turn is part of the mark's world-time duration, so the mark
			// expires before the hero acts at the exact duration boundary.
			actPriority = HERO_PRIO + 1;
		}

		public int damagePercent() {
			return damagePercent;
		}

		private void setDamagePercent( int damagePercent ) {
			this.damagePercent = Math.max(MIN_DAMAGE_PERCENT,
					Math.min(MAX_DAMAGE_PERCENT, damagePercent));
		}

		private void setFullDuration( float fullDuration ) {
			this.fullDuration = Math.max(BASE_DURATION, fullDuration);
		}

		@Override
		public int icon() {
			return BuffIndicator.MARK;
		}

		@Override
		public void tintIcon( Image icon ) {
			icon.hardlight(0.3f, 1f, 0.9f);
		}

		@Override
		public float iconFadePercent() {
			return Math.max(0, (fullDuration - visualcooldown()) / fullDuration);
		}

		@Override
		public float visualcooldown() {
			return cooldown();
		}

		// The mark lives on an enemy, where the buff bar is only reachable by
		// examining it, so it also carries a sign the hero can read from the map.
		@Override
		public void fx( boolean on ) {
			if (target == null || target.sprite == null) {
				return;
			}
			if (on) target.sprite.add(CharSprite.State.MARKED);
			else target.sprite.remove(CharSprite.State.MARKED);
		}

		@Override
		public String desc() {
			return Messages.get(this, "desc", damagePercent, dispTurns());
		}

		@Override
		public void storeInBundle( Bundle bundle ) {
			super.storeInBundle(bundle);
			bundle.put(DAMAGE_PERCENT, damagePercent);
			bundle.put(FULL_DURATION, fullDuration);
		}

		@Override
		public void restoreFromBundle( Bundle bundle ) {
			super.restoreFromBundle(bundle);
			setDamagePercent(bundle.getInt(DAMAGE_PERCENT));
			setFullDuration(bundle.contains(FULL_DURATION)
					? bundle.getFloat(FULL_DURATION) : BASE_DURATION);
		}
	}
}
