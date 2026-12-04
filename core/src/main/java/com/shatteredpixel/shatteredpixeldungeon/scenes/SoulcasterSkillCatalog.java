/* Shadow Pixel Dungeon, GPLv3 or later. See LICENSE.txt. */
package com.shatteredpixel.shatteredpixeldungeon.scenes;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.TalentIcon;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;

/** A localized, immutable snapshot of the current tree, independent of any retained run. */
public final class SoulcasterSkillCatalog {

	private SoulcasterSkillCatalog() { }

	public static List<Section> create() {
		List<Section> sections = new ArrayList<>();
		ArrayList<LinkedHashMap<Talent, Integer>> talents = new ArrayList<>();
		Talent.initClassTalents(HeroClass.SOULCASTER, talents);
		for (int tier = 1; tier <= 3; tier++) {
			sections.add(new Section(tier, Messages.get(SkillReviewScene.class,
					tier == 3 ? "common" : "tier", tier), "", -1, talents.get(tier - 1)));
		}
		for (HeroSubClass subclass : HeroClass.SOULCASTER.subClasses()) {
			talents = new ArrayList<>();
			Talent.initSubclassTalents(subclass, talents);
			sections.add(new Section(3, subclass.title(), subclass.desc(), subclass.icon(), talents.get(2)));
		}
		for (ArmorAbility ability : HeroClass.SOULCASTER.armorAbilities()) {
			talents = new ArrayList<>();
			Talent.initArmorTalents(ability, talents);
			sections.add(new Section(4, ability.name(), ability.desc(), ability.icon(), talents.get(3)));
		}
		return Collections.unmodifiableList(sections);
	}

	public static final class Section {
		public final int tier, minimumLevel, heroIcon;
		public final String title, description;
		public final List<Entry> entries;

		private Section(int tier, String title, String description, int heroIcon,
				LinkedHashMap<Talent, Integer> talents) {
			this.tier = tier;
			this.minimumLevel = Talent.tierLevelThresholds[tier];
			this.title = title;
			this.description = description;
			this.heroIcon = heroIcon;
			List<Entry> entries = new ArrayList<>();
			for (Talent talent : talents.keySet()) entries.add(new Entry(talent));
			this.entries = Collections.unmodifiableList(entries);
		}
	}

	public static final class Entry {
		public final Talent talent;
		public final int icon, maxPoints;
		public final String title, description;

		private Entry(Talent talent) {
			this.talent = talent;
			// The ordinary energy display API depends on the last hero, selected class, and Rat
			// preview flag. This catalog always describes the current Soulcaster, without
			// replacing any of those globals or opening a mutable talent preview pane.
			this.icon = talent == Talent.HEROIC_ENERGY ? TalentIcon.SOUL_ENERGY : talent.icon();
			this.title = talent == Talent.HEROIC_ENERGY
					? Messages.get(talent, talent.name() + ".title") : talent.title();
			this.maxPoints = talent.maxPoints();
			this.description = talent.desc();
		}
	}
}
