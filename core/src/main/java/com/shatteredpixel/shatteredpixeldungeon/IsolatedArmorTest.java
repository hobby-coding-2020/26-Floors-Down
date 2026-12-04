/*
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
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <http://www.gnu.org/licenses/>.
 */
package com.shatteredpixel.shatteredpixeldungeon;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroAction;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.items.EquipableItem;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.KingsCrown;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClothArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.LeatherArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.MailArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ScaleArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.PlateArmor;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndChooseAbility;
import com.watabou.noosa.Game;
import com.watabou.noosa.Scene;

import java.util.ArrayList;

/** Ephemeral, exact-session commands; no custom items or persisted state. */
public final class IsolatedArmorTest {

	private final IsolatedTestMode.Session session;
	private final Hero hero;
	private final Level level;
	private final Armor worn;
	private final Scene scene;
	private final int slot, depth, branch;
	private boolean submitted;

	private IsolatedArmorTest(IsolatedTestMode.Session session) {
		this.session = session;
		hero = Dungeon.hero;
		level = Dungeon.level;
		worn = hero == null ? null : hero.belongings.armor();
		scene = Game.scene();
		slot = GamesInProgress.curSlot;
		depth = Dungeon.depth;
		branch = Dungeon.branch;
	}

	public static IsolatedArmorTest capture() {
		IsolatedTestMode.Session session = IsolatedTestMode.captureSession();
		if (session == null) return null;
		IsolatedArmorTest tool = new IsolatedArmorTest(session);
		return tool.available() ? tool : null;
	}

	private boolean sameRun() {
		return Dungeon.hero == hero && hero != null && hero.heroClass == HeroClass.SOULCASTER
				&& Dungeon.level == level && level != null && Game.scene() == scene
				&& !Game.switchingScene() && GamesInProgress.curSlot == slot
				&& Dungeon.depth == depth && Dungeon.branch == branch;
	}

	public boolean available() {
		return !submitted && readyForCommand();
	}

	private boolean readyForCommand() {
		return IsolatedTestMode.sessionActive(session) && sameRun()
				&& hero.belongings.armor() == worn
				&& hero.isAlive() && hero.ready && hero.curAction == null && hero.paralysed == 0;
	}

	public ArrayList<Armor> backpackArmor() {
		ArrayList<Armor> result = new ArrayList<>();
		if (available()) for (Item item : hero.belongings.backpack.items) {
			if (item instanceof Armor) result.add((Armor)item);
		}
		return result;
	}

	public Armor equipped() {
		return available() ? hero.belongings.armor() : null;
	}

	public boolean createAndEquip(int tier, int upgrade) {
		if (tier < 1 || tier > 5 || (upgrade != 0 && upgrade != 10)) return false;
		return submit(new Action(this, null, tier, upgrade, null));
	}

	public boolean equip(Armor armor) {
		return armor != null && submit(new Action(this, armor, -1, 0, null));
	}

	public boolean unequip() {
		Armor armor = equipped();
		return armor != null && submit(new Action(this, armor, 0, 0, null));
	}

	private boolean crownAllowed(Armor armor) {
		if (armor == null || armor instanceof ClassArmor || hero.belongings.armor() != armor) return false;
		if (hero.talents.size() >= Talent.MAX_TALENT_TIERS) {
			for (int points : hero.talents.get(Talent.MAX_TALENT_TIERS-1).values()) {
				if (points != 0) return false;
			}
		}
		return true;
	}

	/** Merely opening/cancelling this choice never creates a carried crown. */
	public CrownChoice crownChoice() {
		Armor armor = equipped();
		return armor != null && crownAllowed(armor) ? new CrownChoice(armor) : null;
	}

	public final class CrownChoice implements WndChooseAbility.AbilityExecutor {
		private final Armor armor;
		private boolean used;
		private CrownChoice(Armor armor) { this.armor = armor; }
		@Override public boolean valid() { return !used && available() && crownAllowed(armor); }
		@Override public void cancel() { used = true; }
		@Override public void choose(ArmorAbility ability) {
			if (!valid() || ability == null) return;
			boolean offered = false;
			for (ArmorAbility candidate : hero.heroClass.armorAbilities(hero)) {
				if (candidate.getClass() == ability.getClass()) offered = true;
			}
			if (!offered) return;
			used = true;
			submit(new Action(IsolatedArmorTest.this, armor, 6, 0, ability));
		}
	}

	private boolean targetValid(Action action) {
		if (action.tier > 0 && action.tier < 6) return true;
		if (action.tier == 6) return crownAllowed(action.armor);
		if (action.tier == 0) return hero.belongings.armor() == action.armor;
		return hero.belongings.armor() != action.armor
				&& hero.belongings.backpack.items.contains(action.armor);
	}

	private boolean submit(Action action) {
		boolean[] accepted = {false};
		IsolatedTestMode.runSessionAction(session, () -> {
			if (!available() || !targetValid(action)) return;
			submitted = true;
			hero.curAction = action;
			hero.next();
			accepted[0] = true;
		});
		return accepted[0];
	}

	/** Only Hero.act dispatches this one-shot action, before any item mutation. */
	public static final class Action extends HeroAction {
		private final IsolatedArmorTest tool;
		private final Armor armor;
		private final int tier, upgrade;
		private final ArmorAbility ability;
		private boolean used;
		private Action(IsolatedArmorTest tool, Armor armor, int tier, int upgrade, ArmorAbility ability) {
			this.tool = tool; this.armor = armor; this.tier = tier; this.upgrade = upgrade; this.ability = ability;
		}

		public boolean execute(Hero actor) {
			if (used || actor.curAction != this) return false;
			actor.curAction = null;
			used = true;
			boolean[] acted = {false};
			IsolatedTestMode.runSessionAction(tool.session, () -> {
				if (actor != tool.hero || !tool.readyForCommand() || !tool.targetValid(this)) return;
				if (tier == 6) {
					KingsCrown crown = new KingsCrown();
					if (!crown.collect(actor.belongings.backpack)) return;
					crown.upgradeArmor(actor, armor, ability);
					Statistics.qualifiedForRandomVictoryBadge = false;
					acted[0] = true;
					return;
				}
				Armor target = armor;
				if (tier > 0) {
					switch (tier) {
						case 1: target = new ClothArmor(); break;
						case 2: target = new LeatherArmor(); break;
						case 3: target = new MailArmor(); break;
						case 4: target = new ScaleArmor(); break;
						default: target = new PlateArmor();
					}
					target.level(upgrade);
					target.identify(false);
					if (!target.collect(actor.belongings.backpack)) return;
				}
				actor.busy();
				target.execute(actor, tier == 0 ? EquipableItem.AC_UNEQUIP : EquipableItem.AC_EQUIP);
				acted[0] = tier == 0 ? actor.belongings.armor() != target : actor.belongings.armor() == target;
			});
			return acted[0];
		}
	}
}
