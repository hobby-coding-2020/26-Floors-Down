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
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.watabou.utils.Bundle;

/** A deterministic three-tick bleed budget owned by one fused soldier identity. */
public class SoulFusionBleeding extends Bleeding {

	private static final String SOURCE_ACTOR_ID = "source_actor_id";
	private static final String REMAINING = "remaining";
	private static final String TICKS_REMAINING = "ticks_remaining";
	private static final String HAS_TICKED = "has_ticked";
	private static final String LAST_TICK_AT = "last_tick_at";
	private static final String MOVEMENT_ACCELERATES = "movement_accelerates";

	private int sourceActorId;
	private int remaining;
	private int ticksRemaining;
	private boolean hasTicked;
	private float lastTickAt;
	private boolean movementAccelerates = true;

	public static boolean apply( Char target, int sourceActorId, int budget ) {
		return apply(target, sourceActorId, budget, true);
	}

	public static boolean apply( Char target, int sourceActorId, int budget,
			boolean movementAccelerates ) {
		if (target == null || sourceActorId <= 0 || budget <= 0
				|| target.isImmune(SoulFusionBleeding.class)) return false;
		SoulFusionBleeding bleeding = null;
		for (SoulFusionBleeding existing : target.buffs(SoulFusionBleeding.class)) {
			if (existing.sourceActorId == sourceActorId) {
				bleeding = existing;
				break;
			}
		}
		if (bleeding == null) {
			bleeding = Buff.append(target, SoulFusionBleeding.class);
			if (bleeding.target != target) return false;
			bleeding.sourceActorId = sourceActorId;
			bleeding.remaining = budget;
			bleeding.ticksRemaining = 3;
			bleeding.movementAccelerates = movementAccelerates;
			bleeding.postpone(TICK);
		} else if (budget > bleeding.remaining) {
			bleeding.remaining = budget;
			bleeding.ticksRemaining = 3;
			bleeding.movementAccelerates = movementAccelerates;
		}
		target.needsIncomingDOTUpdate = true;
		return true;
	}

	/** Voluntary travel advances, but never duplicates, the next scheduled tick. */
	public static void onVoluntaryMove( Char target ) {
		if (target == null) return;
		for (SoulFusionBleeding bleeding : target.buffs(SoulFusionBleeding.class)) {
			if (bleeding.movementAccelerates
					&& (!bleeding.hasTicked || Actor.now() - bleeding.lastTickAt >= TICK - 0.0001f)
					&& bleeding.cooldown() > 0f) {
				bleeding.timeToNow();
			}
		}
	}

	/** Ability movement calls this after committing its authoritative destination. */
	public static void onVoluntaryMove( Char target, int oldPos ) {
		if (target != null && target.pos != oldPos) onVoluntaryMove(target);
	}

	public int sourceActorId() {
		return sourceActorId;
	}

	public int remaining() {
		return remaining;
	}

	public int ticksRemaining() {
		return ticksRemaining;
	}

	@Override
	public boolean act() {
		if (target == null || !target.isAlive() || sourceActorId <= 0
				|| remaining <= 0 || ticksRemaining <= 0) {
			detach();
			return true;
		}
		if (hasTicked && Actor.now() - lastTickAt < TICK - 0.0001f) {
			postpone(TICK - (Actor.now() - lastTickAt));
			return true;
		}

		int damage = (int)Math.ceil(remaining / (float)ticksRemaining);
		remaining -= damage;
		ticksRemaining--;
		hasTicked = true;
		lastTickAt = Actor.now();
		if (damage > 0) target.damage(damage, this);
		if (target == null || !target.isAlive() || remaining <= 0 || ticksRemaining <= 0) {
			detach();
		} else {
			spend(TICK);
			target.needsIncomingDOTUpdate = true;
		}
		return true;
	}

	@Override
	public void fixTime( float decrement ) {
		super.fixTime(decrement);
		if (hasTicked) lastTickAt -= decrement;
	}

	@Override
	public String name() {
		return Messages.get(Bleeding.class, "name");
	}

	@Override
	public String desc() {
		return Messages.get(Bleeding.class, "desc", remaining);
	}

	@Override
	public String iconTextDisplay() {
		return Integer.toString(remaining);
	}

	@Override
	public int totalIncomingDMG() {
		return remaining;
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle(bundle);
		bundle.put(SOURCE_ACTOR_ID, sourceActorId);
		bundle.put(REMAINING, remaining);
		bundle.put(TICKS_REMAINING, ticksRemaining);
		bundle.put(HAS_TICKED, hasTicked);
		if (hasTicked) bundle.put(LAST_TICK_AT, lastTickAt);
		bundle.put(MOVEMENT_ACCELERATES, movementAccelerates);
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle(bundle);
		sourceActorId = bundle.getInt(SOURCE_ACTOR_ID);
		remaining = bundle.getInt(REMAINING);
		ticksRemaining = bundle.getInt(TICKS_REMAINING);
		hasTicked = bundle.getBoolean(HAS_TICKED);
		lastTickAt = bundle.getFloat(LAST_TICK_AT);
		// NEC-099 saves predate this key and always represented Albino movement acceleration.
		movementAccelerates = !bundle.contains(MOVEMENT_ACCELERATES)
				|| bundle.getBoolean(MOVEMENT_ACCELERATES);
		if (sourceActorId <= 0 || remaining <= 0 || ticksRemaining <= 0 || ticksRemaining > 3
				|| Float.isNaN(lastTickAt) || Float.isInfinite(lastTickAt)) {
			remaining = 0;
			ticksRemaining = 0;
		}
	}
}
