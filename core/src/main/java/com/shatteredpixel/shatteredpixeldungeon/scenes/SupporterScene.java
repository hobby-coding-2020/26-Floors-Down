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

package com.shatteredpixel.shatteredpixeldungeon.scenes;

import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.ExitButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.TitleBackground;
import com.watabou.noosa.Camera;
import com.watabou.utils.RectF;

/** Retained for existing navigation references; upstream services are unavailable. */
public class SupporterScene extends PixelScene {
	@Override
	public void create() {
		super.create();
		uiCamera.visible = false;
		add(new TitleBackground(Camera.main.width, Camera.main.height));
		createServiceMessage();
	}

	/** Kept separate from the animated background for headless navigation checks. */
	void createServiceMessage() {
		RectF insets = getCommonInsets();
		int width = (int)(Camera.main.width - insets.left - insets.right);
		RenderedTextBlock message = renderTextBlock(Messages.get(this, "unavailable"), 6);
		message.maxWidth(Math.min(width - 20, 200));
		message.setPos(insets.left + (width - message.width()) / 2f, insets.top + 30);
		add(message);
		ExitButton close = new ExitButton();
		close.setPos(insets.left + width - close.width(), insets.top);
		add(close);
	}

	@Override
	protected void onBackPressed() {
		ShatteredPixelDungeon.switchNoFade(TitleScene.class);
	}
}
