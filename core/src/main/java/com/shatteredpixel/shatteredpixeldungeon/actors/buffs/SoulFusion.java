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

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.SoulFusionRole;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.SoulOrb;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.SoulSpriteTexture;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

import java.util.Locale;

/** The timed hero-side half of Soul Fusion. The Orb and its FUSED imprint remain authoritative. */
public class SoulFusion extends FlavourBuff {

	public static final float DURATION = 20f;
	public static final float COOLDOWN = 60f;
	public static final float HEX_COOLDOWN = 8f;

	private static final String ACTOR_ID = "actor_id";
	private static final String ROLE = "role";
	private static final String RANK = "rank";
	private static final String VALIDATION_CLOCK = "validation_clock";

	private int actorId;
	private SoulFusionRole role;
	private int rank;
	private float validationClock;
	private boolean validValidationClock = true;
	private boolean validClaim = true;

	{
		type = buffType.POSITIVE;
		announced = true;
		// The approved duration includes the casting turn, so expiry wins ties with the hero.
		actPriority = HERO_PRIO + 1;
	}

	public SoulFusion set( int actorId, SoulFusionRole role, int rank ) {
		this.actorId = actorId;
		this.role = role;
		this.rank = Math.max(0, Math.min(3, rank));
		this.validationClock = Actor.now();
		this.validValidationClock = finite(validationClock);
		this.validClaim = actorId > 0 && role != null && rank >= 0 && rank <= 3;
		return this;
	}

	public int actorId() {
		return actorId;
	}

	public SoulFusionRole role() {
		return role;
	}

	public int rank() {
		return rank;
	}

	public int value() {
		return role == null ? 0 : role.value(rank);
	}

	public boolean hasValidClaim() {
		return validClaim && validValidationClock
				&& actorId > 0 && role != null && rank >= 0 && rank <= 3;
	}

	/** Restore-time validation for this feature's fixed duration, without changing generic buffs. */
	public boolean hasValidRemainingDuration() {
		return hasValidRemainingDuration(this, DURATION);
	}

	/**
	 * Actor timestamps are normalized by whole turns before save, while Actor.now is reset to zero
	 * before restore. This reference retains the saved fractional phase solely for strict duration
	 * validation; scheduling continues to use the actors' unchanged timestamps.
	 */
	static float remainingForValidation( Buff timer ) {
		if (timer == null) return Float.NaN;
		SoulFusion fusion = timer.target == null ? null : timer.target.buff(SoulFusion.class);
		if (fusion == null) return timer.cooldown();
		float reference = fusion.currentValidationClock();
		return finite(reference)
				? timer.cooldown() + Actor.now() - reference : Float.NaN;
	}

	static boolean hasValidRemainingDuration( Buff timer, float maximum ) {
		float remaining = remainingForValidation(timer);
		return finite(remaining) && remaining > 0f && remaining <= maximum;
	}

	private float currentValidationClock() {
		return validValidationClock ? Math.max(validationClock, Actor.now()) : Float.NaN;
	}

	private static boolean finite( float value ) {
		return !Float.isNaN(value) && !Float.isInfinite(value);
	}

	@Override
	public void fixTime( float decrement ) {
		super.fixTime(decrement);
		validationClock -= decrement;
		validValidationClock = validValidationClock && finite(validationClock);
	}

	@Override
	public boolean act() {
		if (target instanceof Hero) {
			SoulOrb.endFusion((Hero)target);
		} else {
			detach();
		}
		return true;
	}

	@Override
	public int icon() {
		return BuffIndicator.SOUL_FUSION;
	}

	@Override
	public void fx(boolean on) {
		if (on) target.sprite.add(CharSprite.State.SOUL_FUSION);
		else target.sprite.remove(CharSprite.State.SOUL_FUSION);
	}

	@Override
	public void tintIcon( Image icon ) {
		icon.hardlight(SoulSpriteTexture.SOUL_COLOR);
	}

	@Override
	public float iconFadePercent() {
		return Math.max(0f, (DURATION - cooldown()) / DURATION);
	}

	@Override
	public String iconTextDisplay() {
		return Integer.toString(Math.max(0, (int)Math.ceil(cooldown())));
	}

	@Override
	public String desc() {
		String key = role == null ? "desc_unknown"
				: "desc_" + role.name().toLowerCase(Locale.ENGLISH);
		String base = Messages.get(this, key, value(), dispTurns(cooldown()));
		if (!(target instanceof Hero)) return base;
		Hero hero = (Hero)target;
		SoulFusionTraitState state = hero.buff(SoulFusionTraitState.class);
		if (state == null || !state.matches(this, state.trait())) return base;
		String traitDesc;
			switch (state.trait()) {
			case ISOLATED_HUNT:
				traitDesc = Messages.get(this, "trait_isolated_hunt",
						state.rankValue(15, 20, 25, 30));
				break;
			case OPENING_WOUND:
				traitDesc = Messages.get(this, "trait_opening_wound",
						state.rankValue(20, 30, 40, 50), traitTimerStatus(hero,
						SoulFusionTraitState.OpeningWoundCooldown.class));
				break;
			case HUNTERS_EYE:
				SoulFusionTraitState.HuntersEyeMark hunterMark =
						hero.buff(SoulFusionTraitState.HuntersEyeMark.class);
				SoulFusionTraitState.HuntersEyeMaturation hunterMaturation =
						hero.buff(SoulFusionTraitState.HuntersEyeMaturation.class);
				String hunterStatus;
				if (hunterMark != null) {
					hunterStatus = hunterMaturation == null
							? Messages.get(this, "status_mark_prepared")
							: Messages.get(this, "status_mark_maturing",
							dispTurns(hunterMaturation.cooldown()));
				} else {
					hunterStatus = traitTimerStatus(hero,
							SoulFusionTraitState.HuntersEyeCooldown.class);
				}
				traitDesc = Messages.get(this, "trait_hunters_eye",
						state.rankValue(25, 35, 45, 55), hunterStatus);
				break;
			case BONE_SHARD_BURST:
				traitDesc = Messages.get(this, "trait_bone_shard_burst", state.power(),
						state.boneShards(), soulSkillStatus(hero));
				break;
			case NOT_DONE_YET:
				SoulFusionTraitState.GhoulFusionShield ghoulShield =
						hero.buff(SoulFusionTraitState.GhoulFusionShield.class);
				String ghoulStatus = ghoulShield != null
						? Messages.get(this, "status_shielding", ghoulShield.shielding())
						: state.ghoulTriggered() ? Messages.get(this, "status_used")
						: Messages.get(this, "status_ready");
				traitDesc = Messages.get(this, "trait_not_done_yet",
							state.rankValue(15, 20, 25, 30), state.ghoulShieldAmount(), ghoulStatus);
				break;
			case HUNTING_LEAP:
				String leapStatus = hero.buff(SoulFusionTraitState.HuntingLeapWindow.class) != null
						? Messages.get(this, "status_leap_prepared") : soulSkillStatus(hero);
				traitDesc = Messages.get(this, "trait_hunting_leap",
						state.huntingLeapBleedPercent(), leapStatus);
				break;
			case SWALLOWED_IMPACT:
				SoulFusionTraitState.SlimeReturnWindow slimeWindow =
						hero.buff(SoulFusionTraitState.SlimeReturnWindow.class);
				SoulFusionTraitState.SlimeDefenseCooldown slimeCooldown =
						hero.buff(SoulFusionTraitState.SlimeDefenseCooldown.class);
				String slimeStatus;
				if (slimeWindow != null) {
					slimeStatus = Messages.get(this, "status_swallowed_impact_stored",
							state.slimeStored());
				} else if (slimeCooldown != null) {
					slimeStatus = Messages.get(this, "status_swallowed_impact_cooldown",
							dispTurns(slimeCooldown.cooldown()));
				} else {
					slimeStatus = Messages.get(this, "status_ready");
				}
				traitDesc = Messages.get(this, "trait_swallowed_impact",
						state.rankValue(40, 45, 50, 55), 2 * state.power(), slimeStatus);
				break;
			case ACIDIC_HIDE:
				traitDesc = Messages.get(this, "trait_acidic_hide",
						state.rankValue(2, 3, 4, 5), traitTimerStatus(hero,
						SoulFusionTraitState.AcidicHideCooldown.class));
				break;
			case SOUL_CHAIN:
				traitDesc = Messages.get(this, "trait_soul_chain",
						state.soulChainRootsDuration(), soulSkillStatus(hero));
				break;
			case DISCARDED_SHELL:
				String shellStatus = hero.buff(SoulFusionTraitState.DiscardedShellStance.class) != null
						? Messages.get(this, "status_shell_active") : soulSkillStatus(hero);
				traitDesc = Messages.get(this, "trait_discarded_shell",
						state.discardedShellReduction(), shellStatus);
				break;
			case SIDE_STEP:
				String sideStatus = hero.buff(SoulFusionTraitState.SideStepOpportunity.class) != null
						? Messages.get(this, "status_step_prepared")
						: traitTimerStatus(hero, SoulFusionTraitState.SideStepCooldown.class);
				traitDesc = Messages.get(this, "trait_side_step",
						state.rankValue(35, 40, 45, 50), sideStatus);
				break;
			case BLOOD_RETURN:
				traitDesc = Messages.get(this, "trait_blood_return",
						state.rankValue(15, 20, 25, 30),
						Messages.decimalFormat("#.##", state.batTotalCap()),
						Messages.decimalFormat("#.##", state.batWindowCap()),
						Messages.decimalFormat("#.##", state.batRemaining()));
				break;
			case ONE_PERFECT_BLOCK:
				SoulFusionTraitState.MonkRecharge monk =
						hero.buff(SoulFusionTraitState.MonkRecharge.class);
				traitDesc = Messages.get(this, "trait_one_perfect_block",
						state.rankValue(10, 9, 8, 7), monk == null
								? Messages.get(this, "status_prepared")
								: Messages.get(this, "status_recharging", dispTurns(monk.cooldown())));
				break;
			case DEFLECT_AND_RETURN:
				String deflectStatus = hero.buff(SoulFusionTraitState.DeflectReturnWindow.class) != null
						? Messages.get(this, "status_return_prepared")
						: traitTimerStatus(hero, SoulFusionTraitState.DeflectCooldown.class);
				traitDesc = Messages.get(this, "trait_deflect_and_return",
						state.rankValue(50, 60, 70, 80), state.rankValue(30, 40, 50, 60),
						deflectStatus);
				break;
			case POISON_STING:
				int turns = state.rankValue(4, 5, 6, 7);
				traitDesc = Messages.get(this, "trait_poison_sting", turns, hexStatus(hero), Poison.damageForDuration(turns));
				break;
			case CRUMBLING_DEFENSE:
				traitDesc = Messages.get(this, "trait_crumbling_defense",
						state.rankValue(2, 3, 4, 5), hexStatus(hero));
				break;
			case MELTING_VENOM:
				traitDesc = Messages.get(this, "trait_melting_venom",
						state.rankValue(3, 4, 5, 6), hexStatus(hero));
				break;
			case SPREADING_WEAKNESS:
				traitDesc = Messages.get(this, "trait_spreading_weakness", hexStatus(hero));
				break;
			case ERRANT_FATE:
				traitDesc = Messages.get(this, "trait_errant_fate",
						state.rankValue(2, 3, 4, 5), hexStatus(hero));
				break;
			case CURSE_HARVEST:
				SoulFusionTraitState.CurseHarvestMark curseMark =
						hero.buff(SoulFusionTraitState.CurseHarvestMark.class);
				String curseStatus = curseMark == null ? soulSkillStatus(hero)
						: Messages.get(this, "status_curse_mark",
						state.curseHarvestStage(hero, curseMark.targetId()));
				SoulFusionTraitState.CurseHarvestShield curseShield =
						hero.buff(SoulFusionTraitState.CurseHarvestShield.class);
				traitDesc = Messages.get(this, "trait_curse_harvest", state.power(),
						state.curseHarvestShieldCap(), curseStatus,
						curseShield == null ? 0 : curseShield.shielding());
				break;
			default:
				return base;
		}
		return base + "\n\n" + traitDesc;
	}

	private String hexStatus( Hero hero ) {
		HexCooldown cooldown = hero.buff(HexCooldown.class);
		return cooldown == null ? Messages.get(this, "status_ready")
				: Messages.get(this, "status_recharging", dispTurns(cooldown.cooldown()));
	}

	private String soulSkillStatus( Hero hero ) {
		SoulFusionTraitState.SoulSkillCooldown cooldown =
				hero.buff(SoulFusionTraitState.SoulSkillCooldown.class);
		return cooldown == null ? Messages.get(this, "status_ready")
				: Messages.get(this, "status_recharging", dispTurns(cooldown.cooldown()));
	}

	private <T extends Buff> String traitTimerStatus( Hero hero, Class<T> timerClass ) {
		T timer = hero.buff(timerClass);
		return timer == null ? Messages.get(this, "status_ready")
				: Messages.get(this, "status_recharging", dispTurns(timer.cooldown()));
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle(bundle);
		bundle.put(ACTOR_ID, actorId);
		if (role != null) bundle.put(ROLE, role);
		bundle.put(RANK, rank);
		bundle.put(VALIDATION_CLOCK, currentValidationClock());
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle(bundle);
		actorId = bundle.getInt(ACTOR_ID);
		int restoredRank = bundle.getInt(RANK);
		rank = Math.max(0, Math.min(3, restoredRank));
		validationClock = bundle.contains(VALIDATION_CLOCK)
				? bundle.getFloat(VALIDATION_CLOCK, Float.NaN) : Actor.now();
		validValidationClock = finite(validationClock);
		role = null;
		if (bundle.contains(ROLE)) {
			try {
				role = SoulFusionRole.valueOf(bundle.getString(ROLE));
			} catch (IllegalArgumentException ignored) {
				// Invalid claim is reconciled to READY by SoulOrb after the whole Hero restores.
			}
		}
		validClaim = actorId > 0 && role != null && restoredRank >= 0 && restoredRank <= 3
				&& validValidationClock;
	}

	/** Global fusion recast lock. It deliberately survives death and runs without the Orb equipped. */
	public static class Cooldown extends FlavourBuff {
		{
			revivePersists = true;
			announced = false;
			actPriority = HERO_PRIO + 1;
		}

		public boolean hasValidRemainingDuration() {
			return SoulFusion.hasValidRemainingDuration(this, COOLDOWN);
		}
	}

	/** One hero-wide interval between HEX applications. */
	public static class HexCooldown extends FlavourBuff {
		{
			revivePersists = true;
			announced = false;
			actPriority = HERO_PRIO + 1;
		}

		public boolean hasValidRemainingDuration() {
			return SoulFusion.hasValidRemainingDuration(this, HEX_COOLDOWN);
		}
	}
}
