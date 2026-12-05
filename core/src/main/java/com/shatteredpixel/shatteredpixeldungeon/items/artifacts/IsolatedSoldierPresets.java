/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <http://www.gnu.org/licenses/>.
 */
package com.shatteredpixel.shatteredpixeldungeon.items.artifacts;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.*;
import com.watabou.utils.Random;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Immutable selection metadata only. Constructing soldiers requires a fresh-initialization permit. */
public final class IsolatedSoldierPresets {

	public static final class Preset {
		private final String id;
		private final Class<? extends Mob> species;
		private final int rank;
		private Preset( String id, Class<? extends Mob> species, int rank ) {
			this.id = id;
			this.species = species;
			this.rank = rank;
		}
		public String id() { return id; }
		public Class<? extends Mob> species() { return species; }
		public int rank() { return rank; }

		/** First SoulSoldiers access builds native prototypes; isolate their constructor RNG too. */
		public String sourceName() {
			Random.pushGenerator(0x534F554CL);
			try { return SoulSoldiers.sourceName(species); }
			finally { Random.popGenerator(); }
		}
	}

	private static final Map<String, Preset> BY_ID;
	private static final List<Preset> PRESETS;
	static {
		LinkedHashMap<String, Preset> presets = new LinkedHashMap<>();
		add(presets, "rat", Rat.class);
		add(presets, "gnoll", Gnoll.class);
		add(presets, "crab", Crab.class);
		add(presets, "slime", Slime.class);
		add(presets, "skeleton", Skeleton.class);
		add(presets, "guard", Guard.class);
		add(presets, "bat", Bat.class);
		add(presets, "monk", Monk.class);
		add(presets, "ghoul", Ghoul.class);
		add(presets, "scorpio", Scorpio.class);
		add(presets, "ripper-demon", RipperDemon.class);
		add(presets, "red-shaman", Shaman.RedShaman.class);
		add(presets, "blue-shaman", Shaman.BlueShaman.class);
		add(presets, "purple-shaman", Shaman.PurpleShaman.class);
		add(presets, "warlock", Warlock.class);
		add(presets, "albino", Albino.class);
		add(presets, "hermit-crab", HermitCrab.class);
		add(presets, "caustic-slime", CausticSlime.class);
		add(presets, "senior", Senior.class);
		add(presets, "acidic", Acidic.class);
		BY_ID = Collections.unmodifiableMap(presets);
		PRESETS = Collections.unmodifiableList(new ArrayList<>(presets.values()));
	}
	private IsolatedSoldierPresets() { }
	private static void add( Map<String, Preset> presets, String name, Class<? extends Mob> species ) {
		for (int rank = 0; rank <= 3; rank++) {
			String id = name + "-rank-" + rank;
			presets.put(id, new Preset(id, species, rank));
		}
	}
	public static List<Preset> presets() { return PRESETS; }
	public static Preset require( String id ) {
		Preset preset = BY_ID.get(id);
		if (preset == null) throw new IllegalArgumentException("Unknown soldier preset: " + id);
		return preset;
	}
	public static Preset require( Class<? extends Mob> species, int rank ) {
		for (Preset preset : PRESETS) {
			if (preset.species == species && preset.rank == rank) return preset;
		}
		throw new IllegalArgumentException("Unknown soldier species/rank: " + species + "/" + rank);
	}
}
