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

package com.shatteredpixel.shatteredpixeldungeon.items.quest;

import com.shatteredpixel.shatteredpixeldungeon.items.BrokenSeal;
import com.shatteredpixel.shatteredpixeldungeon.items.EquipableItem;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;

public enum VaultReward {
	ENTRANCE(0, "leaving_start", -1),
	EARLY(50, "leaving_early", -1),
	CONSUMABLE(250, "leaving_minimal_explored", -1),
	UNUPGRADED(500, "leaving_partly_explored", 0),
	SHOP(1000, "leaving_mostly_explored", 1),
	UPGRADED(2000, "leaving_partial_victory", 2),
	STATUE(4000, "leaving_victory", Integer.MAX_VALUE);

	public final int minimumScore;
	final String messageKey;
	private final int maxEquipmentLevel;

	VaultReward(int minimumScore, String messageKey, int maxEquipmentLevel){
		this.minimumScore = minimumScore;
		this.messageKey = messageKey;
		this.maxEquipmentLevel = maxEquipmentLevel;
	}

	public static VaultReward forScore(int score){
		VaultReward reward = ENTRANCE;
		for (VaultReward tier : values()){
			if (score < tier.minimumScore) break;
			reward = tier;
		}
		return reward;
	}

	boolean offersItem(){
		return minimumScore >= CONSUMABLE.minimumScore;
	}

	boolean allows(Item item){
		if (item == null || !offersItem()) return false;
		if (this == CONSUMABLE){
			return !item.unique && !(item instanceof EquipableItem || item instanceof Wand);
		}
		// The vault returns the imbued wand or the armor after detaching its seal.
		if (item instanceof MagesStaff){
			return ((MagesStaff)item).wandClass() != null && item.level() - 1 <= maxEquipmentLevel;
		}
		if (item.unique) return false;
		int level = item.level();
		if (item instanceof Armor){
			BrokenSeal seal = ((Armor)item).checkSeal();
			if (seal != null && seal.level() > 0) level--;
		}
		return level <= maxEquipmentLevel;
	}
}
