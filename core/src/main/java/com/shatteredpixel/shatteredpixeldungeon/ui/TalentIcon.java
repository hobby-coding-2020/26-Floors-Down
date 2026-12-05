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

package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.sprites.SoulSpriteTexture;
import com.watabou.noosa.Image;
import com.watabou.noosa.TextureFilm;

public class TalentIcon extends Image {

	// Original Soulcaster glyphs occupy previously blank cells; shared talent art keeps its colour.
	public static final int DOMAIN_EXPANSION = 219;
	public static final int DOMAIN_BINDING = 220;
	public static final int DOMAIN_AWE = 221;
	public static final int DOMAIN_ANCHOR = 222;
	public static final int RECALL_STEP = 223;
	public static final int DEPLOYMENT_READINESS = 224;
	public static final int BROAD_VESSEL = 225;
	public static final int DOMAIN_INFILTRATION = 226;
	public static final int BOND_PROTECTION = 227;
	public static final int CONCENTRATED_OFFENSIVE = 228;
	public static final int SOUL_ENERGY = 229;
	public static final int SOUL_REACH = 230;
	public static final int SWIFT_REORGANIZATION = 231;
	public static final int SOUL_AUTHORITY = 232;
	public static final int THICK_BOND = 233;
	public static final int ABSOLUTE_GRIP = 234;

	private static TextureFilm film;
	private boolean soulcasterGlyph;
	private static final int SIZE = 16;

	public TalentIcon(Talent talent){
		this(talent.icon());
	}

	public TalentIcon(int icon){
		super( Assets.Interfaces.TALENT_ICONS );

		if (film == null) film = new TextureFilm(texture, SIZE, SIZE);

		frame(film.get(icon));
		soulcasterGlyph = icon >= DOMAIN_EXPANSION && icon <= ABSOLUTE_GRIP;
		if (soulcasterGlyph) {
			hardlight(SoulSpriteTexture.SOUL_COLOR);
		}
	}

	// Native buttons reset/brighten their icon on release/press. Retain the new glyph tint.
	@Override
	public void resetColor() {
		super.resetColor();
		if (soulcasterGlyph) hardlight(SoulSpriteTexture.SOUL_COLOR);
	}

	@Override
	public void brightness(float value) {
		super.brightness(value);
		if (soulcasterGlyph) {
			rm *= (SoulSpriteTexture.SOUL_COLOR >> 16 & 255) / 255f;
			gm *= (SoulSpriteTexture.SOUL_COLOR >> 8 & 255) / 255f;
			bm *= (SoulSpriteTexture.SOUL_COLOR & 255) / 255f;
		}
	}

}
