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
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SoulSoldiers;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SoulBound;
import com.shatteredpixel.shatteredpixeldungeon.levels.SoulRemnant;
import com.watabou.utils.Bundlable;
import com.watabou.utils.Bundle;

public class SoulImprint implements Bundlable {

	public enum State {
		READY,
		ACTIVE,
		FUSED,
		PARKED,
		RESTING
	}

	static final int RECOVERY_TURNS = 100;

	private Class<? extends Mob> mobClass;
	private String mobName = "";
	private int soulPower;
	private State state;
	private int actorId;
	private int recoveryTurnsRemaining;
	private float fallenRecoveryProgress;
	private float livingRecoveryProgress;
	private float domainCommunionProgress;
	private Mob heldSoldier;
	private int parkedDepth, parkedBranch, parkedPos = -1, parkedWidth, parkedHeight;
	// Imprint rank (locked decision 8), 0..3, and the duplicates banked toward the next rank. Both
	// are clamped on restore. rank raises the soldier's maximum health and direct attack damage;
	// bankedDuplicates accumulates the 1/2/3 duplicates each successive rank costs.
	private int rank;
	private int bankedDuplicates;
	private transient boolean recoveryAdvanceDeferred;
	private transient boolean retainedParkedIdentity;
	private transient boolean validFallenRecoveryProgress = true;
	private transient boolean validLivingRecoveryProgress = true;
	private transient boolean validDomainCommunionProgress = true;

	public SoulImprint() {
	}

	SoulImprint( Class<? extends Mob> mobClass, String mobName, int soulPower, State state ) {
		this.mobClass = mobClass;
		this.mobName = mobName == null ? "" : mobName;
		this.soulPower = soulPower;
		this.state = state;
	}

	static SoulImprint from( SoulRemnant remnant ) {
		if (remnant == null || !remnant.isHarvestable()) {
			return null;
		}
		SoulImprint imprint = new SoulImprint(
				remnant.mobClass(), remnant.mobName(), remnant.soulPower(), State.READY);
		return imprint.isAdmissible() ? imprint : null;
	}

	public Class<? extends Mob> mobClass() {
		return mobClass;
	}

	public String mobName() {
		return mobName;
	}

	/** Current-language presentation only; the recorded name remains unchanged in saves. */
	public String displayName() {
		return SoulSoldiers.sourceName(mobClass);
	}

	public int soulPower() {
		return soulPower;
	}

	public int rank() {
		return SoulSoldiers.clampRank(rank);
	}

	public int bankedDuplicates() {
		return clampBankedDuplicates(rank(), bankedDuplicates);
	}

	// The duplicates the next rank costs: 1 to reach rank 1, 2 to reach rank 2, 3 to reach rank 3.
	// A soul already at MAX_RANK cannot rank up, reported as 0. Pure and headless-drivable.
	static int duplicatesForNextRank( int currentRank ) {
		int clamped = SoulSoldiers.clampRank(currentRank);
		return clamped >= SoulSoldiers.MAX_RANK ? 0 : clamped + 1;
	}

	// Whether this imprint can rank up at all: it is below MAX_RANK. The choice window offers the
	// rank-up option only when this is true, and stores the duplicate otherwise. Pure query.
	boolean canRankUp() {
		return state != State.PARKED && rank() < SoulSoldiers.MAX_RANK;
	}

	// The duplicates this imprint still needs banked before its next rank advances. Pure query.
	int duplicatesForNextRank() {
		return duplicatesForNextRank(rank());
	}

	// Banks one duplicate toward the next rank and advances the rank when the cost is met, returning
	// the resulting rank. A soul already at MAX_RANK banks nothing. When the rank advances, its held
	// or live soldier is re-pinned to the new ranked maximum health through the rounding authority,
	// preserving its current HP without a free heal. Never touches a storage slot.
	int bankDuplicateForRankUp() {
		if (!canRankUp()) {
			return rank();
		}
		int needed = duplicatesForNextRank();
		bankedDuplicates = clampBankedDuplicates(rank(), bankedDuplicates) + 1;
		if (bankedDuplicates >= needed) {
			rank = SoulSoldiers.clampRank(rank() + 1);
			bankedDuplicates = 0;
			repinRankedSoldierHealth();
		}
		return rank();
	}

	// Re-pins the health ceiling of a soldier this imprint owns after a rank advance, on whichever
	// form it currently has: a held recalled soldier, or none. A fresh summon simply forms at the
	// new rank, and a live ACTIVE soldier on the grid is re-pinned by the reconcile seam through
	// reconcileSoldierRank. HP is preserved and only the ceiling grows, so there is no free heal.
	private void repinRankedSoldierHealth() {
		syncSoldierRank(heldSoldier);
	}

	// The imprint is the single authority for rank (locked decision 8): this forces the given owned
	// soldier's binding rank to equal this imprint's rank and re-pins its maximum health through the
	// one rounding authority, preserving current HP with no free heal. Called from the Orb reconcile
	// for a live ACTIVE soldier every tick and reused for a held one, so a rank bought while the
	// soldier is out takes effect at once, and a hand-edited binding can never disagree with the
	// imprint or inflate the soldier past rankedHT. Idempotent when they already agree.
	void reconcileSoldierRank( Mob soldier ) {
		syncSoldierRank(soldier);
	}

	private void syncSoldierRank( Mob soldier ) {
		if (soldier == null) {
			return;
		}
		SoulBound bound = soldier.buff(SoulBound.class);
		if (bound == null) {
			return;
		}
		if (bound.rank() != rank()) {
			bound.setRank(rank());
		}
		// The imprint is the sole authority for banked progress too; the binding carries a transient
		// copy for the soldier tooltip only, never bundled, so a hand-edited save cannot forge it and
		// it is corrected on the next reconcile. duplicatesForNextRank supplies the display ceiling.
		bound.setBankedProgress(bankedDuplicates(), duplicatesForNextRank());
		int newHT = SoulSoldiers.rankedHT(soldier.getClass(), rank());
		if (newHT > 0 && soldier.HT != newHT) {
			soldier.HT = newHT;
			if (soldier.HP > soldier.HT) {
				soldier.HP = soldier.HT;
			}
		}
	}

	private static int clampBankedDuplicates( int rank, int banked ) {
		if (banked < 0) {
			return 0;
		}
		int needed = duplicatesForNextRank(rank);
		if (needed == 0) {
			// A maxed soul banks nothing toward a rank it cannot reach.
			return 0;
		}
		// Never hold a full or excess bank across a save: at most one short of the next rank.
		return Math.min(banked, needed - 1);
	}

	public State state() {
		return state;
	}

	public int actorId() {
		return actorId;
	}

	public int recoveryTurnsRemaining() {
		return recoveryTurnsRemaining;
	}

	float fallenRecoveryProgress() {
		return fallenRecoveryProgress;
	}

	float livingRecoveryProgress() {
		return livingRecoveryProgress;
	}

	float domainCommunionProgress() {
		return domainCommunionProgress;
	}

	// Progress back towards READY as an integer percentage, so a soldier which
	// has only just fallen reads 0%. Pure query, safe to call while rendering.
	public int recoveryPercent() {
		float elapsed = RECOVERY_TURNS - recoveryTurnsRemaining + fallenRecoveryProgress;
		return Math.max(0, Math.min(100, (int)(elapsed * 100 / RECOVERY_TURNS)));
	}

	Mob heldSoldier() {
		return heldSoldier;
	}

	boolean isAdmissible() {
		if (!hasAuditedIdentity() || state == null || !hasAdmissibleFallenRecoveryProgress()
				|| !hasAdmissibleLivingRecoveryProgress()
				|| !hasAdmissibleDomainCommunionProgress()) {
			return false;
		}

		switch (state) {
			case READY:
				return recoveryTurnsRemaining == 0
						&& (heldSoldier == null && actorId == 0
						|| isMatchingHeldSoldier());
			case ACTIVE:
				return actorId > 0 && recoveryTurnsRemaining == 0
						&& (heldSoldier == null || isMatchingHeldSoldier());
			case PARKED:
				return actorId > 0 && recoveryTurnsRemaining == 0 && isMatchingHeldSoldier()
						&& validParkedPoint();
			case FUSED:
				return actorId > 0 && recoveryTurnsRemaining == 0 && isMatchingHeldSoldier();
			case RESTING:
				return actorId == 0 && heldSoldier == null
						&& recoveryTurnsRemaining > 0
						&& recoveryTurnsRemaining <= RECOVERY_TURNS;
			default:
				return false;
		}
	}

	private boolean hasAdmissibleFallenRecoveryProgress() {
		if (!validFallenRecoveryProgress || !isFinite(fallenRecoveryProgress)
				|| fallenRecoveryProgress < 0f || fallenRecoveryProgress >= 1f) {
			return false;
		}
		return fallenRecoveryProgress == 0f || state == State.RESTING;
	}

	private boolean hasAdmissibleLivingRecoveryProgress() {
		if (!validLivingRecoveryProgress || !isFinite(livingRecoveryProgress)
				|| livingRecoveryProgress < 0f || livingRecoveryProgress >= 1f) {
			return false;
		}
		return livingRecoveryProgress == 0f
				|| (state == State.READY || state == State.FUSED || state == State.PARKED) && isMatchingHeldSoldier()
				&& heldSoldier.HP < heldSoldier.HT;
	}

	private boolean hasAdmissibleDomainCommunionProgress() {
		if (!validDomainCommunionProgress || !isFinite(domainCommunionProgress)
				|| domainCommunionProgress < 0f || domainCommunionProgress >= 1f) {
			return false;
		}
		return domainCommunionProgress == 0f
				|| state == State.ACTIVE
				|| (state == State.READY || state == State.FUSED || state == State.PARKED) && isMatchingHeldSoldier()
				&& heldSoldier.HP > 0 && heldSoldier.HP < heldSoldier.HT;
	}

	private boolean isMatchingHeldSoldier() {
		return heldSoldier != null
				&& heldSoldier.getClass() == mobClass
				&& SoulSoldiers.isValidSoulSoldier(heldSoldier)
				&& heldSoldier.id() == actorId;
	}

	// The class-level half of admissibility: an audited class, a name to show, and the power that
	// class actually has. A bundle naming an unaudited or excluded class fails here, so it is
	// dropped from the roster rather than summoned.
	private boolean hasAuditedIdentity() {
		return SoulSoldiers.isAudited(mobClass)
				&& hasNonWhitespace(mobName)
				&& soulPower == SoulSoldiers.soulPower(mobClass);
	}

	boolean isReplaceable() {
		return state != State.ACTIVE && state != State.FUSED && state != State.PARKED;
	}

	// The same rule readyImprint() applies, named once so the summon window and
	// the summon path cannot drift apart. A READY imprint holding a soldier which
	// can no longer form up is still offered here and rejected by attemptSummon,
	// exactly as the stale action-menu entry always was.
	boolean isSummonable() {
		return state == State.READY;
	}

	void activate( Mob soldier ) {
		boolean sameSoldier = soldier != null && actorId == soldier.id()
				&& (state == State.ACTIVE || heldSoldier == soldier);
		state = State.ACTIVE;
		actorId = soldier.id();
		recoveryTurnsRemaining = 0;
		fallenRecoveryProgress = 0f;
		livingRecoveryProgress = 0f;
		if (!sameSoldier) domainCommunionProgress = 0f;
		heldSoldier = null;
		recoveryAdvanceDeferred = false;
	}

	void holdActive( Mob soldier ) {
		state = State.ACTIVE;
		actorId = soldier.id();
		recoveryTurnsRemaining = 0;
		fallenRecoveryProgress = 0f;
		livingRecoveryProgress = 0f;
		heldSoldier = soldier;
		recoveryAdvanceDeferred = false;
	}

	void recall( Mob soldier ) {
		state = State.READY;
		actorId = soldier.id();
		recoveryTurnsRemaining = 0;
		fallenRecoveryProgress = 0f;
		livingRecoveryProgress = 0f;
		if (soldier.HP >= soldier.HT) domainCommunionProgress = 0f;
		heldSoldier = soldier;
		recoveryAdvanceDeferred = false;
	}

	public int parkedWidth() { return parkedWidth; }
	public int parkedDepth() { return parkedDepth; }
	public int parkedBranch() { return parkedBranch; }
	public int parkedPos() { return parkedPos; }
	private boolean validParkedPoint() {
		return parkedDepth >= 1 && parkedDepth <= 30 && parkedBranch >= 0 && parkedWidth >= 3 && parkedHeight >= 3
				&& parkedPos >= parkedWidth && parkedPos < (long)parkedWidth * (parkedHeight - 1)
				&& parkedPos % parkedWidth > 0 && parkedPos % parkedWidth < parkedWidth - 1;
	}
	void park(Mob soldier, int depth, int branch, int pos) {
		recall(soldier);
		state = State.PARKED;
		moveParkedPoint(depth, branch, pos);
	}
	void moveParkedPoint(int depth, int branch, int pos) {
		parkedDepth = depth;
		parkedBranch = branch;
		parkedPos = pos;
		if (com.shatteredpixel.shatteredpixeldungeon.Dungeon.level != null) {
			parkedWidth = com.shatteredpixel.shatteredpixeldungeon.Dungeon.level.width();
			parkedHeight = com.shatteredpixel.shatteredpixeldungeon.Dungeon.level.height();
		}
	}
	boolean preservesParkedIdentity() { return state == State.PARKED || retainedParkedIdentity; }
	void releaseParked() {
		if (state != State.PARKED) return;
		retainedParkedIdentity = true;
		state = State.READY;
		parkedDepth = parkedBranch = 0;
		parkedPos = -1;
	}

	void fuse( Mob soldier ) {
		state = State.FUSED;
		actorId = soldier.id();
		recoveryTurnsRemaining = 0;
		fallenRecoveryProgress = 0f;
		heldSoldier = soldier;
		recoveryAdvanceDeferred = false;
	}

	void endFusion() {
		if (state != State.FUSED) return;
		state = State.READY;
		recoveryTurnsRemaining = 0;
		fallenRecoveryProgress = 0f;
		recoveryAdvanceDeferred = false;
	}

	boolean adoptHeldSoldierId( Mob soldier ) {
		if (heldSoldier != soldier || soldier == null || soldier.id() <= 0) {
			return false;
		}
		actorId = soldier.id();
		return true;
	}

	void beginRecovery() {
		state = State.RESTING;
		actorId = 0;
		recoveryTurnsRemaining = RECOVERY_TURNS;
		fallenRecoveryProgress = 0f;
		livingRecoveryProgress = 0f;
		domainCommunionProgress = 0f;
		heldSoldier = null;
		recoveryAdvanceDeferred = false;
	}

	void resetReady() {
		state = State.READY;
		actorId = 0;
		recoveryTurnsRemaining = 0;
		fallenRecoveryProgress = 0f;
		livingRecoveryProgress = 0f;
		domainCommunionProgress = 0f;
		heldSoldier = null;
		recoveryAdvanceDeferred = false;
	}

	void deferRecoveryAdvance() {
		recoveryAdvanceDeferred = true;
	}

	boolean consumeDeferredRecoveryAdvance() {
		if (!recoveryAdvanceDeferred) {
			return false;
		}
		recoveryAdvanceDeferred = false;
		return true;
	}

	// A living recalled soldier heals by one percent of its own maximum health
	// on each ordinary equipped-Orb tick. Only HP changes: the held actor and its
	// buffs remain unscheduled, so their conditions and durations stay frozen.
	void advanceLivingRecovery() {
		advanceLivingRecovery(1f);
	}

	void advanceLivingRecovery( float baseMultiplier ) {
		if (state == State.FUSED || state == State.PARKED) {
			return;
		}
		if (state != State.READY || heldSoldier == null
				|| !isMatchingHeldSoldier() || heldSoldier.HP <= 0) {
			livingRecoveryProgress = 0f;
			if (state == State.READY && (heldSoldier == null || heldSoldier.HP <= 0)) {
				domainCommunionProgress = 0f;
			}
			return;
		}
		if (heldSoldier.HP >= heldSoldier.HT) {
			livingRecoveryProgress = 0f;
			domainCommunionProgress = 0f;
			return;
		}

		float accumulated = livingRecoveryProgress
				+ heldSoldier.HT * Math.max(0f, baseMultiplier) / 100f;
		// Every increment is an integer number of hundredths. The small tolerance
		// only corrects float drift at an exact whole-HP boundary (notably 8 HP at
		// tick 50); it is far below one turn of progress for any valid soldier.
		int wholeHealth = (int)(accumulated + 0.000001f);
		if (wholeHealth > 0) {
			heldSoldier.HP = Math.min(heldSoldier.HT, heldSoldier.HP + wholeHealth);
			livingRecoveryProgress = heldSoldier.HP == heldSoldier.HT
					? 0f : Math.max(0f, accumulated - wholeHealth);
			if (heldSoldier.HP == heldSoldier.HT) domainCommunionProgress = 0f;
		} else {
			livingRecoveryProgress = accumulated;
		}
	}

	int advanceDomainCommunion( Mob soldier, float percent ) {
		if (state != State.ACTIVE || soldier == null || actorId != soldier.id()
				|| !SoulSoldiers.isValidSoulSoldier(soldier) || !soldier.isAlive()) {
			if (state != State.PARKED) domainCommunionProgress = 0f;
			return 0;
		}
		if (soldier.HP >= soldier.HT) {
			domainCommunionProgress = 0f;
			return 0;
		}
		float accumulated = domainCommunionProgress
				+ soldier.HT * Math.max(0f, percent) / 100f;
		int wholeHealth = (int)(accumulated + 0.000001f);
		if (wholeHealth <= 0) {
			domainCommunionProgress = accumulated;
			return 0;
		}
		int oldHP = soldier.HP;
		soldier.HP = Math.min(soldier.HT, soldier.HP + wholeHealth);
		domainCommunionProgress = soldier.HP == soldier.HT
				? 0f : Math.max(0f, accumulated - wholeHealth);
		return soldier.HP - oldHP;
	}

	void clearDomainCommunionProgress() {
		if (state == State.PARKED) return;
		domainCommunionProgress = 0f;
	}

	void clearLivingRecoveryProgress() {
		if (state == State.PARKED) return;
		livingRecoveryProgress = 0f;
	}

	boolean advanceRecovery() {
		return advanceRecovery(1f);
	}

	boolean advanceRecovery( float baseMultiplier ) {
		if (state != State.RESTING) {
			return false;
		}
		float accumulated = fallenRecoveryProgress + Math.max(0f, baseMultiplier);
		int wholeTurns = (int)(accumulated + 0.000001f);
		if (wholeTurns >= recoveryTurnsRemaining) {
			state = State.READY;
			actorId = 0;
			recoveryTurnsRemaining = 0;
			fallenRecoveryProgress = 0f;
			livingRecoveryProgress = 0f;
			domainCommunionProgress = 0f;
			heldSoldier = null;
			recoveryAdvanceDeferred = false;
			return true;
		}
		recoveryTurnsRemaining -= wholeTurns;
		fallenRecoveryProgress = Math.max(0f, accumulated - wholeTurns);
		return false;
	}

	private static boolean hasNonWhitespace( String value ) {
		if (value == null) {
			return false;
		}
		for (int i = 0; i < value.length(); i++) {
			if (!Character.isWhitespace(value.charAt(i))) {
				return true;
			}
		}
		return false;
	}

	private static boolean isFinite( float value ) {
		return !Float.isNaN(value) && !Float.isInfinite(value);
	}

	private static final String MOB_CLASS = "mob_class";
	private static final String MOB_NAME = "mob_name";
	private static final String SOUL_POWER = "soul_power";
	private static final String STATE = "state";
	private static final String ACTOR_ID = "actor_id";
	private static final String RECOVERY_TURNS_REMAINING = "recovery_turns_remaining";
	private static final String FALLEN_RECOVERY_PROGRESS = "fallen_recovery_progress";
	private static final String LIVING_RECOVERY_PROGRESS = "living_recovery_progress";
	private static final String DOMAIN_COMMUNION_PROGRESS = "domain_communion_progress";
	private static final String HELD_SOLDIER = "held_soldier";
	private static final String RANK = "rank";
	private static final String BANKED_DUPLICATES = "banked_duplicates";

	@Override
	@SuppressWarnings("unchecked")
	public void restoreFromBundle( Bundle bundle ) {
		retainedParkedIdentity = false;
		parkedDepth = parkedBranch = 0;
		parkedPos = -1;
		mobClass = null;
		mobName = "";
		soulPower = 0;
		state = null;
		actorId = 0;
		recoveryTurnsRemaining = 0;
		fallenRecoveryProgress = 0f;
		livingRecoveryProgress = 0f;
		domainCommunionProgress = 0f;
		heldSoldier = null;
		rank = 0;
		bankedDuplicates = 0;
		recoveryAdvanceDeferred = false;
		validFallenRecoveryProgress = true;
		validLivingRecoveryProgress = true;
		validDomainCommunionProgress = true;

		if (bundle.contains(MOB_CLASS)) {
			Class<?> restoredClass = bundle.getClass(MOB_CLASS);
			if (restoredClass != null && Mob.class.isAssignableFrom(restoredClass)) {
				mobClass = (Class<? extends Mob>)restoredClass;
			}
		}
		if (bundle.contains(MOB_NAME)) {
			mobName = bundle.getString(MOB_NAME);
		}
		if (bundle.contains(SOUL_POWER)) {
			soulPower = bundle.getInt(SOUL_POWER);
		}
		// Absent-tolerant: a pre-slice imprint restores at rank 0 with nothing banked, and a
		// malformed or out-of-range value is clamped rather than throwing or being dropped.
		if (bundle.contains(RANK)) {
			rank = SoulSoldiers.clampRank(bundle.getInt(RANK));
		}
		if (bundle.contains(BANKED_DUPLICATES)) {
			bankedDuplicates = clampBankedDuplicates(rank, bundle.getInt(BANKED_DUPLICATES));
		}
		if (bundle.contains(STATE)) {
			try {
				state = State.valueOf(bundle.getString(STATE));
			} catch (IllegalArgumentException ignored) {
				state = null;
			}
		}
		if (bundle.contains(ACTOR_ID)) {
			actorId = bundle.getInt(ACTOR_ID);
		}
		if (bundle.contains(RECOVERY_TURNS_REMAINING)) {
			recoveryTurnsRemaining = bundle.getInt(RECOVERY_TURNS_REMAINING);
		}
		if (bundle.contains(FALLEN_RECOVERY_PROGRESS)) {
			try {
				fallenRecoveryProgress = Float.parseFloat(
						bundle.getString(FALLEN_RECOVERY_PROGRESS));
				validFallenRecoveryProgress = isFinite(fallenRecoveryProgress);
			} catch (NumberFormatException e) {
				validFallenRecoveryProgress = false;
			}
		}
		if (bundle.contains(LIVING_RECOVERY_PROGRESS)) {
			try {
				livingRecoveryProgress = Float.parseFloat(
						bundle.getString(LIVING_RECOVERY_PROGRESS));
				validLivingRecoveryProgress = isFinite(livingRecoveryProgress);
			} catch (NumberFormatException e) {
				validLivingRecoveryProgress = false;
			}
		}
		if (bundle.contains(DOMAIN_COMMUNION_PROGRESS)) {
			try {
				domainCommunionProgress = Float.parseFloat(
						bundle.getString(DOMAIN_COMMUNION_PROGRESS));
				validDomainCommunionProgress = isFinite(domainCommunionProgress);
			} catch (NumberFormatException e) {
				validDomainCommunionProgress = false;
			}
		}
		boolean claimedHeldSoldier = bundle.contains(HELD_SOLDIER);
		if (claimedHeldSoldier) {
			// MOB_CLASS is read above, so a held soldier is only kept when it is an instance of the
			// very class this imprint claims. Anything else — a different monster, a class this
			// build no longer has, an unaudited one — is discarded and the imprint carries none.
			Bundlable restoredSoldier = bundle.get(HELD_SOLDIER);
			if (restoredSoldier instanceof Mob && restoredSoldier.getClass() == mobClass
					&& SoulSoldiers.isSoulSoldier((Mob)restoredSoldier)) {
				heldSoldier = (Mob)restoredSoldier;
			}
		}

		if (state == State.PARKED) {
			parkedWidth = bundle.getInt("parked_width");
			parkedHeight = bundle.getInt("parked_height");
			parkedDepth = bundle.getInt("parked_depth");
			parkedBranch = bundle.getInt("parked_branch");
			parkedPos = bundle.contains("parked_pos") ? bundle.getInt("parked_pos") : -1;
			// Held identity is authoritative; nested restoration can reassign actor IDs.
			if (heldSoldier != null) actorId = heldSoldier.id();
			if (!validParkedPoint()) releaseParked();
		}
		normalizeUnusableHeldSoldier(claimedHeldSoldier);
	}

	// A held soldier persisted dead, or otherwise beyond normalization, would
	// make an identity-correct imprint inadmissible and drop the whole roster
	// entry. Rest it instead, exactly as a dead on-level soldier is rested.
	//
	// The same landing catches a bundle which claimed a held soldier that could
	// not be rebuilt at all — an older save naming a class this build no longer
	// has, for one. The imprint then claims an identity while holding nothing,
	// which no live state ever produces, and a recalled soul would otherwise be
	// dropped without a word. Only an imprint which would be dropped is touched,
	// so an ACTIVE one still reaches reconciliation with its claim intact.
	// Every other strictness check stays in isAdmissible().
	private void normalizeUnusableHeldSoldier( boolean claimedHeldSoldier ) {
		if (!hasAuditedIdentity() || state == null) {
			return;
		}
		if (heldSoldier != null) {
			if (!SoulSoldiers.isValidSoulSoldier(heldSoldier)) {
				beginRecovery();
				return;
			}
			// Actor restoration may reassign the nested soldier's ID when the saved one is
			// already occupied. A FUSED imprint has no on-level actor to prefer over that exact
			// living held object, so recover only the otherwise-strictly-admissible mismatch and
			// land it through the normal fusion ending. Restore the claimed ID on failure so an
			// unrelated malformed field is still rejected by the Orb instead of being sanitized.
			if (state == State.FUSED && heldSoldier.id() != actorId) {
				int claimedActorId = actorId;
				float claimedLivingProgress = livingRecoveryProgress;
				float claimedCommunionProgress = domainCommunionProgress;
				actorId = heldSoldier.id();
				normalizeFullHeldRecoveryProgress();
				if (isAdmissible()) {
					endFusion();
				} else {
					actorId = claimedActorId;
					livingRecoveryProgress = claimedLivingProgress;
					domainCommunionProgress = claimedCommunionProgress;
				}
				return;
			}
			normalizeFullHeldRecoveryProgress();
			return;
		}
		if ((claimedHeldSoldier || state == State.FUSED || state == State.PARKED) && !isAdmissible()) {
			beginRecovery();
		}
	}

	// Older saves can contain valid fractional healing banks after another effect fills a held
	// soldier. Clear both banks only when the exact READY/FUSED record would otherwise be fully
	// admissible. Both fractions are validated before either is changed, so malformed data still
	// reaches the Orb's strict rejection path.
	private void normalizeFullHeldRecoveryProgress() {
		if ((state != State.READY && state != State.FUSED && state != State.PARKED)
				|| !isMatchingHeldSoldier() || heldSoldier.HP != heldSoldier.HT
				|| !isValidFraction(validLivingRecoveryProgress, livingRecoveryProgress)
				|| !isValidFraction(validDomainCommunionProgress, domainCommunionProgress)) {
			return;
		}
		float priorLivingProgress = livingRecoveryProgress;
		float priorCommunionProgress = domainCommunionProgress;
		livingRecoveryProgress = 0f;
		domainCommunionProgress = 0f;
		if (!isAdmissible()) {
			livingRecoveryProgress = priorLivingProgress;
			domainCommunionProgress = priorCommunionProgress;
		}
	}

	private static boolean isValidFraction( boolean parsed, float value ) {
		return parsed && isFinite(value) && value >= 0f && value < 1f;
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		if (state == State.PARKED) {
			bundle.put("parked_width", parkedWidth);
			bundle.put("parked_height", parkedHeight);
			bundle.put("parked_depth", parkedDepth);
			bundle.put("parked_branch", parkedBranch);
			bundle.put("parked_pos", parkedPos);
		}
		if (mobClass != null) {
			bundle.put(MOB_CLASS, mobClass);
		}
		bundle.put(MOB_NAME, mobName);
		bundle.put(SOUL_POWER, soulPower);
		if (state != null) {
			bundle.put(STATE, state);
		}
		if (actorId > 0) {
			bundle.put(ACTOR_ID, actorId);
		}
		if (recoveryTurnsRemaining > 0) {
			bundle.put(RECOVERY_TURNS_REMAINING, recoveryTurnsRemaining);
		}
		if (fallenRecoveryProgress > 0f && fallenRecoveryProgress < 1f) {
			bundle.put(FALLEN_RECOVERY_PROGRESS, fallenRecoveryProgress);
		}
		if (livingRecoveryProgress > 0f && livingRecoveryProgress < 1f) {
			bundle.put(LIVING_RECOVERY_PROGRESS, livingRecoveryProgress);
		}
		if (domainCommunionProgress > 0f && domainCommunionProgress < 1f) {
			bundle.put(DOMAIN_COMMUNION_PROGRESS, domainCommunionProgress);
		}
		if (heldSoldier != null) {
			bundle.put(HELD_SOLDIER, heldSoldier);
		}
		if (rank > 0) {
			bundle.put(RANK, SoulSoldiers.clampRank(rank));
		}
		int banked = clampBankedDuplicates(rank(), bankedDuplicates);
		if (banked > 0) {
			bundle.put(BANKED_DUPLICATES, banked);
		}
	}
}
