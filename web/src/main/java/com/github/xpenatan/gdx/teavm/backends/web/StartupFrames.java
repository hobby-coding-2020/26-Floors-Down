/* 26 Floors Down. Copyright (C) 2026 contributors. GPLv3 or later. */
package com.github.xpenatan.gdx.teavm.backends.web;

/** Access to the package-private startup counter in the pinned gdx-teavm backend. */
public final class StartupFrames {
    private StartupFrames() {}

    public static void finishWarmup(WebGraphics graphics) {
        // WebApplication.step resets this counter just before listener.create(),
        // then drops input and skips rendering through frame 60. The preload
        // listener has finished. Keep the final input reset before the first draw.
        graphics.frameId = 59;
    }
}
