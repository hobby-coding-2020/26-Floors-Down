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

import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.TitleScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndKeyBindings;
import com.watabou.input.GameAction;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Game;
import com.watabou.utils.DeviceCompat;
import com.watabou.utils.PlatformSupport;
import com.watabou.utils.RectF;

public class ExitButton extends IconButton {

	private TopRightPlacement placement;
	private boolean onLeft;

	@Override
	public ExitButton setPos(float x, float y) {
		// Toss keeps its own controls in the top-right corner. Below them the button would cover
		// the scene, so in portrait it moves to the top-left at the same height, where Toss's own
		// navigation bar puts back, and keeps the same distance from the safe-area edge.
		onLeft = Game.platform.getTopRightOverlay() != null && !PixelScene.landscape();
		icon.flipHorizontal = onLeft;
		icon.frame(icon.frame());
		if (onLeft) {
			RectF safe = Game.platform.getSafeInsets(PlatformSupport.INSET_BLK).scale(1f / Camera.main.zoom);
			x = safe.left + Math.max(0, Camera.main.width - safe.right - (x + width));
		}
		super.setPos(x, y);
		placement = onLeft ? null : TopRightPlacement.attach(this, Camera.main, width);
		return this;
	}

	/** Whether the button sits in the top-left corner, where a scene starts its own top row. */
	public boolean onLeft() {
		return onLeft;
	}

	@Override
	public void update() {
		if (placement != null) placement.update();
		super.update();
	}

	public ExitButton() {
		super(Icons.EXIT.get());

		width = (PixelScene.landscape() && !DeviceCompat.isDesktop()) ? 40 : 20;
		height = 20;
	}

	@Override
	protected void onClick() {
		if (Game.scene() instanceof TitleScene) {
			Game.instance.finish();
		} else {
			ShatteredPixelDungeon.switchNoFade( TitleScene.class );
		}
	}

	@Override
	public GameAction keyAction() {
		return GameAction.BACK;
	}

	@Override
	protected String hoverText() {
		return Messages.titleCase(Messages.get(WndKeyBindings.class, "back"));
	}
}
