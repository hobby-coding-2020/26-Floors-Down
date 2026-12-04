/* Shadow Pixel Dungeon. Copyright (C) 2026 contributors. GPLv3 or later. */
package com.shatteredpixel.shatteredpixeldungeon.desktop;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Graphics;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Window;
import com.watabou.noosa.audio.Music;

/**
 * While the tutorial runs in its own process, the title window steps aside like a backgrounded
 * Android activity: its music pauses and the window hides, so only one game window and one
 * soundtrack are present. Both return when the tutorial process ends.
 */
final class DesktopPracticeSuspend {

	/** Render-loop delay while hidden; the hidden title only needs to notice the child exiting. */
	static final long HIDDEN_FRAME_MILLIS = 50;

	private static boolean suspended;

	private DesktopPracticeSuspend() { }

	static synchronized boolean suspended() { return suspended; }

	/** Render thread only. Applies the title window state for the current practice state. */
	static void sync(boolean practiceActive) {
		synchronized (DesktopPracticeSuspend.class) {
			if (practiceActive == suspended) return;
			suspended = practiceActive;
		}
		Lwjgl3Window window = Gdx.graphics instanceof Lwjgl3Graphics ? ((Lwjgl3Graphics) Gdx.graphics).getWindow() : null;
		if (practiceActive) {
			Music.INSTANCE.pause();
			if (window != null) window.setVisible(false);
		} else {
			if (window != null) {
				window.setVisible(true);
				window.focusWindow();
			}
			Music.INSTANCE.resume();
		}
	}

	/** Keeps the hidden title from spinning a CPU core on unthrottled buffer swaps. */
	static void idleWhileHidden() {
		if (!suspended()) return;
		try {
			Thread.sleep(HIDDEN_FRAME_MILLIS);
		} catch (InterruptedException interrupted) {
			Thread.currentThread().interrupt();
		}
	}
}
