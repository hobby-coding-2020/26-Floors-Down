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

package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.SoulDomain;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.SoulSpriteTexture;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.noosa.Image;
import com.watabou.utils.PointF;

import java.util.HashMap;
import java.util.Map;

/**
 * A faint chain of soul links drawn between the Soulcaster and one of their Soul Soldiers.
 *
 * <p>It exists only while that soldier is inside the Soul Domain, which is what makes it affordable
 * and what makes it informative. Affordable because the length is then bounded by the radius — a
 * handful of links per soldier — where a tether that followed a soldier anywhere would cost most in
 * the least interesting case. Informative because the chain visibly reaches its limit and then
 * breaks, so the edge of the domain is shown rather than described; a status icon can say which
 * soldier is buffed but never where the boundary lies.
 *
 * <p>Leaving the domain fires the same chain once in red and then stops drawing, so the moment of
 * losing the bonus is announced instead of having to be noticed. Re-entering reconnects the green
 * one.
 *
 * <p><b>Thread split.</b> Creation, removal and the red pulse are driven from the actor thread by
 * {@code SoulOrb}'s per-turn reconcile, which is the only place that may ask the Orb who owns what.
 * This class itself only ever reads positions and {@link SoulDomain#contains}, both render-safe, so
 * {@link #update()} never touches ownership. It also hides itself the instant its soldier leaves the
 * radius or dies, so the visual cannot outlive the truth even before the next reconcile.
 */
public class SoulTether extends Group {

	/** Links are spaced like {@link Chains}, which reads as a chain rather than a dotted line. */
    private static final float PIXELS_PER_LINK = 6f;

	/**
	 * Enough links for a generous domain, allocated once rather than per frame.
	 *
	 * <p>Both ends move every turn, so recomputing the count is fine but reallocating the sprites is
	 * not; surplus links are simply hidden. A radius of 6 on the diagonal is about 136px, so 32 is
	 * headroom over anything the domain can currently reach.
	 */
	private static final int MAX_LINKS = 32;

	private static final float PULSE_DURATION = 0.4f;

	/**
	 * A glow that travels along the chain, so it reads as something flowing rather than as forged
	 * links hanging in the air.
	 *
	 * <p>The wavelength is in chain-lengths rather than pixels, which keeps the look the same whether
	 * the soldier is beside the hero or at the far edge of the domain: about two crests are visible at
	 * any length.
	 */
	private static final float SHIMMER_CYCLES_PER_SECOND = 0.9f;
	private static final float SHIMMER_CRESTS = 2f;

	private static final float TAU = (float)(Math.PI * 2);

	// One tether per soldier, so a reconcile that runs every turn cannot stack duplicates. Keyed by
	// actor id rather than by Char so a stale entry cannot pin a dead mob in memory. Entries remove
	// themselves in destroy(), which the scene also calls when it tears down on a level change, so
	// travelling between floors cannot leak one.
	private static final Map<Integer, SoulTether> connected = new HashMap<>();

	private Char from;
	private Char to;
	private int soldierId;
	private boolean pulse;
	private float elapsed;

	private final Image[] links = new Image[MAX_LINKS];

	private SoulTether( Char from, Char to, int soldierId, boolean pulse ) {
		super();
		this.from = from;
		this.to = to;
		this.soldierId = soldierId;
		this.pulse = pulse;
		for (int i = 0; i < links.length; i++) {
			links[i] = new Image(Effects.get(Effects.Type.ETHEREAL_CHAIN));
			links[i].origin.set(links[i].width() / 2f, links[i].height() / 2f);
			links[i].visible = false;
			add(links[i]);
		}
		layoutLinks();
	}

	/**
	 * Connects the green chain if it is not already drawn. Actor thread only.
	 *
	 * <p>Silently does nothing without a live scene, which is what keeps headless callers and tests
	 * safe: building an {@link Image} needs a texture.
	 */
	public static void connect( Char hero, Char soldier, int soldierId ) {
		if (!drawable(hero) || !drawable(soldier)) {
			return;
		}
		SoulTether existing = connected.get(soldierId);
		if (existing != null) {
			if (existing.exists && existing.parent != null) {
				// Re-point rather than rebuild, so a soldier that was recalled and resummoned into
				// the same id keeps one tether instead of two.
				existing.from = hero;
				existing.to = soldier;
				return;
			}
			// A scene torn down without destroying its children leaves a dead entry behind, and
			// re-pointing that would mean no chain is ever drawn again on the new floor. Drop it and
			// build a fresh one rather than trusting the map.
			connected.remove(soldierId, existing);
		}
		SoulTether tether = new SoulTether(hero, soldier, soldierId, false);
		connected.put(soldierId, tether);
		// Added to the group the chars' own sprites live in, which is how Chains and EtherealChains
		// attach too. That group is torn down with the scene, so travelling between floors cannot
		// leave a tether behind.
		hero.sprite.parent.add(tether);
	}

	/**
	 * Removes the green chain for this soldier, if one is drawn. Actor thread only.
	 *
	 * <p>Deregisters here rather than leaving it to {@link #destroy}: {@code killAndErase} only kills
	 * and erases, and {@code Group.erase} does not cascade into {@code destroy}, so relying on that
	 * would strand one dead entry per recall, death and exit for the life of the process.
	 */
	public static void disconnect( int soldierId ) {
		SoulTether tether = connected.remove(soldierId);
		if (tether != null) {
			tether.killAndErase();
		}
	}

	/**
	 * Fires the chain once in red along the line it last occupied, announcing the loss of the bonus.
	 *
	 * <p>A one-shot rather than a lasting visual, so there is nothing to keep in step afterwards and
	 * no cost at all once a soldier is far away.
	 */
	public static void breakAway( Char hero, Char soldier, int soldierId ) {
		disconnect(soldierId);
		if (!drawable(hero) || !drawable(soldier)) {
			return;
		}
		hero.sprite.parent.add(new SoulTether(hero, soldier, soldierId, true));
	}

	/**
	 * Drops every tether. Called when the level changes, since the scene and every sprite in it are
	 * rebuilt and any tether from the floor just left is meaningless.
	 */
	public static void clearAll() {
		for (SoulTether tether : connected.values().toArray(new SoulTether[0])) {
			tether.killAndErase();
		}
		connected.clear();
	}

	/**
	 * What the chain should do for one soldier this turn.
	 *
	 * <p>Split out as a pure function because the drawing itself cannot be exercised without a scene,
	 * and this is where the behaviour that matters lives: that leaving fires exactly one pulse, that
	 * staying away fires none, and that a soldier which was recalled or fell is disconnected quietly
	 * rather than announced as having walked out.
	 *
	 * @param present     whether the hero still has this exact soldier out
	 * @param inside      whether it is within the domain
	 * @param sideChanged whether it crossed the edge this turn
	 */
	public static Action actionFor( boolean present, boolean inside, boolean sideChanged ) {
		if (!present) {
			return Action.DISCONNECT;
		}
		if (inside) {
			return Action.CONNECT;
		}
		return sideChanged ? Action.BREAK_AWAY : Action.DISCONNECT;
	}

	public enum Action {
		/** Draw or keep the green chain. */
		CONNECT,
		/** Fire the red pulse once, then stop drawing. */
		BREAK_AWAY,
		/** Draw nothing, and say nothing about it. */
		DISCONNECT
	}

	// A char is drawable when its sprite is attached to a scene. Headless tests and the moment before
	// a level is shown both fail this, and both must be no-ops rather than crashes.
	private static boolean drawable( Char ch ) {
		return ch != null && ch.sprite != null && ch.sprite.parent != null;
	}

	private PointF anchor( Char ch ) {
		if (ch.sprite != null) {
			return ch.sprite.center();
		}
		return DungeonTilemap.tileCenterToWorld(ch.pos);
	}

	private void layoutLinks() {
		if (from == null || to == null) {
			return;
		}
		PointF start = anchor(from);
		PointF end = anchor(to);
		float dx = end.x - start.x;
		float dy = end.y - start.y;
		float distance = (float)Math.hypot(dx, dy);
		int wanted = Math.min(links.length, Math.round(distance / PIXELS_PER_LINK) + 1);
		float angle = (float)(Math.atan2(dy, dx) * 180 / Math.PI) + 90f;

		// The identity cyan rather than a plain green, so a soul chain cannot be mistaken for the
		// Guard's iron one or the Ethereal Chains artifact; only the break-away keeps a warning red.
		// Kept faint, and the red pulse fades out as a whole over its short life.
		float overall = pulse ? 1f - elapsed / PULSE_DURATION : 0.5f;
		int colour = pulse ? CharSprite.NEGATIVE : SoulSpriteTexture.SOUL_COLOR;
		float phase = elapsed * SHIMMER_CYCLES_PER_SECOND * TAU;

		for (int i = 0; i < links.length; i++) {
			Image link = links[i];
			if (i >= wanted) {
				link.visible = false;
				continue;
			}
			float along = wanted == 1 ? 0f : i / (float)(wanted - 1);
			link.visible = true;
			link.angle = angle;
			link.hardlight(colour);
			// Taper towards the ends so the chain emerges from each body instead of butting into it.
			float taper = 1f - Math.abs(along - 0.5f) * 2f;
			// A crest travelling from the hero outwards. The pulse skips it: a single red flash wants
			// to read as one event, and a shimmer on top would only muddy that.
			float shimmer = pulse ? 1f
					: 0.55f + 0.45f * (float)Math.sin(phase - along * SHIMMER_CRESTS * TAU);
			link.alpha(overall * (0.45f + 0.55f * taper) * shimmer);
			// The same wave in size, very slightly, which is what stops the links reading as a rigid
			// row of identical glyphs.
			float scale = pulse ? 1f : 0.9f + 0.2f * shimmer;
			link.scale.set(scale);
			link.center(new PointF(start.x + dx * along, start.y + dy * along));
		}
	}

	@Override
	public void update() {
		super.update();
		elapsed += Game.elapsed;

		if (pulse) {
			if (elapsed >= PULSE_DURATION) {
				killAndErase();
				return;
			}
			layoutLinks();
			return;
		}

		// Self-policing, and deliberately limited to what is safe while drawing: a soldier that died
		// or left the radius must stop being tethered at once, but who owns which soldier is a
		// question only the actor thread may ask, so the reconcile there does the authoritative
		// removal on its next turn.
		if (!drawable(from) || !drawable(to) || !to.isAlive()
				|| !SoulDomain.containsForSoldier(Dungeon.hero, to)) {
			visible = false;
			return;
		}
		visible = true;
		layoutLinks();
	}

	@Override
	public void destroy() {
		super.destroy();
		if (!pulse) {
			connected.remove(soldierId, this);
		}
		from = to = null;
	}
}
