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

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.SoulFusionTrait;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.SoulOrb;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.watabou.utils.Bundle;

import java.util.HashSet;

/** Serializable per-cast snapshots and resources for implemented Soul Fusion traits. */
public class SoulFusionTraitState extends Buff {

	public static final float SLIME_RETURN_DURATION = 4f;
	public static final float SLIME_DEFENSE_COOLDOWN = 8f;
	public static final float BLOOD_RETURN_WINDOW = 1f;
	public static final float OPENING_WOUND_COOLDOWN = 8f;
	public static final float HUNTERS_EYE_MARK_DURATION = 6f;
	public static final float HUNTERS_EYE_MATURATION = 2f;
	public static final float HUNTERS_EYE_COOLDOWN = 6f;
	public static final float NOT_DONE_YET_DURATION = 5f;
	public static final float ACIDIC_HIDE_COOLDOWN = 8f;
	public static final float SIDE_STEP_WINDOW = 3f;
	public static final float SIDE_STEP_COOLDOWN = 4f;
	public static final float DEFLECT_RETURN_WINDOW = 3f;
	public static final float DEFLECT_COOLDOWN = 8f;
	public static final float BONE_SHARD_COOLDOWN = 6f;
	public static final float MANUAL_SKILL_COOLDOWN = 8f;
	public static final float HUNTING_LEAP_WINDOW = 3f;
	public static final float DISCARDED_SHELL_DURATION = 4f;
	public static final float CURSE_HARVEST_MARK_DURATION = 8f;
	public static final float CURSE_HARVEST_SHIELD_DURATION = 4f;
	private static final float HELPER_TIMER_EPSILON = 0.001f;

	private static final String ACTOR_ID = "actor_id";
	private static final String TRAIT = "trait";
	private static final String RANK = "rank";
	private static final String STARTING_HT = "starting_ht";
	private static final String STARTING_LEVEL = "starting_level";
	private static final String POWER = "power";
	private static final String SLIME_STORED = "slime_stored";
	private static final String BAT_USED = "bat_used";
	private static final String BAT_FRACTION = "bat_fraction";
	private static final String BAT_WINDOW_USED = "bat_window_used";
	private static final String GHOUL_TRIGGERED = "ghoul_triggered";
	private static final String BONE_SHARDS = "bone_shards";

	private int actorId;
	private SoulFusionTrait trait;
	private int rank;
	private int startingHT;
	private int startingLevel;
	private int power;
	private int slimeStored;
	private float batUsed;
	private float batFraction;
	private float batWindowUsed;
	private boolean ghoulTriggered;
	private int boneShards;
	private transient int ripperPendingTargetId;
	private boolean validClaim = true;

	public SoulFusionTraitState set( int actorId, SoulFusionTrait trait, int rank,
			int startingHT, int startingLevel ) {
		this.actorId = actorId;
		this.trait = trait;
		this.rank = rank;
		this.startingHT = startingHT;
		this.startingLevel = startingLevel;
		this.power = powerFor(startingLevel, rank);
		this.validClaim = basicValuesValid();
		return this;
	}

	public static int powerFor( int heroLevel, int rank ) {
		return 2 + (int)Math.ceil(heroLevel / 4f) + rank;
	}

	public int actorId() {
		return actorId;
	}

	public SoulFusionTrait trait() {
		return trait;
	}

	public int rank() {
		return rank;
	}

	public int startingHT() {
		return startingHT;
	}

	public int startingLevel() {
		return startingLevel;
	}

	public int power() {
		return power;
	}

	public int rankValue( int... values ) {
		return values[Math.max(0, Math.min(3, rank))];
	}

	public int openingWoundPercent() { return rankValue(20, 30, 40, 50); }
	public int huntersEyeArmorIgnorePercent() { return rankValue(25, 35, 45, 55); }
	public int ghoulShieldPercent() { return rankValue(15, 20, 25, 30); }
	public int acidicHideDuration() { return rankValue(2, 3, 4, 5); }
	public int sideStepReductionPercent() { return rankValue(35, 40, 45, 50); }
	public int deflectReductionPercent() { return rankValue(50, 60, 70, 80); }
	public int deflectReturnBonusPercent() { return rankValue(30, 40, 50, 60); }
	public int meltingVenomDuration() { return rankValue(3, 4, 5, 6); }
	public int errantFateDuration() { return rankValue(2, 3, 4, 5); }
	public int huntingLeapBleedPercent() { return rankValue(50, 60, 70, 80); }
	public int soulChainRootsDuration() { return soulChainRootsDuration(rank); }
	public static int soulChainRootsDuration( int rank ) { return rank < 2 ? 2 : 3; }
	public int discardedShellReduction() { return rankValue(4, 6, 8, 10); }

	public int boneShards() {
		return boneShards;
	}

	/** At most one shard is earned in any rolling game-time turn. */
	public boolean gainBoneShard( Hero hero ) {
		if (trait != SoulFusionTrait.BONE_SHARD_BURST || hero == null || boneShards >= 3
				|| hero.buff(BoneShardGuard.class) != null) return false;
		boneShards++;
		Buff.affect(hero, BoneShardGuard.class, TICK);
		return true;
	}

	public int consumeBoneShards() {
		int result = boneShards;
		boneShards = 0;
		return result;
	}

	public void beginManualSkillCooldown( Hero hero ) {
		if (hero == null || !isManualTrait()) return;
		float duration = trait == SoulFusionTrait.BONE_SHARD_BURST
				? BONE_SHARD_COOLDOWN : MANUAL_SKILL_COOLDOWN;
		Buff.affect(hero, SoulSkillCooldown.class, duration);
	}

	public boolean isManualTrait() {
		return trait == SoulFusionTrait.BONE_SHARD_BURST
				|| trait == SoulFusionTrait.HUNTING_LEAP
				|| trait == SoulFusionTrait.SOUL_CHAIN
				|| trait == SoulFusionTrait.DISCARDED_SHELL
				|| trait == SoulFusionTrait.CURSE_HARVEST;
	}

	public void beginHuntingLeapWindow( Hero hero ) {
		if (trait == SoulFusionTrait.HUNTING_LEAP && hero != null) {
			Buff.affect(hero, HuntingLeapWindow.class, HUNTING_LEAP_WINDOW);
		}
	}

	public void armHuntingLeapHit( int targetId ) {
		ripperPendingTargetId = trait == SoulFusionTrait.HUNTING_LEAP ? targetId : 0;
	}

	public boolean isHuntingLeapHit( int targetId ) {
		return targetId > 0 && ripperPendingTargetId == targetId;
	}

	public void clearHuntingLeapHit() {
		ripperPendingTargetId = 0;
	}

	public void beginDiscardedShell( Hero hero ) {
		if (trait == SoulFusionTrait.DISCARDED_SHELL && hero != null) {
			Buff.affect(hero, DiscardedShellStance.class, DISCARDED_SHELL_DURATION)
					.anchor(hero.pos);
		}
	}

	public void beginCurseHarvestMark( Hero hero, int targetId ) {
		if (trait != SoulFusionTrait.CURSE_HARVEST || hero == null || targetId <= 0) return;
		Buff.detach(hero, CurseHarvestMark.class);
		Buff.affect(hero, CurseHarvestMark.class, CURSE_HARVEST_MARK_DURATION)
				.targetId(targetId);
	}

	public int curseHarvestStage( Hero hero, int targetId ) {
		CurseHarvestMark mark = hero == null ? null : hero.buff(CurseHarvestMark.class);
		if (trait != SoulFusionTrait.CURSE_HARVEST || mark == null
				|| mark.targetId() != targetId) return 0;
		float age = CURSE_HARVEST_MARK_DURATION - mark.cooldown();
		return age >= 4f - HELPER_TIMER_EPSILON ? 3
				: age >= 2f - HELPER_TIMER_EPSILON ? 2 : 1;
	}

	public void consumeCurseHarvestMark( Hero hero ) {
		Buff.detach(hero, CurseHarvestMark.class);
	}

	public int curseHarvestShieldCap() {
		return Math.max(1, Math.round(startingHT * 0.10f));
	}

	public void grantCurseHarvestShield( Hero hero, int actualHealthDamage ) {
		if (trait != SoulFusionTrait.CURSE_HARVEST || hero == null || actualHealthDamage <= 0) return;
		int amount = Math.min(curseHarvestShieldCap(), Math.round(actualHealthDamage * 0.25f));
		if (amount <= 0) return;
		CurseHarvestShield shield = Buff.affect(hero, CurseHarvestShield.class);
		if (hero.buff(CurseHarvestShield.class) == shield) {
			shield.set(Math.min(curseHarvestShieldCap(), shield.shielding() + amount),
					CURSE_HARVEST_SHIELD_DURATION);
		}
	}

	public boolean hasValidClaim() {
		return validClaim && basicValuesValid() && resourcesValid();
	}

	public boolean matches( SoulFusion fusion, SoulFusionTrait expectedTrait ) {
		return fusion != null && expectedTrait != null && hasValidClaim()
				&& actorId == fusion.actorId() && rank == fusion.rank()
				&& trait == expectedTrait && trait.role() == fusion.role();
	}

	private boolean basicValuesValid() {
		return actorId > 0 && trait != null && trait.implemented()
				&& rank >= 0 && rank <= 3 && startingHT > 0
				&& startingLevel >= 1 && startingLevel <= Hero.MAX_LEVEL
				&& power == powerFor(startingLevel, rank);
	}

	private boolean resourcesValid() {
		if (slimeStored < 0 || trait != SoulFusionTrait.SWALLOWED_IMPACT && slimeStored != 0) {
			return false;
		}
		if (trait == SoulFusionTrait.SWALLOWED_IMPACT && slimeStored > 2 * power) return false;
		if (!finiteInRange(batUsed, 0f, batTotalCap())
				|| !finiteInRange(batFraction, 0f, 1f)
				|| !finiteInRange(batWindowUsed, 0f, batWindowCap())) return false;
		if (trait != SoulFusionTrait.BLOOD_RETURN
				&& (batUsed != 0f || batFraction != 0f || batWindowUsed != 0f)) return false;
		if (boneShards < 0 || boneShards > 3
				|| trait != SoulFusionTrait.BONE_SHARD_BURST && boneShards != 0) return false;
		return trait == SoulFusionTrait.NOT_DONE_YET || !ghoulTriggered;
	}

	private static boolean finiteInRange( float value, float min, float max ) {
		return !Float.isNaN(value) && !Float.isInfinite(value)
				&& value >= min && value <= max + 0.0001f;
	}

	public int slimeStored() {
		return slimeStored;
	}

	public void beginSlimeDefense( Hero hero, int removedDamage ) {
		if (trait != SoulFusionTrait.SWALLOWED_IMPACT) return;
		slimeStored = Math.min(2 * power, Math.max(0, removedDamage));
		Buff.affect(hero, SlimeDefenseCooldown.class, SLIME_DEFENSE_COOLDOWN);
		if (slimeStored > 0) {
			Buff.affect(hero, SlimeReturnWindow.class, SLIME_RETURN_DURATION);
		}
	}

	public int consumeSlimeStored() {
		int stored = slimeStored;
		slimeStored = 0;
		return stored;
	}

	public void clearSlimeStored() {
		slimeStored = 0;
	}

	public float batTotalCap() {
		return startingHT * rankValue(10, 15, 20, 25) / 100f;
	}

	public float batWindowCap() {
		return startingHT * 0.04f;
	}

	public float batRemaining() {
		return Math.max(0f, batTotalCap() - batUsed);
	}

	public void discardBloodReturnFractionAtFullHealth( Hero hero ) {
		if (trait == SoulFusionTrait.BLOOD_RETURN && hero != null && hero.HP >= hero.HT) {
			discardBatFraction();
		}
	}

	/** Applies only healing which can be used now; blocked healing is never banked. */
	public int healFromBloodReturn( Hero hero, int actualDamage ) {
		if (trait != SoulFusionTrait.BLOOD_RETURN || actualDamage <= 0 || hero == null) return 0;
		if (hero.HP >= hero.HT) {
			discardBatFraction();
			return 0;
		}

		float raw = actualDamage * rankValue(15, 20, 25, 30) / 100f;
		float available = Math.min(raw, Math.min(batTotalCap() - batUsed,
				batWindowCap() - batWindowUsed));
		// Existing fraction already occupies part of the missing-health room.
		available = Math.min(available, Math.max(0f, hero.HT - hero.HP - batFraction));
		if (available <= 0f) return 0;

		batUsed += available;
		batWindowUsed += available;
		Buff.append(hero, BloodReturnWindow.class, BLOOD_RETURN_WINDOW).set(available);
		float accumulated = batFraction + available;
		int healing = Math.min(hero.HT - hero.HP, (int)Math.floor(accumulated + 0.00001f));
		batFraction = accumulated - healing;
		if (healing > 0) {
			hero.HP += healing;
			if (hero.sprite != null) {
				hero.sprite.showStatusWithIcon(CharSprite.POSITIVE,
						Integer.toString(healing), FloatingText.HEALING);
			}
		}
		if (hero.HP >= hero.HT) discardBatFraction();
		return healing;
	}

	private void discardBatFraction() {
		batUsed = Math.max(0f, batUsed - batFraction);
		batFraction = 0f;
	}

	private void releaseBloodReturnWindow( float amount ) {
		batWindowUsed = Math.max(0f, batWindowUsed - amount);
	}

	public boolean ghoulTriggered() {
		return ghoulTriggered;
	}

	public int ghoulShieldAmount() {
		return Math.max(1, Math.round(startingHT * ghoulShieldPercent() / 100f));
	}

	public boolean triggerGhoulShield( Hero hero ) {
		if (trait != SoulFusionTrait.NOT_DONE_YET || ghoulTriggered || hero == null
				|| hero.HP <= 0 || hero.HP > 0.35f * hero.HT) return false;
		GhoulFusionShield shield = Buff.affect(hero, GhoulFusionShield.class);
		if (hero.buff(GhoulFusionShield.class) != shield) return false;
		ghoulTriggered = true;
		shield.set(ghoulShieldAmount(), NOT_DONE_YET_DURATION);
		return true;
	}

	public void beginHuntersEye( Hero hero, int targetId ) {
		if (trait != SoulFusionTrait.HUNTERS_EYE || targetId <= 0) return;
		Buff.affect(hero, HuntersEyeCooldown.class, HUNTERS_EYE_COOLDOWN);
		Buff.affect(hero, HuntersEyeMark.class, HUNTERS_EYE_MARK_DURATION).targetId(targetId);
		Buff.affect(hero, HuntersEyeMaturation.class, HUNTERS_EYE_MATURATION).targetId(targetId);
	}

	public boolean huntersEyeReady( Hero hero, int targetId ) {
		HuntersEyeMark mark = hero == null ? null : hero.buff(HuntersEyeMark.class);
		return trait == SoulFusionTrait.HUNTERS_EYE && mark != null
				&& mark.targetId() == targetId && hero.buff(HuntersEyeMaturation.class) == null;
	}

	public void consumeHuntersEye( Hero hero ) {
		Buff.detach(hero, HuntersEyeMark.class);
		Buff.detach(hero, HuntersEyeMaturation.class);
	}

	public void beginSideStep( Hero hero, int targetId ) {
		if (trait != SoulFusionTrait.SIDE_STEP || targetId <= 0
				|| hero.buff(SideStepCooldown.class) != null) return;
		Buff.detach(hero, SideStepOpportunity.class);
		Buff.affect(hero, SideStepOpportunity.class, SIDE_STEP_WINDOW).targetId(targetId);
	}

	public void consumeSideStep( Hero hero ) {
		Buff.detach(hero, SideStepOpportunity.class);
		Buff.affect(hero, SideStepCooldown.class, SIDE_STEP_COOLDOWN);
	}

	public void beginDeflect( Hero hero ) {
		if (trait != SoulFusionTrait.DEFLECT_AND_RETURN) return;
		Buff.affect(hero, DeflectCooldown.class, DEFLECT_COOLDOWN);
		Buff.affect(hero, DeflectReturnWindow.class, DEFLECT_RETURN_WINDOW);
	}

	public boolean helpersValid( Hero hero ) {
		if (hero == null) return false;
		HashSet<SoulFusionTraitState> traitStates = hero.buffs(SoulFusionTraitState.class);
		if (traitStates.size() != 1 || !traitStates.contains(this)) return false;

		HashSet<SlimeDefenseCooldown> slimeCooldowns = hero.buffs(SlimeDefenseCooldown.class);
		HashSet<SlimeReturnWindow> slimeWindows = hero.buffs(SlimeReturnWindow.class);
		if (slimeCooldowns.size() > 1 || slimeWindows.size() > 1) return false;
		if (trait == SoulFusionTrait.SWALLOWED_IMPACT) {
			SlimeDefenseCooldown slimeCooldown = slimeCooldowns.isEmpty()
					? null : slimeCooldowns.iterator().next();
			SlimeReturnWindow slimeWindow = slimeWindows.isEmpty()
					? null : slimeWindows.iterator().next();
			if (slimeCooldown != null && !slimeCooldown.hasValidRemainingDuration()) return false;
			if (slimeWindow != null && (!slimeWindow.hasValidRemainingDuration()
					|| slimeCooldown == null)) return false;
			if (slimeStored > 0) {
				if (slimeCooldown == null || slimeWindow == null) return false;
			} else if (slimeWindow != null) {
				return false;
			}
		} else if (!slimeCooldowns.isEmpty() || !slimeWindows.isEmpty()) {
			return false;
		}

		HashSet<MonkRecharge> monkRecharges = hero.buffs(MonkRecharge.class);
		if (monkRecharges.size() > 1) return false;
		if (!monkRecharges.isEmpty()) {
			MonkRecharge monkRecharge = monkRecharges.iterator().next();
			if (trait != SoulFusionTrait.ONE_PERFECT_BLOCK
					|| !monkRecharge.hasValidRemainingDuration(rankValue(10, 9, 8, 7))) {
				return false;
			}
		}

		float scheduledBloodAllowance = 0f;
		for (BloodReturnWindow bloodWindow : hero.buffs(BloodReturnWindow.class)) {
			if (trait != SoulFusionTrait.BLOOD_RETURN
					|| !bloodWindow.hasValidRemainingDuration()
					|| bloodWindow.amount() <= 0f
					|| !finiteInRange(bloodWindow.amount(), 0f, batWindowCap())) return false;
			scheduledBloodAllowance += bloodWindow.amount();
		}
		if (Math.abs(scheduledBloodAllowance - batWindowUsed) > 0.001f) return false;

		if (!singleTimerValid(hero, OpeningWoundCooldown.class, OPENING_WOUND_COOLDOWN,
				trait == SoulFusionTrait.OPENING_WOUND)) return false;
		if (!singleTimerValid(hero, AcidicHideCooldown.class, ACIDIC_HIDE_COOLDOWN,
				trait == SoulFusionTrait.ACIDIC_HIDE)) return false;
		if (!singleTimerValid(hero, SideStepCooldown.class, SIDE_STEP_COOLDOWN,
				trait == SoulFusionTrait.SIDE_STEP)) return false;
		if (!singleTimerValid(hero, DeflectCooldown.class, DEFLECT_COOLDOWN,
				trait == SoulFusionTrait.DEFLECT_AND_RETURN)) return false;

		HashSet<HuntersEyeCooldown> hunterCooldowns = hero.buffs(HuntersEyeCooldown.class);
		HashSet<HuntersEyeMark> hunterMarks = hero.buffs(HuntersEyeMark.class);
		HashSet<HuntersEyeMaturation> hunterMaturations = hero.buffs(HuntersEyeMaturation.class);
		if (hunterCooldowns.size() > 1 || hunterMarks.size() > 1
				|| hunterMaturations.size() > 1) return false;
		if (trait == SoulFusionTrait.HUNTERS_EYE) {
			HuntersEyeCooldown cooldown = first(hunterCooldowns);
			HuntersEyeMark mark = first(hunterMarks);
			HuntersEyeMaturation maturation = first(hunterMaturations);
			if (cooldown != null && !cooldown.hasValidRemainingDuration(HUNTERS_EYE_COOLDOWN)) {
				return false;
			}
			if (mark != null && (!mark.hasValidRemainingDuration(HUNTERS_EYE_MARK_DURATION)
					|| !mark.hasValidTarget() || cooldown == null)) return false;
			if (maturation != null && (!maturation.hasValidRemainingDuration(HUNTERS_EYE_MATURATION)
					|| !maturation.hasValidTarget() || mark == null
					|| maturation.targetId() != mark.targetId())) return false;
			float matureRemaining = HUNTERS_EYE_MARK_DURATION - HUNTERS_EYE_MATURATION;
			if (mark != null) {
				float cooldownRemaining = SoulFusion.remainingForValidation(cooldown);
				float markRemaining = SoulFusion.remainingForValidation(mark);
				if (Math.abs(cooldownRemaining - markRemaining) > HELPER_TIMER_EPSILON) {
					return false;
				}
				if (maturation == null) {
					if (markRemaining > matureRemaining + HELPER_TIMER_EPSILON) return false;
				} else {
					float maturationRemaining = SoulFusion.remainingForValidation(maturation);
					if (markRemaining < matureRemaining - HELPER_TIMER_EPSILON
						|| Math.abs(maturationRemaining + matureRemaining - markRemaining)
							> HELPER_TIMER_EPSILON) {
						return false;
					}
				}
			} else if (cooldown != null
					&& SoulFusion.remainingForValidation(cooldown)
					> matureRemaining + HELPER_TIMER_EPSILON) {
				return false;
			}
		} else if (!hunterCooldowns.isEmpty() || !hunterMarks.isEmpty()
				|| !hunterMaturations.isEmpty()) return false;

		HashSet<GhoulFusionShield> ghoulShields = hero.buffs(GhoulFusionShield.class);
		if (ghoulShields.size() > 1) return false;
		if (trait == SoulFusionTrait.NOT_DONE_YET) {
			GhoulFusionShield shield = first(ghoulShields);
			if (shield != null && (!ghoulTriggered || !shield.hasValidRemainingDuration()
					|| shield.shielding() <= 0 || shield.shielding() > ghoulShieldAmount())) return false;
		} else if (ghoulTriggered || !ghoulShields.isEmpty()) return false;

		HashSet<SideStepOpportunity> sideSteps = hero.buffs(SideStepOpportunity.class);
		if (sideSteps.size() > 1) return false;
		if (trait == SoulFusionTrait.SIDE_STEP) {
			SideStepOpportunity opportunity = first(sideSteps);
			if (opportunity != null && (!opportunity.hasValidRemainingDuration(SIDE_STEP_WINDOW)
					|| !opportunity.hasValidTarget()
					|| hero.buff(SideStepCooldown.class) != null)) return false;
		} else if (!sideSteps.isEmpty()) return false;

		HashSet<DeflectReturnWindow> deflectWindows = hero.buffs(DeflectReturnWindow.class);
		if (deflectWindows.size() > 1) return false;
		if (trait == SoulFusionTrait.DEFLECT_AND_RETURN) {
			DeflectReturnWindow window = first(deflectWindows);
			if (window != null && (!window.hasValidRemainingDuration(DEFLECT_RETURN_WINDOW)
					|| hero.buff(DeflectCooldown.class) == null)) return false;
		} else if (!deflectWindows.isEmpty()) return false;

		HashSet<SoulSkillCooldown> skillCooldowns = hero.buffs(SoulSkillCooldown.class);
		if (skillCooldowns.size() > 1) return false;
		SoulSkillCooldown skillCooldown = first(skillCooldowns);
		if (skillCooldown != null && (!isManualTrait()
				|| !skillCooldown.hasValidRemainingDuration(trait == SoulFusionTrait.BONE_SHARD_BURST
				? BONE_SHARD_COOLDOWN : MANUAL_SKILL_COOLDOWN))) return false;

		HashSet<BoneShardGuard> shardGuards = hero.buffs(BoneShardGuard.class);
		if (shardGuards.size() > 1) return false;
		if (trait == SoulFusionTrait.BONE_SHARD_BURST) {
			BoneShardGuard guard = first(shardGuards);
			if (guard != null && !guard.hasValidRemainingDuration(TICK)) return false;
		} else if (!shardGuards.isEmpty()) return false;

		HashSet<HuntingLeapWindow> leapWindows = hero.buffs(HuntingLeapWindow.class);
		if (leapWindows.size() > 1) return false;
		if (trait == SoulFusionTrait.HUNTING_LEAP) {
			HuntingLeapWindow window = first(leapWindows);
			if (window != null && (!window.hasValidRemainingDuration(HUNTING_LEAP_WINDOW)
					|| skillCooldown == null || !timersSeparatedBy(skillCooldown, window,
					MANUAL_SKILL_COOLDOWN - HUNTING_LEAP_WINDOW))) return false;
		} else if (!leapWindows.isEmpty()) return false;

		HashSet<DiscardedShellStance> shellStances = hero.buffs(DiscardedShellStance.class);
		if (shellStances.size() > 1) return false;
		if (trait == SoulFusionTrait.DISCARDED_SHELL) {
			DiscardedShellStance stance = first(shellStances);
			if (stance != null && (!stance.hasValidRemainingDuration(DISCARDED_SHELL_DURATION)
					|| !stance.hasValidAnchor() || stance.anchor() != hero.pos
					|| skillCooldown == null || !timersSeparatedBy(skillCooldown, stance,
					MANUAL_SKILL_COOLDOWN - DISCARDED_SHELL_DURATION))) return false;
		} else if (!shellStances.isEmpty()) return false;

		HashSet<CurseHarvestMark> curseMarks = hero.buffs(CurseHarvestMark.class);
		if (curseMarks.size() > 1) return false;
		if (trait == SoulFusionTrait.CURSE_HARVEST) {
			CurseHarvestMark mark = first(curseMarks);
			if (mark != null && (!mark.hasValidRemainingDuration(CURSE_HARVEST_MARK_DURATION)
					|| !mark.hasValidTarget()
					|| hero.buff(SoulFusion.HexCooldown.class) == null
					|| !timersSeparatedBy(hero.buff(SoulFusion.HexCooldown.class), mark, 0f))) {
				return false;
			}
		} else if (!curseMarks.isEmpty()) return false;

		HashSet<CurseHarvestShield> harvestShields = hero.buffs(CurseHarvestShield.class);
		if (harvestShields.size() > 1) return false;
		if (trait == SoulFusionTrait.CURSE_HARVEST) {
			CurseHarvestShield shield = first(harvestShields);
			if (shield != null && (!shield.hasValidRemainingDuration()
					|| shield.shielding() <= 0 || shield.shielding() > curseHarvestShieldCap()
					|| skillCooldown == null || !timersSeparatedBy(skillCooldown, shield,
					MANUAL_SKILL_COOLDOWN - CURSE_HARVEST_SHIELD_DURATION))) {
				return false;
			}
		} else if (!harvestShields.isEmpty()) return false;
		return true;
	}

	private static boolean timersSeparatedBy( Buff longer, Buff shorter, float separation ) {
		return longer != null && shorter != null
				&& Math.abs((SoulFusion.remainingForValidation(longer)
				- SoulFusion.remainingForValidation(shorter)) - separation)
				<= HELPER_TIMER_EPSILON;
	}

	private static <T> T first( HashSet<T> values ) {
		return values.isEmpty() ? null : values.iterator().next();
	}

	private static <T extends TraitTimer> boolean singleTimerValid( Hero hero, Class<T> cls,
			float maximum, boolean allowed ) {
		HashSet<T> timers = hero.buffs(cls);
		return timers.size() <= 1 && (timers.isEmpty()
				|| allowed && timers.iterator().next().hasValidRemainingDuration(maximum));
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle(bundle);
		bundle.put(ACTOR_ID, actorId);
		if (trait != null) bundle.put(TRAIT, trait);
		bundle.put(RANK, rank);
		bundle.put(STARTING_HT, startingHT);
		bundle.put(STARTING_LEVEL, startingLevel);
		bundle.put(POWER, power);
		if (slimeStored != 0) bundle.put(SLIME_STORED, slimeStored);
		if (batUsed != 0f) bundle.put(BAT_USED, batUsed);
		if (batFraction != 0f) bundle.put(BAT_FRACTION, batFraction);
		if (batWindowUsed != 0f) bundle.put(BAT_WINDOW_USED, batWindowUsed);
		if (ghoulTriggered) bundle.put(GHOUL_TRIGGERED, true);
		if (boneShards != 0) bundle.put(BONE_SHARDS, boneShards);
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle(bundle);
		actorId = bundle.getInt(ACTOR_ID);
		rank = bundle.getInt(RANK);
		startingHT = bundle.getInt(STARTING_HT);
		startingLevel = bundle.getInt(STARTING_LEVEL);
		power = bundle.getInt(POWER);
		slimeStored = bundle.getInt(SLIME_STORED);
		batUsed = bundle.getFloat(BAT_USED);
		batFraction = bundle.getFloat(BAT_FRACTION);
		batWindowUsed = bundle.getFloat(BAT_WINDOW_USED);
		ghoulTriggered = bundle.getBoolean(GHOUL_TRIGGERED);
		boneShards = bundle.getInt(BONE_SHARDS);
		ripperPendingTargetId = 0;
		trait = null;
		if (bundle.contains(TRAIT)) {
			try {
				trait = SoulFusionTrait.valueOf(bundle.getString(TRAIT));
			} catch (IllegalArgumentException ignored) {
				// The Orb restore reconciler safely separates invalid claims.
			}
		}
		validClaim = basicValuesValid() && resourcesValid();
	}

	public static void detachAll( Hero hero ) {
		if (hero == null) return;
		Buff.detach(hero, SoulFusionTraitState.class);
		Buff.detach(hero, SlimeDefenseCooldown.class);
		Buff.detach(hero, SlimeReturnWindow.class);
		Buff.detach(hero, BloodReturnWindow.class);
		Buff.detach(hero, MonkRecharge.class);
		Buff.detach(hero, OpeningWoundCooldown.class);
		Buff.detach(hero, HuntersEyeCooldown.class);
		Buff.detach(hero, HuntersEyeMark.class);
		Buff.detach(hero, HuntersEyeMaturation.class);
		Buff.detach(hero, GhoulFusionShield.class);
		Buff.detach(hero, AcidicHideCooldown.class);
		Buff.detach(hero, SideStepOpportunity.class);
		Buff.detach(hero, SideStepCooldown.class);
		Buff.detach(hero, DeflectCooldown.class);
		Buff.detach(hero, DeflectReturnWindow.class);
		Buff.detach(hero, SoulSkillCooldown.class);
		Buff.detach(hero, HuntingLeapWindow.class);
		Buff.detach(hero, DiscardedShellStance.class);
		Buff.detach(hero, CurseHarvestMark.class);
		Buff.detach(hero, CurseHarvestShield.class);
		Buff.detach(hero, BoneShardGuard.class);
	}

	public static boolean hasAnyHelpers( Hero hero ) {
		return hero != null && (hero.buff(SlimeDefenseCooldown.class) != null
				|| hero.buff(SlimeReturnWindow.class) != null
				|| hero.buff(BloodReturnWindow.class) != null
				|| hero.buff(MonkRecharge.class) != null
				|| hero.buff(OpeningWoundCooldown.class) != null
				|| hero.buff(HuntersEyeCooldown.class) != null
				|| hero.buff(HuntersEyeMark.class) != null
				|| hero.buff(HuntersEyeMaturation.class) != null
				|| hero.buff(GhoulFusionShield.class) != null
				|| hero.buff(AcidicHideCooldown.class) != null
				|| hero.buff(SideStepOpportunity.class) != null
				|| hero.buff(SideStepCooldown.class) != null
				|| hero.buff(DeflectCooldown.class) != null
				|| hero.buff(DeflectReturnWindow.class) != null
				|| hero.buff(SoulSkillCooldown.class) != null
				|| hero.buff(HuntingLeapWindow.class) != null
				|| hero.buff(DiscardedShellStance.class) != null
				|| hero.buff(CurseHarvestMark.class) != null
				|| hero.buff(CurseHarvestShield.class) != null
				|| hero.buff(BoneShardGuard.class) != null);
	}

	private abstract static class TraitTimer extends FlavourBuff {
		{
			announced = false;
			actPriority = HERO_PRIO + 1;
		}

		protected boolean validDuration( float maximum ) {
			return SoulFusion.hasValidRemainingDuration(this, maximum);
		}

		public boolean hasValidRemainingDuration( float maximum ) {
			return validDuration(maximum);
		}
	}

	private abstract static class TargetTimer extends TraitTimer {
		private static final String TARGET_ID = "target_id";
		private int targetId;

		public TargetTimer targetId( int targetId ) {
			this.targetId = targetId;
			return this;
		}

		public int targetId() {
			return targetId;
		}

		public boolean hasValidTarget() {
			return targetId > 0;
		}

		@Override
		public void storeInBundle( Bundle bundle ) {
			super.storeInBundle(bundle);
			bundle.put(TARGET_ID, targetId);
		}

		@Override
		public void restoreFromBundle( Bundle bundle ) {
			super.restoreFromBundle(bundle);
			targetId = bundle.getInt(TARGET_ID);
		}
	}

	public static class SlimeDefenseCooldown extends TraitTimer {
		public boolean hasValidRemainingDuration() {
			return validDuration(SLIME_DEFENSE_COOLDOWN);
		}
	}

	public static class SlimeReturnWindow extends TraitTimer {
		public boolean hasValidRemainingDuration() {
			return validDuration(SLIME_RETURN_DURATION);
		}

		@Override
		public boolean act() {
			SoulFusionTraitState state = target.buff(SoulFusionTraitState.class);
			if (state != null) state.clearSlimeStored();
			return super.act();
		}
	}

	public static class BloodReturnWindow extends TraitTimer {
		private static final String AMOUNT = "amount";
		private float amount;

		public BloodReturnWindow set( float amount ) {
			this.amount = amount;
			return this;
		}

		public float amount() {
			return amount;
		}

		public boolean hasValidRemainingDuration() {
			return validDuration(BLOOD_RETURN_WINDOW);
		}

		@Override
		public boolean act() {
			SoulFusionTraitState state = target.buff(SoulFusionTraitState.class);
			if (state != null) state.releaseBloodReturnWindow(amount);
			return super.act();
		}

		@Override
		public void storeInBundle( Bundle bundle ) {
			super.storeInBundle(bundle);
			bundle.put(AMOUNT, amount);
		}

		@Override
		public void restoreFromBundle( Bundle bundle ) {
			super.restoreFromBundle(bundle);
			amount = bundle.getFloat(AMOUNT);
		}
	}

	public static class MonkRecharge extends TraitTimer {
		public boolean hasValidRemainingDuration( float maximum ) {
			return validDuration(maximum);
		}
	}

	public static class OpeningWoundCooldown extends TraitTimer {
	}

	public static class HuntersEyeCooldown extends TraitTimer {
	}

	public static class HuntersEyeMark extends TargetTimer {
	}

	public static class HuntersEyeMaturation extends TargetTimer {
	}

	public static class AcidicHideCooldown extends TraitTimer {
	}

	public static class SideStepOpportunity extends TargetTimer {
	}

	public static class SideStepCooldown extends TraitTimer {
	}

	public static class DeflectCooldown extends TraitTimer {
	}

	public static class DeflectReturnWindow extends TraitTimer {
	}

	public static class SoulSkillCooldown extends TraitTimer {
		@Override
		public void detach() {
			Hero hero = target instanceof Hero ? (Hero)target : null;
			super.detach();
			SoulOrb.onSoulSkillReadinessChanged(hero);
		}
	}

	public static class BoneShardGuard extends TraitTimer {
	}

	public static class HuntingLeapWindow extends TraitTimer {
	}

	public static class CurseHarvestMark extends TargetTimer {
		@Override
		public void detach() {
			Hero hero = target instanceof Hero ? (Hero)target : null;
			super.detach();
			SoulOrb.onSoulSkillReadinessChanged(hero);
		}
	}

	public static class DiscardedShellStance extends TraitTimer {
		private static final String ANCHOR = "anchor";
		private int anchor = -1;

		public DiscardedShellStance anchor( int anchor ) {
			this.anchor = anchor;
			return this;
		}

		public int anchor() {
			return anchor;
		}

		public boolean hasValidAnchor() {
			return anchor >= 0;
		}

		@Override
		public void storeInBundle( Bundle bundle ) {
			super.storeInBundle(bundle);
			bundle.put(ANCHOR, anchor);
		}

		@Override
		public void restoreFromBundle( Bundle bundle ) {
			super.restoreFromBundle(bundle);
			anchor = bundle.getInt(ANCHOR);
		}
	}

	public static class GhoulFusionShield extends ShieldBuff {
		{
			type = buffType.POSITIVE;
			announced = false;
			actPriority = HERO_PRIO + 1;
			shieldUsePriority = 2;
		}

		public void set( int amount, float duration ) {
			setShield(amount);
			postpone(duration);
		}

		public boolean hasValidRemainingDuration() {
			return SoulFusion.hasValidRemainingDuration(this, NOT_DONE_YET_DURATION);
		}

		@Override
		public boolean act() {
			detach();
			return true;
		}
	}

	public static class CurseHarvestShield extends ShieldBuff {
		{
			type = buffType.POSITIVE;
			announced = false;
			actPriority = HERO_PRIO + 1;
			shieldUsePriority = 2;
		}

		public void set( int amount, float duration ) {
			setShield(amount);
			postpone(duration);
		}

		public boolean hasValidRemainingDuration() {
			return SoulFusion.hasValidRemainingDuration(this, CURSE_HARVEST_SHIELD_DURATION);
		}

		@Override
		public boolean act() {
			detach();
			return true;
		}
	}
}
