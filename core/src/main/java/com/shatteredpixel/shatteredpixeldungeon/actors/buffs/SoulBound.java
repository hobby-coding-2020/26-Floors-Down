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

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.SoulDomain;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SoulSoldiers;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.SoulSpriteTexture;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

/**
 * What makes one monster a Soul Soldier.
 *
 * <p>It is an {@link AllyBuff}, so upstream's own ally audit applies to it for free: {@code BOSS},
 * {@code MINIBOSS} and {@code STATIC} chars declare {@code AllyBuff} as an immunity and
 * {@code Buff.attachTo} refuses it, exactly as it refuses {@code Corruption}. On top of that this
 * buff will only attach to a class {@link SoulSoldiers} has audited, so an unaudited monster cannot
 * be bound even by a hand-edited save.
 *
 * <p>It carries the soldier's direction state, since the mob it is attached to is an ordinary
 * monster with nowhere of its own to keep it, and it is bundled with that mob's buffs.
 */
public class SoulBound extends AllyBuff {

	/** The explicit direction last given through the Soul Orb. */
	public enum Order {
		FOLLOW,
		HOLD,
		FOCUS
	}

	{
		// Positive, so cleansing effects which strip negative buffs cannot un-ally a Soul Soldier
		// the way they would a corrupted enemy. Never announced: summoning already says it.
		type = buffType.POSITIVE;
		announced = false;
	}

	private int defendingPos = -1;
	private boolean movingToDefendPos = false;
	private Order order = Order.FOLLOW;
	private int focusTargetId = -1;

	// The imprint rank this soldier was formed at (locked decision 8), 0..3. It is carried on the
	// binding so SoulSoldiers.normalize can pin the ranked maximum health on both creation and
	// restore, and so the direct-attack accumulator can read it without reaching the Orb. Clamped
	// on every read and write, so a hand-edited save cannot inflate it.
	private int rank = 0;

	public int rank() {
		return SoulSoldiers.clampRank(rank);
	}

	public void setRank( int rank ) {
		this.rank = SoulSoldiers.clampRank(rank);
	}

	// Banked progress toward the next rank, a transient display value only: it is never bundled, so
	// a restored binding starts at 0 and the Orb reconcile re-syncs it from the imprint (the single
	// authority) on the next tick. bankedProgressCost is the duplicates the next rank costs, or 0 at
	// MAX_RANK, so the tooltip can render "X of Y" without reaching the Orb from the render thread.
	private int bankedProgress = 0;
	private int bankedProgressCost = 0;

	public int bankedProgress() {
		return bankedProgress;
	}

	public int bankedProgressCost() {
		return bankedProgressCost;
	}

	public void setBankedProgress( int banked, int cost ) {
		this.bankedProgress = Math.max(0, banked);
		this.bankedProgressCost = Math.max(0, cost);
	}

	@Override
	public boolean attachTo( Char target ) {
		if (!(target instanceof Mob) || !SoulSoldiers.isAudited(target.getClass())) {
			return false;
		}
		if (!super.attachTo(target)) {
			return false;
		}
		SoulSoldiers.normalize((Mob)target);
		return true;
	}

	// The cyan treatment is baked into a derived copy of the monster's own sheet rather than
	// applied as a runtime tint, so a colour change cannot flatten it. Deriving is idempotent and
	// leaves the shared source sheet untouched; a sheet whose pixels cannot be read simply leaves
	// the plain monster sprite in place, which is what keeps headless tests safe.
	@Override
	public void fx( boolean on ) {
		if (on && target != null) {
			SoulSpriteTexture.applySoulTexture(target.sprite);
		}
	}

	// Whether this soldier is currently drawing the Soul Domain bonus, shown on the soldier itself so
	// examining it confirms what the hero's own per-soldier mark claims. Same green/red reading as
	// that mark, and hidden rather than greyed out when the soldier is outside, the way Endure and
	// Momentum hide theirs.
	//
	// Safe from the render thread: SoulDomain reads two positions and the level's geometry, and
	// target is this buff's own char, so nothing here walks Dungeon.level.mobs or reaches
	// Actor.id().
	@Override
	public int icon() {
		return SoulDomain.containsForSoldier(Dungeon.hero, target)
				? BuffIndicator.SOUL_DOMAIN : BuffIndicator.NONE;
	}

	@Override
	public void tintIcon( Image icon ) {
		icon.hardlight(SoulSpriteTexture.SOUL_COLOR);
	}

	@Override
	public String toString() {
		return Messages.get(this, "name");
	}

	@Override
	public String desc() {
		String desc = Messages.get(this, "desc", SoulDomain.soldierReach(Dungeon.hero),
				Math.round(Talent.soulSoldierDomainDamageBonus(Dungeon.hero) * 100));
		// A ranked soldier's permanent maximum-health and direct-attack bonuses would otherwise go
		// unstated. rank() is a pure read of this buff's own field, safe from the render thread: it
		// never iterates Dungeon.level.mobs or reaches Actor.id().
		int rank = rank();
		if (rank > 0) {
			desc += "\n\n" + Messages.get(this, "desc_rank", rank,
					Math.round(SoulSoldiers.RANK_HT_BONUS * rank * 100),
					Math.round(SoulSoldiers.RANK_DAMAGE_BONUS * rank * 100));
		}
		// Banked progress toward the next rank, shown wherever a rank is shown. bankedProgress and its
		// cost are transient reads of this buff's own fields, synced from the imprint on reconcile, so
		// this stays safe from the render thread and renders nothing extra at rank 0 with an empty bank
		// or at MAX_RANK (cost 0).
		if (bankedProgressCost > 0 && bankedProgress > 0) {
			desc += "\n\n" + Messages.get(this, "desc_rank_progress",
					rank + 1, bankedProgress, bankedProgressCost);
		}
		return desc;
	}

	public int defendingPos() {
		return defendingPos;
	}

	public Order order() {
		return order;
	}

	public int focusTargetId() {
		return focusTargetId;
	}

	public boolean isMovingToDefendPos() {
		return movingToDefendPos;
	}

	public void defendPos( int cell ) {
		order = Order.HOLD;
		focusTargetId = -1;
		defendingPos = cell;
		movingToDefendPos = true;
	}

	public void clearDefendPos() {
		defendingPos = -1;
		movingToDefendPos = false;
		if (order == Order.HOLD) {
			order = Order.FOLLOW;
		}
	}

	public void followHero() {
		order = Order.FOLLOW;
		focusTargetId = -1;
		defendingPos = -1;
		movingToDefendPos = false;
	}

	public void focusTarget( int actorId ) {
		if (actorId <= 0) {
			followHero();
			return;
		}
		order = Order.FOCUS;
		focusTargetId = actorId;
		defendingPos = -1;
		movingToDefendPos = false;
	}

	/** Arrived at the cell it was sent to; it holds that cell from now on. */
	public void arriveAtDefendPos() {
		movingToDefendPos = false;
	}

	/** The cell it was sent to turned out to be unreachable, so it holds where it stands. */
	public void defendHere( int cell ) {
		defendingPos = cell;
		movingToDefendPos = false;
	}

	private static final String DEFEND_POS = "defend_pos";
	private static final String MOVING_TO_DEFEND = "moving_to_defend";
	private static final String ORDER = "order";
	private static final String FOCUS_TARGET_ID = "focus_target_id";
	private static final String RANK = "rank";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle(bundle);
		bundle.put(DEFEND_POS, defendingPos);
		bundle.put(MOVING_TO_DEFEND, movingToDefendPos);
		bundle.put(ORDER, order.name());
		if (order == Order.FOCUS && focusTargetId > 0) {
			bundle.put(FOCUS_TARGET_ID, focusTargetId);
		}
		if (rank > 0) {
			bundle.put(RANK, SoulSoldiers.clampRank(rank));
		}
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle(bundle);
		defendingPos = bundle.contains(DEFEND_POS) ? bundle.getInt(DEFEND_POS) : -1;
		movingToDefendPos = bundle.getBoolean(MOVING_TO_DEFEND);
		order = Order.FOLLOW;
		focusTargetId = -1;
		if (bundle.contains(ORDER)) {
			try {
				order = Order.valueOf(bundle.getString(ORDER));
			} catch (RuntimeException ignored) {
				order = Order.FOLLOW;
			}
		}
		if (order == Order.HOLD && defendingPos < 0) {
			order = Order.FOLLOW;
		} else if (order == Order.FOCUS) {
			focusTargetId = bundle.contains(FOCUS_TARGET_ID)
					? bundle.getInt(FOCUS_TARGET_ID) : -1;
			if (focusTargetId <= 0) {
				order = Order.FOLLOW;
			}
		}
		if (order == Order.FOLLOW) {
			followHero();
		} else if (order == Order.FOCUS) {
			defendingPos = -1;
			movingToDefendPos = false;
		}
		// Absent-tolerant: a pre-slice binding restores at rank 0, and a malformed or out-of-range
		// stored rank is clamped into 0..3 rather than throwing or inflating the soldier.
		rank = bundle.contains(RANK) ? SoulSoldiers.clampRank(bundle.getInt(RANK)) : 0;
	}
}
