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

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.watabou.noosa.Game;
import com.watabou.utils.Random;

public class SoulRemnantSprite extends ItemSprite {

	public static final int TINT_COLOR = 0x00D8D8;
	public static final float TINT_STRENGTH = 0.75f;

	// The remnant keeps its cyan identity while gently pulsing: the tint strength oscillates within a
	// narrow band around TINT_STRENGTH so the sprite shimmers without ever losing or flattening its hue.
	public static final float SHIMMER_AMPLITUDE = 0.12f;
	public static final float SHIMMER_PERIOD = 1.8f; //seconds for one full pulse

	private final int cell;

	//advances with real time; a random start keeps neighbouring remnants from pulsing in lockstep
	private float shimmerPhase;

	public SoulRemnantSprite( int cell ) {
		super(ItemSpriteSheet.DEWDROP);
		this.cell = cell;
		shimmerPhase = Random.Float(SHIMMER_PERIOD);
		tint(TINT_COLOR, TINT_STRENGTH);
		place(cell);
	}

	@Override
	public void update() {
		super.update();
		applyShimmer();
	}

	private void applyShimmer() {
		shimmerPhase += Game.elapsed;
		if (shimmerPhase >= SHIMMER_PERIOD) {
			shimmerPhase %= SHIMMER_PERIOD;
		}

		float wave = (float) Math.sin(shimmerPhase / SHIMMER_PERIOD * 2f * Math.PI);
		float strength = TINT_STRENGTH + SHIMMER_AMPLITUDE * wave;
		if (strength < 0f) strength = 0f;
		if (strength > 1f) strength = 1f;
		tint(TINT_COLOR, strength);
	}

	public int cell() {
		return cell;
	}

	public int sourceImage() {
		return ItemSpriteSheet.DEWDROP;
	}
}
