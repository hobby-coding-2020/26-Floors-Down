/*
 * Based on WebWindow from gdx-teavm 1.5.5 by xpenatan, Apache License 2.0:
 * https://github.com/xpenatan/gdx-teavm/tree/1.5.5
 * Modified by 26 Floors Down contributors, 2026: frames now run on one TeaVM
 * thread so synchronous asset reads can suspend it. These modifications are
 * GPLv3 or later as part of 26 Floors Down.
 */
package com.github.xpenatan.gdx.teavm.backends.web.dom.impl;

import com.github.xpenatan.gdx.teavm.backends.web.dom.HTMLDocumentExt;
import org.teavm.jso.browser.AnimationFrameCallback;
import org.teavm.jso.browser.Location;
import org.teavm.jso.browser.Window;
import org.teavm.interop.Async;
import org.teavm.interop.AsyncCallback;
import org.teavm.jso.dom.events.Event;
import org.teavm.jso.dom.events.EventListener;

/** Browser window interface used by the pinned gdx-teavm backend. */
public class WebWindow implements AnimationFrameCallback {
    private static final WebWindow INSTANCE = new WebWindow();
    private Runnable nextFrame;
    private boolean running;
    private AsyncCallback<Void> vsync;

    public static WebWindow get() { return INSTANCE; }
    public HTMLDocumentExt getDocument() { return (HTMLDocumentExt) Window.current().getDocument(); }
    public Location getLocation() { return Window.current().getLocation(); }
    public int getClientWidth() { return Window.current().getInnerWidth(); }
    public int getClientHeight() { return Window.current().getInnerHeight(); }
    public void addEventListener(String name, EventListener<Event> listener) {
        Window.current().addEventListener(name, listener);
    }

    public void requestAnimationFrame(Runnable runnable) {
        nextFrame = runnable;
        if (!running) {
            running = true;
            new Thread(this::runFrames, "Web render").start();
        }
    }

    // Keep the same Java thread from initialization through each frame. A
    // synchronous libGDX read can suspend it until the chosen asset arrives.
    private void runFrames() {
        try {
            while (nextFrame != null) {
                awaitFrame();
                Runnable frame = nextFrame;
                nextFrame = null;
                frame.run();
            }
        } finally {
            running = false;
        }
    }

    @Async private native void awaitFrame();
    private void awaitFrame(AsyncCallback<Void> callback) {
        vsync = callback;
        Window.requestAnimationFrame(this);
    }

    @Override public void onAnimationFrame(double timestamp) {
        AsyncCallback<Void> callback = vsync;
        vsync = null;
        callback.complete(null);
    }
}
