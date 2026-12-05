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

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Light;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SoulBound;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfStrength;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ScorpioSprite;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

public class Scorpio extends Mob {
	
	{
		spriteClass = ScorpioSprite.class;
		
		HP = HT = 110;
		defenseSkill = 24;
		viewDistance = Light.DISTANCE;
		
		EXP = 14;
		maxLvl = 27;
		
		loot = Generator.Category.POTION;
		lootChance = 0.5f;

		properties.add(Property.DEMONIC);
	}
	
	@Override
	public int damageRoll() {
		return Random.NormalIntRange( 30, 40 );
	}
	
	@Override
	public int attackSkill( Char target ) {
		return 36;
	}
	
	@Override
	public int drRoll() {
		return super.drRoll() + Random.NormalIntRange(0, 16);
	}
	
	// Ranged first, and a bound Scorpio stings whatever has already closed on it. Backing away
	// from an adjacent enemy was tried and is worse: a chaser of equal speed simply steps back in
	// before the Scorpio's next turn, so it would retreat down a corridor firing nothing until it
	// hit a wall. Once something is in reach, the venom is the answer.
	@Override
	protected boolean canAttack( Char enemy ) {
		boolean soldier = SoulSoldiers.isSoulSoldier(this);
		if (Dungeon.level.adjacent(pos, enemy.pos)) return soldier;
		return (!soldier && super.canAttack(enemy))
				|| new Ballistica(pos, enemy.pos, Ballistica.PROJECTILE).collisionPos == enemy.pos;
	}
	
	private Char shotTarget;
	private int shotCell;

	@Override
	protected boolean doAttack(Char target) {
		if (SoulSoldiers.isSoulSoldier(this) && sprite != null && (sprite.visible || target.sprite.visible)) {
			shotTarget = target;
			shotCell = target.pos;
		}
		return super.doAttack(target);
	}

	@Override
	public void onAttackComplete() {
		if (shotTarget == null) {
			super.onAttackComplete();
			return;
		}
		Char aimed = shotTarget;
		shotTarget = null;
		// Resolve the shot at its original endpoint, even if aggro changed during the animation.
		onAttackComplete(aimed.isAlive() && aimed.pos == shotCell && Actor.findChar(shotCell) == aimed
				&& canAttack(aimed) ? aimed : null);
	}

	// The sting a Soul Scorpio answers anything in reach with. It is venom rather than a stab: a
	// flat 1 damage, which attackProc can set outright because it runs after armour, so the sting
	// reads as a hit rather than a blocked whiff without ever mattering as damage. The poison is
	// the point, and Poison.set takes the larger of the two durations, so stinging something
	// already poisoned holds the effect where it is instead of stacking. Its tail is the same
	// length a Spinner's is, that being the other poisoner of comparable depth.
	private static final int STING_DAMAGE = 1;
	private static final int STING_TURNS_MIN = 7;
	private static final int STING_TURNS_MAX = 8;

	@Override
	public int attackProc( Char enemy, int damage ) {
		if (SoulSoldiers.isSoulSoldier(this) && Dungeon.level.adjacent( pos, enemy.pos )) {
			Buff.affect( enemy, Poison.class )
					.set( Random.IntRange(STING_TURNS_MIN, STING_TURNS_MAX) );
			return STING_DAMAGE;
		}

		damage = super.attackProc( enemy, damage );
		if (Random.Int( 2 ) == 0) {
			Buff.prolong( enemy, Cripple.class, Cripple.DURATION );
		}
		
		return damage;
	}
	
	// Backing away is the wild Scorpio's answer to being unable to shoot, and against a hero
	// closing to melee that is the right one. A Soul Soldier cannot shoot for a second reason:
	// Ballistica.PROJECTILE stops at the first Char, and its target is usually behind the hero,
	// so the party itself blocks the line far more often than terrain does. Retreating cannot
	// clear a blocked line, so the soldier only drifts out of the fight. A bound Scorpio steps
	// aside for a line instead, which is what a player ends up doing for it by hand. Wild and
	// corrupted Scorpios keep upstream behaviour exactly.
	@Override
	protected boolean getCloser( int target ) {
		if (state == HUNTING) {
			if (rooted || (!enemySeen && !SoulSoldiers.hasFocusOrder(this))) {
				return false;
			}
			//the sidestep answers a blocked line, which is the only reason a bound Scorpio reaches
			//here: point blank it stings instead, so adjacency never gets this far
			if (SoulSoldiers.isSoulSoldier(this) && !Dungeon.level.adjacent(pos, target)) {
				int step = sidestepForShot(target);
				if (step != -1) {
					move(step);
					return true;
				}
				if (SoulSoldiers.hasFocusOrder(this)) {
					step = stepToFiringPosition(target);
					if (step == -1) return false;
					move(step);
					return true;
				}
				// A following soldier can still close for a sting.
				return super.getCloser(target);
			}
			return getFurther( target );
		} else {
			return super.getCloser( target );
		}
	}

	// The neighbouring cell closest to the target which is still out of its melee range and has
	// an unobstructed projectile line to it, or -1 when no step opens one up. Cells the mob
	// could not walk into are skipped on the same terms Mob.getCloser uses.
	// Whether a shot taken from one cell would reach the target. Deliberately not
	// Ballistica.PROJECTILE: that stops on the first Char, and this mob has not moved yet, so its
	// own body would veto every line drawn across the cell it is about to leave. Terrain stops the
	// shot as usual, and any other character in the way still blocks it.
	private boolean hasLineFrom( int cell, int target ) {
		Ballistica line = new Ballistica(cell, target, Ballistica.STOP_TARGET | Ballistica.STOP_SOLID);
		if (line.collisionPos == null || line.collisionPos != target) {
			return false;
		}
		for (int step : line.subPath(0, line.dist - 1)) {
			Char blocker = Actor.findChar(step);
			if (blocker != null && blocker != this) {
				return false;
			}
		}
		return true;
	}

	private int sidestepForShot( int target ) {
		int best = -1;
		int bestDistance = Integer.MAX_VALUE;
		for (int offset : PathFinder.NEIGHBOURS8) {
			int cell = pos + offset;
			if (cell < 0 || cell >= Dungeon.level.length()
					|| !Dungeon.level.passable[cell]
					|| Actor.findChar(cell) != null
					|| Dungeon.level.adjacent(cell, target)) {
				continue;
			}
			if (!hasLineFrom(cell, target)) {
				continue;
			}
			int distance = Dungeon.level.distance(cell, target);
			if (distance < bestDistance) {
				bestDistance = distance;
				best = cell;
			}
		}
		return best;
	}
	
	// A firing position may be more than a single sidestep away. Search visible, reachable
	// floor and take one step toward the nearest clear shot. Recheck the line next turn.
	private int stepToFiringPosition(int target) {
		boolean[] walkable = Dungeon.level.passable.clone();
		for (int i = 0; i < walkable.length; i++) walkable[i] &= fieldOfView[i];
		for (Char ch : Actor.chars()) if (ch != this) walkable[ch.pos] = false;
		PathFinder.buildDistanceMap(pos, walkable);
		int best = -1;
		int shortest = Integer.MAX_VALUE;
		for (int cell = 0; cell < walkable.length; cell++) {
			int distance = PathFinder.distance[cell];
			if (distance > 0 && distance < shortest && !Dungeon.level.adjacent(cell, target)
					&& hasLineFrom(cell, target)) {
				shortest = distance;
				best = cell;
			}
		}
		return best == -1 ? -1 : PathFinder.getStep(pos, best, walkable);
	}

	@Override
	public void aggro(Char ch) {
		SoulBound order = buff(SoulBound.class);
		if (order != null && order.order() == SoulBound.Order.FOCUS) {
			if (ch != null && ch.id() == order.focusTargetId()) super.aggro(ch);
			return;
		}
		//cannot be aggroed to something it can't see
		//skip this check if FOV isn't initialized
		if (ch == null || fieldOfView == null
				|| fieldOfView.length != Dungeon.level.length() || fieldOfView[ch.pos]) {
			super.aggro(ch);
		}
	}

	@Override
	public Item createLoot() {
		Class<?extends Potion> loot;
		do{
			loot = (Class<? extends Potion>) Random.oneOf(Generator.Category.POTION.classes);
		} while (loot == PotionOfHealing.class || loot == PotionOfStrength.class);

		return Reflection.newInstance(loot);
	}
	
}
