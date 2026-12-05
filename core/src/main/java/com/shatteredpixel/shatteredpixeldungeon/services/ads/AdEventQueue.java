/* 26 Floors Down. Copyright (C) 2026 contributors. GPLv3 or later. */
package com.shatteredpixel.shatteredpixeldungeon.services.ads;

import java.util.ArrayDeque;

/** SDK callbacks may run on a native thread. Gameplay drains these on the render thread. */
final class AdEventQueue {
    private final ArrayDeque<Runnable> queue = new ArrayDeque<>();
    synchronized void add(Runnable event) { queue.add(event); }
    private synchronized Runnable poll() { return queue.poll(); }
    void drain() {
        Runnable event;
        while ((event = poll()) != null) event.run();
    }
    synchronized void clear() { queue.clear(); }
}
