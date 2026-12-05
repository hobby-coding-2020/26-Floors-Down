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

package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.IconButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.watabou.input.PointerEvent;
import com.watabou.noosa.Game;
import com.watabou.noosa.Gizmo;
import com.watabou.noosa.Image;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.PlatformSupport;
import com.watabou.utils.PointF;
import com.watabou.utils.RectF;

import java.util.ArrayList;

// A WndOptions whose option buttons grow taller when their label wraps, instead of keeping the fixed
// row height and letting the second line spill past the button. The Soul Orb's summon and replacement
// windows list localized monster names ("푸른 놀 주술사 - 준비됨, 35/35") that routinely exceed one line,
// and clipping their text made the roster unreadable. Layout mirrors WndOptions exactly except that each
// button is measured after its text wraps and given at least the room that text needs.
public class WndSoulOptions extends WndOptions {

	private static final int OUTSIDE_MARGIN = 2;
	private ScrollPane body;

	// Every Orb list can overflow when localized rows or a large roster wrap.
	protected boolean boundedLayout() { return true; }

	public WndSoulOptions(Image icon, String title, String message, String... options) {
		super(icon, title, message, options);
	}

	protected boolean closeOnSelect() { return true; }

	@Override
	protected void layoutBody(float pos, String message, String... options) {
		int width = PixelScene.landscape() ? WIDTH_L : WIDTH_P;
		boolean bounded = boundedLayout();
		if (bounded) {
			RectF insets = Game.platform.getSafeInsets(PlatformSupport.INSET_BLK);
			width = Math.min(width, (int)((Game.width - insets.left - insets.right - 1)
					/ camera.zoom - chrome.marginHor() - 2 * OUTSIDE_MARGIN));
			// WndOptions constructs the title before invoking this layout hook.
			for (Gizmo child : members) if (child instanceof IconTitle) {
				IconTitle title = (IconTitle)child;
				title.setRect(0, 0, width, 0);
				pos = title.bottom() + 2 * MARGIN;
			}
		}
		float top = (float)Math.ceil(pos);
		Component content = bounded ? new Component() : null;
		ArrayList<RedButton> rows = new ArrayList<>();
		ArrayList<IconButton> infos = new ArrayList<>();
		if (bounded) pos = MARGIN;

		RenderedTextBlock tfMessage = PixelScene.renderTextBlock(6);
		tfMessage.text(message, width);
		tfMessage.setPos(0, pos);
		if (bounded) content.add(tfMessage); else add(tfMessage);

		pos = tfMessage.bottom() + 2 * MARGIN;

		for (int i = 0; i < options.length; i++) {
			final int index = i;
			RedButton btn = new RedButton(options[i]) {
				@Override
				protected void onClick() {
					if (closeOnSelect()) hide();
					onSelect(index);
				}
			};
			if (hasIcon(i)) btn.icon(getIcon(i));
			btn.multiline = true;
			if (bounded) content.add(btn); else add(btn);
			rows.add(btn);

			float btnWidth = hasInfo(i) ? width - BUTTON_HEIGHT : width;

			// Lay the button out once at the base height so its text wraps to btnWidth, then read the
			// height that wrapped text actually needs. Native glyph ink can extend outside logical
			// line bounds, so add gutters beyond reqHeight's padding; single-line rows still stay 18.
			btn.setRect(0, pos, btnWidth, BUTTON_HEIGHT);
			float btnHeight = Math.max(BUTTON_HEIGHT, btn.reqHeight() + 2 * MARGIN);
			btn.setRect(0, pos, btnWidth, btnHeight);

			if (hasInfo(i)) {
				IconButton info = new IconButton(Icons.get(Icons.INFO)) {
					@Override
					protected void onClick() {
						onInfo(index);
					}
				};
				info.setRect(width - BUTTON_HEIGHT, pos, BUTTON_HEIGHT, btnHeight);
				if (bounded) content.add(info); else add(info);
				infos.add(info);
			} else {
				infos.add(null);
			}

			btn.enable(enabled(i));

			pos += btnHeight + MARGIN;
		}

		if (!bounded) {
			resize(width, (int)(pos - MARGIN));
			return;
		}
		content.setSize(width, (float)Math.ceil(pos));
		body = new ScrollPane(content) {
			@Override protected void createChildren() {
				super.createChildren();
				remove(controller);
				controller.destroy();
				controller = new PointerController() {
					private PointerEvent press;
					private Component pressedTarget;

					private Component targetAt(PointerEvent event) {
						PointF p = content.camera.screenToCamera((int)event.current.x, (int)event.current.y);
						for (int i = 0; i < rows.size(); i++) {
							IconButton info = infos.get(i);
							if (info != null && info.inside(p.x, p.y)) return info;
							if (rows.get(i).inside(p.x, p.y)) return rows.get(i);
						}
						return null;
					}

					private boolean eligible(Component target) {
						return target != null && target.isActive() && target.isVisible()
								&& (!rows.contains(target) || enabled(rows.indexOf(target)));
					}

					@Override protected void onPointerDown(PointerEvent event) {
						super.onPointerDown(event);
						if (event == curEvent && press == null
								&& event.button != PointerEvent.RIGHT && event.button != PointerEvent.MIDDLE) {
							// Capture in the camera's current coordinates: scrolling while held must
							// never reinterpret the original press as a different choice.
							press = event;
							Component target = targetAt(event);
							pressedTarget = eligible(target) ? target : null;
						}
					}

					@Override protected void onClick(PointerEvent event) {
						if (event != press || !eligible(pressedTarget) || targetAt(event) != pressedTarget) return;
						int index = infos.indexOf(pressedTarget);
						if (index >= 0) {
							onInfo(index);
						} else {
							index = rows.indexOf(pressedTarget);
							if (closeOnSelect()) hide();
							onSelect(index);
						}
					}

					private void clearPress() { press = null; pressedTarget = null; }

					@Override public boolean onSignal(PointerEvent event) {
						try {
							return super.onSignal(event);
						} finally {
							// PointerArea clears curEvent before onClick, so cleanup belongs here,
							// after native drag, up, outside-release, and CANCEL handling completes.
							if (curEvent == null || !isActive()) clearPress();
						}
					}

					@Override public void reset() { super.reset(); clearPress(); }
					@Override public void destroy() { clearPress(); super.destroy(); }
				};
				add(controller);
			}
		};
		add(body);
		RectF insets = Game.platform.getSafeInsets(PlatformSupport.INSET_BLK);
		float available = (Game.height - insets.top - insets.bottom - 1) / camera.zoom
				- chrome.marginVer() - 2 * OUTSIDE_MARGIN;
		float bodyHeight = Math.min(content.height(), Math.max(1, (float)Math.floor(available - top)));
		resize(width, (int)Math.ceil(top + bodyHeight));
		body.setRect(0, top, width, bodyHeight);
	}

	@Override public void offset(int xOffset, int yOffset) {
		if (!boundedLayout()) {
			super.offset(xOffset, yOffset);
			return;
		}
		RectF insets = Game.platform.getSafeInsets(PlatformSupport.INSET_BLK);
		float margin = OUTSIDE_MARGIN * camera.zoom;
		float originX = camera.x - this.xOffset * camera.zoom;
		float originY = camera.y - this.yOffset * camera.zoom;
		int minX = (int)Math.ceil((insets.left + margin - originX) / camera.zoom);
		int maxX = (int)Math.floor((Game.width - insets.right - margin
				- camera.screenWidth() - originX) / camera.zoom);
		int minY = (int)Math.ceil((insets.top + margin - originY) / camera.zoom);
		int maxY = (int)Math.floor((Game.height - insets.bottom - margin
				- camera.screenHeight() - originY) / camera.zoom);
		super.offset(Math.max(minX, Math.min(maxX, xOffset)),
				Math.max(minY, Math.min(maxY, yOffset)));
		if (body != null) body.setRect(body.left(), body.top(), body.width(), body.height());
	}

	@Override public void resize(int width, int height) {
		super.resize(width, height);
		if (boundedLayout()) offset(xOffset, yOffset);
	}
}
