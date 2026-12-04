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

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.Ratmogrify;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.TalentButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.TalentsPane;

import com.watabou.noosa.Game;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.PlatformSupport;
import com.watabou.utils.RectF;

import java.util.ArrayList;
import java.util.LinkedHashMap;

public class WndInfoArmorAbility extends WndTitledMessage {

	private static final int OUTSIDE_MARGIN = 2;
	private static final int TALENT_GAP = 5;

	private IconTitle title;
	private RenderedTextBlock info;
	private ScrollPane details;
	private TalentsPane.TalentTierPane talentPane;

	public WndInfoArmorAbility(HeroClass cls, ArmorAbility ability){
		super();
		title = new IconTitle(new HeroIcon(ability), Messages.titleCase(ability.name()));
		add(title);
		info = PixelScene.renderTextBlock(ability.desc(), 6);

		ArrayList<LinkedHashMap<Talent, Integer>> talentList = new ArrayList<>();
		Talent.initArmorTalents(ability, talentList);

		Ratmogrify.useRatroicEnergy = ability instanceof Ratmogrify;
		talentPane = new TalentsPane.TalentTierPane(talentList.get(3), 4, TalentButton.Mode.INFO);
		talentPane.title.text(Messages.titleCase(Messages.get(WndHeroInfo.class, "talents")));
		add(talentPane);
		layoutFields();
	}

	private void layoutFields() {
		RectF insets = Game.platform.getSafeInsets(PlatformSupport.INSET_BLK);
		// Match item windows' chrome, dismissal margin and physical-pixel rounding allowance.
		int limit = Math.min(WIDTH_MAX, (int)((Game.width - insets.left - insets.right - 1)
				/ camera.zoom - chrome.marginHor() - 2 * OUTSIDE_MARGIN));
		int width = Math.min(WIDTH_MIN, limit);
		info.maxWidth(width);
		while (PixelScene.landscape() && info.height() > 100 && width < limit) {
			width = Math.min(width + 20, limit);
			info.maxWidth(width);
		}
		title.setRect(0, 0, width, 0);
		// Measure the actual native tier pane before reserving its fixed footer.
		talentPane.setRect(0, 0, width, 0);
		float available = (Game.height - insets.top - insets.bottom - 1) / camera.zoom
				- chrome.marginVer() - 2 * OUTSIDE_MARGIN;
		float top = (float)Math.ceil(title.bottom() + 2 * GAP);
		// Native glyph ink extends outside logical text bounds, especially in Korean.
		float contentHeight = (float)Math.ceil(info.height()) + 2 * GAP;
		float bodyHeight = Math.min(contentHeight, Math.max(1,
				(float)Math.floor(available - top - TALENT_GAP - Math.ceil(talentPane.height()))));
		Component content = new Component();
		info.setPos(0, GAP);
		content.add(info);
		content.setSize(width, contentHeight);
		details = new ScrollPane(content);
		add(details);
		talentPane.setPos(0, top + bodyHeight + TALENT_GAP);
		resize(width, (int)Math.ceil(talentPane.bottom()));
		details.setRect(0, top, width, bodyHeight);
	}

	@Override
	public void offset(int xOffset, int yOffset) {
		super.offset(xOffset, yOffset);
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
		// A moved window must remain safe and keep the scrolling camera aligned after resize.
		offset(xOffset, yOffset);
	}
}
