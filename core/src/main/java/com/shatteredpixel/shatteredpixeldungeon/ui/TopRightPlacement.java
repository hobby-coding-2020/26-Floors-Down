/* 26 Floors Down. Copyright (C) 2026 contributors. GPLv3 or later. */
package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.watabou.noosa.Camera;
import com.watabou.noosa.Game;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.RectF;

/** Keeps a corner control anchored across host inset changes, including during an open scene. */
final class TopRightPlacement {
	private final Component control;
	private final Camera camera;
	private final float width, height;
	private final float offsetX, offsetY;

	static TopRightPlacement attach(Component control, Camera camera, float width, float height) {
		RectF overlay = Game.platform.getTopRightOverlay();
		if (overlay == null) return null;
		TopRightPlacement placement = new TopRightPlacement(control, camera, width, height, overlay);
		placement.place(overlay);
		return placement;
	}

	private TopRightPlacement(Component control, Camera camera, float width, float height, RectF overlay) {
		this.control = control;
		this.camera = camera;
		this.width = width * camera.zoom;
		this.height = height * camera.zoom;
		offsetX = camera.x + (control.left() - camera.scroll.x) * camera.zoom - overlay.right;
		offsetY = camera.y + (control.top() - camera.scroll.y) * camera.zoom - overlay.top;
	}

	void update() {
		place(Game.platform.getTopRightOverlay());
	}

	private void place(RectF overlay) {
		float left = overlay.right + offsetX;
		float top = overlay.top + offsetY;
		if (left < overlay.right && left + width > overlay.left
				&& top < overlay.bottom && top + height > overlay.top) {
			top = (float)Math.ceil(overlay.bottom);
		}
		float x = camera.scroll.x + (left - camera.x) / camera.zoom;
		float y = camera.scroll.y + (top - camera.y) / camera.zoom;
		if (x != control.left() || y != control.top()) {
			control.setRect(x, y, control.width(), control.height());
		}
	}
}
