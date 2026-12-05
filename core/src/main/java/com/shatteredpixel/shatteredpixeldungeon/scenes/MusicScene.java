/* Shadow Pixel Dungeon, GPLv3 or later. See LICENSE.txt. */
package com.shatteredpixel.shatteredpixeldungeon.scenes;

import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.Soundtrack;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.ExitButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.TitleBackground;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Game;
import com.watabou.noosa.audio.Music;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.RectF;

import java.util.LinkedHashMap;
import java.util.Map;

/** Listen to the installed score without starting a game or changing audio preferences. */
public class MusicScene extends PixelScene {

	private final Map<Soundtrack, RedButton> tracks = new LinkedHashMap<>();
	private RenderedTextBlock selected;
	private Soundtrack selectedTrack;
	private ScrollPane scroll;
	private float scrollY;
	private boolean retainedPlayback;
	private boolean ownsPlayback = true;

	@Override public void create() {
		super.create();
		if (!retainedPlayback) Music.INSTANCE.end();
		uiCamera.visible = false;
		add(new TitleBackground(Camera.main.width, Camera.main.height));
		createCatalog();
		fadeIn();
	}

	/** Also used by headless native-font and pointer tests. */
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

		RenderedTextBlock intro = renderTextBlock(Messages.get(this, "intro"), 6);
		intro.maxWidth((int)width - 4);
		intro.setPos(left + 2, Math.max(title.bottom() + 6, back.bottom() + 2));
		add(intro);

		selected = renderTextBlock(6);
		selected.maxWidth((int)width - 4);
		// Reserve the tallest localized title so selecting a row never moves the list.
		float selectedHeight = 0;
		for (Soundtrack track : Soundtrack.values()) {
			tracks.put(track, new RedButton((tracks.size() + 1) + ". " + track.title(), 7));
			selected.text(Messages.get(this, "selected", track.title()));
			selectedHeight = Math.max(selectedHeight, selected.height());
		}
		selected.text(Messages.get(this, "none"));
		selectedHeight = Math.max(selectedHeight, selected.height());
		selected.setPos(left + 2, intro.bottom() + 5);
		selected.hardlight(Window.TITLE_COLOR);
		add(selected);
		float top = selected.top() + selectedHeight + 4;
		if (!Music.INSTANCE.isEnabled() || SPDSettings.musicVol() == 0) {
			RenderedTextBlock muted = renderTextBlock(Messages.get(this, "muted"), 6);
			muted.maxWidth((int)width - 4);
			muted.setPos(left + 2, top);
			add(muted);
			top = muted.bottom() + 4;
		}

		Component content = new Component();
		float row = 2;
		for (RedButton button : tracks.values()) {
			// The pane alone owns input. Off-viewport rows must not intercept the fixed header/back.
			button.active = false;
			button.multiline = true;
			button.setRect(2, row, width - 6, 20);
			button.setSize(button.width(), Math.max(20, button.reqHeight()));
			content.add(button);
			row = button.bottom() + 2;
		}
		content.setSize(width, row + 2);
		scroll = new ScrollPane(content) {
			@Override public void onClick(float x, float y) {
				// Only completed taps from the scroll controller select a track; drags cancel.
				for (Map.Entry<Soundtrack, RedButton> entry : tracks.entrySet()) {
					if (entry.getValue().inside(x, y)) { selectTrack(entry.getKey()); break; }
				}
			}
		};
		add(scroll);
		scroll.setRect(left, top, width, Camera.main.height - insets.bottom - top - 3);
		scroll.scrollTo(0, scrollY);
		updateSelection();
	}

	/** Called only when the game commits a scene replacement, including resize/fullscreen. */
	public void transferPlaybackTo(MusicScene replacement) {
		replacement.selectedTrack = selectedTrack;
		replacement.scrollY = scroll == null ? scrollY : scroll.content().camera.scroll.y;
		replacement.retainedPlayback = true;
		ownsPlayback = false;
	}

	void selectTrack(Soundtrack track) {
		if (Game.scene() != this || Game.switchingScene()) return;
		// Replay even the same selection from the beginning.
		Music.INSTANCE.end();
		Music.INSTANCE.play(track.asset(), false);
		selectedTrack = track;
		updateSelection();
	}

	private void updateSelection() {
		selected.text(selectedTrack == null ? Messages.get(this, "none")
				: Messages.get(this, "selected", selectedTrack.title()));
		for (Map.Entry<Soundtrack, RedButton> entry : tracks.entrySet()) {
			entry.getValue().textColor(entry.getKey() == selectedTrack ? Window.TITLE_COLOR : 0xFFFFFF);
		}
	}

	@Override public void destroy() {
		if (ownsPlayback) Music.INSTANCE.end();
		super.destroy();
	}

	@Override protected void onBackPressed() {
		ShatteredPixelDungeon.switchNoFade(TitleScene.class);
	}
}
