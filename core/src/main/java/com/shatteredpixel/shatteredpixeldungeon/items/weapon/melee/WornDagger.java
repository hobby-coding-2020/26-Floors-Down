/* 26 Floors Down. Copyright (C) 2026 contributors. GPLv3 or later. */
package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public class WornDagger extends WornShortsword {

	{
		image = ItemSpriteSheet.DAGGER;
	}

	@Override
	public Class<WornShortsword> weaponType() {
		return WornShortsword.class;
	}
}
