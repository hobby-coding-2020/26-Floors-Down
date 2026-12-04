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

import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.ItemSlot;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.noosa.Game;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.PlatformSupport;
import com.watabou.utils.RectF;

public class WndInfoItem extends Window {
	
	private static final float GAP	= 2;

	private static final int WIDTH_MIN = 120;
	private static final int WIDTH_MAX = 220;
	private static final int OUTSIDE_MARGIN = 2;
	private IconTitle title;
	private RenderedTextBlock info;
	private ScrollPane details;

	//only one WndInfoItem can appear at a time
	private static WndInfoItem INSTANCE;

	public WndInfoItem( Heap heap ) {

		super();

		if (INSTANCE != null){
			INSTANCE.hide();
		}
		INSTANCE = this;

		if (heap.type == Heap.Type.HEAP) {
			fillFields( heap.peek(), false );

		} else {
			fillFields( heap );

		}
	}
	
	public WndInfoItem( Item item ) {
		this(item, false);
	}

	// WndUseItem reserves its measured action rows before laying out the description.
	protected WndInfoItem( Item item, boolean deferLayout ) {
		super();

		if (INSTANCE != null){
			INSTANCE.hide();
		}
		INSTANCE = this;
		
		fillFields( item, deferLayout );
	}

	@Override
	public void hide() {
		super.hide();
		if (INSTANCE == this){
			INSTANCE = null;
		}
	}

	private void fillFields(Heap heap ) {
		
		IconTitle titlebar = new IconTitle( heap );
		titlebar.color( TITLE_COLOR );
		
		RenderedTextBlock txtInfo = PixelScene.renderTextBlock( heap.info(), 6 );

		prepareFields(titlebar, txtInfo);
		layoutFields(0);
	}
	
	private void fillFields( Item item, boolean deferLayout ) {
		
		int color = TITLE_COLOR;
		if (item.levelKnown && item.level() > 0) {
			color = ItemSlot.UPGRADED;
		} else if (item.levelKnown && item.level() < 0) {
			color = ItemSlot.DEGRADED;
		}

		IconTitle titlebar = new IconTitle( item );
		titlebar.color( color );
		
		RenderedTextBlock txtInfo = PixelScene.renderTextBlock( item.info(), 6 );
		
		prepareFields(titlebar, txtInfo);
		if (!deferLayout) layoutFields(0);
	}

	private void prepareFields(IconTitle title, RenderedTextBlock info) {
		this.title = title;
		this.info = info;
		add(title);
	}

	protected int preferredWidth() {
		RectF insets = Game.platform.getSafeInsets(PlatformSupport.INSET_BLK);
		// Cameras use integer screen coordinates, so also leave one pixel for inset rounding.
		int limit = Math.min(WIDTH_MAX, (int)((Game.width - insets.left - insets.right - 1)
				/ camera.zoom - chrome.marginHor() - 2 * OUTSIDE_MARGIN));
		int width = Math.min(WIDTH_MIN, limit);

		info.maxWidth(width);

		//window can go out of the screen on landscape, so widen it as appropriate
		while (PixelScene.landscape()
				&& info.height() > 100
				&& width < limit){
			width = Math.min(width + 20, limit);
			info.maxWidth(width);
		}
		return width;
	}

	protected void layoutFields(float actionHeight) {
		int width = preferredWidth();
		title.setRect(0, 0, width, 0);

		RectF insets = Game.platform.getSafeInsets(PlatformSupport.INSET_BLK);
		float available = (Game.height - insets.top - insets.bottom - 1) / camera.zoom
				- chrome.marginVer() - 2 * OUTSIDE_MARGIN;
		float top = title.bottom() + GAP;
		// Glyph ink can extend beyond the logical text bounds (especially Korean).
		// Keep both ends inside the scrolling camera, including at maximum scroll.
		float contentHeight = (float)Math.ceil(info.height()) + 2 * GAP;
		float bodyHeight = Math.min(contentHeight, Math.max(1,
				(float)Math.floor(available - top - GAP - actionHeight)));
		Component content = new Component();
		info.setPos(0, GAP);
		content.add(info);
		content.setSize(width, contentHeight);
		details = new ScrollPane(content);
		add(details);
		resize(width, (int)Math.ceil(top + bodyHeight + GAP));
		details.setRect(0, top, width, bodyHeight);
	}

	@Override
	public void offset(int xOffset, int yOffset) {
		super.offset(xOffset, yOffset);
		// Clamp against physical safe insets, including zoom and the outside-tap dismissal margin.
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
		if (details != null) details.setRect(details.left(), details.top(), details.width(), details.height());
	}

	@Override
	public void resize(int width, int height) {
		super.resize(width, height);
		if (details != null) details.setRect(details.left(), details.top(), details.width(), details.height());
	}
}
