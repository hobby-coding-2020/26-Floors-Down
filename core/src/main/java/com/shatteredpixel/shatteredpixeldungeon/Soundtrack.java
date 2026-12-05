/* Shadow Pixel Dungeon, GPLv3 or later. See LICENSE.txt. */
package com.shatteredpixel.shatteredpixeldungeon;

import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.MusicScene;
import com.watabou.noosa.audio.Music;
import com.watabou.utils.DeviceCompat;

/** Gameplay cues in the order shown in the music menu on every platform. */
public enum Soundtrack {
	TITLE("theme_1"),
	FINALE("theme_finale"),
	EXPLORATION("sewers_1"),
	TENSION("sewers_tense"),
	GOO("sewers_boss"),
	TENGU("prison_boss"),
	DM300("caves_boss"),
	DEEP_EXPLORATION("city_2"),
	DWARF_KING("city_boss"),
	YOG_DZEWA("halls_boss"),
	YOG_FINALE("halls_boss_finale");

	private final String id;

	Soundtrack(String id) {
		this.id = id;
	}

	public String title() {
		return Messages.get(MusicScene.class, id);
	}

	public String asset() {
		if (this == TITLE) return "music/" + id + ".mp3";
		return "music/" + id + (DeviceCompat.isDesktop() ? ".ogg" : ".m4a");
	}

	public void loop() {
		Music.INSTANCE.play(asset(), true);
	}
}
