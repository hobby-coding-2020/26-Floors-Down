/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Portions adapted from the Splintered Pixel Dungeon web launcher, revision
 * d3299487af20373c63434be702b5e9d0bd6b43dc (GPLv3 or later):
 * https://github.com/0505co/splintered-pixel-dungeon
 *
 * 26 Floors Down
 * Modified by 26 Floors Down contributors, 2026.
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <http://www.gnu.org/licenses/>.
 */

package com.shatteredpixel.shatteredpixeldungeon.web;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.g2d.PixmapPacker;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.github.xpenatan.gdx.teavm.backends.web.WebGraphics;
import com.watabou.noosa.Game;
import com.watabou.utils.PlatformSupport;
import com.watabou.utils.RectF;
import org.teavm.jso.JSBody;
import org.teavm.jso.JSObject;

import java.util.ArrayList;
import java.util.HashMap;

public class WebPlatformSupport extends PlatformSupport {

	private static FreeTypeFontGenerator basicFontGenerator;
	private static FreeTypeFontGenerator asianFontGenerator;
	private FreeTypeFontGenerator fullFontGenerator;

	@Override
	public RectF getSafeInsets(int level) {
		return new RectF(inset("left"), inset("top"), inset("right"), inset("bottom")).scale(Game.density);
	}

	@JSBody(params = "side", script = "return window.tossGame.insets[side] || 0;")
	private static native float inset(String side);

	private final RectF nativeControls = new RectF();

	@Override
	public RectF getTopRightOverlay() {
		if (!hasNativeControls()) return null;
		// Two 44 CSS-pixel touch targets. Toss positions the capsule 10 px
		// from the safe right edge and 5 (iOS) or 10 (Android) below the top.
		float right = Game.width - (inset("right") + 10) * Game.density;
		float top = (inset("top") + controlsTopMargin()) * Game.density;
		return nativeControls.set(right - 88 * Game.density, top, right, top + 44 * Game.density);
	}

	@JSBody(script = "return !!window.tossGame.nativeControls;")
	private static native boolean hasNativeControls();

	@JSBody(script = "return window.tossGame.ios ? 5 : 10;")
	private static native int controlsTopMargin();

	@Override
	public void updateDisplaySize() {
		// UI zoom and Toss safe-area insets use the same CSS-to-device scale as the canvas.
		Game.density = (float) ((WebGraphics) Gdx.graphics).getNativeScreenDensity();
	}

	@Override
	public boolean supportsFullScreen() {
		return false;
	}

	@Override
	public void updateSystemUI() {
		// Browser chrome and fullscreen prompts cannot be controlled like native UI.
	}

	@Override
	public boolean openURI(String uri) {
		// A Toss WebView may not leave its own domain, so links open in the device browser.
		if (!hasNativeControls()) return super.openURI(uri);
		openInBrowser(uri);
		return true;
	}

	@JSBody(params = "uri", script = "window.tossGame.openURL(uri);")
	private static native void openInBrowser(String uri);

	@Override
	public boolean canRequestReview() {
		return hasNativeControls() && !WebLauncher.tutorial && reviewAvailable();
	}

	@Override
	public void requestReview() {
		if (canRequestReview()) askForReview();
	}

	@JSBody(script = "return !!window.tossGame.requestReview;")
	private static native boolean reviewAvailable();

	@JSBody(script = "window.tossGame.requestReview();")
	private static native void askForReview();

	@Override
	public boolean connectedToUnmeteredNetwork() {
		return true;
	}

	@Override
	public boolean supportsVibration() {
		return Gdx.input.isPeripheralAvailable(com.badlogic.gdx.Input.Peripheral.Vibrator);
	}

	@Override
	public boolean supportsPractice(PracticeMode mode) {
		return mode == PracticeMode.TUTORIAL && !WebLauncher.tutorial;
	}

	@Override
	public void startPractice(PracticeMode mode) {
		if (supportsPractice(mode)) WebLauncher.route("TUTORIAL");
	}

	@Override
	public boolean usesExpiringIPhoneWebStorage() {
		return !WebLauncher.tutorial && WebLauncher.tossIPhone();
	}

	@Override
	public RewardSave confirmRewardSave() {
		JSObject ticket = confirmSave();
		return new RewardSave() {
			public boolean pending() { return state(ticket).equals("pending"); }
			public boolean saved() { return state(ticket).equals("saved"); }
			public void retry() { retrySave(ticket); }
		};
	}

	@JSBody(script = "return window.tossGame.files.confirmRewardSave();")
	private static native JSObject confirmSave();
	@JSBody(params = "ticket", script = "return ticket.state;")
	private static native String state(JSObject ticket);
	@JSBody(params = "ticket", script = "ticket.retry();")
	private static native void retrySave(JSObject ticket);

	@Override
	public void setupFontGenerators(int pageSize, boolean systemFont) {
		if (fonts != null && this.pageSize == pageSize && this.systemfont == systemFont) {
			return;
		}

		this.pageSize = pageSize;
		this.systemfont = systemFont;

		resetGenerators(false);
		fonts = new HashMap<>();
		fullFontGenerator = null;

		if (systemFont) {
			basicFontGenerator = asianFontGenerator = new FreeTypeFontGenerator(Gdx.files.internal("fonts/startup.ttf"));
		} else {
			basicFontGenerator = new FreeTypeFontGenerator(Gdx.files.internal("fonts/pixel_font.ttf"));
			asianFontGenerator = new FreeTypeFontGenerator(Gdx.files.internal("fonts/startup.ttf"));
		}

		fonts.put(basicFontGenerator, new HashMap<>());
		fonts.put(asianFontGenerator, new HashMap<>());
		packer = new PixmapPacker(pageSize, pageSize, Pixmap.Format.RGBA8888, 1, false);
	}

	@Override
	protected FreeTypeFontGenerator getGeneratorForString(String input) {
		boolean useDroid = systemfont;
		for (int i = 0; !useDroid && i < input.length(); i++) {
			useDroid = isAsianChar(input.charAt(i));
		}
		if (!useDroid) return basicFontGenerator;

		for (int i = 0; i < input.length(); ) {
			int cp = input.codePointAt(i);
			if (cp > ' ' && !asianFontGenerator.hasGlyph(cp)) {
				if (fullFontGenerator == null) {
					fullFontGenerator = new FreeTypeFontGenerator(Gdx.files.internal("fonts/droid_sans.ttf"));
					fonts.put(fullFontGenerator, new HashMap<>());
				}
				return fullFontGenerator;
			}
			i += Character.charCount(cp);
		}
		return asianFontGenerator;
	}

	@Override
	public String[] splitforTextBlock(String text, boolean multiline) {
		ArrayList<String> pieces = new ArrayList<>();
		StringBuilder current = new StringBuilder();

		for (int i = 0; i < text.length(); i++) {
			char ch = text.charAt(i);
			boolean doubleAsterisk = ch == '*' && i + 1 < text.length() && text.charAt(i + 1) == '*';
			boolean boundary = ch == '\n' || ch == '_' || isAsianChar(ch) || (multiline && ch == ' ');

			if (doubleAsterisk) {
				flushTextPiece(current, pieces);
				pieces.add("**");
				i++;
			} else if (boundary) {
				flushTextPiece(current, pieces);
				pieces.add(String.valueOf(ch));
			} else {
				current.append(ch);
			}
		}
		flushTextPiece(current, pieces);

		return pieces.toArray(new String[0]);
	}

	private static void flushTextPiece(StringBuilder current, ArrayList<String> pieces) {
		if (current.length() > 0) {
			pieces.add(current.toString());
			current.setLength(0);
		}
	}

	private static boolean isAsianChar(char ch) {
		return (ch >= 0xAC00 && ch <= 0xD7AF)
				|| (ch >= 0x4E00 && ch <= 0x9FFF)
				|| (ch >= 0x3000 && ch <= 0x303F)
				|| (ch >= 0xFF00 && ch <= 0xFFEF)
				|| (ch >= 0x3040 && ch <= 0x309F)
				|| (ch >= 0x30A0 && ch <= 0x30FF);
	}
}
