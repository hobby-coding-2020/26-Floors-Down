/* Shadow Pixel Dungeon, GPLv3 or later. See LICENSE.txt. */
package com.shatteredpixel.shatteredpixeldungeon.scenes;

import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.ExitButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.TalentIcon;
import com.shatteredpixel.shatteredpixeldungeon.ui.TitleBackground;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.RectF;

import java.util.ArrayList;
import java.util.List;

/** Read-only, all-expanded review. Uses neither a Hero nor the upgrading talent UI. */
public class SkillReviewScene extends PixelScene {

	private List<SoulcasterSkillCatalog.Section> sections;
	private float[] sectionTops;
	private ScrollPane scroll;

	@Override public void create() {
		super.create();
		uiCamera.visible = false;
		add(new TitleBackground(Camera.main.width, Camera.main.height));
		createCatalog();
		fadeIn();
	}

	/** Shared by the real scene and native-font layout tests. */
	void createCatalog() {
		RectF insets = getCommonInsets();
		float width = Math.min(300, Camera.main.width - insets.left - insets.right - 8);
		float left = insets.left + (Camera.main.width - insets.left - insets.right - width) / 2;
		ExitButton back = new ExitButton();
		back.setPos(Camera.main.width - insets.right - back.width(), insets.top);
		add(back);
		RenderedTextBlock title = renderTextBlock(Messages.get(this, "title"), 8);
		title.hardlight(Window.TITLE_COLOR);
		title.maxWidth((int)(width - back.width() - 4));
		title.setPos(back.onLeft() ? back.right() + 2 : left, insets.top + 3);
		add(title);

		sections = SoulcasterSkillCatalog.create();
		sectionTops = new float[sections.size()];
		Component content = new Component();
		float top = appendText(content, Messages.get(this, "intro"), width, 2, 6, false) + 8;
		for (int i = 0; i < sections.size(); i++) {
			SoulcasterSkillCatalog.Section section = sections.get(i);
			sectionTops[i] = top - 2;
			if (section.heroIcon >= 0) {
				Image icon = new HeroIcon(section.heroIcon);
				icon.x = 2;
				icon.y = top;
				content.add(icon);
			}
			float indent = section.heroIcon >= 0 ? 22 : 2;
			RenderedTextBlock heading = renderTextBlock(section.title, 8);
			heading.hardlight(Window.TITLE_COLOR);
			heading.maxWidth((int)(width - indent - 4));
			heading.setPos(indent, top);
			content.add(heading);
			top += Math.max(section.heroIcon >= 0 ? 16 : 0, heading.height()) + 3;
			String prerequisite = Messages.get(this, "level", section.tier, section.minimumLevel);
			if (i == 2) prerequisite += "\n" + Messages.get(this, "requires_subclass");
			else if (i == 3 || i == 4) prerequisite += "\n" + Messages.get(this, "subclass_branch");
			else if (section.tier == 4) prerequisite += "\n" + Messages.get(this, "armor_branch");
			top = appendText(content, prerequisite, width, top, 6, true) + 5;
			if (!section.description.isEmpty()) {
				top = appendText(content, section.description, width, top, 6, false) + 8;
			}
			for (SoulcasterSkillCatalog.Entry entry : section.entries) {
				Image icon = new TalentIcon(entry.icon);
				icon.x = 2;
				icon.y = top;
				content.add(icon);
				RenderedTextBlock name = renderTextBlock(entry.title + "\n"
						+ Messages.get(this, "max_points", entry.maxPoints), 6);
				name.hardlight(Window.TITLE_COLOR);
				name.maxWidth((int)(width - 26));
				name.setPos(22, top);
				content.add(name);
				top += Math.max(16, name.height()) + 3;
				top = appendText(content, entry.description, width, top, 6, false) + 10;
			}
			top += 6;
		}
		content.setSize(width, top + 2);
		scroll = new ScrollPane(content);
		add(scroll);

		RedButton jump = new RedButton(Messages.get(this, "jump"), 7) {
			@Override protected void onClick() { showJump(); }
		};
		float jumpTop = Math.max(insets.top + 22, title.bottom() + 4);
		jump.setRect(left, jumpTop, width, 18);
		add(jump);
		scroll.setRect(left, jump.bottom() + 3, width,
				Camera.main.height - insets.bottom - jump.bottom() - 6);
	}

	private static float appendText(Component parent, String text, float width, float top,
			int size, boolean muted) {
		RenderedTextBlock block = renderTextBlock(text, size);
		block.maxWidth((int)width - 8);
		if (muted) block.hardlight(0xBBBBBB);
		block.setPos(2, top);
		parent.add(block);
		return block.bottom();
	}

	void showJump() {
		if (Game.scene() != this || Game.switchingScene()) return;
		JumpWindow window = new JumpWindow();
		int width = Math.min(200, (int)Camera.main.width - 20);
		Component content = new Component();
		List<RedButton> buttons = new ArrayList<>();
		float top = appendText(content, Messages.get(this, "jump_desc"), width, 2, 6, false) + 6;
		for (int i = 0; i < sections.size(); i++) {
			final int index = i;
			RedButton button = new RedButton(sections.get(i).title, 6) {
				@Override protected void onClick() {
					selectSection(window, index);
				}
			};
			button.multiline = true;
			button.setRect(0, top, width - 4, 20);
			button.setSize(button.width(), Math.max(20, button.reqHeight()));
			content.add(button);
			buttons.add(button);
			top = button.bottom() + 2;
		}
		content.setSize(width, top + 2);
		window.resize(width, Math.min((int)top + 2, (int)Camera.main.height - 24));
		window.pane = new ScrollPane(content) {
			@Override public void onClick(float x, float y) {
				// The scroll controller owns pointer capture, including drag cancellation.
				// Forward only its completed clicks to visible section rows.
				for (int i = 0; i < buttons.size(); i++) {
					if (buttons.get(i).inside(x, y)) { selectSection(window, i); break; }
				}
			}
		};
		window.add(window.pane);
		window.pane.setRect(0, 0, width, window.catalogHeight());
		addToFront(window);
	}

	private void selectSection(Window window, int index) {
		if (window.parent == this && Game.scene() == this && !Game.switchingScene()) {
			window.hide();
			scroll.scrollTo(0, sectionTops[index]);
		}
	}

	private static final class JumpWindow extends Window {
		private ScrollPane pane;
		int catalogHeight() { return height; }
		@Override public void offset(int x, int y) {
			super.offset(x, y);
			if (pane != null) pane.setRect(0, 0, width, height);
		}
	}

	@Override protected void onBackPressed() {
		ShatteredPixelDungeon.switchNoFade(TitleScene.class);
	}
}
