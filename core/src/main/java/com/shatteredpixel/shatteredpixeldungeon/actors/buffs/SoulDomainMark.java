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
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.SoulDomain;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.SoulTether;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.SoulOrb;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.SoulSpriteTexture;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

/**
 * One status-bar icon per Soul Soldier the Soulcaster currently has out, saying whether that exact
 * soldier is drawing the Soul Domain bonus.
 *
 * <p>There is deliberately one of these per soldier rather than one summary icon. A single icon can
 * only say "something is in range", which is no help when two soldiers are out and one has wandered
 * off: the player needs to know <em>which</em>. So a Soul Commander with two soldiers always shows
 * exactly two of these, green for inside and red for outside, and tapping one names the soldier it
 * belongs to. An icon disappears only when its soldier is recalled or falls.
 *
 * <p>This is derived state, never a source of truth. {@code SoulOrb.SoulOrbRecharge} reconciles the
 * set of marks against the Orb's own active imprints every turn, so a mark whose soldier is gone is
 * removed, and one that restores from an old save pointing at nothing is cleaned up on the next tick
 * rather than lingering. Until then {@link #icon()} already reports {@code NONE}, so a stale mark is
 * invisible even inside that window.
 *
 * <p>Render-thread safe: the soldier is resolved only through the synchronized
 * {@code Actor.findById}, never by walking {@code Dungeon.level.mobs} and never through anything
 * reaching {@code Actor.id()}.
 */
public class SoulDomainMark extends Buff {

	{
		// Never announced: summoning already says the soldier is out, and this appearing alongside
		// it would be noise. The type is kept in step with whether the bonus is actually live, so
		// the large-icon text colour matches the tint.
		announced = false;
		type = buffType.POSITIVE;
	}

	private int soldierId = 0;

	/**
	 * Last known containment, kept so the per-turn tick can tell when the icon has to be rebuilt.
	 *
	 * <p>{@code BuffIndicator} only re-tints during {@code layout()}, which runs when something calls
	 * {@code refreshHero()}. Without this the icon would keep its old colour after a soldier walked
	 * out of the domain, which is the one failure that would make the whole indicator lie.
	 */
	private boolean wasInside = false;

	/**
	 * What the chain was last told to do for this soldier.
	 *
	 * <p>Derived, so deliberately not bundled: it is recomputed on the first tick after a load. It is
	 * recorded because the decision is otherwise invisible — the drawing needs a scene — and "leaving
	 * announces itself exactly once" is the behaviour most worth being able to check.
	 */
	private SoulTether.Action lastTetherAction = SoulTether.Action.DISCONNECT;

	public SoulTether.Action lastTetherAction() {
		return lastTetherAction;
	}

	public void recordTetherAction( SoulTether.Action action ) {
		lastTetherAction = action;
	}

	public void track( Mob soldier ) {
		soldierId = soldier == null ? 0 : soldier.id();
		wasInside = isInside();
	}

	public int soldierId() {
		return soldierId;
	}

	/** The exact live soldier this mark belongs to, or {@code null} if it no longer has one. */
	public Mob soldier() {
		if (soldierId == 0) {
			return null;
		}
		Actor actor = Actor.findById(soldierId);
		if (!(actor instanceof Mob)) {
			return null;
		}
		Mob soldier = (Mob)actor;
		return SoulOrb.ownsActiveSoldier(soldier) && soldier.isAlive() ? soldier : null;
	}

	public boolean isInside() {
		Mob soldier = soldier();
		return soldier != null && SoulDomain.containsForSoldier(Dungeon.hero, soldier);
	}

	/**
	 * Whether this mark still belongs to a soldier the hero has out.
	 *
	 * <p>Called from the actor thread by the Orb's own tick, which is what removes marks for
	 * recalled and fallen soldiers.
	 */
	public boolean isStale() {
		return soldier() == null;
	}

	/**
	 * Brings the cached state up to date and reports whether the icon has to be rebuilt.
	 *
	 * <p>Also keeps {@code type} in step, so a soldier outside the domain reads as a negative status
	 * rather than a positive one it is not earning.
	 */
	public boolean refreshState() {
		boolean inside = isInside();
		buffType wanted = inside ? buffType.POSITIVE : buffType.NEGATIVE;
		boolean changed = inside != wasInside || type != wanted;
		wasInside = inside;
		type = wanted;
		return changed;
	}

	@Override
	public int icon() {
		return soldier() == null ? BuffIndicator.NONE : BuffIndicator.SOUL_DOMAIN;
	}

	// Cyan rather than green while the bonus is live, so the icon and the soul chain read as the same
	// thing; red when it is not.
	@Override
	public void tintIcon( Image icon ) {
		icon.hardlight(isInside() ? SoulSpriteTexture.SOUL_COLOR : CharSprite.NEGATIVE);
	}

	// WndInfoBuff titles itself from name(), not toString(), so this is the one that has to carry the
	// soldier's name — overriding only toString() left the info window reading "no text found".
	@Override
	public String name() {
		Mob soldier = soldier();
		String who = soldier == null ? Messages.get(this, "unknown_soldier") : soldier.name();
		return Messages.get(this, isInside() ? "name_inside" : "name_outside", who);
	}

	@Override
	public String toString() {
		return name();
	}

	@Override
	public String desc() {
		Mob soldier = soldier();
		String name = soldier == null ? Messages.get(this, "unknown_soldier") : soldier.name();
		Hero hero = Dungeon.hero;
		int radius = SoulDomain.soldierReach(hero);
		int bonus = Math.round(Talent.soulSoldierDomainDamageBonus(hero) * 100);
		if (isInside()) {
			return Messages.get(this, "desc_inside", name, radius, bonus);
		}
		int distance = soldier != null && hero != null && Dungeon.level != null
				? Dungeon.level.distance(hero.pos, soldier.pos) : 0;
		return Messages.get(this, "desc_outside", name, radius, bonus, distance);
	}

	private static final String SOLDIER_ID = "soldier_id";
	private static final String WAS_INSIDE = "was_inside";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle(bundle);
		bundle.put(SOLDIER_ID, soldierId);
		bundle.put(WAS_INSIDE, wasInside);
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle(bundle);
		// A mark is derived state, so a missing or nonsensical id is not an error worth refusing the
		// load over: it simply has no soldier, shows nothing, and the next tick detaches it.
		soldierId = bundle.getInt(SOLDIER_ID);
		wasInside = bundle.getBoolean(WAS_INSIDE);
	}
}
