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
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.effects.Pushing;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.TutorialLevel;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MissileSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Game;
import com.watabou.utils.Callback;

/** The Soulcaster's telekinetic weapon strike and battlefield-repositioning armor ability. */
public class SoulAuthority extends ArmorAbility {

	public static final int BASE_TARGET_RANGE = 6;

	{
		baseChargeUse = 35f;
	}

	@Override
	public String targetingPrompt() {
		return Messages.get(this, "target_prompt");
	}

	@Override
	public void use( ClassArmor armor, Hero hero ) {
		if (!validCaster(armor, hero)) {
			return;
		}
		final CastSnapshot cast = new CastSnapshot(armor, hero);
		GameScene.selectCell(new CellSelector.Listener() {
			@Override
			public void onSelect( Integer cell ) {
				if (cell == null) return;
				if (!cast.unchanged()) {
					GLog.w(Messages.get(SoulAuthority.this, "state_changed"));
					return;
				}
				Char enemy = Actor.findChar(cell);
				if (!validTarget(hero, enemy)) {
					GLog.w(Messages.get(SoulAuthority.this, targetFailure(hero, enemy)));
					return;
				}
				final int targetPos = enemy.pos;
				if (movementRange(hero, enemy) == 0) {
					commit(cast, enemy, targetPos);
					return;
				}
				CellSelector.Listener destinationSelector = new CellSelector.Listener() {
					@Override
					public void onSelect( Integer destination ) {
						if (destination == null) return;
						if (!cast.unchanged(enemy, targetPos)) {
							GLog.w(Messages.get(SoulAuthority.this, "state_changed"));
							return;
						}
						if (!validDestination(hero, enemy, destination)) {
							GLog.w(Messages.get(SoulAuthority.this,
									destinationFailure(hero, enemy, destination)));
							return;
						}
						commit(cast, enemy, destination);
					}

					@Override public String practiceHint() { return armorPracticeHint(true); }

					@Override
					public String prompt() {
						return Messages.get(SoulAuthority.this, "destination_prompt");
					}
				};
				// CellSelector.select calls GameScene.ready() after this callback returns. Queueing the
				// second selector prevents that cleanup from immediately replacing it.
				Game.runOnRenderThread(() -> GameScene.selectCell(destinationSelector));
			}

			@Override public String practiceHint() { return armorPracticeHint(false); }

			@Override
			public String prompt() {
				return targetingPrompt();
			}
		});
	}

	private String armorPracticeHint(boolean destination) {
		return Dungeon.level instanceof TutorialLevel
				? ((TutorialLevel) Dungeon.level).authorityAimHint(destination) : null;
	}

	@Override
	protected void activate( ClassArmor armor, Hero hero, Integer target ) {
		// Selection is intentionally owned by use(): two independently cancellable selectors are
		// needed, with one immutable snapshot spanning both of them.
	}

	private boolean validCaster( ClassArmor armor, Hero hero ) {
		if (armor == null || hero == null || hero != Dungeon.hero || Dungeon.level == null
				|| hero.armorAbility != this || hero.belongings.armor() != armor) {
			return false;
		}
		if (armor.charge < chargeUse(hero)) {
			GLog.w(Messages.get(ClassArmor.class, "low_charge"));
			return false;
		}
		return true;
	}

	/** Headless actor-thread entry used by focused rules tests after selection has completed. */
	boolean execute( ClassArmor armor, Hero hero, Char enemy, int destination ) {
		if (!validCaster(armor, hero) || !validTarget(hero, enemy)
				|| !validDestination(hero, enemy, destination)) {
			return false;
		}
		return commit(new CastSnapshot(armor, hero), enemy, destination);
	}

	private boolean commit( CastSnapshot cast, Char enemy, int destination ) {
		if (!cast.unchanged(enemy, enemy.pos)
				|| !validDestination(cast.hero, enemy, destination)) {
			GLog.w(Messages.get(this, "state_changed"));
			return false;
		}

		final Hero hero = cast.hero;
		cast.armor.charge -= chargeUse(hero);
		Item.updateQuickslot();
		Invisibility.dispelPreservingPreparation(hero);
		hero.busy();

		final boolean reposition = destination != enemy.pos;
		Callback impact = () -> resolveImpact(cast, enemy, destination, reposition);
		if (!hasVisuals(hero)) {
			impact.call();
		} else if (cast.weapon != null) {
			MissileSprite missile = (MissileSprite)hero.sprite.parent.recycle(MissileSprite.class);
			missile.reset(hero.sprite, enemy.pos, (Item)cast.weapon, impact);
			missile.overrideHardlight(0.3f, 1f, 0.9f, 0.9f);
			hero.sprite.zap(enemy.pos);
		} else {
			MagicMissile missile = MagicMissile.boltFromChar(hero.sprite.parent,
					MagicMissile.FORCE, hero.sprite, enemy.pos, impact);
			missile.tintForce(0x4DE6D9);
			hero.sprite.zap(enemy.pos);
		}
		return true;
	}

	private void resolveImpact( CastSnapshot cast, Char enemy, int destination, boolean reposition ) {
		Hero hero = cast.hero;
		int impactPos = enemy.pos;
		if (Dungeon.level == cast.level && hero == Dungeon.hero && hero.isAlive()
				&& validTarget(hero, enemy)
				&& Actor.findChar(enemy.pos) == enemy) {
			// Keep weapon knockback from overriding the selected destination.
			cast.weaponHit = hero.guaranteedSoulAuthorityWeaponAttack(enemy);
			if (cast.weaponHit && enemy.isAlive()) {
				int duration = suppressiveDuration(hero);
				if (duration > 0) Buff.prolong(enemy, Cripple.class, duration);
			}
		}
		// Preparation is kept only long enough to participate in the committed ordinary attack.
		Invisibility.dispel(hero);
		// Match ordinary Hero attack timing: a killing blow may create Lethal Momentum, and
		// attackDelay() must consume that newly-created tracker instead of being snapshotted before
		// the hit. The committed weapon is still equipped here; selection has already ended.
		final float delay = hero.attackDelay();

		if (Pushing.pushingExistsForChar(enemy)) {
			// Other native reactions can still schedule a Pushing actor. Let that push finish before
			// rechecking the placement range, and gate the turn on the return animation.
			Actor.add(new DeferredImpact(cast, enemy, destination, reposition, impactPos));
			hero.spendAndNext(delay);
		} else {
			finishImpact(cast, enemy, destination, reposition, impactPos,
					() -> hero.spendAndNext(delay));
		}
	}

	private void finishImpact( CastSnapshot cast, Char enemy, int destination, boolean reposition,
			int fallbackPos, Callback callback ) {
		Hero hero = cast.hero;
		int returnFrom = Dungeon.level == cast.level && inBounds(cast.level, enemy.pos)
				? enemy.pos : fallbackPos;
		if (reposition && Dungeon.level == cast.level && hero == Dungeon.hero && hero.isAlive()
				&& enemy.isAlive() && enemy.alignment == Char.Alignment.ENEMY
				&& Actor.findChar(enemy.pos) == enemy
				&& validDestinationAfterImpact(hero, enemy, destination)) {
			if (cast.weaponHit && cast.level instanceof TutorialLevel) {
				((TutorialLevel) cast.level).resolveAuthorityLanding(
						enemy, destination, () -> relocate(enemy, destination));
			} else {
				relocate(enemy, destination);
			}
			returnFrom = destination;
		}
		launchReturn(cast, returnFrom, callback);
	}

	/** Runs after any native blast-wave proc and blocks later actors until the return visual ends. */
	final class DeferredImpact extends Actor {
		private final CastSnapshot cast;
		private final Char enemy;
		private final int destination;
		private final boolean reposition;
		private final int fallbackPos;
		private boolean completed;

		{
			actPriority = VFX_PRIO;
		}

		DeferredImpact( CastSnapshot cast, Char enemy, int destination, boolean reposition,
				int fallbackPos ) {
			this.cast = cast;
			this.enemy = enemy;
			this.destination = destination;
			this.reposition = reposition;
			this.fallbackPos = fallbackPos;
		}

		@Override
		protected boolean act() {
			Actor.remove(this);
			finishImpact(cast, enemy, destination, reposition, fallbackPos, () -> {
				completed = true;
				next();
			});
			return completed;
		}
	}

	private static void relocate( Char enemy, int destination ) {
		int from = enemy.pos;
		if (from == destination) return;
		if (enemy.sprite != null) {
			enemy.sprite.move(from, destination);
			enemy.move(destination, false);
		} else {
			// Headless tests have no sprite, while live chars always do.
			enemy.pos = destination;
			Dungeon.level.occupyCell(enemy);
		}
		Dungeon.observe();
		GameScene.updateFog();
	}

	private void launchReturn( CastSnapshot cast, int from, Callback callback ) {
		Hero hero = cast.hero;
		if (!hasVisuals(hero) || Dungeon.level != cast.level) {
			callback.call();
		} else if (cast.weapon != null) {
			MissileSprite missile = (MissileSprite)hero.sprite.parent.recycle(MissileSprite.class);
			missile.reset(from, hero.sprite, (Item)cast.weapon, callback);
			missile.overrideHardlight(0.3f, 1f, 0.9f, 0.9f);
		} else {
			MagicMissile missile = (MagicMissile)hero.sprite.parent.recycle(MagicMissile.class);
			missile.reset(MagicMissile.FORCE, from, hero.pos, callback);
			missile.tintForce(0x4DE6D9);
		}
	}

	private static boolean hasVisuals( Hero hero ) {
		return hero.sprite != null && hero.sprite.parent != null;
	}

	public static int targetRange( Hero hero ) {
		return Math.min(10, BASE_TARGET_RANGE
				+ (hero == null ? 0 : hero.pointsInTalent(Talent.SOULS_REACH)));
	}

	public static int movementRange( Hero hero, Char target ) {
		if (attacksInPlace(target)) return 0;
		return hero == null ? 0 : Math.max(0, Math.min(4,
				hero.pointsInTalent(Talent.ABSOLUTE_GRIP)));
	}

	/** These targets skip destination selection; the hit retains their normal defenses and AI. */
	private static boolean attacksInPlace( Char target ) {
		return target != null && (target.rooted || Char.hasProp(target, Char.Property.IMMOVABLE)
				|| Char.hasProp(target, Char.Property.BOSS)
				|| Char.hasProp(target, Char.Property.MINIBOSS));
	}

	public static int suppressiveDuration( Hero hero ) {
		return hero == null ? 0 : hero.pointsInTalent(Talent.SUPPRESSIVE_FORCE);
	}

	public static boolean validTarget( Hero hero, Char enemy ) {
		if (hero == null || enemy == null || Dungeon.level == null || !hero.isAlive()
				|| !enemy.isAlive() || enemy.alignment != Char.Alignment.ENEMY
				|| hero.isCharmedBy(enemy) || enemy.invisible > 0) {
			return false;
		}
		Level level = Dungeon.level;
		if (!inBounds(level, hero.pos) || !inBounds(level, enemy.pos)
				|| !level.heroFOV[enemy.pos]
				|| level.distance(hero.pos, enemy.pos) > targetRange(hero)) {
			return false;
		}
		return new Ballistica(hero.pos, enemy.pos, Ballistica.PROJECTILE).collisionPos
				== enemy.pos;
	}

	public static boolean validDestination( Hero hero, Char enemy, int destination ) {
		if (!validTarget(hero, enemy)) return false;
		if (destination != enemy.pos
				&& Dungeon.level.distance(enemy.pos, destination) > movementRange(hero, enemy)) {
			return false;
		}
		return validDestinationAfterImpact(hero, enemy, destination);
	}

	private static boolean validDestinationAfterImpact( Hero hero, Char enemy, int destination ) {
		if (hero == null || enemy == null || Dungeon.level == null) return false;
		Level level = Dungeon.level;
		if (destination == enemy.pos) return true;
		// Native reactions may move the target during the hit. Recheck its current cell so
		// Authority itself never moves a surviving target beyond its current Absolute Grip range.
		if (attacksInPlace(enemy)
				|| !inBounds(level, destination)
				|| level.distance(enemy.pos, destination) > movementRange(hero, enemy)
				|| !level.heroFOV[destination]
				|| (!level.passable[destination] && !level.pit[destination]
						&& level.map[destination] != Terrain.TRAP)
				|| isDoor(level.map[destination])
				|| Actor.findChar(destination) != null
				|| (Char.hasProp(enemy, Char.Property.LARGE) && !level.openSpace[destination])) {
			return false;
		}
		Ballistica path = new Ballistica(enemy.pos, destination, Ballistica.PROJECTILE);
		return path.collisionPos == destination;
	}

	private static String targetFailure( Hero hero, Char enemy ) {
		if (enemy != null && Dungeon.level != null && inBounds(Dungeon.level, enemy.pos)
				&& enemy.isAlive() && enemy.alignment == Char.Alignment.ENEMY
				&& !hero.isCharmedBy(enemy) && enemy.invisible == 0
				&& Dungeon.level.heroFOV[enemy.pos]
				&& Dungeon.level.distance(hero.pos, enemy.pos) > targetRange(hero)) {
			return "target_too_far";
		}
		if (enemy != null && Dungeon.level != null && inBounds(Dungeon.level, enemy.pos)
				&& enemy.isAlive() && enemy.alignment == Char.Alignment.ENEMY
				&& !hero.isCharmedBy(enemy) && enemy.invisible == 0
				&& Dungeon.level.heroFOV[enemy.pos]) {
			return "target_blocked";
		}
		return "invalid_target";
	}

	private static String destinationFailure( Hero hero, Char enemy, int destination ) {
		if (Dungeon.level != null && inBounds(Dungeon.level, destination)
				&& Dungeon.level.distance(enemy.pos, destination) > movementRange(hero, enemy)) {
			return "destination_too_far";
		}
		return "invalid_destination";
	}

	private static boolean inBounds( Level level, int cell ) {
		return cell >= 0 && cell < level.length() && level.insideMap(cell);
	}

	private static boolean isDoor( int terrain ) {
		return terrain == Terrain.DOOR || terrain == Terrain.OPEN_DOOR
				|| terrain == Terrain.LOCKED_DOOR || terrain == Terrain.SECRET_DOOR
				|| terrain == Terrain.CRYSTAL_DOOR || terrain == Terrain.HERO_LKD_DR;
	}

	@Override
	public int icon() {
		return HeroIcon.SOUL_AUTHORITY;
	}

	@Override
	public Talent[] talents() {
		return new Talent[]{Talent.SOULS_REACH, Talent.ABSOLUTE_GRIP,
				Talent.SUPPRESSIVE_FORCE, Talent.HEROIC_ENERGY};
	}

	final class CastSnapshot {
		boolean weaponHit;
		final ClassArmor armor;
		final Hero hero;
		final Level level;
		final KindOfWeapon weapon;
		final int heroPos;
		final float armorCharge;

		CastSnapshot( ClassArmor armor, Hero hero ) {
			this.armor = armor;
			this.hero = hero;
			this.level = Dungeon.level;
			this.weapon = hero.belongings.weapon();
			this.heroPos = hero.pos;
			this.armorCharge = armor.charge;
		}

		boolean unchanged() {
			return hero == Dungeon.hero && level == Dungeon.level && hero.isAlive()
					&& hero.armorAbility == SoulAuthority.this
					&& hero.belongings.armor() == armor
					&& hero.belongings.weapon() == weapon && hero.pos == heroPos
					&& Float.compare(armor.charge, armorCharge) == 0
					&& armor.charge >= chargeUse(hero);
		}

		boolean unchanged( Char enemy, int enemyPos ) {
			return unchanged() && enemy != null && enemy.pos == enemyPos
					&& Actor.findChar(enemyPos) == enemy && validTarget(hero, enemy);
		}
	}
}
