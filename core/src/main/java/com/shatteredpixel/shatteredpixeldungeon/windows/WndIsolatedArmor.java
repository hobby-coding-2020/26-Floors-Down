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
package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.IsolatedArmorTest;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.KingsCrown;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClothArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.LeatherArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.MailArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ScaleArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.PlateArmor;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import java.util.ArrayList;

/** Explicit native armor transitions, available only in the isolated Soulcaster run. */
public class WndIsolatedArmor extends WndOptions {
	private final IsolatedArmorTest tool;
	public WndIsolatedArmor(IsolatedArmorTest tool) {
		super(text("title"), text("body"), text("create"), text("existing"),
				text("unequip"), text("crown"), text("close"));
		this.tool = tool;
	}
	private static String text(String key) { return Messages.get(WndIsolatedArmor.class, key); }
	@Override protected void onSelect(int index) {
		if (!tool.available()) return;
		switch (index) {
			case 0:
				GameScene.show(new WndOptions(text("create"), text("create_body"),
						Messages.get(ClothArmor.class, "name"), Messages.get(LeatherArmor.class, "name"),
						Messages.get(MailArmor.class, "name"), Messages.get(ScaleArmor.class, "name"),
						Messages.get(PlateArmor.class, "name")) {
					@Override protected void onSelect(int tier) {
						if (!tool.available()) return;
						GameScene.show(new WndOptions(text("create"), text("create_body"), "+0", "+10") {
							@Override protected void onSelect(int upgrade) {
								tool.createAndEquip(tier+1, upgrade == 0 ? 0 : 10);
							}
						});
					}
				});
				break;
			case 1:
				final ArrayList<Armor> choices = tool.backpackArmor();
				GameScene.selectItem(new WndBag.ItemSelector() {
					@Override public String textPrompt() { return text("existing"); }
					@Override public boolean itemSelectable(Item item) {
						return tool.available() && choices.contains(item);
					}
					@Override public void onSelect(Item item) {
						if (choices.contains(item)) tool.equip((Armor)item);
					}
				});
				break;
			case 2: tool.unequip(); break;
			case 3:
				IsolatedArmorTest.CrownChoice choice = tool.crownChoice();
				if (choice == null) {
					GameScene.show(new WndOptions(text("crown"), text("crown_blocked"), text("close")));
				} else {
					GameScene.show(new WndChooseAbility(new KingsCrown(), tool.equipped(), Dungeon.hero, choice));
				}
				break;
		}
	}
}
