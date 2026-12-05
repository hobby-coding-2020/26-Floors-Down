/* Shadow Pixel Dungeon. Copyright (C) 2026 contributors. GPLv3 or later. */
package com.shatteredpixel.shatteredpixeldungeon.services.ads;

import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.Button;
import com.watabou.input.KeyEvent;
import com.watabou.input.PointerEvent;
import com.watabou.input.ScrollEvent;
import com.watabou.utils.Signal;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/** Same-Activity SDK dialogs do not pause libGDX. Own scheduling and input until their terminal callback. */
public final class AdFormPause implements AutoCloseable {
    private static volatile AdFormPause active;
    private final Consumer<Runnable> render, ui;
    private final BooleanSupplier valid;
    private final Consumer<Runnable> show;
    private final Consumer<Boolean> done;
    private final Signal.Listener<KeyEvent> keys = event -> true;
    private final Signal.Listener<PointerEvent> pointers = event -> true;
    private final Signal.Listener<ScrollEvent> scroll = event -> true;
    private volatile boolean closing;
    private volatile boolean attempted;
    private boolean inputHeld, presented, finished;

    public static boolean blocksGameplay() { return active != null; }

    /** Called before game input each frame, including after Activity/renderer replacement. */
    public static void update() {
        AdFormPause token = active;
        if (token != null) token.poll();
    }

    /** Completion reports whether show was attempted, including an SDK call which throws. */
    public static AdFormPause open(Consumer<Runnable> render, Consumer<Runnable> ui,
            BooleanSupplier valid, Consumer<Runnable> show, Consumer<Boolean> done) {
        AdFormPause token = new AdFormPause(render, ui, valid, show, done);
        // Publication and the scheduler's selection/in-flight flag share this lock.
        synchronized (Actor.class) {
            if (active != null) active.close();
            active = token;
        }
        render.accept(token::poll);
        return token;
    }

    private AdFormPause(Consumer<Runnable> render, Consumer<Runnable> ui,
            BooleanSupplier valid, Consumer<Runnable> show, Consumer<Boolean> done) {
        this.render = render; this.ui = ui; this.valid = valid; this.show = show; this.done = done;
    }

    /** Render thread only; animations can finish while no further actor may be selected. */
    private void poll() {
        if (finished) return;
        if (active != this) { finish(); return; }
        holdInput();
        // Backgrounding does not dismiss an already shown same-Activity dialog. Its callback (or
        // explicit Activity destruction/replacement) still owns the pause across resume.
        if (!presented && !valid.getAsBoolean()) closing = true;
        if (!Actor.atAdFormBoundary()) return;
        if (!presented || closing) GameScene.cancelAdFormInput();
        holdInput(); // Selector cancellation may have registered another native input listener.
        if (closing) {
            synchronized (Actor.class) { if (active == this) active = null; }
            finish();
        } else if (!presented) {
            presented = true;
            ui.accept(() -> {
                if (closing || active != this || !valid.getAsBoolean()) { close(); return; }
                attempted = true;
                try { show.accept(this::close); }
                catch (RuntimeException failure) { close(); }
            });
        }
    }

    private void holdInput() {
        // Timers run in Button.update even while input signals are consumed. Cancel immediately,
        // including while an in-flight actor has not yet acknowledged the safe hero boundary.
        if (!inputHeld) Button.cancelPendingPresses();
        // Reassert priority before each input pass, even if a native window appeared meanwhile.
        KeyEvent.removeKeyListener(keys);
        PointerEvent.removePointerListener(pointers);
        ScrollEvent.removeScrollListener(scroll);
        KeyEvent.addKeyListener(keys);
        PointerEvent.addPointerListener(pointers);
        ScrollEvent.addScrollListener(scroll);
        inputHeld = true;
    }

    private void finish() {
        finished = true;
        if (inputHeld) {
            KeyEvent.removeKeyListener(keys);
            PointerEvent.removePointerListener(pointers);
            ScrollEvent.removeScrollListener(scroll);
        }
        ui.accept(() -> done.accept(attempted));
    }

    /** Any thread; even cancellation waits for the boundary before touching native hero/input state. */
    @Override public void close() {
        closing = true;
        render.accept(this::poll);
    }
}
