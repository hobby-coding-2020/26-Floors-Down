/* 26 Floors Down. Copyright (C) 2026 contributors. GPLv3 or later. */
package com.watabou.utils;

import com.badlogic.gdx.utils.Os;
import org.teavm.jso.JSBody;

public final class PlatformRuntime {
    private PlatformRuntime() {}
    static Os os() { return null; }

    @JSBody(params = "text", script = "return window.tossGame.sha256(text);")
    public static native String sha256(String text);
}
