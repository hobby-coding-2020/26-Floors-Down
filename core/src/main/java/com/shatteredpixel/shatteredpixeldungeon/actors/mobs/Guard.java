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

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple;
import com.shatteredpixel.shatteredpixeldungeon.effects.Chains;
import com.shatteredpixel.shatteredpixeldungeon.effects.Effects;
import com.shatteredpixel.shatteredpixeldungeon.effects.Pushing;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.SoulOrb;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.GuardSprite;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.Random;

public class Guard extends Mob {

	//they can only use their chains once
	private boolean chainsUsed = false;

	{
		spriteClass = GuardSprite.class;

		HP = HT = 40;
		defenseSkill = 10;

		EXP = 7;
		maxLvl = 14;

		loot = Generator.Category.ARMOR;
		lootChance = 0.2f; //by default, see lootChance()

		properties.add(Property.UNDEAD);
		
		HUNTING = new Hunting();
	}

	@Override
	public int damageRoll() {
		return Random.NormalIntRange(4, 12);
	}

	/** The first open landing on the jailer's projectile path, starting beside the caster. */
	public static int chainDestination(Char caster, Char enemy) {
		int distance = Dungeon.level.distance(caster.pos, enemy.pos);
		if (distance < 2 || distance > 4 || Char.hasProp(enemy, Property.IMMOVABLE)) return -1;

		Ballistica chain = new Ballistica(caster.pos, enemy.pos, Ballistica.PROJECTILE);
		if (chain.collisionPos != enemy.pos || chain.dist < 2 || Dungeon.level.pit[chain.path.get(1)]) return -1;
		for (int cell : chain.subPath(1, chain.dist - 1)) {
			if (!Dungeon.level.solid[cell] && Actor.findChar(cell) == null
					&& (Dungeon.level.openSpace[cell] || !Char.hasProp(enemy, Property.LARGE))) return cell;
		}
		return -1;
	}

	/** Slides from an explicit cell, so a caller may already have moved the target. */
	public static void animateChainPull(Char caster, Char enemy, int from, int landing, Callback onLand) {
		new Item().throwSound();
		Sample.INSTANCE.play(Assets.Sounds.CHAINS);
		caster.sprite.parent.add(new Chains(caster.sprite.center(), enemy.sprite.destinationCenter(),
				Effects.Type.CHAIN, () -> {
					Actor.add(new Pushing(enemy, from, landing, onLand));
					caster.next();
				}));
	}

	private boolean chain(Char enemy) {
		int landing = chainDestination(this, enemy);
		if (landing == -1) return false;
		chainsUsed = true;
		target = landing;
		if (sprite.visible || enemy.sprite.visible) {
			yell(Messages.get(this, "scorpion"));
			animateChainPull(this, enemy, enemy.pos, landing, () -> pullEnemy(enemy, landing));
		} else {
			pullEnemy(enemy, landing);
		}
		return true;
	}

	private void pullEnemy( Char enemy, int pullPos ){
		int oldPos = enemy.pos;
		enemy.pos = pullPos;
		SoulOrb.onCharacterPositionChanged(enemy, oldPos);
		enemy.sprite.place(pullPos);
		Dungeon.level.occupyCell(enemy);
		Cripple.prolong(enemy, Cripple.class, 4f);
		if (enemy == Dungeon.hero) {
			Dungeon.hero.interrupt();
			Dungeon.observe();
			GameScene.updateFog();
		} else {
			enemy.sprite.visible = Dungeon.level.heroFOV[pullPos];
		}
	}

	@Override
	public int attackSkill( Char target ) {
		return 12;
	}

	@Override
	public int drRoll() {
		return super.drRoll() + Random.NormalIntRange(0, 7);
	}

	@Override
	public float lootChance() {
		//each drop makes future drops 1/3 as likely
		// so loot chance looks like: 1/5, 1/15, 1/45, 1/135, etc.
		return super.lootChance() * (float)Math.pow(1/3f, Dungeon.LimitedDrops.GUARD_ARM.count);
	}

	@Override
	public Item createLoot() {
		Dungeon.LimitedDrops.GUARD_ARM.count++;
		return super.createLoot();
	}

	private final String CHAINSUSED = "chainsused";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(CHAINSUSED, chainsUsed);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		chainsUsed = bundle.getBoolean(CHAINSUSED);
	}
	
	private class Hunting extends Mob.Hunting{
		@Override
		public boolean act( boolean enemyInFOV, boolean justAlerted ) {
			if (SoulSoldiers.returnToDefendPos(Guard.this, enemyInFOV)) {
				return true;
			}
			enemySeen = enemyInFOV;
			
			if (!chainsUsed
					&& enemyInFOV
					&& (!SoulSoldiers.isSoulSoldier(Guard.this)
							|| enemy.alignment == Char.Alignment.ENEMY)
					&& !isCharmedBy( enemy )
					&& !canAttack( enemy )
					&& chain(enemy)){
				return !(sprite.visible || enemy.sprite.visible);
			} else {
				return super.act( enemyInFOV, justAlerted );
			}
			
		}
	}
}
